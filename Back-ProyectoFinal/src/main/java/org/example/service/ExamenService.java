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

import java.time.LocalDate;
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
    private final ProgramaService programaService;
    private final CapacitadoProgramaRepository capacitadoProgramaRepository;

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
                .categoriaExamen(dto.resolveCategoria())
                .activoExamen(true)
                .tiempoLimiteExamen(dto.getTiempoLimiteExamen())
                .ordenAleatorio(Boolean.TRUE.equals(dto.getOrdenAleatorio()))
                .cantidadPreguntas(dto.getCantidadPreguntas())
                .versionExamen(1)
                .examenPreguntas(new ArrayList<>())
                .build();

        Set<Long> fijasSet = dto.getPreguntasFijasIds() != null
                ? new HashSet<>(dto.getPreguntasFijasIds())
                : Collections.emptySet();

        boolean scaleFrom10 = false;
        if (dto.getPonderaciones() != null && !dto.getPonderaciones().isEmpty()) {
            float sum = 0.0f;
            for (Long pid : dto.getPreguntasIds()) {
                Float val = dto.getPonderaciones().get(pid);
                if (val != null) sum += val;
            }
            if (Math.abs(sum - 10.0f) <= 0.2f) {
                scaleFrom10 = true;
            }
        }

        float defaultPonderacion = 100.0f / dto.getPreguntasIds().size();

        for (int i = 0; i < dto.getPreguntasIds().size(); i++) {
            Long preguntaId = dto.getPreguntasIds().get(i);
            Pregunta pregunta = preguntaMap.get(preguntaId);

            Float customPond = dto.getPonderaciones() != null ? dto.getPonderaciones().get(preguntaId) : null;
            float ponderacion = defaultPonderacion;
            if (customPond != null && customPond > 0) {
                ponderacion = scaleFrom10 ? (customPond * 10.0f) : customPond;
            }

            ExamenPregunta examenPregunta = ExamenPregunta.builder()
                    .examen(examen)
                    .pregunta(pregunta)
                    .ordenExamenPregunta(i + 1)
                    .ponderacionExamenPregunta(ponderacion)
                    .esFija(fijasSet.contains(preguntaId))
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

        if (intentoRepository.existsByExamenIdExamenAndFechaBajaIECIsNull(id)) {
            throw new IllegalStateException("No se puede modificar un examen que ya ha sido rendido por al menos un usuario.");
        }

        examen.setNombreExamen(dto.getNombreExamen().trim());
        examen.setDescripcionExamen(dto.getDescripcionExamen().trim());
        examen.setCategoriaExamen(dto.resolveCategoria());
        examen.setTiempoLimiteExamen(dto.getTiempoLimiteExamen());
        examen.setOrdenAleatorio(Boolean.TRUE.equals(dto.getOrdenAleatorio()));
        examen.setCantidadPreguntas(dto.getCantidadPreguntas());

        List<Pregunta> preguntas = preguntaRepository.findAllByIdPreguntaInAndFechaBajaPreguntaIsNull(dto.getPreguntasIds());
        if (preguntas.isEmpty() || preguntas.size() != dto.getPreguntasIds().size()) {
            throw new IllegalArgumentException("Una o más preguntas seleccionadas no son válidas o no existen.");
        }

        Map<Long, Pregunta> preguntaMap = preguntas.stream()
                .collect(Collectors.toMap(Pregunta::getIdPregunta, p -> p));

        examen.getExamenPreguntas().clear();

        Set<Long> fijasSet = dto.getPreguntasFijasIds() != null
                ? new HashSet<>(dto.getPreguntasFijasIds())
                : Collections.emptySet();

        boolean scaleFrom10Update = false;
        if (dto.getPonderaciones() != null && !dto.getPonderaciones().isEmpty()) {
            float sum = 0.0f;
            for (Long pid : dto.getPreguntasIds()) {
                Float val = dto.getPonderaciones().get(pid);
                if (val != null) sum += val;
            }
            if (Math.abs(sum - 10.0f) <= 0.2f) {
                scaleFrom10Update = true;
            }
        }

        float defaultPonderacion = 100.0f / dto.getPreguntasIds().size();

        for (int i = 0; i < dto.getPreguntasIds().size(); i++) {
            Long preguntaId = dto.getPreguntasIds().get(i);
            Pregunta pregunta = preguntaMap.get(preguntaId);

            Float customPond = dto.getPonderaciones() != null ? dto.getPonderaciones().get(preguntaId) : null;
            float ponderacion = defaultPonderacion;
            if (customPond != null && customPond > 0) {
                ponderacion = scaleFrom10Update ? (customPond * 10.0f) : customPond;
            }

            ExamenPregunta examenPregunta = ExamenPregunta.builder()
                    .examen(examen)
                    .pregunta(pregunta)
                    .ordenExamenPregunta(i + 1)
                    .ponderacionExamenPregunta(ponderacion)
                    .esFija(fijasSet.contains(preguntaId))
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

    @Transactional
    public ExamenResponseDTO clonarExamen(Long id) {
        Examen origen = examenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Examen no encontrado con ID: " + id));

        if (origen.getFechaBajaExamen() != null) {
            throw new IllegalStateException("No se puede duplicar un examen dado de baja.");
        }

        String nuevoNombre = origen.getNombreExamen() + " (Copia)";
        int counter = 1;
        while (examenRepository.findByNombreExamenIgnoreCaseAndFechaBajaExamenIsNull(nuevoNombre).isPresent()) {
            nuevoNombre = origen.getNombreExamen() + " (Copia " + counter + ")";
            counter++;
        }

        Examen clon = Examen.builder()
                .nombreExamen(nuevoNombre)
                .descripcionExamen(origen.getDescripcionExamen())
                .categoriaExamen(origen.getCategoriaExamen())
                .activoExamen(true)
                .tiempoLimiteExamen(origen.getTiempoLimiteExamen())
                .ordenAleatorio(origen.getOrdenAleatorio())
                .cantidadPreguntas(origen.getCantidadPreguntas())
                .versionExamen(1)
                .empresa(origen.getEmpresa())
                .examenPreguntas(new ArrayList<>())
                .build();

        LocalDateTime now = LocalDateTime.now();
        if (origen.getExamenPreguntas() != null) {
            for (ExamenPregunta epOrigen : origen.getExamenPreguntas()) {
                if (epOrigen.getFechaBajaExamenPregunta() == null &&
                        epOrigen.getPregunta() != null &&
                        epOrigen.getPregunta().getFechaBajaPregunta() == null) {
                    ExamenPregunta epClon = ExamenPregunta.builder()
                            .examen(clon)
                            .pregunta(epOrigen.getPregunta())
                            .ordenExamenPregunta(epOrigen.getOrdenExamenPregunta())
                            .ponderacionExamenPregunta(epOrigen.getPonderacionExamenPregunta())
                            .esFija(epOrigen.getEsFija())
                            .fechaInicioExamenPregunta(now)
                            .build();
                    clon.getExamenPreguntas().add(epClon);
                }
            }
        }

        Examen saved = examenRepository.save(clon);
        return mapToDTO(saved);
    }

    @Transactional
    public ExamenResponseDTO desactivarExamen(Long id) {
        Examen examen = examenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Examen no encontrado con ID: " + id));

        if (examen.getFechaBajaExamen() != null) {
            throw new IllegalStateException("No se puede desactivar un examen dado de baja.");
        }

        examen.setActivoExamen(false);
        Examen saved = examenRepository.save(examen);
        return mapToDTO(saved);
    }

    @Transactional
    public ExamenResponseDTO activarExamen(Long id) {
        Examen examen = examenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Examen no encontrado con ID: " + id));

        if (examen.getFechaBajaExamen() != null) {
            throw new IllegalStateException("No se puede reactivar un examen dado de baja.");
        }

        examen.setActivoExamen(true);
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
            maxIntentos = obtenerMaxIntentosExamen(pe, capacitado);
            if (pe.getNotaMinimaProgramaExamen() != null) notaMinima = pe.getNotaMinimaProgramaExamen();

            if (pe.getPrograma() != null) {
                Programa prog = pe.getPrograma();
                if (prog.getEstadoPrograma() != null && "CERRADO".equalsIgnoreCase(prog.getEstadoPrograma().getCodigoEstadoPrograma())) {
                    throw new IllegalStateException("El programa ha sido cerrado por la administración y no permite rendir evaluaciones.");
                }
                LocalDate today = LocalDate.now();
                if (prog.getFechaInicioPrograma() != null && today.isBefore(prog.getFechaInicioPrograma())) {
                    throw new IllegalStateException("El programa aún no ha iniciado. Estará disponible a partir del " + prog.getFechaInicioPrograma().toString() + ".");
                }
                if (prog.getFechaFinEstimadaPrograma() != null && today.isAfter(prog.getFechaFinEstimadaPrograma())) {
                    throw new IllegalStateException("El período para rendir evaluaciones en este programa finalizó el " + prog.getFechaFinEstimadaPrograma().toString() + ".");
                }
            }
        }

        // 1. Verificar si ya aprobó el examen en este programa específico
        boolean yaAprobado = pe != null
                ? intentoRepository.existsByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndEstadoIntentoExamenCodigoEstadoIntentoExamenAndFechaBajaIECIsNull(pe.getIdProgramaExamen(), capacitado.getIdCapacitado(), "APROBADO")
                : intentoRepository.existsByExamenIdExamenAndCapacitadoIdCapacitadoAndEstadoIntentoExamenCodigoEstadoIntentoExamenAndFechaBajaIECIsNull(idExamen, capacitado.getIdCapacitado(), "APROBADO");

        Programa prog = pe != null ? pe.getPrograma() : null;
        boolean permitirReintentar = prog == null || prog.getPermitirReintentarAprobados() == null || Boolean.TRUE.equals(prog.getPermitirReintentarAprobados());

        if (yaAprobado && !permitirReintentar) {
            throw new IllegalStateException("Ya has aprobado este examen para el programa correspondiente.");
        }

        // 2. Verificar si existe un intento "EN_CURSO" activo para continuar (CA9)
        List<IntentoExamenCapacitado> enCursoList = pe != null
                ? intentoRepository.findByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndEstadoIntentoExamenCodigoEstadoIntentoExamenAndFechaBajaIECIsNullOrderByNumeroIntentoExamenDesc(pe.getIdProgramaExamen(), capacitado.getIdCapacitado(), "EN_CURSO")
                : intentoRepository.findByExamenIdExamenAndCapacitadoIdCapacitadoAndEstadoIntentoExamenCodigoEstadoIntentoExamenAndFechaBajaIECIsNullOrderByNumeroIntentoExamenDesc(idExamen, capacitado.getIdCapacitado(), "EN_CURSO");
        IntentoExamenCapacitado intento;

        if (!enCursoList.isEmpty()) {
            intento = enCursoList.get(0);
        } else {
            // Verificar límite de intentos
            long intentosPrevios = pe != null
                    ? intentoRepository.countByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNull(pe.getIdProgramaExamen(), capacitado.getIdCapacitado())
                    : intentoRepository.countByExamenIdExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNull(idExamen, capacitado.getIdCapacitado());
            if (intentosPrevios >= maxIntentos) {
                throw new IllegalStateException("Has agotado la cantidad máxima de intentos permitidos (" + maxIntentos + ").");
            }

            EstadoIntentoExamen estadoEnCurso = getOrCreateEstado("EN_CURSO", "En Curso");

            Boolean revHabInicial = null;
            if (pe != null && pe.getPrograma() != null) {
                Optional<CapacitadoPrograma> cpOpt = capacitadoProgramaRepository
                        .findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(
                                pe.getPrograma().getIdPrograma(), capacitado.getIdCapacitado()
                        );
                if (cpOpt.isPresent()) {
                    revHabInicial = cpOpt.get().getRevisionHabilitada();
                }
            }

            intento = IntentoExamenCapacitado.builder()
                    .examen(examen)
                    .programaExamen(pe)
                    .capacitado(capacitado)
                    .empresa(capacitado.getEmpresa())
                    .numeroIntentoExamen((int) intentosPrevios + 1)
                    .fechaInicioIEC(LocalDateTime.now())
                    .estadoIntentoExamen(estadoEnCurso)
                    .revisionHabilitada(revHabInicial)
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

        List<ExamenPregunta> selectedEpList;

        // Si el intento ya tenía preguntas asignadas (ej. al reanudar EN_CURSO), recuperarlas en el orden asignado
        if (intento.getPreguntasSeleccionadasIds() != null && !intento.getPreguntasSeleccionadasIds().isBlank()) {
            List<Long> assignedIds = Arrays.stream(intento.getPreguntasSeleccionadasIds().split(","))
                    .filter(s -> !s.isBlank())
                    .map(Long::valueOf)
                    .collect(Collectors.toList());
            Map<Long, ExamenPregunta> epMap = epList.stream()
                    .collect(Collectors.toMap(ep -> ep.getPregunta().getIdPregunta(), ep -> ep, (e1, e2) -> e1));
            selectedEpList = assignedIds.stream()
                    .filter(epMap::containsKey)
                    .map(epMap::get)
                    .collect(Collectors.toList());
        } else {
            // Nuevo muestreo de preguntas para este intento
            Integer targetCount = examen.getCantidadPreguntas();
            if (targetCount != null && targetCount > 0 && targetCount < epList.size()) {
                List<ExamenPregunta> fixed = epList.stream()
                        .filter(ep -> Boolean.TRUE.equals(ep.getEsFija()))
                        .collect(Collectors.toList());
                List<ExamenPregunta> pool = epList.stream()
                        .filter(ep -> !Boolean.TRUE.equals(ep.getEsFija()))
                        .collect(Collectors.toList());
                Collections.shuffle(pool);

                int remainingToPick = Math.max(0, targetCount - fixed.size());
                selectedEpList = new ArrayList<>(fixed);
                selectedEpList.addAll(pool.subList(0, Math.min(remainingToPick, pool.size())));
            } else {
                selectedEpList = new ArrayList<>(epList);
            }

            // Ordenamiento: si es orden aleatorio, barajamos las preguntas seleccionadas
            if (Boolean.TRUE.equals(examen.getOrdenAleatorio())) {
                Collections.shuffle(selectedEpList);
            } else {
                selectedEpList.sort(Comparator.comparingInt(ep -> ep.getOrdenExamenPregunta() != null ? ep.getOrdenExamenPregunta() : 0));
            }

            // Guardar IDs asignados a este intento en la base de datos para garantizar consistencia
            String assignedIdsStr = selectedEpList.stream()
                    .map(ep -> ep.getPregunta().getIdPregunta().toString())
                    .collect(Collectors.joining(","));
            intento.setPreguntasSeleccionadasIds(assignedIdsStr);
            intento = intentoRepository.save(intento);
        }

        float ponderacionDefecto = 100.0f / (selectedEpList.isEmpty() ? 1 : selectedEpList.size());
        float sumSelectedPonderacion = 0.0f;
        for (ExamenPregunta ep : selectedEpList) {
            float p = ep.getPonderacionExamenPregunta() != null && ep.getPonderacionExamenPregunta() > 0
                    ? ep.getPonderacionExamenPregunta()
                    : ponderacionDefecto;
            sumSelectedPonderacion += p;
        }
        if (sumSelectedPonderacion <= 0) sumSelectedPonderacion = 100.0f;

        for (int i = 0; i < selectedEpList.size(); i++) {
            ExamenPregunta ep = selectedEpList.get(i);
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

            float customP = ep.getPonderacionExamenPregunta() != null && ep.getPonderacionExamenPregunta() > 0
                    ? (ep.getPonderacionExamenPregunta() / sumSelectedPonderacion) * 100.0f
                    : ponderacionDefecto;

            preguntasRendir.add(PreguntaRendirDTO.builder()
                    .idPregunta(p.getIdPregunta())
                    .enunciadoPregunta(p.getEnunciadoPregunta())
                    .categoria(p.getCategoria())
                    .orden(i + 1)
                    .ponderacion(Math.round(customP * 10.0f) / 10.0f)
                    .opciones(opcionesDTO)
                    .build());
        }

        boolean preguntasSecuenciales = pe != null && Boolean.TRUE.equals(pe.getPreguntasSecuenciales());

        return ExamenRendirResponseDTO.builder()
                .idIntento(intento.getIdIntentoExamen())
                .idExamen(examen.getIdExamen())
                .nombreExamen(examen.getNombreExamen())
                .descripcionExamen(examen.getDescripcionExamen())
                .tiempoLimiteExamen(examen.getTiempoLimiteExamen())
                .numeroIntento(intento.getNumeroIntentoExamen())
                .maxIntentos(maxIntentos)
                .notaMinima(notaMinima)
                .fechaInicio(intento.getFechaInicioIEC())
                .preguntas(preguntasRendir)
                .preguntasSecuenciales(preguntasSecuenciales)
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

        if (intento.getPreguntasSeleccionadasIds() != null && !intento.getPreguntasSeleccionadasIds().isBlank()) {
            List<Long> assignedIds = Arrays.stream(intento.getPreguntasSeleccionadasIds().split(","))
                    .filter(s -> !s.isBlank())
                    .map(Long::valueOf)
                    .collect(Collectors.toList());
            Map<Long, ExamenPregunta> epMap = examenPreguntas.stream()
                    .collect(Collectors.toMap(ep -> ep.getPregunta().getIdPregunta(), ep -> ep, (e1, e2) -> e1));
            examenPreguntas = assignedIds.stream()
                    .filter(epMap::containsKey)
                    .map(epMap::get)
                    .collect(Collectors.toList());
        }

        Map<Long, RespuestaItemDTO> respuestaMap = request.getRespuestas().stream()
                .collect(Collectors.toMap(RespuestaItemDTO::getIdPregunta, r -> r, (r1, r2) -> r1));

        float defaultPonderacion = 100.0f / (examenPreguntas.isEmpty() ? 1 : examenPreguntas.size());
        float totalAttemptPonderacion = 0.0f;
        for (ExamenPregunta ep : examenPreguntas) {
            float p = ep.getPonderacionExamenPregunta() != null && ep.getPonderacionExamenPregunta() > 0
                    ? ep.getPonderacionExamenPregunta()
                    : defaultPonderacion;
            totalAttemptPonderacion += p;
        }
        if (totalAttemptPonderacion <= 0) totalAttemptPonderacion = 100.0f;

        float puntajeObtenido = 0.0f;
        int preguntasTotales = examenPreguntas.size();
        int preguntasAcertadas = 0;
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
                    .filter(o -> Boolean.TRUE.equals(o.getEsCorrecta()) && o.getFechaBajaOpcionPregunta() == null)
                    .findFirst()
                    .orElse(null);

            boolean esCorrecta = opcionSeleccionada != null && Boolean.TRUE.equals(opcionSeleccionada.getEsCorrecta());
            if (esCorrecta) {
                preguntasAcertadas++;
            }
            float ponderacion = ep.getPonderacionExamenPregunta() != null && ep.getPonderacionExamenPregunta() > 0
                    ? (ep.getPonderacionExamenPregunta() / totalAttemptPonderacion) * 100.0f
                    : defaultPonderacion;
            float puntosPregunta = esCorrecta ? ponderacion : 0.0f;
            puntajeObtenido += puntosPregunta;

            // HU-070 CA2: Registrar elección individual en la BD
            if (opcionSeleccionada != null) {
                EleccionExamen eleccion = EleccionExamen.builder()
                        .intentoExamenCapacitado(intento)
                        .pregunta(p)
                        .opcionPregunta(opcionSeleccionada)
                        .fechaEleccionExamen(LocalDateTime.now())
                        .build();
                eleccionExamenRepository.save(eleccion);
                intento.getElecciones().add(eleccion);
            }

            List<OpcionRendirDTO> opcionesDTO = p.getOpciones().stream()
                    .filter(op -> op.getFechaBajaOpcionPregunta() == null)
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
        int maxIntentos = obtenerMaxIntentosExamen(intento.getProgramaExamen(), capacitado);
        if (intento.getProgramaExamen() != null && intento.getProgramaExamen().getNotaMinimaProgramaExamen() != null) {
            notaMinima = intento.getProgramaExamen().getNotaMinimaProgramaExamen();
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

        // HU-121: Sincronizar y recalcular el estado y progreso del programa automáticamente
        if (intento.getProgramaExamen() != null && intento.getProgramaExamen().getPrograma() != null) {
            try {
                programaService.evaluarYActualizarProgresoPrograma(
                        intento.getProgramaExamen().getPrograma().getIdPrograma(),
                        capacitado.getIdCapacitado()
                );
            } catch (Exception e) {
                // Registro seguro de advertencia sin interrumpir la respuesta del examen
            }
        }

        int intentosRestantes = Math.max(0, maxIntentos - intento.getNumeroIntentoExamen());
        boolean progCerrado = intento.getProgramaExamen() != null && intento.getProgramaExamen().getPrograma() != null
                && intento.getProgramaExamen().getPrograma().getEstadoPrograma() != null
                && "CERRADO".equalsIgnoreCase(intento.getProgramaExamen().getPrograma().getEstadoPrograma().getCodigoEstadoPrograma());
        Programa prog = intento.getProgramaExamen() != null ? intento.getProgramaExamen().getPrograma() : null;
        boolean permitirReintentar = prog == null || prog.getPermitirReintentarAprobados() == null || Boolean.TRUE.equals(prog.getPermitirReintentarAprobados());
        boolean puedeReintentar = (permitirReintentar || !aprobado) && intentosRestantes > 0 && !progCerrado;

        // Determinar política de revisión de respuestas correctas
        boolean revisionHabilitada = Boolean.TRUE.equals(intento.getRevisionHabilitada());
        String politicaRevision = "AL_FINALIZAR_INTENTOS";
        if (intento.getProgramaExamen() != null && intento.getProgramaExamen().getPoliticaRevision() != null) {
            politicaRevision = intento.getProgramaExamen().getPoliticaRevision();
        }

        boolean puedeVerRespuestasCorrectas;
        if (intento.getRevisionHabilitada() != null) {
            puedeVerRespuestasCorrectas = Boolean.TRUE.equals(intento.getRevisionHabilitada());
        } else if ("INMEDIATAMENTE".equalsIgnoreCase(politicaRevision)) {
            puedeVerRespuestasCorrectas = true;
        } else if ("NUNCA".equalsIgnoreCase(politicaRevision)) {
            puedeVerRespuestasCorrectas = false;
        } else { // "AL_FINALIZAR_INTENTOS" o "SOLO_AL_APROBAR"
            puedeVerRespuestasCorrectas = aprobado;
        }

        List<DesglosePreguntaResultadoDTO> desgloseFinal = puedeVerRespuestasCorrectas ? desglose : Collections.emptyList();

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
                .politicaRevision(politicaRevision)
                .puedeVerRespuestasCorrectas(puedeVerRespuestasCorrectas)
                .revisionHabilitada(revisionHabilitada)
                .preguntasTotales(preguntasTotales)
                .preguntasAcertadas(preguntasAcertadas)
                .fechaInicio(intento.getFechaInicioIEC())
                .fechaFin(intento.getFechaFinIEC())
                .desglose(desgloseFinal)
                .build();
    }

    @Transactional(readOnly = true)
    public ExamenResultadoResponseDTO construirResultadoResponse(IntentoExamenCapacitado intento, boolean forzarRevisionCompleta) {
        Examen examen = intento.getExamen();
        List<ExamenPregunta> examenPreguntas = examen.getExamenPreguntas().stream()
                .filter(ep -> ep.getFechaBajaExamenPregunta() == null && ep.getPregunta() != null && ep.getPregunta().getFechaBajaPregunta() == null)
                .collect(Collectors.toList());

        if (intento.getPreguntasSeleccionadasIds() != null && !intento.getPreguntasSeleccionadasIds().isBlank()) {
            List<Long> assignedIds = Arrays.stream(intento.getPreguntasSeleccionadasIds().split(","))
                    .filter(s -> !s.isBlank())
                    .map(Long::valueOf)
                    .collect(Collectors.toList());
            Map<Long, ExamenPregunta> epMap = examenPreguntas.stream()
                    .collect(Collectors.toMap(ep -> ep.getPregunta().getIdPregunta(), ep -> ep, (e1, e2) -> e1));
            examenPreguntas = assignedIds.stream()
                    .filter(epMap::containsKey)
                    .map(epMap::get)
                    .collect(Collectors.toList());
        }

        float puntajeObtenido = intento.getResultadoIntentoExamen() != null && intento.getResultadoIntentoExamen().getPuntajeResultadoIntentoExamen() != null
                ? intento.getResultadoIntentoExamen().getPuntajeResultadoIntentoExamen()
                : 0.0f;

        float notaMinima = 75.0f;
        int maxIntentos = obtenerMaxIntentosExamen(intento.getProgramaExamen(), intento.getCapacitado());
        if (intento.getProgramaExamen() != null && intento.getProgramaExamen().getNotaMinimaProgramaExamen() != null) {
            notaMinima = intento.getProgramaExamen().getNotaMinimaProgramaExamen();
        }

        boolean aprobado = intento.getEstadoIntentoExamen() != null &&
                "APROBADO".equals(intento.getEstadoIntentoExamen().getCodigoEstadoIntentoExamen());
        int intentosRestantes = Math.max(0, maxIntentos - intento.getNumeroIntentoExamen());
        boolean progCerrado = intento.getProgramaExamen() != null && intento.getProgramaExamen().getPrograma() != null
                && intento.getProgramaExamen().getPrograma().getEstadoPrograma() != null
                && "CERRADO".equalsIgnoreCase(intento.getProgramaExamen().getPrograma().getEstadoPrograma().getCodigoEstadoPrograma());
        Programa prog = intento.getProgramaExamen() != null ? intento.getProgramaExamen().getPrograma() : null;
        boolean permitirReintentar = prog == null || prog.getPermitirReintentarAprobados() == null || Boolean.TRUE.equals(prog.getPermitirReintentarAprobados());
        boolean puedeReintentar = (permitirReintentar || !aprobado) && intentosRestantes > 0 && !progCerrado;

        // Determinar política de revisión de respuestas correctas
        boolean revisionHabilitada = forzarRevisionCompleta || Boolean.TRUE.equals(intento.getRevisionHabilitada());
        String politicaRevision = "AL_FINALIZAR_INTENTOS";
        if (intento.getProgramaExamen() != null && intento.getProgramaExamen().getPoliticaRevision() != null) {
            politicaRevision = intento.getProgramaExamen().getPoliticaRevision();
        }

        boolean puedeVerRespuestasCorrectas;
        if (forzarRevisionCompleta) {
            puedeVerRespuestasCorrectas = true;
        } else if (intento.getRevisionHabilitada() != null) {
            puedeVerRespuestasCorrectas = Boolean.TRUE.equals(intento.getRevisionHabilitada());
        } else if ("INMEDIATAMENTE".equalsIgnoreCase(politicaRevision)) {
            puedeVerRespuestasCorrectas = true;
        } else if ("NUNCA".equalsIgnoreCase(politicaRevision)) {
            puedeVerRespuestasCorrectas = false;
        } else { // "AL_FINALIZAR_INTENTOS" o "SOLO_AL_APROBAR"
            puedeVerRespuestasCorrectas = aprobado;
        }

        float defaultPonderacion = 100.0f / (examenPreguntas.isEmpty() ? 1 : examenPreguntas.size());
        float totalAttemptPonderacion = 0.0f;
        for (ExamenPregunta ep : examenPreguntas) {
            float p = ep.getPonderacionExamenPregunta() != null && ep.getPonderacionExamenPregunta() > 0
                    ? ep.getPonderacionExamenPregunta()
                    : defaultPonderacion;
            totalAttemptPonderacion += p;
        }
        if (totalAttemptPonderacion <= 0) totalAttemptPonderacion = 100.0f;

        int preguntasTotales = examenPreguntas.size();
        int preguntasAcertadas = 0;
        List<DesglosePreguntaResultadoDTO> desglose = new ArrayList<>();

        Map<Long, EleccionExamen> eleccionMap = (intento.getElecciones() != null)
                ? intento.getElecciones().stream().collect(Collectors.toMap(e -> e.getPregunta().getIdPregunta(), e -> e, (e1, e2) -> e1))
                : Collections.emptyMap();

        for (ExamenPregunta ep : examenPreguntas) {
            Pregunta p = ep.getPregunta();
            EleccionExamen eleccion = eleccionMap.get(p.getIdPregunta());

            OpcionPregunta opcionSeleccionada = eleccion != null ? eleccion.getOpcionPregunta() : null;
            OpcionPregunta opcionCorrecta = p.getOpciones().stream()
                    .filter(o -> Boolean.TRUE.equals(o.getEsCorrecta()) && o.getFechaBajaOpcionPregunta() == null)
                    .findFirst()
                    .orElse(null);

            boolean esCorrecta = opcionSeleccionada != null && Boolean.TRUE.equals(opcionSeleccionada.getEsCorrecta());
            if (esCorrecta) {
                preguntasAcertadas++;
            }
            float ponderacion = ep.getPonderacionExamenPregunta() != null && ep.getPonderacionExamenPregunta() > 0
                    ? (ep.getPonderacionExamenPregunta() / totalAttemptPonderacion) * 100.0f
                    : defaultPonderacion;
            float puntosPregunta = esCorrecta ? ponderacion : 0.0f;

            if (puedeVerRespuestasCorrectas) {
                List<OpcionRendirDTO> opcionesDTO = p.getOpciones().stream()
                        .filter(op -> op.getFechaBajaOpcionPregunta() == null)
                        .map(op -> OpcionRendirDTO.builder()
                                .idOpcionPregunta(op.getIdOpcionPregunta())
                                .textoOpcionPregunta(op.getTextoOpcionPregunta())
                                .ordenOpcionPregunta(op.getOrdenOpcionPregunta())
                                .build())
                        .collect(Collectors.toList());

                Long idCorrecta = opcionCorrecta != null ? opcionCorrecta.getIdOpcionPregunta() : null;
                String textoCorrecta = opcionCorrecta != null ? opcionCorrecta.getTextoOpcionPregunta() : null;

                desglose.add(DesglosePreguntaResultadoDTO.builder()
                        .idPregunta(p.getIdPregunta())
                        .enunciadoPregunta(p.getEnunciadoPregunta())
                        .idOpcionSeleccionada(opcionSeleccionada != null ? opcionSeleccionada.getIdOpcionPregunta() : null)
                        .textoOpcionSeleccionada(opcionSeleccionada != null ? opcionSeleccionada.getTextoOpcionPregunta() : "(Sin responder)")
                        .idOpcionCorrecta(idCorrecta)
                        .textoOpcionCorrecta(textoCorrecta)
                        .esCorrecta(esCorrecta)
                        .ponderacion(ponderacion)
                        .puntajeObtenido(puntosPregunta)
                        .opciones(opcionesDTO)
                        .build());
            }
        }

        return ExamenResultadoResponseDTO.builder()
                .idIntento(intento.getIdIntentoExamen())
                .idExamen(examen.getIdExamen())
                .nombreExamen(examen.getNombreExamen())
                .numeroIntento(intento.getNumeroIntentoExamen())
                .maxIntentos(maxIntentos)
                .intentosRestantes(intentosRestantes)
                .puntajeObtenido(puntajeObtenido)
                .notaMinima(notaMinima)
                .estado(intento.getEstadoIntentoExamen() != null ? intento.getEstadoIntentoExamen().getCodigoEstadoIntentoExamen() : "PENDIENTE")
                .aprobado(aprobado)
                .puedeReintentar(puedeReintentar)
                .politicaRevision(politicaRevision)
                .puedeVerRespuestasCorrectas(puedeVerRespuestasCorrectas)
                .revisionHabilitada(revisionHabilitada)
                .preguntasTotales(preguntasTotales)
                .preguntasAcertadas(preguntasAcertadas)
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
        if (!intento.getCapacitado().getIdCapacitado().equals(capacitado.getIdCapacitado())) {
            throw new IllegalArgumentException("No tienes permiso para ver este resultado.");
        }

        return construirResultadoResponse(intento, false);
    }

    @Transactional(readOnly = true)
    public ExamenResultadoResponseDTO obtenerRevisionMejorIntento(Long idPrograma, Long idCapacitado, Long idExamen, Authentication authentication) {
        List<IntentoExamenCapacitado> intentos = intentoRepository
                .findByProgramaExamenProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaIECIsNull(idPrograma, idCapacitado);

        if (intentos == null || intentos.isEmpty()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "No se registraron intentos para este examen en el programa.");
        }

        List<IntentoExamenCapacitado> intentosDelExamen = intentos.stream()
                .filter(i -> i.getExamen() != null && i.getExamen().getIdExamen().equals(idExamen))
                .collect(Collectors.toList());

        if (intentosDelExamen.isEmpty()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "No se encontraron intentos para este examen específico.");
        }

        IntentoExamenCapacitado mejor = null;
        Float maxScore = null;
        for (IntentoExamenCapacitado iec : intentosDelExamen) {
            float score = (iec.getResultadoIntentoExamen() != null && iec.getResultadoIntentoExamen().getPuntajeResultadoIntentoExamen() != null)
                    ? iec.getResultadoIntentoExamen().getPuntajeResultadoIntentoExamen()
                    : 0f;
            if (maxScore == null || score > maxScore) {
                maxScore = score;
                mejor = iec;
            }
        }
        if (mejor == null) {
            mejor = intentosDelExamen.get(0);
        }

        return construirResultadoResponse(mejor, true);
    }

    @Transactional(readOnly = true)
    public List<ExamenResultadoResponseDTO> obtenerRevisionTodosLosIntentos(Long idPrograma, Long idCapacitado, Long idExamen, Authentication authentication) {
        List<IntentoExamenCapacitado> intentos = intentoRepository
                .findByProgramaExamenProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaIECIsNull(idPrograma, idCapacitado);

        if (intentos == null || intentos.isEmpty()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "No se registraron intentos para este examen en el programa.");
        }

        List<IntentoExamenCapacitado> intentosDelExamen = intentos.stream()
                .filter(i -> i.getExamen() != null && i.getExamen().getIdExamen().equals(idExamen))
                .sorted(Comparator.comparingInt(i -> i.getNumeroIntentoExamen() != null ? i.getNumeroIntentoExamen() : 0))
                .collect(Collectors.toList());

        if (intentosDelExamen.isEmpty()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "No se encontraron intentos para este examen específico.");
        }

        return intentosDelExamen.stream()
                .map(i -> construirResultadoResponse(i, true))
                .collect(Collectors.toList());
    }

    private int obtenerMaxIntentosExamen(ProgramaExamen pe, Capacitado capacitado) {
        int max = 3;
        if (pe != null) {
            int extra = 0;
            if (pe.getPrograma() != null && capacitado != null) {
                Optional<CapacitadoPrograma> cpOpt = capacitadoProgramaRepository
                        .findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(
                                pe.getPrograma().getIdPrograma(), capacitado.getIdCapacitado());
                if (cpOpt.isPresent()) {
                    extra = cpOpt.get().getIntentosAdicionales("pe_" + pe.getIdProgramaExamen());
                }
            }
            if (pe.getMaxIntentosProgramaExamen() != null) {
                max = pe.getMaxIntentosProgramaExamen() + extra;
            } else {
                max += extra;
            }
        }
        return max;
    }

    @Transactional(readOnly = true)
    public ExamenResultadoResponseDTO obtenerUltimoResultado(Long idExamen, Long idProgramaExamen) {
        Capacitado capacitado = obtenerCapacitadoActual();
        List<IntentoExamenCapacitado> intentos = idProgramaExamen != null
                ? intentoRepository.findByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNullOrderByNumeroIntentoExamenDesc(idProgramaExamen, capacitado.getIdCapacitado())
                : intentoRepository.findByExamenIdExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNullOrderByNumeroIntentoExamenDesc(idExamen, capacitado.getIdCapacitado());

        if (intentos == null || intentos.isEmpty()) {
            throw new IllegalArgumentException("No se registran intentos finalizados para este examen.");
        }

        return obtenerResultado(intentos.get(0).getIdIntentoExamen());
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
        List<Long> preguntasFijasIds = new ArrayList<>();
        Map<Long, Float> ponderacionesMap = new HashMap<>();

        if (examen.getExamenPreguntas() != null) {
            Map<Long, PreguntaResponseDTO> uniquePreguntas = new java.util.LinkedHashMap<>();
            examen.getExamenPreguntas().stream()
                    .filter(ep -> ep.getFechaBajaExamenPregunta() == null && ep.getPregunta() != null && ep.getPregunta().getFechaBajaPregunta() == null)
                    .sorted(Comparator.comparingInt(ep -> ep.getOrdenExamenPregunta() != null ? ep.getOrdenExamenPregunta() : 0))
                    .forEach(ep -> {
                        if (Boolean.TRUE.equals(ep.getEsFija())) {
                            preguntasFijasIds.add(ep.getPregunta().getIdPregunta());
                        }
                        if (ep.getPonderacionExamenPregunta() != null) {
                            ponderacionesMap.put(ep.getPregunta().getIdPregunta(), ep.getPonderacionExamenPregunta());
                        }
                        if (!uniquePreguntas.containsKey(ep.getPregunta().getIdPregunta())) {
                            PreguntaResponseDTO pd = preguntaService.mapToDTO(ep.getPregunta());
                            pd.setEsFija(Boolean.TRUE.equals(ep.getEsFija()));
                            pd.setPonderacion(ep.getPonderacionExamenPregunta());
                            uniquePreguntas.put(ep.getPregunta().getIdPregunta(), pd);
                        }
                    });
            preguntasDetalle = new ArrayList<>(uniquePreguntas.values());
        }

        boolean hasAttempts = examen.getIdExamen() != null && intentoRepository.existsByExamenIdExamenAndFechaBajaIECIsNull(examen.getIdExamen());
        boolean canEdit = !hasAttempts;

        return ExamenResponseDTO.builder()
                .idExamen(examen.getIdExamen())
                .nombreExamen(examen.getNombreExamen())
                .descripcionExamen(examen.getDescripcionExamen())
                .categoria(examen.getCategoriaExamen())
                .categoriaExamen(examen.getCategoriaExamen())
                .activoExamen(Boolean.TRUE.equals(examen.getActivoExamen()))
                .tiempoLimiteExamen(examen.getTiempoLimiteExamen())
                .preguntas(preguntasCount)
                .cantidadPreguntas(examen.getCantidadPreguntas())
                .preguntasFijasIds(preguntasFijasIds)
                .ponderaciones(ponderacionesMap)
                .intentosMax(maxIntentos)
                .usedIn(usedIn)
                .estado(estado)
                .ordenAleatorio(examen.getOrdenAleatorio())
                .versionExamen(examen.getVersionExamen())
                .idEmpresa(examen.getEmpresa() != null ? examen.getEmpresa().getIdEmpresa() : null)
                .nombreEmpresa(examen.getEmpresa() != null ? examen.getEmpresa().getRazonSocialEmpresa() : null)
                .hasAttempts(hasAttempts)
                .canEdit(canEdit)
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
        if (dto.getTiempoLimiteExamen() == null || dto.getTiempoLimiteExamen() <= 0) {
            throw new IllegalArgumentException("El tiempo límite del examen es obligatorio y debe ser mayor a 0 minutos.");
        }
        if (dto.getPreguntasIds() == null || dto.getPreguntasIds().isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar al menos 1 pregunta para el examen.");
        }
        if (dto.getCantidadPreguntas() != null) {
            if (dto.getCantidadPreguntas() <= 0) {
                throw new IllegalArgumentException("La cantidad de preguntas por intento debe ser mayor a 0.");
            }
            if (dto.getCantidadPreguntas() > dto.getPreguntasIds().size()) {
                throw new IllegalArgumentException("La cantidad de preguntas por intento (" + dto.getCantidadPreguntas() +
                        ") no puede superar el total de preguntas seleccionadas (" + dto.getPreguntasIds().size() + ").");
            }
            if (dto.getPreguntasFijasIds() != null && dto.getPreguntasFijasIds().size() > dto.getCantidadPreguntas()) {
                throw new IllegalArgumentException("La cantidad de preguntas fijas (" + dto.getPreguntasFijasIds().size() +
                        ") no puede superar la cantidad de preguntas a evaluar por intento (" + dto.getCantidadPreguntas() + ").");
            }
        }
        if (dto.getPonderaciones() != null && !dto.getPonderaciones().isEmpty()) {
            float sum = 0.0f;
            for (Long pid : dto.getPreguntasIds()) {
                Float val = dto.getPonderaciones().get(pid);
                if (val == null || val <= 0) {
                    throw new IllegalArgumentException("Cada pregunta debe tener un valor o ponderación mayor a 0.");
                }
                sum += val;
            }
            boolean esDiez = Math.abs(sum - 10.0f) <= 0.2f;
            boolean esCien = Math.abs(sum - 100.0f) <= 0.5f;

            if (dto.getCantidadPreguntas() == null || dto.getCantidadPreguntas() >= dto.getPreguntasIds().size()) {
                if (!esDiez && !esCien) {
                    throw new IllegalArgumentException("La sumatoria de los valores de las preguntas debe ser igual a 10 o a 100 puntos. Actualmente suma: " + (Math.round(sum * 100.0f) / 100.0f) + " pts.");
                }
            }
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
        if (Boolean.FALSE.equals(examen.getActivoExamen())) {
            return "inactivo";
        }
        if (usedIn == 0) {
            return "borrador";
        }
        return "activo";
    }
}
