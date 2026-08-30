package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.dto.*;
import org.example.entity.*;
import org.example.repository.*;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExamenService {

    private final ExamenRepository examenRepository;
    private final PreguntaRepository preguntaRepository;
    private final PreguntaService preguntaService;
    private final IntentoExamenCapacitadoRepository intentoRepository;
    private final CapacitadoRepository capacitadoRepository;
    private final EstadoIntentoExamenRepository estadoIntentoRepository;
    private final ResultadoIntentoExamenRepository resultadoIntentoRepository;
    private final EleccionExamenRepository eleccionExamenRepository;
    private final UserRepository userRepository;
    private final OpcionPreguntaRepository opcionPreguntaRepository;
    private final ProgramaExamenRepository programaExamenRepository;

    // ==========================================
    // GESTIÓN ADMINISTRATIVA DE EXÁMENES (CRUD)
    // ==========================================

    @Transactional(readOnly = true)
    public List<ExamenResponseDTO> findAll() {
        return examenRepository.findByFechaBajaExamenIsNullOrderByNombreExamenAsc().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ExamenResponseDTO findById(Long id) {
        Examen examen = examenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Examen no encontrado con ID: " + id));
        return mapToDTO(examen);
    }

    @Transactional
    public ExamenResponseDTO createExamen(ExamenCreateRequestDTO dto) {
        validateExamenCreateRequest(dto);

        List<Pregunta> preguntas = preguntaRepository.findAllByIdPreguntaInAndFechaBajaPreguntaIsNull(dto.getPreguntasIds());
        if (preguntas.isEmpty() || preguntas.size() != dto.getPreguntasIds().size()) {
            throw new IllegalArgumentException("Una o más preguntas seleccionadas no son válidas o no existen.");
        }

        Map<Long, Pregunta> preguntaMap = preguntas.stream()
                .collect(Collectors.toMap(Pregunta::getIdPregunta, p -> p));

        Examen examen = Examen.builder()
                .nombreExamen(dto.getNombreExamen().trim())
                .descripcionExamen(dto.getDescripcionExamen().trim())
                .ordenAleatorio(Boolean.TRUE.equals(dto.getOrdenAleatorio()))
                .versionExamen(1)
                .examenPreguntas(new ArrayList<>())
                .build();

        float defaultPonderacion = 100.0f / dto.getPreguntasIds().size();

        for (int i = 0; i < dto.getPreguntasIds().size(); i++) {
            Long preguntaId = dto.getPreguntasIds().get(i);
            Pregunta pregunta = preguntaMap.get(preguntaId);

            ExamenPregunta examenPregunta = ExamenPregunta.builder()
                    .examen(examen)
                    .pregunta(pregunta)
                    .ordenExamenPregunta(i + 1)
                    .ponderacionExamenPregunta(defaultPonderacion)
                    .fechaInicioExamenPregunta(LocalDateTime.now())
                    .build();

            examen.getExamenPreguntas().add(examenPregunta);
        }

        Examen saved = examenRepository.save(examen);
        return mapToDTO(saved);
    }

    @Transactional
    public ExamenResponseDTO updateExamen(Long id, ExamenCreateRequestDTO dto) {
        validateExamenCreateRequest(dto);

        Examen examen = examenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Examen no encontrado con ID: " + id));

        if (examen.getFechaBajaExamen() != null) {
            throw new IllegalStateException("No se puede editar un examen dado de baja.");
        }

        examen.setNombreExamen(dto.getNombreExamen().trim());
        examen.setDescripcionExamen(dto.getDescripcionExamen().trim());
        examen.setOrdenAleatorio(Boolean.TRUE.equals(dto.getOrdenAleatorio()));

        List<Pregunta> preguntas = preguntaRepository.findAllByIdPreguntaInAndFechaBajaPreguntaIsNull(dto.getPreguntasIds());
        if (preguntas.isEmpty() || preguntas.size() != dto.getPreguntasIds().size()) {
            throw new IllegalArgumentException("Una o más preguntas seleccionadas no son válidas o no existen.");
        }

        Map<Long, Pregunta> preguntaMap = preguntas.stream()
                .collect(Collectors.toMap(Pregunta::getIdPregunta, p -> p));

        examen.getExamenPreguntas().clear();

        float defaultPonderacion = 100.0f / dto.getPreguntasIds().size();

        for (int i = 0; i < dto.getPreguntasIds().size(); i++) {
            Long preguntaId = dto.getPreguntasIds().get(i);
            Pregunta pregunta = preguntaMap.get(preguntaId);

            ExamenPregunta examenPregunta = ExamenPregunta.builder()
                    .examen(examen)
                    .pregunta(pregunta)
                    .ordenExamenPregunta(i + 1)
                    .ponderacionExamenPregunta(defaultPonderacion)
                    .fechaInicioExamenPregunta(LocalDateTime.now())
                    .build();

            examen.getExamenPreguntas().add(examenPregunta);
        }

        Examen saved = examenRepository.save(examen);
        return mapToDTO(saved);
    }

    @Transactional
    public ExamenResponseDTO deleteExamen(Long id) {
        Examen examen = examenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Examen no encontrado con ID: " + id));

        int usedIn = calculateUsedIn(examen);
        if (usedIn > 0) {
            throw new IllegalStateException("No se puede eliminar el examen porque está siendo utilizado en " + usedIn + " programa(s) de capacitación.");
        }

        examen.setFechaBajaExamen(LocalDateTime.now());
        Examen saved = examenRepository.save(examen);
        return mapToDTO(saved);
    }

    // ==========================================
    // PROCESO DE RENDICIÓN DE EXAMEN (ALUMNO)
    // ==========================================

    @Transactional
    public ExamenRendirResponseDTO iniciarIntento(Long idExamen, Long idProgramaExamen) {
        Examen examen = examenRepository.findById(idExamen)
                .orElseThrow(() -> new IllegalArgumentException("Examen no encontrado con ID: " + idExamen));

        if (examen.getFechaBajaExamen() != null) {
            throw new IllegalStateException("El examen solicitado no está activo.");
        }

        Capacitado capacitado = obtenerCapacitadoActual();

        // 1. Verificar si ya aprobó el examen previamente
        if (intentoRepository.existsAprobadoByExamenAndCapacitado(idExamen, capacitado.getIdCapacitado())) {
            throw new IllegalStateException("Ya has aprobado este examen.");
        }

        // Configuración de nota mínima y max intentos
        int maxIntentos = 3;
        float notaMinima = 75.0f;
        ProgramaExamen pe = null;

        if (idProgramaExamen != null) {
            pe = programaExamenRepository.findById(idProgramaExamen).orElse(null);
        } else if (examen.getProgramaExamenes() != null && !examen.getProgramaExamenes().isEmpty()) {
            pe = examen.getProgramaExamenes().stream()
                    .filter(p -> p.getFechaBajaPE() == null)
                    .findFirst()
                    .orElse(null);
        }

        if (pe != null) {
            if (pe.getMaxIntentosProgramaExamen() != null) maxIntentos = pe.getMaxIntentosProgramaExamen();
            if (pe.getNotaMinimaProgramaExamen() != null) notaMinima = pe.getNotaMinimaProgramaExamen();
        }

        // 2. Verificar si existe un intento "EN_CURSO" activo para continuar (CA9)
        List<IntentoExamenCapacitado> enCursoList = intentoRepository.findEnCursoByExamenAndCapacitado(idExamen, capacitado.getIdCapacitado());
        IntentoExamenCapacitado intento;

        if (!enCursoList.isEmpty()) {
            intento = enCursoList.get(0);
        } else {
            // Verificar límite de intentos
            long intentosPrevios = intentoRepository.countByExamenAndCapacitado(idExamen, capacitado.getIdCapacitado());
            if (intentosPrevios >= maxIntentos) {
                throw new IllegalStateException("Has agotado la cantidad máxima de intentos permitidos (" + maxIntentos + ").");
            }

            EstadoIntentoExamen estadoEnCurso = getOrCreateEstado("EN_CURSO", "En Curso");

            intento = IntentoExamenCapacitado.builder()
                    .examen(examen)
                    .programaExamen(pe)
                    .capacitado(capacitado)
                    .empresa(capacitado.getEmpresa())
                    .numeroIntentoExamen((int) intentosPrevios + 1)
                    .fechaInicioIEC(LocalDateTime.now())
                    .estadoIntentoExamen(estadoEnCurso)
                    .build();

            intento = intentoRepository.save(intento);
        }

        // Cargar y armar preguntas seguras (sin campo esCorrecta)
        List<PreguntaRendirDTO> preguntasRendir = new ArrayList<>();
        List<ExamenPregunta> epList = examen.getExamenPreguntas().stream()
                .filter(ep -> ep.getFechaBajaExamenPregunta() == null && ep.getPregunta() != null && ep.getPregunta().getFechaBajaPregunta() == null)
                .collect(Collectors.toList());

        if (epList.isEmpty()) {
            throw new IllegalStateException("El examen no contiene preguntas activas disponibles para rendir.");
        }

        float ponderacionDefecto = 100.0f / epList.size();

        for (int i = 0; i < epList.size(); i++) {
            ExamenPregunta ep = epList.get(i);
            Pregunta p = ep.getPregunta();

            List<OpcionRendirDTO> opcionesDTO = p.getOpciones().stream()
                    .filter(op -> op.getFechaBajaOpcionPregunta() == null)
                    .sorted(Comparator.comparingInt(op -> op.getOrdenOpcionPregunta() != null ? op.getOrdenOpcionPregunta() : 0))
                    .map(op -> OpcionRendirDTO.builder()
                            .idOpcionPregunta(op.getIdOpcionPregunta())
                            .textoOpcionPregunta(op.getTextoOpcionPregunta())
                            .ordenOpcionPregunta(op.getOrdenOpcionPregunta())
                            .build())
                    .collect(Collectors.toList());

            // Si ordenAleatorio está habilitado, mezclar las opciones (CA8)
            if (Boolean.TRUE.equals(examen.getOrdenAleatorio())) {
                Collections.shuffle(opcionesDTO);
            }

            preguntasRendir.add(PreguntaRendirDTO.builder()
                    .idPregunta(p.getIdPregunta())
                    .enunciadoPregunta(p.getEnunciadoPregunta())
                    .categoria(p.getCategoria())
                    .orden(ep.getOrdenExamenPregunta() != null ? ep.getOrdenExamenPregunta() : (i + 1))
                    .ponderacion(ep.getPonderacionExamenPregunta() != null ? ep.getPonderacionExamenPregunta() : ponderacionDefecto)
                    .opciones(opcionesDTO)
                    .build());
        }

        // Si ordenAleatorio está habilitado en EXAMEN, mezclar orden de preguntas en el backend (CA8)
        if (Boolean.TRUE.equals(examen.getOrdenAleatorio())) {
            Collections.shuffle(preguntasRendir);
        } else {
            preguntasRendir.sort(Comparator.comparingInt(p -> p.getOrden() != null ? p.getOrden() : 0));
        }

        return ExamenRendirResponseDTO.builder()
                .idIntento(intento.getIdIntentoExamen())
                .idExamen(examen.getIdExamen())
                .nombreExamen(examen.getNombreExamen())
                .descripcionExamen(examen.getDescripcionExamen())
                .numeroIntento(intento.getNumeroIntentoExamen())
                .maxIntentos(maxIntentos)
                .notaMinima(notaMinima)
                .fechaInicio(intento.getFechaInicioIEC())
                .preguntas(preguntasRendir)
                .build();
    }

    @Transactional
    public ExamenResultadoResponseDTO finalizarIntento(Long idIntento, ExamenEntregaRequestDTO request) {
        IntentoExamenCapacitado intento = intentoRepository.findById(idIntento)
                .orElseThrow(() -> new IllegalArgumentException("Intento no encontrado con ID: " + idIntento));

        Capacitado capacitado = obtenerCapacitadoActual();

        // Validar que el intento pertenezca al usuario en sesión (CA5)
        if (!intento.getCapacitado().getIdCapacitado().equals(capacitado.getIdCapacitado())) {
            throw new IllegalArgumentException("No tienes permiso para acceder o finalizar este intento.");
        }

        if (intento.getEstadoIntentoExamen() != null &&
                !"EN_CURSO".equals(intento.getEstadoIntentoExamen().getCodigoEstadoIntentoExamen())) {
            // Si ya fue finalizado, devolver el resultado ya calculado
            return obtenerResultado(idIntento);
        }

        Examen examen = intento.getExamen();
        List<ExamenPregunta> examenPreguntas = examen.getExamenPreguntas().stream()
                .filter(ep -> ep.getFechaBajaExamenPregunta() == null && ep.getPregunta() != null && ep.getPregunta().getFechaBajaPregunta() == null)
                .collect(Collectors.toList());

        Map<Long, RespuestaItemDTO> respuestaMap = request.getRespuestas().stream()
                .collect(Collectors.toMap(RespuestaItemDTO::getIdPregunta, r -> r, (r1, r2) -> r1));

        float defaultPonderacion = 100.0f / examenPreguntas.size();
        float puntajeObtenido = 0.0f;
        List<DesglosePreguntaResultadoDTO> desglose = new ArrayList<>();

        // Limpiar elecciones previas si las hubiera
        if (intento.getElecciones() != null) {
            intento.getElecciones().clear();
        }

        for (ExamenPregunta ep : examenPreguntas) {
            Pregunta p = ep.getPregunta();
            RespuestaItemDTO respuestaItem = respuestaMap.get(p.getIdPregunta());

            OpcionPregunta opcionSeleccionada = null;
            if (respuestaItem != null && respuestaItem.getIdOpcionSeleccionada() != null) {
                opcionSeleccionada = opcionPreguntaRepository.findById(respuestaItem.getIdOpcionSeleccionada()).orElse(null);
            }

            OpcionPregunta opcionCorrecta = p.getOpciones().stream()
                    .filter(op -> op.getFechaBajaOpcionPregunta() == null && Boolean.TRUE.equals(op.getEsCorrecta()))
                    .findFirst()
                    .orElse(null);

            boolean esCorrecta = opcionSeleccionada != null && Boolean.TRUE.equals(opcionSeleccionada.getEsCorrecta());
            float ponderacion = ep.getPonderacionExamenPregunta() != null ? ep.getPonderacionExamenPregunta() : defaultPonderacion;
            float puntosPregunta = esCorrecta ? ponderacion : 0.0f;

            if (esCorrecta) {
                puntajeObtenido += ponderacion;
            }

            // Registrar EleccionExamen
            if (opcionSeleccionada != null) {
                EleccionExamen eleccion = EleccionExamen.builder()
                        .fechaEleccionExamen(LocalDateTime.now())
                        .intentoExamenCapacitado(intento)
                        .pregunta(p)
                        .opcionPregunta(opcionSeleccionada)
                        .build();
                eleccionExamenRepository.save(eleccion);
                intento.getElecciones().add(eleccion);
            }

            List<OpcionRendirDTO> opcionesDTO = p.getOpciones().stream()
                    .filter(op -> op.getFechaBajaOpcionPregunta() == null)
                    .sorted(Comparator.comparingInt(op -> op.getOrdenOpcionPregunta() != null ? op.getOrdenOpcionPregunta() : 0))
                    .map(op -> OpcionRendirDTO.builder()
                            .idOpcionPregunta(op.getIdOpcionPregunta())
                            .textoOpcionPregunta(op.getTextoOpcionPregunta())
                            .ordenOpcionPregunta(op.getOrdenOpcionPregunta())
                            .build())
                    .collect(Collectors.toList());

            desglose.add(DesglosePreguntaResultadoDTO.builder()
                    .idPregunta(p.getIdPregunta())
                    .enunciadoPregunta(p.getEnunciadoPregunta())
                    .idOpcionSeleccionada(opcionSeleccionada != null ? opcionSeleccionada.getIdOpcionPregunta() : null)
                    .textoOpcionSeleccionada(opcionSeleccionada != null ? opcionSeleccionada.getTextoOpcionPregunta() : "(Sin responder)")
                    .idOpcionCorrecta(opcionCorrecta != null ? opcionCorrecta.getIdOpcionPregunta() : null)
                    .textoOpcionCorrecta(opcionCorrecta != null ? opcionCorrecta.getTextoOpcionPregunta() : "N/A")
                    .esCorrecta(esCorrecta)
                    .ponderacion(ponderacion)
                    .puntajeObtenido(puntosPregunta)
                    .opciones(opcionesDTO)
                    .build());
        }

        // Redondear puntaje obtenido a 1 decimal
        puntajeObtenido = Math.round(puntajeObtenido * 10.0f) / 10.0f;

        // Determinar nota mínima y max intentos
        float notaMinima = 75.0f;
        int maxIntentos = 3;
        if (intento.getProgramaExamen() != null) {
            if (intento.getProgramaExamen().getNotaMinimaProgramaExamen() != null) {
                notaMinima = intento.getProgramaExamen().getNotaMinimaProgramaExamen();
            }
            if (intento.getProgramaExamen().getMaxIntentosProgramaExamen() != null) {
                maxIntentos = intento.getProgramaExamen().getMaxIntentosProgramaExamen();
            }
        }

        boolean aprobado = puntajeObtenido >= notaMinima;
        EstadoIntentoExamen estadoFinal = getOrCreateEstado(
                aprobado ? "APROBADO" : "REPROBADO",
                aprobado ? "Aprobado" : "Reprobado"
        );

        ResultadoIntentoExamen resultado = ResultadoIntentoExamen.builder()
                .puntajeResultadoIntentoExamen(puntajeObtenido)
                .build();
        resultado = resultadoIntentoRepository.save(resultado);

        intento.setFechaFinIEC(LocalDateTime.now());
        intento.setEstadoIntentoExamen(estadoFinal);
        intento.setResultadoIntentoExamen(resultado);
        intentoRepository.save(intento);

        int intentosRestantes = Math.max(0, maxIntentos - intento.getNumeroIntentoExamen());
        boolean puedeReintentar = !aprobado && intentosRestantes > 0;

        return ExamenResultadoResponseDTO.builder()
                .idIntento(intento.getIdIntentoExamen())
                .idExamen(examen.getIdExamen())
                .nombreExamen(examen.getNombreExamen())
                .numeroIntento(intento.getNumeroIntentoExamen())
                .maxIntentos(maxIntentos)
                .intentosRestantes(intentosRestantes)
                .puntajeObtenido(puntajeObtenido)
                .notaMinima(notaMinima)
                .estado(estadoFinal.getCodigoEstadoIntentoExamen())
                .aprobado(aprobado)
                .puedeReintentar(puedeReintentar)
                .fechaInicio(intento.getFechaInicioIEC())
                .fechaFin(intento.getFechaFinIEC())
                .desglose(desglose)
                .build();
    }

    @Transactional(readOnly = true)
    public ExamenResultadoResponseDTO obtenerResultado(Long idIntento) {
        IntentoExamenCapacitado intento = intentoRepository.findById(idIntento)
                .orElseThrow(() -> new IllegalArgumentException("Intento no encontrado con ID: " + idIntento));

        Capacitado capacitado = obtenerCapacitadoActual();

        // Validar pertenencia del intento al usuario en sesión (CA5)
        if (!intento.getCapacitado().getIdCapacitado().equals(capacitado.getIdCapacitado())) {
            throw new IllegalArgumentException("No se encontró el intento especificado o no pertenece a tu usuario.");
        }

        Examen examen = intento.getExamen();
        List<ExamenPregunta> examenPreguntas = examen.getExamenPreguntas().stream()
                .filter(ep -> ep.getFechaBajaExamenPregunta() == null && ep.getPregunta() != null && ep.getPregunta().getFechaBajaPregunta() == null)
                .collect(Collectors.toList());

        Map<Long, EleccionExamen> eleccionMap = eleccionExamenRepository.findByIntentoExamenCapacitadoIdIntentoExamen(idIntento)
                .stream()
                .collect(Collectors.toMap(e -> e.getPregunta().getIdPregunta(), e -> e, (e1, e2) -> e1));

        float defaultPonderacion = 100.0f / (examenPreguntas.isEmpty() ? 1 : examenPreguntas.size());
        List<DesglosePreguntaResultadoDTO> desglose = new ArrayList<>();

        for (ExamenPregunta ep : examenPreguntas) {
            Pregunta p = ep.getPregunta();
            EleccionExamen eleccion = eleccionMap.get(p.getIdPregunta());
            OpcionPregunta opcionSeleccionada = eleccion != null ? eleccion.getOpcionPregunta() : null;

            OpcionPregunta opcionCorrecta = p.getOpciones().stream()
                    .filter(op -> op.getFechaBajaOpcionPregunta() == null && Boolean.TRUE.equals(op.getEsCorrecta()))
                    .findFirst()
                    .orElse(null);

            boolean esCorrecta = opcionSeleccionada != null && Boolean.TRUE.equals(opcionSeleccionada.getEsCorrecta());
            float ponderacion = ep.getPonderacionExamenPregunta() != null ? ep.getPonderacionExamenPregunta() : defaultPonderacion;

            List<OpcionRendirDTO> opcionesDTO = p.getOpciones().stream()
                    .filter(op -> op.getFechaBajaOpcionPregunta() == null)
                    .sorted(Comparator.comparingInt(op -> op.getOrdenOpcionPregunta() != null ? op.getOrdenOpcionPregunta() : 0))
                    .map(op -> OpcionRendirDTO.builder()
                            .idOpcionPregunta(op.getIdOpcionPregunta())
                            .textoOpcionPregunta(op.getTextoOpcionPregunta())
                            .ordenOpcionPregunta(op.getOrdenOpcionPregunta())
                            .build())
                    .collect(Collectors.toList());

            desglose.add(DesglosePreguntaResultadoDTO.builder()
                    .idPregunta(p.getIdPregunta())
                    .enunciadoPregunta(p.getEnunciadoPregunta())
                    .idOpcionSeleccionada(opcionSeleccionada != null ? opcionSeleccionada.getIdOpcionPregunta() : null)
                    .textoOpcionSeleccionada(opcionSeleccionada != null ? opcionSeleccionada.getTextoOpcionPregunta() : "(Sin responder)")
                    .idOpcionCorrecta(opcionCorrecta != null ? opcionCorrecta.getIdOpcionPregunta() : null)
                    .textoOpcionCorrecta(opcionCorrecta != null ? opcionCorrecta.getTextoOpcionPregunta() : "N/A")
                    .esCorrecta(esCorrecta)
                    .ponderacion(ponderacion)
                    .puntajeObtenido(esCorrecta ? ponderacion : 0.0f)
                    .opciones(opcionesDTO)
                    .build());
        }

        float puntajeObtenido = intento.getResultadoIntentoExamen() != null && intento.getResultadoIntentoExamen().getPuntajeResultadoIntentoExamen() != null
                ? intento.getResultadoIntentoExamen().getPuntajeResultadoIntentoExamen()
                : 0.0f;

        float notaMinima = 75.0f;
        int maxIntentos = 3;
        if (intento.getProgramaExamen() != null) {
            if (intento.getProgramaExamen().getNotaMinimaProgramaExamen() != null) {
                notaMinima = intento.getProgramaExamen().getNotaMinimaProgramaExamen();
            }
            if (intento.getProgramaExamen().getMaxIntentosProgramaExamen() != null) {
                maxIntentos = intento.getProgramaExamen().getMaxIntentosProgramaExamen();
            }
        }

        String codigoEstado = intento.getEstadoIntentoExamen() != null ? intento.getEstadoIntentoExamen().getCodigoEstadoIntentoExamen() : "REPROBADO";
        boolean aprobado = "APROBADO".equals(codigoEstado);
        int intentosRestantes = Math.max(0, maxIntentos - intento.getNumeroIntentoExamen());
        boolean puedeReintentar = !aprobado && intentosRestantes > 0;

        return ExamenResultadoResponseDTO.builder()
                .idIntento(intento.getIdIntentoExamen())
                .idExamen(examen.getIdExamen())
                .nombreExamen(examen.getNombreExamen())
                .numeroIntento(intento.getNumeroIntentoExamen())
                .maxIntentos(maxIntentos)
                .intentosRestantes(intentosRestantes)
                .puntajeObtenido(puntajeObtenido)
                .notaMinima(notaMinima)
                .estado(codigoEstado)
                .aprobado(aprobado)
                .puedeReintentar(puedeReintentar)
                .fechaInicio(intento.getFechaInicioIEC())
                .fechaFin(intento.getFechaFinIEC())
                .desglose(desglose)
                .build();
    }

    // ==========================================
    // MÉTODOS PRIVADOS Y DE APOYO
    // ==========================================

    private Capacitado obtenerCapacitadoActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new IllegalStateException("No hay un usuario autenticado en la sesión actual.");
        }

        String username = auth.getName();
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado: " + username));

        return capacitadoRepository.findByUsuario(user)
                .orElseGet(() -> {
                    Capacitado nuevo = Capacitado.builder()
                            .usuario(user)
                            .nombreCapacitado(user.getUsername())
                            .apellidoCapacitado("")
                            .emailCapacitado(user.getEmail())
                            .empresa(user.getEmpresa())
                            .fechaAltaCapacitado(LocalDateTime.now())
                            .build();
                    return capacitadoRepository.save(nuevo);
                });
    }

    private EstadoIntentoExamen getOrCreateEstado(String codigo, String nombre) {
        return estadoIntentoRepository.findByCodigoEstadoIntentoExamen(codigo)
                .orElseGet(() -> estadoIntentoRepository.save(EstadoIntentoExamen.builder()
                        .codigoEstadoIntentoExamen(codigo)
                        .nombreEstadoIntentoExamen(nombre)
                        .build()));
    }

    public ExamenResponseDTO mapToDTO(Examen examen) {
        if (examen == null) return null;

        int preguntasCount = calculatePreguntasCount(examen);
        int usedIn = calculateUsedIn(examen);
        int maxIntentos = calculateMaxIntentos(examen);
        String estado = determineEstado(examen, preguntasCount, usedIn);

        List<PreguntaResponseDTO> preguntasDetalle = new ArrayList<>();
        if (examen.getExamenPreguntas() != null) {
            Map<Long, PreguntaResponseDTO> uniquePreguntas = new java.util.LinkedHashMap<>();
            examen.getExamenPreguntas().stream()
                    .filter(ep -> ep.getFechaBajaExamenPregunta() == null && ep.getPregunta() != null && ep.getPregunta().getFechaBajaPregunta() == null)
                    .sorted(Comparator.comparingInt(ep -> ep.getOrdenExamenPregunta() != null ? ep.getOrdenExamenPregunta() : 0))
                    .forEach(ep -> {
                        if (!uniquePreguntas.containsKey(ep.getPregunta().getIdPregunta())) {
                            uniquePreguntas.put(ep.getPregunta().getIdPregunta(), preguntaService.mapToDTO(ep.getPregunta()));
                        }
                    });
            preguntasDetalle = new ArrayList<>(uniquePreguntas.values());
        }

        return ExamenResponseDTO.builder()
                .idExamen(examen.getIdExamen())
                .nombreExamen(examen.getNombreExamen())
                .descripcionExamen(examen.getDescripcionExamen())
                .preguntas(preguntasCount)
                .intentosMax(maxIntentos)
                .usedIn(usedIn)
                .estado(estado)
                .ordenAleatorio(examen.getOrdenAleatorio())
                .versionExamen(examen.getVersionExamen())
                .idEmpresa(examen.getEmpresa() != null ? examen.getEmpresa().getIdEmpresa() : null)
                .nombreEmpresa(examen.getEmpresa() != null ? examen.getEmpresa().getRazonSocialEmpresa() : null)
                .preguntasDetalle(preguntasDetalle)
                .build();
    }

    private void validateExamenCreateRequest(ExamenCreateRequestDTO dto) {
        if (dto.getNombreExamen() == null || dto.getNombreExamen().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del examen es obligatorio.");
        }
        if (dto.getDescripcionExamen() == null || dto.getDescripcionExamen().trim().isEmpty()) {
            throw new IllegalArgumentException("La descripción del examen es obligatoria.");
        }
        if (dto.getPreguntasIds() == null || dto.getPreguntasIds().isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar al menos 1 pregunta para el examen.");
        }
    }

    private int calculatePreguntasCount(Examen examen) {
        if (examen.getExamenPreguntas() == null) return 0;
        return (int) examen.getExamenPreguntas().stream()
                .filter(ep -> ep.getFechaBajaExamenPregunta() == null && ep.getPregunta() != null && ep.getPregunta().getFechaBajaPregunta() == null)
                .map(ep -> ep.getPregunta().getIdPregunta())
                .distinct()
                .count();
    }

    private int calculateUsedIn(Examen examen) {
        if (examen.getProgramaExamenes() == null) return 0;
        return (int) examen.getProgramaExamenes().stream()
                .filter(pe -> pe.getFechaBajaPE() == null)
                .count();
    }

    private int calculateMaxIntentos(Examen examen) {
        if (examen.getProgramaExamenes() == null || examen.getProgramaExamenes().isEmpty()) {
            return 3; // Intentos por defecto
        }
        return examen.getProgramaExamenes().stream()
                .filter(pe -> pe.getFechaBajaPE() == null && pe.getMaxIntentosProgramaExamen() != null)
                .mapToInt(ProgramaExamen::getMaxIntentosProgramaExamen)
                .max()
                .orElse(3);
    }

    private String determineEstado(Examen examen, int preguntasCount, int usedIn) {
        if (examen.getFechaBajaExamen() != null) {
            return "inactivo";
        }
        if (usedIn == 0) {
            return "borrador";
        }
        return "activo";
    }
}
