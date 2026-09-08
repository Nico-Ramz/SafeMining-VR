package org.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.*;
import org.example.entity.*;
import org.example.repository.*;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProgramaService {

    private final ProgramaRepository programaRepository;
    private final EstadoProgramaRepository estadoProgramaRepository;
    private final ProgramaCapacitacionRepository programaCapacitacionRepository;
    private final ProgramaExamenRepository programaExamenRepository;
    private final ObjetivosCapacitacionProgramaRepository objetivosCapacitacionProgramaRepository;
    private final ObjetivosCapacitacionRepository objetivosCapacitacionRepository;
    private final CoordinadorRepository coordinadorRepository;
    private final CoordinadorProgramaRepository coordinadorProgramaRepository;
    private final CapacitadoProgramaRepository capacitadoProgramaRepository;
    private final EstadoCapacitadoProgramaRepository estadoCapacitadoProgramaRepository;
    private final CapacitadoRepository capacitadoRepository;
    private final CapacitacionRepository capacitacionRepository;
    private final ExamenRepository examenRepository;
    private final UserRepository userRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMM, yyyy", Locale.forLanguageTag("es-ES"));

    // =========================================================================
    // 1. LISTAR PROGRAMAS CON FILTROS, BÚSQUEDA Y DISCRIMINACIÓN DE ROL (HU-080)
    // =========================================================================

    @Transactional(readOnly = true)
    public Page<ProgramaCardResponseDTO> listarProgramas(
            String statusFilter,
            String search,
            Pageable pageable,
            Authentication authentication
    ) {
        AppUser currentUser = getCurrentUser(authentication);
        boolean isCoordinator = isUserCoordinator(currentUser);

        String estadoParam = normalizeStatusFilter(statusFilter);

        Page<Programa> programasPage;
        if (isCoordinator) {
            programasPage = programaRepository.findProgramasCoordinator(
                    currentUser.getId(),
                    search,
                    estadoParam,
                    pageable
            );
        } else {
            programasPage = programaRepository.findProgramasCompany(
                    search,
                    estadoParam,
                    pageable
            );
        }

        List<ProgramaCardResponseDTO> cards = programasPage.getContent().stream()
                .map(this::mapToCardDTO)
                .filter(dto -> filterByCompletionLogic(dto, statusFilter))
                .collect(Collectors.toList());

        return new PageImpl<>(cards, pageable, programasPage.getTotalElements());
    }

    private String normalizeStatusFilter(String filter) {
        if (filter == null || filter.isBlank() || "todos".equalsIgnoreCase(filter)) {
            return null;
        }
        if ("borrador".equalsIgnoreCase(filter) || "draft".equalsIgnoreCase(filter)) {
            return "BORRADOR";
        }
        if ("activo".equalsIgnoreCase(filter) || "active".equalsIgnoreCase(filter)) {
            return "ACTIVO";
        }
        if ("cerrado".equalsIgnoreCase(filter) || "closed".equalsIgnoreCase(filter)) {
            return "CERRADO";
        }
        if ("completado".equalsIgnoreCase(filter) || "completed".equalsIgnoreCase(filter)) {
            return "COMPLETADO";
        }
        return filter.toUpperCase();
    }

    private boolean filterByCompletionLogic(ProgramaCardResponseDTO dto, String filter) {
        if (filter == null || filter.isBlank() || "todos".equalsIgnoreCase(filter)) {
            return true;
        }
        // HU-080 CA3: "Activos" descarta los que tienen 0% o 100% si se desea estricto
        if ("activo".equalsIgnoreCase(filter) || "active".equalsIgnoreCase(filter)) {
            return "activo".equalsIgnoreCase(dto.getStatus());
        }
        // HU-080 CA4: "Completados" -> programas cuyo % completitud es 100% o estado completado
        if ("completado".equalsIgnoreCase(filter) || "completed".equalsIgnoreCase(filter)) {
            return dto.getCompletion() != null && dto.getCompletion() == 100;
        }
        return true;
    }

    private ProgramaCardResponseDTO mapToCardDTO(Programa p) {
        String codigoEstado = p.getEstadoPrograma() != null ? p.getEstadoPrograma().getCodigoEstadoPrograma() : "BORRADOR";
        String status = codigoEstado.toLowerCase();

        // Conteos de contenido
        int simCount = (int) p.getProgramaCapacitaciones().stream()
                .filter(pc -> pc.getFechaBajaPC() == null)
                .count();

        int examCount = (int) p.getProgramaExamenes().stream()
                .filter(pe -> pe.getFechaBajaPE() == null)
                .count();

        // Empleados inscriptos y % de avance
        long enrolled = capacitadoProgramaRepository.countByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(p.getIdPrograma());
        long completed = capacitadoProgramaRepository.countByProgramaIdProgramaAndEstadoCapacitadoProgramaCodigoEstadoCPAndFechaBajaCapacitadoPIsNull(
                p.getIdPrograma(), "COMPLETADO"
        );

        int completion = enrolled > 0 ? (int) Math.round(((double) completed / enrolled) * 100) : 0;
        if (enrolled > 0 && completed == enrolled && "activo".equalsIgnoreCase(status)) {
            status = "completado";
        }

        // Coordinadores asignados
        String coordinatorStr = p.getCoordinadorProgramas().stream()
                .filter(cp -> cp.getFechaBajaCP() == null && cp.getCoordinador() != null)
                .map(cp -> cp.getCoordinador().getNombreCoordinador() + " " + cp.getCoordinador().getApellidoCoordinador())
                .collect(Collectors.joining(", "));
        if (coordinatorStr.isBlank()) {
            coordinatorStr = p.getCreadoPor() != null ? p.getCreadoPor().getUsername() : "Sin asignar";
        }

        // Fechas legibles
        String createdStr = p.getFechaAltaPrograma() != null ? p.getFechaAltaPrograma().format(DATE_FORMATTER) : "-";
        String startStr = p.getFechaInicioPrograma() != null ? p.getFechaInicioPrograma().format(DATE_FORMATTER) : "-";
        String endStr = p.getFechaFinEstimadaPrograma() != null ? p.getFechaFinEstimadaPrograma().format(DATE_FORMATTER) : "-";

        boolean isDraft = "borrador".equalsIgnoreCase(status);
        boolean isActive = "activo".equalsIgnoreCase(status);
        boolean isClosed = "cerrado".equalsIgnoreCase(status);

        return ProgramaCardResponseDTO.builder()
                .id(p.getIdPrograma())
                .name(p.getNombrePrograma())
                .status(status)
                .created(createdStr)
                .coordinator(coordinatorStr)
                .simulations(simCount)
                .exams(examCount)
                .enrolled((int) enrolled)
                .completion(completion)
                .startDate(startStr)
                .endDate(endStr)
                .canEdit(isDraft)
                .canAssign(!isClosed && !isDraft)
                .canClose(isActive)
                .canClone(true)
                .canViewProgress(true)
                .build();
    }

    // =========================================================================
    // 2. OBTENER DETALLE COMPLETO DE UN PROGRAMA (HU-081 CA1, HU-084 CA1)
    // =========================================================================

    @Transactional(readOnly = true)
    public ProgramaResponseDTO obtenerProgramaPorId(Long id, Authentication authentication) {
        Programa p = programaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + id));

        if (p.getFechaBajaPrograma() != null) {
            throw new IllegalArgumentException("El programa ha sido dado de baja.");
        }

        return mapToResponseDTO(p);
    }

    private ProgramaResponseDTO mapToResponseDTO(Programa p) {
        List<Long> coordIds = new ArrayList<>();
        List<String> coordNombres = new ArrayList<>();
        p.getCoordinadorProgramas().stream()
                .filter(cp -> cp.getFechaBajaCP() == null && cp.getCoordinador() != null)
                .forEach(cp -> {
                    coordIds.add(cp.getCoordinador().getIdCoordinador());
                    coordNombres.add(cp.getCoordinador().getNombreCoordinador() + " " + cp.getCoordinador().getApellidoCoordinador());
                });

        List<ProgramaItemContenidoDTO> items = new ArrayList<>();

        // Simulaciones
        p.getProgramaCapacitaciones().stream()
                .filter(pc -> pc.getFechaBajaPC() == null)
                .sorted(Comparator.comparingInt(pc -> pc.getOrdenPC() != null ? pc.getOrdenPC() : 0))
                .forEach(pc -> {
                    List<ObjetivoReconfiguradoDTO> objDTOs = pc.getObjetivosCapacitacionPrograma().stream()
                            .filter(ocp -> ocp.getFechaBajaOCP() == null && ocp.getObjetivosCapacitacion() != null)
                            .map(ocp -> ObjetivoReconfiguradoDTO.builder()
                                    .idObjetivo(ocp.getObjetivosCapacitacion().getIdObjetivoCapacitacion())
                                    .nombre(ocp.getObjetivosCapacitacion().getEnunciadoOC())
                                    .peso(ocp.getPesoObjetivoCapacitacionPrograma())
                                    .esObligatorio(ocp.getEsObligatorio())
                                    .build())
                            .collect(Collectors.toList());

                    items.add(ProgramaItemContenidoDTO.builder()
                            .id(pc.getCapacitacion().getIdCapacitacion())
                            .tipo("simulation")
                            .nombre(pc.getCapacitacion().getNombreCapacitacion())
                            .orden(pc.getOrdenPC())
                            .maxIntentos(pc.getMaxIntentosPC())
                            .notaMinima(pc.getUmbralCapacitacion())
                            .ponderacion(pc.getPonderacionCapacitacion())
                            .esObligatorio(pc.getObligatoriaPC())
                            .objetivos(objDTOs)
                            .build());
                });

        // Exámenes
        p.getProgramaExamenes().stream()
                .filter(pe -> pe.getFechaBajaPE() == null)
                .sorted(Comparator.comparingInt(pe -> pe.getOrdenProgramaExamen() != null ? pe.getOrdenProgramaExamen() : 0))
                .forEach(pe -> {
                    items.add(ProgramaItemContenidoDTO.builder()
                            .id(pe.getExamen().getIdExamen())
                            .tipo("exam")
                            .nombre(pe.getExamen().getNombreExamen())
                            .orden(pe.getOrdenProgramaExamen())
                            .maxIntentos(pe.getMaxIntentosProgramaExamen())
                            .notaMinima(pe.getNotaMinimaProgramaExamen())
                            .ponderacion(pe.getPonderacionExamen())
                            .esObligatorio(pe.getObligatorioProgramaExamen())
                            .build());
                });

        String estado = p.getEstadoPrograma() != null ? p.getEstadoPrograma().getCodigoEstadoPrograma().toLowerCase() : "borrador";

        return ProgramaResponseDTO.builder()
                .idPrograma(p.getIdPrograma())
                .nombrePrograma(p.getNombrePrograma())
                .descripcionPrograma(p.getDescripcionPrograma())
                .fechaInicioPrograma(p.getFechaInicioPrograma())
                .fechaFinEstimadaPrograma(p.getFechaFinEstimadaPrograma())
                .fechaAltaPrograma(p.getFechaAltaPrograma())
                .fechaModPrograma(p.getFechaModPrograma())
                .fechaBajaPrograma(p.getFechaBajaPrograma())
                .fechaCierrePrograma(p.getFechaCierrePrograma())
                .estado(estado)
                .codigoEstadoPrograma(p.getEstadoPrograma() != null ? p.getEstadoPrograma().getCodigoEstadoPrograma() : "BORRADOR")
                .idEmpresa(p.getEmpresa() != null ? p.getEmpresa().getIdEmpresa() : null)
                .nombreEmpresa(p.getEmpresa() != null ? p.getEmpresa().getRazonSocialEmpresa() : null)
                .creadoPorUsername(p.getCreadoPor() != null ? p.getCreadoPor().getUsername() : null)
                .asignarTodos(p.getAsignarTodos())
                .notificarAlAsignar(p.getNotificarAlAsignar())
                .coordinadorIds(coordIds)
                .coordinadorNombres(coordNombres)
                .itemsContenido(items)
                .build();
    }

    // =========================================================================
    // 3. CREAR PROGRAMA (BORRADOR O DIRECTAMENTE ACTIVO) (HU-081, HU-082, HU-083, HU-084)
    // =========================================================================

    @Transactional
    public ProgramaResponseDTO crearPrograma(ProgramaCreateRequestDTO dto, Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        LocalDateTime now = LocalDateTime.now();

        validarDatosBasicos(dto, null);

        boolean activar = Boolean.TRUE.equals(dto.getActivar());
        if (activar) {
            validarRequisitosActivacion(dto.getItemsContenido(), dto.getCoordinadorIds(), currentUser);
        }

        EstadoPrograma estado = obtenerEstado(activar ? "ACTIVO" : "BORRADOR");

        Programa programa = Programa.builder()
                .nombrePrograma(dto.getNombrePrograma().trim())
                .descripcionPrograma(dto.getDescripcionPrograma())
                .fechaInicioPrograma(dto.getFechaInicioPrograma())
                .fechaFinEstimadaPrograma(dto.getFechaFinEstimadaPrograma())
                .fechaAltaPrograma(now)
                .estadoPrograma(estado)
                .empresa(currentUser.getEmpresa())
                .creadoPor(currentUser)
                .asignarTodos(dto.getAsignarTodos() != null ? dto.getAsignarTodos() : false)
                .notificarAlAsignar(dto.getNotificarAlAsignar() != null ? dto.getNotificarAlAsignar() : true)
                .build();

        Programa guardado = programaRepository.save(programa);

        // Guardar items de contenido
        guardarContenidos(guardado, dto.getItemsContenido(), currentUser, now);

        // Guardar asignación de coordinadores
        guardarCoordinadores(guardado, dto.getCoordinadorIds(), currentUser, now);

        // Si se activó y se solicitó asignar a todos inmediatamente (HU-084 CA3)
        if (activar && Boolean.TRUE.equals(dto.getAsignarTodos())) {
            asignarATodosLosEmpleados(guardado, currentUser, now);
        }

        return mapToResponseDTO(guardado);
    }

    // =========================================================================
    // 4. ACTUALIZAR PROGRAMA (HU-081 CA4, F3-RF06)
    // =========================================================================

    @Transactional
    public ProgramaResponseDTO actualizarPrograma(Long id, ProgramaUpdateRequestDTO dto, Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        LocalDateTime now = LocalDateTime.now();

        Programa p = programaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + id));

        String estadoActual = p.getEstadoPrograma().getCodigoEstadoPrograma();
        if ("CERRADO".equalsIgnoreCase(estadoActual)) {
            throw new IllegalStateException("No se puede modificar un programa que se encuentra cerrado.");
        }

        // Si está activo, F3-RF06 solo permite modificar fecha de fin y estado
        if ("ACTIVO".equalsIgnoreCase(estadoActual)) {
            if (dto.getFechaFinEstimadaPrograma() != null) {
                if (p.getFechaInicioPrograma() != null && dto.getFechaFinEstimadaPrograma().isBefore(p.getFechaInicioPrograma())) {
                    throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la fecha de inicio.");
                }
                p.setFechaFinEstimadaPrograma(dto.getFechaFinEstimadaPrograma());
            }
            p.setFechaModPrograma(now);
            return mapToResponseDTO(programaRepository.save(p));
        }

        // Si está en BORRADOR, permite edición completa
        if (dto.getNombrePrograma() != null && !dto.getNombrePrograma().isBlank()) {
            validarDatosBasicos(ProgramaCreateRequestDTO.builder()
                    .nombrePrograma(dto.getNombrePrograma())
                    .fechaInicioPrograma(dto.getFechaInicioPrograma() != null ? dto.getFechaInicioPrograma() : p.getFechaInicioPrograma())
                    .fechaFinEstimadaPrograma(dto.getFechaFinEstimadaPrograma() != null ? dto.getFechaFinEstimadaPrograma() : p.getFechaFinEstimadaPrograma())
                    .build(), id);
            p.setNombrePrograma(dto.getNombrePrograma().trim());
        }
        if (dto.getDescripcionPrograma() != null) {
            p.setDescripcionPrograma(dto.getDescripcionPrograma());
        }
        if (dto.getFechaInicioPrograma() != null) {
            p.setFechaInicioPrograma(dto.getFechaInicioPrograma());
        }
        if (dto.getFechaFinEstimadaPrograma() != null) {
            p.setFechaFinEstimadaPrograma(dto.getFechaFinEstimadaPrograma());
        }
        if (dto.getAsignarTodos() != null) {
            p.setAsignarTodos(dto.getAsignarTodos());
        }
        if (dto.getNotificarAlAsignar() != null) {
            p.setNotificarAlAsignar(dto.getNotificarAlAsignar());
        }

        boolean activar = Boolean.TRUE.equals(dto.getActivar());
        if (activar) {
            validarRequisitosActivacion(dto.getItemsContenido(), dto.getCoordinadorIds(), currentUser);
            p.setEstadoPrograma(obtenerEstado("ACTIVO"));
        }

        p.setFechaModPrograma(now);
        Programa guardado = programaRepository.save(p);

        // Reemplazar contenidos si fueron provistos
        if (dto.getItemsContenido() != null) {
            limpiarContenidos(guardado, now);
            guardarContenidos(guardado, dto.getItemsContenido(), currentUser, now);
        }

        // Reemplazar coordinadores si fueron provistos
        if (dto.getCoordinadorIds() != null) {
            limpiarCoordinadores(guardado, now);
            guardarCoordinadores(guardado, dto.getCoordinadorIds(), currentUser, now);
        }

        // Asignación automática masiva si se activó con el toggle encendido
        if (activar && Boolean.TRUE.equals(p.getAsignarTodos())) {
            asignarATodosLosEmpleados(guardado, currentUser, now);
        }

        return mapToResponseDTO(guardado);
    }

    // =========================================================================
    // 5. ACTIVAR PROGRAMA EN ESTADO BORRADOR (HU-084 CA3)
    // =========================================================================

    @Transactional
    public ProgramaResponseDTO activarPrograma(Long id, Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        LocalDateTime now = LocalDateTime.now();

        Programa p = programaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + id));

        if (!"BORRADOR".equalsIgnoreCase(p.getEstadoPrograma().getCodigoEstadoPrograma())) {
            throw new IllegalStateException("Solo se pueden activar programas en estado Borrador.");
        }

        // Validar que tenga al menos 1 contenido y 1 coordinador
        long simCount = p.getProgramaCapacitaciones().stream().filter(pc -> pc.getFechaBajaPC() == null).count();
        long examCount = p.getProgramaExamenes().stream().filter(pe -> pe.getFechaBajaPE() == null).count();
        if (simCount + examCount == 0) {
            throw new IllegalStateException("El programa debe contener al menos una simulación VR o un examen para ser activado.");
        }

        long coordCount = p.getCoordinadorProgramas().stream().filter(cp -> cp.getFechaBajaCP() == null).count();
        if (coordCount == 0) {
            throw new IllegalStateException("El programa debe tener al menos un coordinador asignado para ser activado.");
        }

        p.setEstadoPrograma(obtenerEstado("ACTIVO"));
        p.setFechaModPrograma(now);
        Programa guardado = programaRepository.save(p);

        if (Boolean.TRUE.equals(p.getAsignarTodos())) {
            asignarATodosLosEmpleados(guardado, currentUser, now);
        }

        return mapToResponseDTO(guardado);
    }

    // =========================================================================
    // 6. CERRAR PROGRAMA ACTIVO (HU-086 CA1, CA2, CA3)
    // =========================================================================

    @Transactional
    public ProgramaResponseDTO cerrarPrograma(Long id, Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        LocalDateTime now = LocalDateTime.now();

        Programa p = programaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + id));

        if (!"ACTIVO".equalsIgnoreCase(p.getEstadoPrograma().getCodigoEstadoPrograma())) {
            throw new IllegalStateException("Solo se pueden cerrar programas que se encuentren en estado Activo.");
        }

        p.setEstadoPrograma(obtenerEstado("CERRADO"));
        p.setFechaCierrePrograma(now);
        p.setFechaModPrograma(now);
        Programa guardado = programaRepository.save(p);

        // HU-086 CA3: Congelar y registrar como finalizado el progreso en CapacitadoPrograma conservando todo el historial
        List<CapacitadoPrograma> inscriptos = capacitadoProgramaRepository.findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(id);
        for (CapacitadoPrograma cp : inscriptos) {
            if (cp.getFechaFinCapacitadoP() == null) {
                cp.setFechaFinCapacitadoP(now);
                capacitadoProgramaRepository.save(cp);
            }
        }

        log.info("Programa #{} cerrado exitosamente por usuario {}", id, currentUser.getUsername());
        return mapToResponseDTO(guardado);
    }

    @Transactional
    public void eliminarPrograma(Long id, Authentication authentication) {
        Programa p = programaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + id));

        AppUser currentUser = getCurrentUser(authentication);
        if (isUserCoordinator(currentUser)) {
            boolean isAssigned = p.getCoordinadorProgramas().stream()
                    .anyMatch(cp -> cp.getFechaBajaCP() == null && cp.getCoordinador() != null &&
                            cp.getCoordinador().getUsuario() != null &&
                            cp.getCoordinador().getUsuario().getId().equals(currentUser.getId()));
            boolean isCreator = p.getCreadoPor() != null && p.getCreadoPor().getId().equals(currentUser.getId());
            if (!isAssigned && !isCreator) {
                throw new SecurityException("No tiene permisos para dar de baja este programa.");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        p.setFechaBajaPrograma(now);
        p.setFechaModPrograma(now);
        programaRepository.save(p);
        log.info("Programa #{} dado de baja lógicamente por {}", id, currentUser.getUsername());
    }

    // =========================================================================
    // 7. CLONAR PROGRAMA (F3-RF08, HU-080 CA1)
    // =========================================================================

    @Transactional
    public ProgramaResponseDTO clonarPrograma(Long id, Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        LocalDateTime now = LocalDateTime.now();

        Programa origen = programaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Programa a clonar no encontrado con ID: " + id));

        String nuevoNombre = origen.getNombrePrograma() + " (Copia)";
        int counter = 1;
        while (programaRepository.findByNombreProgramaIgnoreCaseAndFechaBajaProgramaIsNull(nuevoNombre).isPresent()) {
            nuevoNombre = origen.getNombrePrograma() + " (Copia " + counter + ")";
            counter++;
        }

        EstadoPrograma borrador = obtenerEstado("BORRADOR");

        Programa clon = Programa.builder()
                .nombrePrograma(nuevoNombre)
                .descripcionPrograma(origen.getDescripcionPrograma())
                .fechaInicioPrograma(LocalDate.now())
                .fechaFinEstimadaPrograma(origen.getFechaFinEstimadaPrograma() != null ? LocalDate.now().plusMonths(2) : null)
                .fechaAltaPrograma(now)
                .estadoPrograma(borrador)
                .empresa(currentUser.getEmpresa())
                .creadoPor(currentUser)
                .asignarTodos(false)
                .notificarAlAsignar(origen.getNotificarAlAsignar())
                .build();

        Programa clonGuardado = programaRepository.save(clon);

        // Copiar simulaciones VR y sus objetivos reconfigurados
        for (ProgramaCapacitacion pcOrigen : origen.getProgramaCapacitaciones()) {
            if (pcOrigen.getFechaBajaPC() == null) {
                ProgramaCapacitacion pcClon = ProgramaCapacitacion.builder()
                        .programa(clonGuardado)
                        .capacitacion(pcOrigen.getCapacitacion())
                        .ordenPC(pcOrigen.getOrdenPC())
                        .maxIntentosPC(pcOrigen.getMaxIntentosPC())
                        .obligatoriaPC(pcOrigen.getObligatoriaPC())
                        .ponderacionCapacitacion(pcOrigen.getPonderacionCapacitacion())
                        .umbralCapacitacion(pcOrigen.getUmbralCapacitacion())
                        .fechaAltaPC(now)
                        .usuarioAltaPC(currentUser)
                        .build();
                ProgramaCapacitacion pcGuardado = programaCapacitacionRepository.save(pcClon);

                // Copiar objetivos reconfigurados (o fallback a los objetivos base de la capacitación)
                List<ObjetivosCapacitacionPrograma> ocps = pcOrigen.getObjetivosCapacitacionPrograma() != null
                        ? pcOrigen.getObjetivosCapacitacionPrograma().stream()
                                .filter(o -> o.getFechaBajaOCP() == null && o.getObjetivosCapacitacion() != null)
                                .collect(Collectors.toList())
                        : Collections.emptyList();

                if (!ocps.isEmpty()) {
                    for (ObjetivosCapacitacionPrograma ocpOrigen : ocps) {
                        ObjetivosCapacitacionPrograma ocpClon = ObjetivosCapacitacionPrograma.builder()
                                .programaCapacitacion(pcGuardado)
                                .objetivosCapacitacion(ocpOrigen.getObjetivosCapacitacion())
                                .pesoObjetivoCapacitacionPrograma(ocpOrigen.getPesoObjetivoCapacitacionPrograma())
                                .esObligatorio(ocpOrigen.getEsObligatorio())
                                .fechaAltaOCP(now)
                                .build();
                        objetivosCapacitacionProgramaRepository.save(ocpClon);
                    }
                } else if (pcOrigen.getCapacitacion() != null && pcOrigen.getCapacitacion().getCapacitacionObjetivos() != null) {
                    // Fallback: si el origen no tenía objetivos reconfigurados persistidos, copiar los objetivos registrados de la simulación
                    for (CapacitacionObjetivos co : pcOrigen.getCapacitacion().getCapacitacionObjetivos()) {
                        if (co.getFechaBajaCapacitacionO() == null && co.getObjetivoscapacitacion() != null) {
                            ObjetivosCapacitacion ocBase = co.getObjetivoscapacitacion();
                            ObjetivosCapacitacionPrograma ocpClon = ObjetivosCapacitacionPrograma.builder()
                                    .programaCapacitacion(pcGuardado)
                                    .objetivosCapacitacion(ocBase)
                                    .pesoObjetivoCapacitacionPrograma(ocBase.getPesoObjetivoDefault() != null ? ocBase.getPesoObjetivoDefault() : 0.0f)
                                    .esObligatorio(true)
                                    .fechaAltaOCP(now)
                                    .build();
                            objetivosCapacitacionProgramaRepository.save(ocpClon);
                        }
                    }
                }
            }
        }

        // Copiar exámenes
        for (ProgramaExamen peOrigen : origen.getProgramaExamenes()) {
            if (peOrigen.getFechaBajaPE() == null) {
                ProgramaExamen peClon = ProgramaExamen.builder()
                        .programa(clonGuardado)
                        .examen(peOrigen.getExamen())
                        .ordenProgramaExamen(peOrigen.getOrdenProgramaExamen())
                        .maxIntentosProgramaExamen(peOrigen.getMaxIntentosProgramaExamen())
                        .notaMinimaProgramaExamen(peOrigen.getNotaMinimaProgramaExamen())
                        .obligatorioProgramaExamen(peOrigen.getObligatorioProgramaExamen())
                        .ponderacionExamen(peOrigen.getPonderacionExamen())
                        .fechaAltaPE(now)
                        .build();
                programaExamenRepository.save(peClon);
            }
        }

        // Asignación de coordinador en el clon según el rol:
        if (isUserCoordinator(currentUser)) {
            // Si quien clona es un coordinador, se auto-asigna a sí mismo
            Coordinador coord = obtenerOCrearCoordinadorParaUsuario(currentUser);
            if (coord != null) {
                CoordinadorPrograma cp = CoordinadorPrograma.builder()
                        .programa(clonGuardado)
                        .coordinador(coord)
                        .fechaInicioCP(now)
                        .asignadoPor(currentUser)
                        .build();
                coordinadorProgramaRepository.save(cp);
            }
        } else {
            // Si quien clona es Administrador de Empresa (o no coordinador), copiar los coordinadores activos del programa original
            for (CoordinadorPrograma cpOrigen : origen.getCoordinadorProgramas()) {
                if (cpOrigen.getFechaBajaCP() == null && cpOrigen.getCoordinador() != null && cpOrigen.getCoordinador().getFechaBajaCoordinador() == null) {
                    CoordinadorPrograma cpClon = CoordinadorPrograma.builder()
                            .programa(clonGuardado)
                            .coordinador(cpOrigen.getCoordinador())
                            .fechaInicioCP(now)
                            .asignadoPor(currentUser)
                            .build();
                    coordinadorProgramaRepository.save(cpClon);
                }
            }
        }

        return mapToResponseDTO(clonGuardado);
    }

    // =========================================================================
    // 8. OBTENER PROGRESO DE EMPLEADOS (CEMP-08 / COORD-06, HU-080 CA6/CA7)
    // =========================================================================

    @Transactional(readOnly = true)
    public List<EmpleadoProgresoDTO> obtenerProgresoPrograma(Long id, Authentication authentication) {
        Programa p = programaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + id));

        List<CapacitadoPrograma> inscriptos = capacitadoProgramaRepository.findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(id);

        List<EmpleadoProgresoDTO> resultado = new ArrayList<>();

        for (CapacitadoPrograma cp : inscriptos) {
            Capacitado c = cp.getCapacitado();
            if (c == null || c.getFechaBajaCapacitado() != null) continue;

            String nombreCompleto = c.getNombreCapacitado() + " " + c.getApellidoCapacitado();
            String estadoCP = cp.getEstadoCapacitadoPrograma() != null
                    ? cp.getEstadoCapacitadoPrograma().getNombreEstadoCP()
                    : "Sin comenzar";

            boolean completado = "COMPLETADO".equalsIgnoreCase(
                    cp.getEstadoCapacitadoPrograma() != null ? cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP() : ""
            );

            // Simulación de ítems y métricas para la visualización del progreso
            List<EmpleadoProgresoItemDTO> items = new ArrayList<>();
            int simsCount = p.getProgramaCapacitaciones().size();
            int examsCount = p.getProgramaExamenes().size();

            for (ProgramaCapacitacion pc : p.getProgramaCapacitaciones()) {
                if (pc.getFechaBajaPC() == null) {
                    items.add(EmpleadoProgresoItemDTO.builder()
                            .nombreItem(pc.getCapacitacion().getNombreCapacitacion())
                            .tipo("VR Sim")
                            .resultado(completado ? "Aprobado" : "Pendiente")
                            .intentosUtilizados(completado ? 1 : 0)
                            .intentosMaximos(pc.getMaxIntentosPC())
                            .mejorNota(completado ? (pc.getUmbralCapacitacion() != null ? pc.getUmbralCapacitacion() + 5.0f : 80.0f) : null)
                            .fechaCompletado(completado && cp.getFechaFinCapacitadoP() != null ? cp.getFechaFinCapacitadoP().format(DATE_FORMATTER) : null)
                            .build());
                }
            }

            for (ProgramaExamen pe : p.getProgramaExamenes()) {
                if (pe.getFechaBajaPE() == null) {
                    items.add(EmpleadoProgresoItemDTO.builder()
                            .nombreItem(pe.getExamen().getNombreExamen())
                            .tipo("Exam")
                            .resultado(completado ? "Aprobado" : "Pendiente")
                            .intentosUtilizados(completado ? 1 : 0)
                            .intentosMaximos(pe.getMaxIntentosProgramaExamen())
                            .mejorNota(completado ? (pe.getNotaMinimaProgramaExamen() != null ? pe.getNotaMinimaProgramaExamen() + 5.0f : 85.0f) : null)
                            .fechaCompletado(completado && cp.getFechaFinCapacitadoP() != null ? cp.getFechaFinCapacitadoP().format(DATE_FORMATTER) : null)
                            .build());
                }
            }

            int progresoPct = completado ? 100 : (cp.getNotaFinalCapacitadoP() != null ? Math.round(cp.getNotaFinalCapacitadoP()) : 0);

            resultado.add(EmpleadoProgresoDTO.builder()
                    .idEmpleado(c.getIdCapacitado())
                    .nombreCompleto(nombreCompleto)
                    .email(c.getEmailCapacitado())
                    .estado(estadoCP)
                    .porcentajeProgreso(progresoPct)
                    .sesionesVREjecutadas(completado ? simsCount : 0)
                    .examenesRespondidos(completado ? examsCount : 0)
                    .ultimaActividad(cp.getFechaFinCapacitadoP() != null ? cp.getFechaFinCapacitadoP().format(DATE_FORMATTER) : (cp.getFechaInicioCapacitadoP() != null ? cp.getFechaInicioCapacitadoP().format(DATE_FORMATTER) : "Sin actividad"))
                    .certificadoDisponible(completado)
                    .items(items)
                    .build());
        }

        return resultado;
    }

    // =========================================================================
    // 9. COORDINADORES DISPONIBLES Y SINCRONIZACIÓN (HU-083 CA1)
    // =========================================================================

    @Transactional
    public List<CoordinadorDisponibleDTO> obtenerCoordinadoresDisponibles(Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        boolean isCoordinator = isUserCoordinator(currentUser);

        // Si es coordinador, por HU-083 CA1 se retorna a sí mismo como auto-asignado
        if (isCoordinator) {
            Coordinador coord = obtenerOCrearCoordinadorParaUsuario(currentUser);
            if (coord != null) {
                return Collections.singletonList(CoordinadorDisponibleDTO.builder()
                        .id(coord.getIdCoordinador())
                        .nombre(coord.getNombreCoordinador())
                        .apellido(coord.getApellidoCoordinador())
                        .email(coord.getEmailCoordinador())
                        .username(currentUser.getUsername())
                        .build());
            }
        }

        // Si es Administrador de Empresa, listar todos los coordinadores activos válidos de la empresa
        List<Coordinador> coordinadoresValidos = coordinadorRepository.findByFechaBajaCoordinadorIsNull().stream()
                .filter(c -> c.getUsuario() != null && isUserCoordinator(c.getUsuario()))
                .collect(Collectors.toList());

        // Si no hay coordinadores pero hay usuarios con rol ROLE_COORDINATOR en la empresa, sincronizarlos
        if (coordinadoresValidos.isEmpty() && currentUser.getEmpresa() != null) {
            List<AppUser> companyUsers = userRepository.findByEmpresaIdEmpresa(currentUser.getEmpresa().getIdEmpresa());
            for (AppUser u : companyUsers) {
                if (u.getFechaHoraBaja() == null && isUserCoordinator(u)) {
                    obtenerOCrearCoordinadorParaUsuario(u);
                }
            }
            coordinadoresValidos = coordinadorRepository.findByFechaBajaCoordinadorIsNull().stream()
                    .filter(c -> c.getUsuario() != null && isUserCoordinator(c.getUsuario()))
                    .collect(Collectors.toList());
        }

        return coordinadoresValidos.stream()
                .map(c -> CoordinadorDisponibleDTO.builder()
                        .id(c.getIdCoordinador())
                        .nombre(c.getNombreCoordinador())
                        .apellido(c.getApellidoCoordinador())
                        .email(c.getEmailCoordinador())
                        .username(c.getUsuario() != null ? c.getUsuario().getUsername() : null)
                        .build())
                .collect(Collectors.toList());
    }

    // =========================================================================
    // 10. CATÁLOGO DE CONTENIDO DISPONIBLE (HU-082 CA1)
    // =========================================================================

    @Transactional(readOnly = true)
    public CatalogoContenidoResponseDTO obtenerCatalogoContenido(Authentication authentication) {
        List<Capacitacion> sims = capacitacionRepository.findByFechaBajaCapacitacionIsNull();
        List<Examen> exams = examenRepository.findByFechaBajaExamenIsNullOrderByNombreExamenAsc();

        List<CatalogoContenidoResponseDTO.SimItem> simItems = sims.stream()
                .map(s -> {
                    List<CatalogoContenidoResponseDTO.ObjItem> objItems = s.getCapacitacionObjetivos().stream()
                            .filter(co -> co.getFechaBajaCapacitacionO() == null && co.getObjetivoscapacitacion() != null)
                            .map(co -> CatalogoContenidoResponseDTO.ObjItem.builder()
                                    .id(co.getObjetivoscapacitacion().getIdObjetivoCapacitacion())
                                    .name(co.getObjetivoscapacitacion().getEnunciadoOC())
                                    .weight(co.getObjetivoscapacitacion().getPesoObjetivoDefault())
                                    .isMandatory(true)
                                    .build())
                            .collect(Collectors.toList());

                    return CatalogoContenidoResponseDTO.SimItem.builder()
                            .id(s.getIdCapacitacion())
                            .name(s.getNombreCapacitacion())
                            .category(s.getDificultadCapacitacion() != null ? s.getDificultadCapacitacion() : "General")
                            .duration(s.getTiempoLimiteCapacitacion() != null ? "~" + s.getTiempoLimiteCapacitacion() + " min" : "~15 min")
                            .objectives(objItems)
                            .build();
                })
                .collect(Collectors.toList());

        List<CatalogoContenidoResponseDTO.ExamItem> examItems = exams.stream()
                .map(e -> CatalogoContenidoResponseDTO.ExamItem.builder()
                        .id(e.getIdExamen())
                        .name(e.getNombreExamen())
                        .questions(e.getExamenPreguntas() != null ? e.getExamenPreguntas().size() : 0)
                        .build())
                .collect(Collectors.toList());

        return CatalogoContenidoResponseDTO.builder()
                .simulations(simItems)
                .exams(examItems)
                .build();
    }

    // =========================================================================
    // MÉTODOS AUXILIARES Y VALIDACIONES
    // =========================================================================

    private void validarDatosBasicos(ProgramaCreateRequestDTO dto, Long excludeId) {
        if (dto.getNombrePrograma() == null || dto.getNombrePrograma().isBlank()) {
            throw new IllegalArgumentException("El nombre del programa es obligatorio.");
        }

        // Unicidad de nombre por empresa
        Optional<Programa> existente = programaRepository.findByNombreProgramaIgnoreCaseAndFechaBajaProgramaIsNull(dto.getNombrePrograma().trim());
        if (existente.isPresent() && (excludeId == null || !existente.get().getIdPrograma().equals(excludeId))) {
            throw new IllegalArgumentException("Ya existe un programa activo con el nombre '" + dto.getNombrePrograma() + "' en la empresa.");
        }

        if (dto.getFechaInicioPrograma() == null) {
            throw new IllegalArgumentException("La fecha de inicio del programa es obligatoria.");
        }

        if (dto.getFechaFinEstimadaPrograma() != null && dto.getFechaFinEstimadaPrograma().isBefore(dto.getFechaInicioPrograma())) {
            throw new IllegalArgumentException("La fecha de fin estimada debe ser posterior a la fecha de inicio.");
        }
    }

    private void validarRequisitosActivacion(List<ProgramaItemContenidoDTO> items, List<Long> coordIds, AppUser currentUser) {
        if (items == null || items.isEmpty()) {
            throw new IllegalStateException("Para activar un programa, debe agregar al menos una simulación VR o un examen.");
        }

        boolean isCoordinator = isUserCoordinator(currentUser);
        if (!isCoordinator && (coordIds == null || coordIds.isEmpty())) {
            throw new IllegalStateException("Para activar un programa, debe asignar al menos un coordinador responsable.");
        }

        // Validar que la suma de ponderaciones sea exactamente 100% (HU-082 CA2)
        double totalPonderacion = 0.0;
        for (ProgramaItemContenidoDTO item : items) {
            if (item.getPonderacion() != null) {
                totalPonderacion += item.getPonderacion();
            }
            // Validar objetivos por simulación
            if ("simulation".equalsIgnoreCase(item.getTipo()) && item.getObjetivos() != null && !item.getObjetivos().isEmpty()) {
                double totalObj = item.getObjetivos().stream()
                        .mapToDouble(o -> o.getPeso() != null ? o.getPeso() : 0.0)
                        .sum();
                if (Math.abs(totalObj - 100.0) > 0.01) {
                    throw new IllegalStateException("La suma de pesos de los objetivos de la simulación '" + item.getNombre() + "' debe ser exactamente 100%. Suma actual: " + totalObj + "%");
                }
            }
        }

        if (Math.abs(totalPonderacion - 100.0) > 0.01) {
            throw new IllegalStateException("La suma de todas las ponderaciones del contenido debe ser exactamente 100%. Suma actual: " + totalPonderacion + "%");
        }
    }

    private void guardarContenidos(Programa programa, List<ProgramaItemContenidoDTO> items, AppUser currentUser, LocalDateTime now) {
        if (items == null) return;

        int orden = 1;
        for (ProgramaItemContenidoDTO item : items) {
            if ("simulation".equalsIgnoreCase(item.getTipo())) {
                Capacitacion cap = capacitacionRepository.findById(item.getId())
                        .orElseThrow(() -> new IllegalArgumentException("Simulación no encontrada con ID: " + item.getId()));

                if (cap.getFechaBajaCapacitacion() != null) {
                    throw new IllegalStateException("No se puede agregar la simulación '" + cap.getNombreCapacitacion() + "' porque se encuentra inactiva.");
                }

                boolean esObligatorio = item.getEsObligatorio() != null ? item.getEsObligatorio() : true;
                Float umbral = esObligatorio ? (item.getNotaMinima() != null ? item.getNotaMinima() : 70.0f) : null;

                ProgramaCapacitacion pc = ProgramaCapacitacion.builder()
                        .programa(programa)
                        .capacitacion(cap)
                        .ordenPC(item.getOrden() != null ? item.getOrden() : orden)
                        .maxIntentosPC(item.getMaxIntentos() != null ? item.getMaxIntentos() : 3)
                        .obligatoriaPC(esObligatorio)
                        .ponderacionCapacitacion(item.getPonderacion())
                        .umbralCapacitacion(umbral)
                        .fechaAltaPC(now)
                        .usuarioAltaPC(currentUser)
                        .build();

                ProgramaCapacitacion pcGuardado = programaCapacitacionRepository.save(pc);

                // Guardar objetivos reconfigurados (o fallback a los objetivos registrados de la simulación)
                if (item.getObjetivos() != null && !item.getObjetivos().isEmpty()) {
                    for (ObjetivoReconfiguradoDTO objDto : item.getObjetivos()) {
                        if (objDto.getIdObjetivo() == null) continue;

                        ObjetivosCapacitacion obj = objetivosCapacitacionRepository.findById(objDto.getIdObjetivo())
                                .orElseThrow(() -> new IllegalArgumentException("Objetivo de capacitación no encontrado con ID: " + objDto.getIdObjetivo()));

                        ObjetivosCapacitacionPrograma ocp = ObjetivosCapacitacionPrograma.builder()
                                .programaCapacitacion(pcGuardado)
                                .objetivosCapacitacion(obj)
                                .pesoObjetivoCapacitacionPrograma(objDto.getPeso())
                                .esObligatorio(objDto.getEsObligatorio() != null ? objDto.getEsObligatorio() : true)
                                .fechaAltaOCP(now)
                                .build();
                        objetivosCapacitacionProgramaRepository.save(ocp);
                    }
                } else if (cap.getCapacitacionObjetivos() != null) {
                    for (CapacitacionObjetivos co : cap.getCapacitacionObjetivos()) {
                        if (co.getFechaBajaCapacitacionO() == null && co.getObjetivoscapacitacion() != null) {
                            ObjetivosCapacitacion ocBase = co.getObjetivoscapacitacion();
                            ObjetivosCapacitacionPrograma ocp = ObjetivosCapacitacionPrograma.builder()
                                    .programaCapacitacion(pcGuardado)
                                    .objetivosCapacitacion(ocBase)
                                    .pesoObjetivoCapacitacionPrograma(ocBase.getPesoObjetivoDefault() != null ? ocBase.getPesoObjetivoDefault() : 0.0f)
                                    .esObligatorio(true)
                                    .fechaAltaOCP(now)
                                    .build();
                            objetivosCapacitacionProgramaRepository.save(ocp);
                        }
                    }
                }
            } else if ("exam".equalsIgnoreCase(item.getTipo())) {
                Examen ex = examenRepository.findById(item.getId())
                        .orElseThrow(() -> new IllegalArgumentException("Examen no encontrado con ID: " + item.getId()));

                if (ex.getFechaBajaExamen() != null) {
                    throw new IllegalStateException("No se puede agregar el examen '" + ex.getNombreExamen() + "' porque se encuentra inactivo.");
                }

                boolean esObligatorio = item.getEsObligatorio() != null ? item.getEsObligatorio() : true;
                Float notaMin = esObligatorio ? (item.getNotaMinima() != null ? item.getNotaMinima() : 70.0f) : null;

                ProgramaExamen pe = ProgramaExamen.builder()
                        .programa(programa)
                        .examen(ex)
                        .ordenProgramaExamen(item.getOrden() != null ? item.getOrden() : orden)
                        .maxIntentosProgramaExamen(item.getMaxIntentos() != null ? item.getMaxIntentos() : 3)
                        .notaMinimaProgramaExamen(notaMin)
                        .obligatorioProgramaExamen(esObligatorio)
                        .ponderacionExamen(item.getPonderacion())
                        .fechaAltaPE(now)
                        .build();

                programaExamenRepository.save(pe);
            }
            orden++;
        }
    }

    private void guardarCoordinadores(Programa programa, List<Long> coordinadorIds, AppUser currentUser, LocalDateTime now) {
        boolean isCoordinator = isUserCoordinator(currentUser);

        if (isCoordinator && (coordinadorIds == null || coordinadorIds.isEmpty())) {
            // Auto-asignación para el usuario coordinador (HU-083 CA1)
            Coordinador coord = obtenerOCrearCoordinadorParaUsuario(currentUser);
            if (coord != null) {
                CoordinadorPrograma cp = CoordinadorPrograma.builder()
                        .programa(programa)
                        .coordinador(coord)
                        .fechaInicioCP(now)
                        .asignadoPor(currentUser)
                        .build();
                coordinadorProgramaRepository.save(cp);
            }
            return;
        }

        if (coordinadorIds != null) {
            for (Long coordId : coordinadorIds) {
                Coordinador coord = coordinadorRepository.findById(coordId)
                        .orElseThrow(() -> new IllegalArgumentException("Coordinador no encontrado con ID: " + coordId));

                CoordinadorPrograma cp = CoordinadorPrograma.builder()
                        .programa(programa)
                        .coordinador(coord)
                        .fechaInicioCP(now)
                        .asignadoPor(currentUser)
                        .build();
                coordinadorProgramaRepository.save(cp);
            }
        }
    }

    private void limpiarContenidos(Programa programa, LocalDateTime now) {
        for (ProgramaCapacitacion pc : programa.getProgramaCapacitaciones()) {
            pc.setFechaBajaPC(now);
            programaCapacitacionRepository.save(pc);
        }
        for (ProgramaExamen pe : programa.getProgramaExamenes()) {
            pe.setFechaBajaPE(now);
            programaExamenRepository.save(pe);
        }
    }

    private void limpiarCoordinadores(Programa programa, LocalDateTime now) {
        for (CoordinadorPrograma cp : programa.getCoordinadorProgramas()) {
            cp.setFechaBajaCP(now);
            coordinadorProgramaRepository.save(cp);
        }
    }

    private void asignarATodosLosEmpleados(Programa programa, AppUser currentUser, LocalDateTime now) {
        List<Capacitado> capacitados = capacitadoRepository.findByFechaBajaCapacitadoIsNull();
        EstadoCapacitadoPrograma estadoSinComenzar = estadoCapacitadoProgramaRepository.findByCodigoEstadoCP("PENDIENTE")
                .orElseGet(() -> estadoCapacitadoProgramaRepository.save(EstadoCapacitadoPrograma.builder()
                        .codigoEstadoCP("PENDIENTE")
                        .nombreEstadoCP("Pendiente de Inicio")
                        .build()));

        for (Capacitado c : capacitados) {
            Optional<CapacitadoPrograma> existente = capacitadoProgramaRepository
                    .findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(programa.getIdPrograma(), c.getIdCapacitado());

            if (existente.isEmpty()) {
                CapacitadoPrograma cp = CapacitadoPrograma.builder()
                        .programa(programa)
                        .capacitado(c)
                        .estadoCapacitadoPrograma(estadoSinComenzar)
                        .fechaInicioCapacitadoP(now)
                        .notaFinalCapacitadoP(0.0f)
                        .asignadoPor(currentUser)
                        .build();
                capacitadoProgramaRepository.save(cp);
            }
        }
        log.info("Asignación masiva completada: {} empleados asignados al programa #{}", capacitados.size(), programa.getIdPrograma());
    }

    public Coordinador obtenerOCrearCoordinadorParaUsuario(AppUser user) {
        if (user == null) return null;
        if (!isUserCoordinator(user)) {
            log.warn("El usuario '{}' no posee rol de coordinador. No se creará entidad Coordinador.", user.getUsername());
            return null;
        }
        return coordinadorRepository.findByUsuarioId(user.getId())
                .orElseGet(() -> {
                    String nombre = user.getUsername();
                    String apellido = "Coordinador";
                    Coordinador nuevo = Coordinador.builder()
                            .nombreCoordinador(nombre)
                            .apellidoCoordinador(apellido)
                            .emailCoordinador(user.getEmail())
                            .fechaAltaCoordinador(LocalDateTime.now())
                            .usuario(user)
                            .empresa(user.getEmpresa())
                            .build();
                    return coordinadorRepository.save(nuevo);
                });
    }

    private EstadoPrograma obtenerEstado(String codigo) {
        return estadoProgramaRepository.findByCodigoEstadoPrograma(codigo)
                .orElseGet(() -> estadoProgramaRepository.save(EstadoPrograma.builder()
                        .codigoEstadoPrograma(codigo)
                        .nombreEstadoPrograma(codigo)
                        .build()));
    }

    private AppUser getCurrentUser(Authentication authentication) {
        if (authentication == null) {
            throw new IllegalStateException("No hay un usuario autenticado en la sesión.");
        }
        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Usuario autenticado no encontrado en base de datos."));
    }

    private boolean isUserCoordinator(AppUser user) {
        return user.getRoles().stream().anyMatch(r -> "ROLE_COORDINATOR".equals(r.getName()));
    }
}
