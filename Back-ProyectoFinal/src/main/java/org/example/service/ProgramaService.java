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
    private final CapacitadoRepository capacitadoRepository;
    private final CapacitacionRepository capacitacionRepository;
    private final ExamenRepository examenRepository;
    private final UserRepository userRepository;
    private final IntentoCapacitacionCapacitadoRepository intentoCapacitacionCapacitadoRepository;
    private final IntentoExamenCapacitadoRepository intentoExamenCapacitadoRepository;
    private final CapacitacionEmpresaRepository capacitacionEmpresaRepository;
    private final org.example.security.service.EmailService emailService;

    private final CapacitadoProgramaService capacitadoProgramaService;
    private final ProgresoProgramaService progresoProgramaService;
    private final CertificadoService certificadoService;
    private final UsuarioProgramaArchivadoRepository usuarioProgramaArchivadoRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMM, yyyy", Locale.forLanguageTag("es-ES"));

    public boolean tieneIntentos(Long programaId) {
        if (programaId == null) return false;
        return intentoCapacitacionCapacitadoRepository.existsByProgramaCapacitacionProgramaIdProgramaAndFechaBajaIntentoCCIsNull(programaId)
                || intentoExamenCapacitadoRepository.existsByProgramaExamenProgramaIdProgramaAndFechaBajaIECIsNull(programaId);
    }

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
        return listarProgramas(statusFilter, search, pageable, authentication, null);
    }

    @Transactional(readOnly = true)
    public Page<ProgramaCardResponseDTO> listarProgramas(
            String statusFilter,
            String search,
            Pageable pageable,
            Authentication authentication,
            String activeRoleHeader
    ) {
        AppUser currentUser = getCurrentUser(authentication);
        boolean isAdmin = isUserAdmin(currentUser);
        Long empresaId = (currentUser.getEmpresa() != null && !isAdmin) ? currentUser.getEmpresa().getIdEmpresa() : null;

        // Determinar si aplica restricción de coordinador:
        // 1. Si el header indica explícitamente ROLE_COORDINATOR
        // 2. O si el usuario tiene rol de coordinador pero NO tiene rol de empresa ni admin
        boolean isOperatingAsCoordinator;
        if (activeRoleHeader != null && !activeRoleHeader.isBlank()) {
            isOperatingAsCoordinator = "ROLE_COORDINATOR".equalsIgnoreCase(activeRoleHeader.trim())
                    || "COORDINATOR".equalsIgnoreCase(activeRoleHeader.trim());
        } else {
            boolean hasCompanyRole = currentUser.getRoles() != null && currentUser.getRoles().stream()
                    .anyMatch(r -> "ROLE_COMPANY".equalsIgnoreCase(r.getName()) || "ROLE_ADMIN".equalsIgnoreCase(r.getName()));
            isOperatingAsCoordinator = !hasCompanyRole && isUserCoordinator(currentUser);
        }

        String estadoParam = normalizeStatusFilter(statusFilter);

        Page<Programa> programasPage;
        if (isOperatingAsCoordinator) {
            programasPage = programaRepository.findProgramasCoordinator(
                    currentUser.getId(),
                    empresaId,
                    search,
                    estadoParam,
                    pageable
            );
        } else {
            programasPage = programaRepository.findProgramasCompany(
                    empresaId,
                    search,
                    estadoParam,
                    pageable
            );
        }

        List<ProgramaCardResponseDTO> cards = programasPage.getContent().stream()
                .map(p -> mapToCardDTO(p, currentUser.getId()))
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
        if ("cerrado".equalsIgnoreCase(filter) || "closed".equalsIgnoreCase(filter)) {
            return "CERRADO";
        }
        if ("archivado".equalsIgnoreCase(filter) || "archived".equalsIgnoreCase(filter)) {
            return "CERRADO";
        }
        // Para "activo", "completado" y "vencido", no restringir en la consulta SQL
        // para permitir el cálculo dinámico según inscritos, progreso y fechas.
        if ("activo".equalsIgnoreCase(filter) || "active".equalsIgnoreCase(filter)
                || "completado".equalsIgnoreCase(filter) || "completed".equalsIgnoreCase(filter)
                || "vencido".equalsIgnoreCase(filter) || "expired".equalsIgnoreCase(filter)) {
            return null;
        }
        return filter.toUpperCase();
    }

    private boolean filterByCompletionLogic(ProgramaCardResponseDTO dto, String filter) {
        boolean isArchived = Boolean.TRUE.equals(dto.getIsArchived());
        if ("archivado".equalsIgnoreCase(filter) || "archived".equalsIgnoreCase(filter)) {
            return isArchived;
        }
        // Para cualquier otra pestaña (todos, activo, cerrado, vencido, etc.),
        // si este usuario lo archivó, se oculta de esta vista:
        if (isArchived) {
            return false;
        }
        if (filter == null || filter.isBlank() || "todos".equalsIgnoreCase(filter)) {
            return true;
        }
        if ("activo".equalsIgnoreCase(filter) || "active".equalsIgnoreCase(filter)) {
            return "activo".equalsIgnoreCase(dto.getStatus());
        }
        if ("completado".equalsIgnoreCase(filter) || "completed".equalsIgnoreCase(filter)) {
            return "completado".equalsIgnoreCase(dto.getStatus()) || (dto.getCompletion() != null && dto.getCompletion() == 100);
        }
        if ("vencido".equalsIgnoreCase(filter) || "expired".equalsIgnoreCase(filter)) {
            return "vencido".equalsIgnoreCase(dto.getStatus()) || Boolean.TRUE.equals(dto.getIsExpired());
        }
        if ("borrador".equalsIgnoreCase(filter) || "draft".equalsIgnoreCase(filter)) {
            return "borrador".equalsIgnoreCase(dto.getStatus());
        }
        if ("cerrado".equalsIgnoreCase(filter) || "closed".equalsIgnoreCase(filter)) {
            return "cerrado".equalsIgnoreCase(dto.getStatus());
        }
        return true;
    }

    private ProgramaCardResponseDTO mapToCardDTO(Programa p) {
        return mapToCardDTO(p, null);
    }

    private ProgramaCardResponseDTO mapToCardDTO(Programa p, Long currentUserId) {
        String codigoEstado = p.getEstadoPrograma() != null ? p.getEstadoPrograma().getCodigoEstadoPrograma() : "BORRADOR";
        if ("ARCHIVADO".equalsIgnoreCase(codigoEstado)) {
            codigoEstado = "CERRADO";
        }
        String status = codigoEstado.toLowerCase();

        int simCount = (int) p.getProgramaCapacitaciones().stream()
                .filter(pc -> pc.getFechaBajaPC() == null)
                .count();

        int examCount = (int) p.getProgramaExamenes().stream()
                .filter(pe -> pe.getFechaBajaPE() == null)
                .count();

        long enrolled = capacitadoProgramaRepository.countByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(p.getIdPrograma());
        long completed = capacitadoProgramaRepository.countByProgramaIdProgramaAndEstadoCapacitadoProgramaCodigoEstadoCPAndFechaBajaCapacitadoPIsNull(
                p.getIdPrograma(), "COMPLETADO"
        );

        int completion = enrolled > 0 ? (int) Math.round(((double) completed / enrolled) * 100) : 0;

        boolean isDraft = "borrador".equalsIgnoreCase(status);
        boolean isClosed = "cerrado".equalsIgnoreCase(status);
        boolean isArchived = currentUserId != null && usuarioProgramaArchivadoRepository.existsByUsuarioIdAndProgramaIdPrograma(currentUserId, p.getIdPrograma());

        LocalDate today = LocalDate.now();
        boolean isExpired = p.getFechaFinEstimadaPrograma() != null
                && today.isAfter(p.getFechaFinEstimadaPrograma())
                && !isClosed
                && !isDraft;

        // Si no está cerrado ni en borrador:
        // - Si el plazo está vencido, su etiqueta única de estado es "vencido"
        // - Si todos completaron (100%), figura como "completado"
        // - Si está en curso sin vencer, figura como "activo"
        if (!isDraft && !isClosed) {
            if (isExpired) {
                status = "vencido";
            } else if (enrolled > 0 && completed == enrolled) {
                status = "completado";
            } else {
                status = "activo";
            }
        }

        String coordinatorStr = p.getCoordinadorProgramas().stream()
                .filter(cp -> cp.getFechaBajaCP() == null && cp.getCoordinador() != null)
                .map(cp -> {
                    Coordinador c = cp.getCoordinador();
                    String nom = c.getNombreCoordinador() != null ? c.getNombreCoordinador().trim() : "";
                    if (nom.toLowerCase().endsWith(" coordinador")) {
                        nom = nom.substring(0, nom.length() - 12).trim();
                    }
                    if ("Coordinador".equalsIgnoreCase(nom)) nom = "";
                    String ape = (c.getApellidoCoordinador() != null && !c.getApellidoCoordinador().isBlank() && !"Coordinador".equalsIgnoreCase(c.getApellidoCoordinador().trim()))
                            ? c.getApellidoCoordinador().trim() : "";
                    String full = (nom + (ape.isEmpty() ? "" : " " + ape)).trim();
                    if (full.isEmpty() && c.getUsuario() != null) {
                        full = c.getUsuario().getUsername();
                    }
                    return full;
                })
                .filter(s -> !s.isEmpty())
                .collect(Collectors.joining(", "));
        if (coordinatorStr.isBlank()) {
            coordinatorStr = p.getCreadoPor() != null ? p.getCreadoPor().getUsername() : "Sin asignar";
        }

        String createdStr = p.getFechaAltaPrograma() != null ? p.getFechaAltaPrograma().format(DATE_FORMATTER) : "-";
        String startStr = p.getFechaInicioPrograma() != null ? p.getFechaInicioPrograma().format(DATE_FORMATTER) : "-";
        String endStr = p.getFechaFinEstimadaPrograma() != null ? p.getFechaFinEstimadaPrograma().format(DATE_FORMATTER) : "-";

        boolean isActive = "activo".equalsIgnoreCase(status);
        boolean hasAttempts = tieneIntentos(p.getIdPrograma());
        // Se permite edición completa en wizard si es borrador, O si está activo pero ningún capacitado ha rendido intentos aún
        boolean canEdit = isDraft || (isActive && !hasAttempts);
        // Extender plazo solo para programas que no admiten edición completa (con intentos, vencidos o completados)
        boolean canExtend = !isDraft && !isClosed && !canEdit;
        boolean canDelete = isDraft; // REGLA ESTRICTA: Solo programas en Borrador se pueden eliminar
        boolean canArchive = isClosed && !isArchived; // Programas cerrados se pueden archivar por este usuario
        boolean canUnarchive = isClosed && isArchived; // Programas archivados se pueden desarchivar por este usuario
        String rawStartStr = p.getFechaInicioPrograma() != null ? p.getFechaInicioPrograma().toString() : null;
        String rawEndStr = p.getFechaFinEstimadaPrograma() != null ? p.getFechaFinEstimadaPrograma().toString() : null;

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
                .rawStartDate(rawStartStr)
                .rawEndDate(rawEndStr)
                .hasAttempts(hasAttempts)
                .canEdit(canEdit)
                .canExtend(canExtend)
                .canAssign(!isClosed && !isDraft)
                .canClose(isActive || "completado".equalsIgnoreCase(status) || "vencido".equalsIgnoreCase(status))
                .canClone(true)
                .canViewProgress(!isDraft)
                .canDelete(canDelete)
                .canArchive(canArchive)
                .canUnarchive(canUnarchive)
                .isArchived(isArchived)
                .isExpired(isExpired)
                .build();
    }




    // =========================================================================
    // 2. OBTENER DETALLE COMPLETO DE UN PROGRAMA (HU-081, HU-084)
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
                    Coordinador c = cp.getCoordinador();
                    coordIds.add(c.getIdCoordinador());
                    String nom = c.getNombreCoordinador() != null ? c.getNombreCoordinador().trim() : "";
                    if (nom.toLowerCase().endsWith(" coordinador")) {
                        nom = nom.substring(0, nom.length() - 12).trim();
                    }
                    if ("Coordinador".equalsIgnoreCase(nom)) nom = "";
                    String ape = (c.getApellidoCoordinador() != null && !c.getApellidoCoordinador().isBlank() && !"Coordinador".equalsIgnoreCase(c.getApellidoCoordinador().trim()))
                            ? c.getApellidoCoordinador().trim() : "";
                    String full = (nom + (ape.isEmpty() ? "" : " " + ape)).trim();
                    if (full.isEmpty() && c.getUsuario() != null) {
                        full = c.getUsuario().getUsername();
                    }
                    coordNombres.add(full);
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
                            .politicaRevision(pe.getPoliticaRevision() != null ? pe.getPoliticaRevision() : "AL_FINALIZAR_INTENTOS")
                            .preguntasSecuenciales(pe.getPreguntasSecuenciales() != null ? pe.getPreguntasSecuenciales() : false)
                            .build());
                });

        String estado = p.getEstadoPrograma() != null ? p.getEstadoPrograma().getCodigoEstadoPrograma().toLowerCase() : "borrador";
        boolean isClosed = "cerrado".equalsIgnoreCase(estado);
        boolean isDraft = "borrador".equalsIgnoreCase(estado);
        boolean isActive = "activo".equalsIgnoreCase(estado);
        boolean hasAttempts = tieneIntentos(p.getIdPrograma());
        boolean canEdit = isDraft || (isActive && !hasAttempts);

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
                .rendicionSecuencial(p.getRendicionSecuencial() != null ? p.getRendicionSecuencial() : true)
                .permitirReintentarAprobados(p.getPermitirReintentarAprobados() != null ? p.getPermitirReintentarAprobados() : true)
                .hasAttempts(hasAttempts)
                .canEdit(canEdit)
                .coordinadorIds(coordIds)
                .coordinadorNombres(coordNombres)
                .itemsContenido(items)
                .politicaRevision(p.getPoliticaRevision() != null ? p.getPoliticaRevision() : "AL_FINALIZAR_INTENTOS")
                .build();
    }

    // =========================================================================
    // 3. CREAR PROGRAMA (HU-081, HU-082, HU-083, HU-084)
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
                .rendicionSecuencial(dto.getRendicionSecuencial() != null ? dto.getRendicionSecuencial() : true)
                .permitirReintentarAprobados(dto.getPermitirReintentarAprobados() != null ? dto.getPermitirReintentarAprobados() : true)
                .politicaRevision(dto.getPoliticaRevision() != null ? dto.getPoliticaRevision() : "AL_FINALIZAR_INTENTOS")
                .build();

        Programa guardado = programaRepository.save(programa);

        Set<Long> aNotificar = Collections.emptySet();
        if (activar) {
            if (dto.getCoordinadorIds() != null && !dto.getCoordinadorIds().isEmpty()) {
                aNotificar = new HashSet<>(dto.getCoordinadorIds());
            } else {
                aNotificar = Set.of(-1L);
            }
        }
        guardarCoordinadores(guardado, dto.getCoordinadorIds(), currentUser, now, aNotificar);

        if (dto.getItemsContenido() != null && !dto.getItemsContenido().isEmpty()) {
            guardarContenidos(guardado, dto.getItemsContenido(), currentUser, now);
        }

        if (activar && Boolean.TRUE.equals(dto.getAsignarTodos())) {
            capacitadoProgramaService.asignarATodosLosEmpleados(guardado, currentUser, now);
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

        boolean hasAttempts = tieneIntentos(p.getIdPrograma());
        if (hasAttempts) {
            // Si ya tiene intentos de usuarios, solo se permite extender la fecha límite
            if (dto.getFechaFinEstimadaPrograma() != null) {
                if (p.getFechaInicioPrograma() != null && dto.getFechaFinEstimadaPrograma().isBefore(p.getFechaInicioPrograma())) {
                    throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la fecha de inicio.");
                }
                p.setFechaFinEstimadaPrograma(dto.getFechaFinEstimadaPrograma());
            }
            p.setFechaModPrograma(now);
            return mapToResponseDTO(programaRepository.save(p));
        }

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
        if (dto.getRendicionSecuencial() != null) {
            p.setRendicionSecuencial(dto.getRendicionSecuencial());
        }
        if (dto.getPermitirReintentarAprobados() != null) {
            p.setPermitirReintentarAprobados(dto.getPermitirReintentarAprobados());
        }
        if (dto.getPoliticaRevision() != null) {
            p.setPoliticaRevision(dto.getPoliticaRevision());
        }

        boolean activar = Boolean.TRUE.equals(dto.getActivar());
        boolean wasBorrador = p.getEstadoPrograma() != null && "BORRADOR".equalsIgnoreCase(p.getEstadoPrograma().getCodigoEstadoPrograma());
        boolean isBecomingActiveFirstTime = wasBorrador && activar;

        Set<Long> previouslyAssignedCoordIds = coordinadorProgramaRepository
                .findByProgramaIdProgramaAndFechaBajaCPIsNull(p.getIdPrograma())
                .stream()
                .map(cp -> cp.getCoordinador() != null ? cp.getCoordinador().getIdCoordinador() : null)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        if (activar) {
            validarRequisitosActivacion(dto.getItemsContenido(), dto.getCoordinadorIds(), currentUser);
            p.setEstadoPrograma(obtenerEstado("ACTIVO"));
        }

        p.setFechaModPrograma(now);
        Programa guardado = programaRepository.save(p);

        if (dto.getItemsContenido() != null) {
            limpiarContenidos(guardado, now);
            guardarContenidos(guardado, dto.getItemsContenido(), currentUser, now);
        }

        boolean isCurrentlyActive = guardado.getEstadoPrograma() != null && "ACTIVO".equalsIgnoreCase(guardado.getEstadoPrograma().getCodigoEstadoPrograma());

        if (dto.getCoordinadorIds() != null) {
            Set<Long> aNotificar = new HashSet<>();
            if (isBecomingActiveFirstTime) {
                // Si el programa pasa de Borrador a Activo por primera vez, se notifica a los coordinadores asignados
                aNotificar.addAll(dto.getCoordinadorIds());
                if (dto.getCoordinadorIds().isEmpty()) {
                    aNotificar.add(-1L);
                }
            } else if (isCurrentlyActive) {
                // Si ya estaba activo previamente, NO se renotifica a los coordinadores que ya estaban asignados
                for (Long cId : dto.getCoordinadorIds()) {
                    if (!previouslyAssignedCoordIds.contains(cId)) {
                        aNotificar.add(cId);
                    }
                }
            }
            limpiarCoordinadores(guardado, now);
            guardarCoordinadores(guardado, dto.getCoordinadorIds(), currentUser, now, aNotificar);
        } else if (isBecomingActiveFirstTime) {
            List<CoordinadorPrograma> cps = coordinadorProgramaRepository.findByProgramaIdProgramaAndFechaBajaCPIsNull(guardado.getIdPrograma());
            for (CoordinadorPrograma cp : cps) {
                if (cp.getCoordinador() != null) {
                    notificarCoordinadorAsignado(cp.getCoordinador(), guardado);
                }
            }
        }

        if (activar && Boolean.TRUE.equals(p.getAsignarTodos())) {
            capacitadoProgramaService.asignarATodosLosEmpleados(guardado, currentUser, now);
        }

        return mapToResponseDTO(guardado);
    }

    // =========================================================================
    // 5. ACTIVAR PROGRAMA (HU-084)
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

        // Notificar por correo a los coordinadores asignados ahora que el programa pasa a estar ACTIVO
        List<CoordinadorPrograma> cps = coordinadorProgramaRepository.findByProgramaIdProgramaAndFechaBajaCPIsNull(guardado.getIdPrograma());
        log.info("activarPrograma: Notificando por correo a {} coordinadores del programa #{} '{}'", cps.size(), guardado.getIdPrograma(), guardado.getNombrePrograma());
        for (CoordinadorPrograma cp : cps) {
            if (cp.getCoordinador() != null) {
                notificarCoordinadorAsignado(cp.getCoordinador(), guardado);
            }
        }

        if (Boolean.TRUE.equals(p.getAsignarTodos())) {
            capacitadoProgramaService.asignarATodosLosEmpleados(guardado, currentUser, now);
        }

        return mapToResponseDTO(guardado);
    }

    // =========================================================================
    // 5.1 REASIGNAR COORDINADOR DE PROGRAMA
    // =========================================================================

    @Transactional
    public ProgramaResponseDTO cambiarCoordinador(Long id, CambiarCoordinadorRequestDTO dto, Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        if (!isUserAuthorizedToChangeCoordinator(currentUser)) {
            throw new org.springframework.security.access.AccessDeniedException("Solo los administradores de empresa pueden reasignar el coordinador de un programa.");
        }

        Programa p = programaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + id));

        if (p.getFechaBajaPrograma() != null) {
            throw new IllegalStateException("No se puede reasignar el coordinador de un programa eliminado.");
        }

        // Multi-tenant check
        if (currentUser.getEmpresa() != null && p.getEmpresa() != null) {
            if (!currentUser.getEmpresa().getIdEmpresa().equals(p.getEmpresa().getIdEmpresa())) {
                throw new org.springframework.security.access.AccessDeniedException("No tiene permisos para modificar programas de otra empresa.");
            }
        }

        Set<Long> targetCoordIds = new HashSet<>();
        if (dto.getCoordinadorIds() != null) {
            targetCoordIds.addAll(dto.getCoordinadorIds());
        }
        if (dto.getCoordinadorId() != null) {
            targetCoordIds.add(dto.getCoordinadorId());
        }

        if (targetCoordIds.isEmpty()) {
            throw new IllegalArgumentException("Debe asignar al menos un coordinador al programa.");
        }

        LocalDateTime now = LocalDateTime.now();

        // 1. Identificar y desasignar coordinadores activos que ya no están en la lista
        Set<Long> currentlyAssignedIds = new HashSet<>();
        for (CoordinadorPrograma cp : p.getCoordinadorProgramas()) {
            if (cp.getFechaBajaCP() == null && cp.getCoordinador() != null) {
                Long existingId = cp.getCoordinador().getIdCoordinador();
                if (!targetCoordIds.contains(existingId)) {
                    cp.setFechaBajaCP(now);
                    cp.setRevocadoPor(currentUser);
                    coordinadorProgramaRepository.save(cp);
                } else {
                    currentlyAssignedIds.add(existingId);
                }
            }
        }

        // 2. Asignar los nuevos coordinadores seleccionados
        for (Long newId : targetCoordIds) {
            if (!currentlyAssignedIds.contains(newId)) {
                Coordinador nuevoCoord = coordinadorRepository.findById(newId)
                        .orElseThrow(() -> new IllegalArgumentException("Coordinador no encontrado con ID: " + newId));

                if (nuevoCoord.getFechaBajaCoordinador() != null) {
                    throw new IllegalArgumentException("El coordinador " + nuevoCoord.getNombreCoordinador() + " se encuentra inactivo.");
                }

                if (p.getEmpresa() != null && nuevoCoord.getEmpresa() != null) {
                    if (!p.getEmpresa().getIdEmpresa().equals(nuevoCoord.getEmpresa().getIdEmpresa())) {
                        throw new IllegalArgumentException("El coordinador " + nuevoCoord.getNombreCoordinador() + " no pertenece a la misma empresa del programa.");
                    }
                }

                CoordinadorPrograma nuevoCP = CoordinadorPrograma.builder()
                        .programa(p)
                        .coordinador(nuevoCoord)
                        .fechaInicioCP(now)
                        .asignadoPor(currentUser)
                        .build();
                coordinadorProgramaRepository.save(nuevoCP);
                p.getCoordinadorProgramas().add(nuevoCP);

                if (p.getEstadoPrograma() != null && "ACTIVO".equalsIgnoreCase(p.getEstadoPrograma().getCodigoEstadoPrograma())) {
                    notificarCoordinadorAsignado(nuevoCoord, p);
                }
            }
        }

        p.setFechaModPrograma(now);
        Programa guardado = programaRepository.save(p);

        log.info("Programa #{} coordinadores actualizados a {} por {}",
                id, targetCoordIds, currentUser.getUsername());

        return mapToResponseDTO(guardado);
    }

    // =========================================================================
    // 6. CERRAR Y ELIMINAR PROGRAMA (HU-086)
    // =========================================================================

    @Transactional
    public ProgramaResponseDTO cerrarPrograma(Long id, Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        LocalDateTime now = LocalDateTime.now();

        Programa p = programaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + id));

        String cod = p.getEstadoPrograma() != null ? p.getEstadoPrograma().getCodigoEstadoPrograma() : "";
        if (!"ACTIVO".equalsIgnoreCase(cod) && !"COMPLETADO".equalsIgnoreCase(cod) && !"VENCIDO".equalsIgnoreCase(cod)) {
            throw new IllegalStateException("Solo se pueden cerrar programas que se encuentren en estado Activo, Completado o Vencido.");
        }


        p.setEstadoPrograma(obtenerEstado("CERRADO"));
        p.setFechaCierrePrograma(now);
        p.setFechaModPrograma(now);
        Programa guardado = programaRepository.save(p);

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

        String estadoCod = p.getEstadoPrograma() != null ? p.getEstadoPrograma().getCodigoEstadoPrograma() : "";
        if (!"BORRADOR".equalsIgnoreCase(estadoCod)) {
            throw new IllegalStateException("Solo se pueden eliminar programas en estado Borrador. Los programas cerrados deben ser archivados.");
        }

        LocalDateTime now = LocalDateTime.now();
        p.setFechaBajaPrograma(now);
        p.setFechaModPrograma(now);
        programaRepository.save(p);
        log.info("Programa #{} dado de baja lógicamente por {}", id, currentUser.getUsername());
    }

    @Transactional
    public ProgramaResponseDTO archivarPrograma(Long id, Authentication authentication) {
        Programa p = programaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + id));

        AppUser currentUser = getCurrentUser(authentication);

        boolean isManagement = isUserAdmin(currentUser) || isUserCoordinator(currentUser) || isUserAuthorizedToChangeCoordinator(currentUser);
        boolean isEmployee = currentUser.getRoles() != null && currentUser.getRoles().stream()
                .anyMatch(r -> "ROLE_USER".equalsIgnoreCase(r.getName()) || "USER".equalsIgnoreCase(r.getName())
                        || "ROLE_EMPLEADO".equalsIgnoreCase(r.getName()) || "EMPLEADO".equalsIgnoreCase(r.getName()));

        Optional<Capacitado> capacitadoOpt = capacitadoRepository.findByUsuario(currentUser)
                .or(() -> capacitadoRepository.findByUsuarioId(currentUser.getId()))
                .or(() -> {
                    if (currentUser.getEmail() != null && !currentUser.getEmail().isBlank()) {
                        return capacitadoRepository.findByEmailCapacitado(currentUser.getEmail());
                    }
                    return Optional.empty();
                });

        Optional<CapacitadoPrograma> cpOpt = capacitadoOpt.flatMap(c ->
                capacitadoProgramaRepository.findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(id, c.getIdCapacitado())
        );

        String cod = p.getEstadoPrograma() != null ? p.getEstadoPrograma().getCodigoEstadoPrograma() : "";
        boolean isProgramClosed = "CERRADO".equalsIgnoreCase(cod) || "ARCHIVADO".equalsIgnoreCase(cod);

        if (!isManagement || isEmployee || cpOpt.isPresent()) {
            // Flujo de Empleado / Mi Entrenamiento: solo puede archivar si completó el programa
            if (cpOpt.isPresent()) {
                CapacitadoPrograma cp = cpOpt.get();
                boolean isCompleted = cp.getEstadoCapacitadoPrograma() != null
                        && "COMPLETADO".equalsIgnoreCase(cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP());
                if (!isCompleted) {
                    throw new IllegalStateException("Solo se pueden archivar programas que hayas completado.");
                }
            } else if (!isProgramClosed) {
                throw new IllegalStateException("Solo se pueden archivar programas que hayas completado o que se encuentren en estado Cerrado.");
            }
        } else {
            // Flujo de Administrador / Empresa / Coordinador en gestión global de programas: requiere programa cerrado
            if (!isProgramClosed) {
                throw new IllegalStateException("Solo se pueden archivar programas que se encuentren en estado Cerrado.");
            }
            if ("ARCHIVADO".equalsIgnoreCase(cod)) {
                p.setEstadoPrograma(obtenerEstado("CERRADO"));
                p.setFechaModPrograma(LocalDateTime.now());
                p = programaRepository.save(p);
            }
        }

        if (!usuarioProgramaArchivadoRepository.existsByUsuarioIdAndProgramaIdPrograma(currentUser.getId(), p.getIdPrograma())) {
            UsuarioProgramaArchivado upa = UsuarioProgramaArchivado.builder()
                    .usuario(currentUser)
                    .programa(p)
                    .fechaArchivado(LocalDateTime.now())
                    .build();
            usuarioProgramaArchivadoRepository.save(upa);
        }

        log.info("Programa #{} archivado exitosamente para el usuario {}", id, currentUser.getUsername());
        return mapToResponseDTO(p);
    }

    @Transactional
    public ProgramaResponseDTO desarchivarPrograma(Long id, Authentication authentication) {
        Programa p = programaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + id));

        AppUser currentUser = getCurrentUser(authentication);

        usuarioProgramaArchivadoRepository.deleteByUsuarioIdAndProgramaIdPrograma(currentUser.getId(), p.getIdPrograma());
        log.info("Programa #{} desarchivado exitosamente para el usuario {}", id, currentUser.getUsername());
        return mapToResponseDTO(p);
    }

    @Transactional
    public ProgramaResponseDTO extenderPlazo(Long id, ProgramaFechasDTO dto, Authentication authentication) {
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
                throw new SecurityException("No tiene permisos para modificar los plazos de este programa.");
            }
        }

        String cod = p.getEstadoPrograma() != null ? p.getEstadoPrograma().getCodigoEstadoPrograma() : "";
        if ("CERRADO".equalsIgnoreCase(cod) || "ARCHIVADO".equalsIgnoreCase(cod)) {
            throw new IllegalStateException("No se puede extender el plazo de un programa cerrado o archivado.");
        }

        if (dto == null || dto.getFechaFinEstimadaPrograma() == null) {
            throw new IllegalArgumentException("La fecha de finalización estimada es obligatoria para extender el plazo.");
        }

        LocalDate fechaInicio = dto.getFechaInicioPrograma() != null ? dto.getFechaInicioPrograma() : p.getFechaInicioPrograma();
        if (fechaInicio != null && dto.getFechaFinEstimadaPrograma().isBefore(fechaInicio)) {
            throw new IllegalArgumentException("La fecha de finalización no puede ser anterior a la fecha de inicio.");
        }

        if (dto.getFechaInicioPrograma() != null) {
            p.setFechaInicioPrograma(dto.getFechaInicioPrograma());
        }
        p.setFechaFinEstimadaPrograma(dto.getFechaFinEstimadaPrograma());
        p.setFechaModPrograma(LocalDateTime.now());

        Programa guardado = programaRepository.save(p);
        log.info("Plazo del programa #{} extendido exitosamente hasta {} por usuario {}", id, dto.getFechaFinEstimadaPrograma(), currentUser.getUsername());
        return mapToResponseDTO(guardado);
    }



    // =========================================================================
    // 7. CLONAR PROGRAMA (F3-RF08, HU-080)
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
                .rendicionSecuencial(origen.getRendicionSecuencial() != null ? origen.getRendicionSecuencial() : true)
                .permitirReintentarAprobados(origen.getPermitirReintentarAprobados() != null ? origen.getPermitirReintentarAprobados() : true)
                .politicaRevision(origen.getPoliticaRevision())
                .build();

        Programa clonGuardado = programaRepository.save(clon);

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
                        .politicaRevision(peOrigen.getPoliticaRevision() != null ? peOrigen.getPoliticaRevision() : "AL_FINALIZAR_INTENTOS")
                        .preguntasSecuenciales(peOrigen.getPreguntasSecuenciales() != null ? peOrigen.getPreguntasSecuenciales() : false)
                        .fechaAltaPE(now)
                        .build();
                programaExamenRepository.save(peClon);
            }
        }

        if (isUserCoordinator(currentUser)) {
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
    // 8. COORDINADORES Y CATÁLOGO
    // =========================================================================

    @Transactional
    public List<CoordinadorDisponibleDTO> obtenerCoordinadoresDisponibles(Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        boolean isCoordinator = isUserCoordinator(currentUser);

        if (isCoordinator) {
            Coordinador coord = obtenerOCrearCoordinadorParaUsuario(currentUser);
            if (coord != null) {
                String nom = coord.getNombreCoordinador() != null ? coord.getNombreCoordinador().trim() : "";
                if (nom.toLowerCase().endsWith(" coordinador")) {
                    nom = nom.substring(0, nom.length() - 12).trim();
                }
                if ("Coordinador".equalsIgnoreCase(nom)) nom = "";
                String ape = (coord.getApellidoCoordinador() != null && !"Coordinador".equalsIgnoreCase(coord.getApellidoCoordinador().trim()))
                        ? coord.getApellidoCoordinador().trim() : "";
                return Collections.singletonList(CoordinadorDisponibleDTO.builder()
                        .id(coord.getIdCoordinador())
                        .nombre(nom)
                        .apellido(ape)
                        .email(coord.getEmailCoordinador())
                        .username(currentUser.getUsername())
                        .build());
            }
        }

        final Long currentEmpresaId = currentUser.getEmpresa() != null ? currentUser.getEmpresa().getIdEmpresa() : null;
        if (currentEmpresaId != null) {
            List<AppUser> companyUsers = userRepository.findByEmpresaIdEmpresa(currentEmpresaId);
            for (AppUser u : companyUsers) {
                if (u.getFechaHoraBaja() == null && isUserCoordinator(u)) {
                    obtenerOCrearCoordinadorParaUsuario(u);
                }
            }
        }

        List<Coordinador> coordinadoresValidos = coordinadorRepository.findByFechaBajaCoordinadorIsNull().stream()
                .filter(c -> c.getUsuario() != null && isUserCoordinator(c.getUsuario()))
                .filter(c -> currentEmpresaId == null || (c.getEmpresa() != null && currentEmpresaId.equals(c.getEmpresa().getIdEmpresa())))
                .collect(Collectors.toList());

        return coordinadoresValidos.stream()
                .map(c -> {
                    String nom = c.getNombreCoordinador() != null ? c.getNombreCoordinador().trim() : "";
                    if (nom.toLowerCase().endsWith(" coordinador")) {
                        nom = nom.substring(0, nom.length() - 12).trim();
                    }
                    if ("Coordinador".equalsIgnoreCase(nom)) nom = "";
                    String ape = (c.getApellidoCoordinador() != null && !"Coordinador".equalsIgnoreCase(c.getApellidoCoordinador().trim()))
                            ? c.getApellidoCoordinador().trim() : "";
                    return CoordinadorDisponibleDTO.builder()
                            .id(c.getIdCoordinador())
                            .nombre(nom)
                            .apellido(ape)
                            .email(c.getEmailCoordinador())
                            .username(c.getUsuario() != null ? c.getUsuario().getUsername() : null)
                            .build();
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CatalogoContenidoResponseDTO obtenerCatalogoContenido(Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        boolean isAdmin = isUserAdmin(currentUser);

        List<Capacitacion> rawSims = capacitacionRepository.findByFechaBajaCapacitacionIsNull();

        // Filtrar simulaciones por empresa si no es admin
        if (!isAdmin && currentUser != null && currentUser.getEmpresa() != null) {
            Long userEmpresaId = currentUser.getEmpresa().getIdEmpresa();
            List<CapacitacionEmpresa> capEmps = capacitacionEmpresaRepository.findByEmpresaIdEmpresaAndFechaBajaCEIsNull(userEmpresaId);

            Set<Long> allowedCapIds = capEmps.stream()
                    .map(ce -> ce.getCapacitacion().getIdCapacitacion())
                    .collect(Collectors.toSet());

            Set<String> allowedCodes = capEmps.stream()
                    .map(ce -> ce.getCapacitacion().getCodCapacitacion())
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .map(String::toUpperCase)
                    .collect(Collectors.toSet());

            Set<String> allowedNames = capEmps.stream()
                    .map(ce -> ce.getCapacitacion().getNombreCapacitacion())
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .map(String::toLowerCase)
                    .collect(Collectors.toSet());

            rawSims = rawSims.stream()
                    .filter(c -> allowedCapIds.contains(c.getIdCapacitacion())
                            || (c.getCodCapacitacion() != null && allowedCodes.contains(c.getCodCapacitacion().trim().toUpperCase()))
                            || allowedNames.contains(c.getNombreCapacitacion().trim().toLowerCase()))
                    .collect(Collectors.toList());
        }

        Map<String, Capacitacion> latestMap = new LinkedHashMap<>();
        for (Capacitacion c : rawSims) {
            String key = (c.getCodCapacitacion() != null && !c.getCodCapacitacion().trim().isEmpty())
                    ? c.getCodCapacitacion().trim().toUpperCase()
                    : c.getNombreCapacitacion().trim().toLowerCase();

            Capacitacion existing = latestMap.get(key);
            if (existing == null) {
                latestMap.put(key, c);
            } else {
                int vExisting = existing.getVersionActualCapacitacion() != null ? existing.getVersionActualCapacitacion() : 1;
                int vCurrent = c.getVersionActualCapacitacion() != null ? c.getVersionActualCapacitacion() : 1;
                if (vCurrent > vExisting || (vCurrent == vExisting && c.getIdCapacitacion() > existing.getIdCapacitacion())) {
                    latestMap.put(key, c);
                }
            }
        }

        List<Capacitacion> sims = new ArrayList<>(latestMap.values());
        List<Examen> exams = examenRepository.findByFechaBajaExamenIsNullOrderByNombreExamenAsc().stream()
                .filter(e -> e.getActivoExamen() == null || Boolean.TRUE.equals(e.getActivoExamen()))
                .collect(Collectors.toList());

        // Filtrar exámenes por empresa si no es admin
        if (!isAdmin && currentUser != null && currentUser.getEmpresa() != null) {
            Long userEmpresaId = currentUser.getEmpresa().getIdEmpresa();
            exams = exams.stream()
                    .filter(e -> e.getEmpresa() == null || e.getEmpresa().getIdEmpresa().equals(userEmpresaId))
                    .collect(Collectors.toList());
        }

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
                        .category(e.getCategoriaExamen())
                        .questions(e.getExamenPreguntas() != null ? e.getExamenPreguntas().size() : 0)
                        .build())
                .collect(Collectors.toList());

        return CatalogoContenidoResponseDTO.builder()
                .simulations(simItems)
                .exams(examItems)
                .build();
    }

    // =========================================================================
    // DELEGATE METHODS (BACKWARD COMPATIBILITY)
    // =========================================================================

    public CapacitadoPrograma evaluarYActualizarProgresoPrograma(Long idPrograma, Long idCapacitado) {
        return progresoProgramaService.evaluarYActualizarProgresoPrograma(idPrograma, idCapacitado);
    }

    public List<EmpleadoProgresoDTO> obtenerProgresoPrograma(Long id, Authentication authentication) {
        return progresoProgramaService.obtenerProgresoPrograma(id, authentication);
    }

    public EmpleadoDashboardDTO obtenerDashboardEmpleado(Authentication authentication) {
        return progresoProgramaService.obtenerDashboardEmpleado(authentication);
    }

    public EmpleadoProgramaDetalleDTO obtenerDetalleProgramaEmpleado(Long id, Authentication authentication) {
        return progresoProgramaService.obtenerDetalleProgramaEmpleado(id, authentication);
    }

    public List<EmpleadoAsignacionDTO> obtenerEmpleadosParaAsignacion(Long programaId, Authentication authentication) {
        return capacitadoProgramaService.obtenerEmpleadosParaAsignacion(programaId, authentication);
    }

    public AsignacionProgramaResponseDTO asignarEmpleadosIndividual(Long programaId, AsignarProgramaRequestDTO request, Authentication authentication) {
        return capacitadoProgramaService.asignarEmpleadosIndividual(programaId, request, authentication);
    }

    public AsignacionProgramaResponseDTO asignarEmpleadosMasivo(Long programaId, Authentication authentication) {
        return capacitadoProgramaService.asignarEmpleadosMasivo(programaId, authentication);
    }

    public AsignacionProgramaResponseDTO revocarAsignacionEmpleado(Long programaId, Long capacitadoId, Authentication authentication) {
        return capacitadoProgramaService.revocarAsignacionEmpleado(programaId, capacitadoId, authentication);
    }

    public AsignacionProgramaResponseDTO habilitarIntentosAdicionales(Long idPrograma, Long idCapacitado, Authentication authentication) {
        return capacitadoProgramaService.habilitarIntentosAdicionales(idPrograma, idCapacitado, authentication);
    }

    public AsignacionProgramaResponseDTO habilitarIntentosAdicionales(
            Long idPrograma, Long idCapacitado,
            Long idExamen, Long idCapacitacion,
            Long programaExamenId, Long programaCapacitacionId,
            Authentication authentication) {
        return capacitadoProgramaService.habilitarIntentosAdicionales(
                idPrograma, idCapacitado, idExamen, idCapacitacion, programaExamenId, programaCapacitacionId, authentication);
    }

    public List<EmpleadoCertificadoDTO> obtenerMisCertificados(Authentication authentication) {
        return certificadoService.obtenerMisCertificados(authentication);
    }

    public byte[] generarMiCertificadoPDF(Long programaId, Authentication authentication) {
        return certificadoService.generarMiCertificadoPDF(programaId, authentication);
    }

    public byte[] generarCertificadoPDF(Long programaId, Long capacitadoId, Authentication authentication) {
        return certificadoService.generarCertificadoPDF(programaId, capacitadoId, authentication);
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================

    private void validarDatosBasicos(ProgramaCreateRequestDTO dto, Long idProgramaExistente) {
        if (dto.getNombrePrograma() == null || dto.getNombrePrograma().trim().isBlank()) {
            throw new IllegalArgumentException("El nombre del programa es obligatorio.");
        }

        String nombreTrim = dto.getNombrePrograma().trim();
        Optional<Programa> dup = programaRepository.findByNombreProgramaIgnoreCaseAndFechaBajaProgramaIsNull(nombreTrim);
        if (dup.isPresent() && (idProgramaExistente == null || !dup.get().getIdPrograma().equals(idProgramaExistente))) {
            throw new IllegalArgumentException("Ya existe un programa activo o en borrador con el nombre: " + nombreTrim);
        }

        if (dto.getFechaInicioPrograma() != null && dto.getFechaFinEstimadaPrograma() != null) {
            if (dto.getFechaFinEstimadaPrograma().isBefore(dto.getFechaInicioPrograma())) {
                throw new IllegalArgumentException("La fecha de finalización estimada no puede ser anterior a la fecha de inicio.");
            }
        }
    }

    private void validarRequisitosActivacion(List<ProgramaItemContenidoDTO> items, List<Long> coordIds, AppUser currentUser) {
        if (items == null || items.isEmpty()) {
            throw new IllegalStateException("Para activar un programa, debe incluir al menos un módulo de contenido (simulación o examen).");
        }

        boolean hasCoordinator = (coordIds != null && !coordIds.isEmpty()) || isUserCoordinator(currentUser);
        if (!hasCoordinator) {
            throw new IllegalStateException("Para activar un programa, debe asignar al menos un coordinador responsable.");
        }
    }

    private void guardarContenidos(Programa programa, List<ProgramaItemContenidoDTO> items, AppUser user, LocalDateTime now) {
        if (items == null || items.isEmpty()) return;

        for (int i = 0; i < items.size(); i++) {
            ProgramaItemContenidoDTO item = items.get(i);
            int orden = item.getOrden() != null ? item.getOrden() : (i + 1);

            if ("simulation".equalsIgnoreCase(item.getTipo())) {
                Capacitacion cap = capacitacionRepository.findById(item.getId())
                        .orElseThrow(() -> new IllegalArgumentException("Simulación no encontrada con ID: " + item.getId()));

                boolean esOblig = item.getEsObligatorio() != null ? item.getEsObligatorio() : true;
                ProgramaCapacitacion pc = ProgramaCapacitacion.builder()
                        .programa(programa)
                        .capacitacion(cap)
                        .ordenPC(orden)
                        .maxIntentosPC(item.getMaxIntentos() != null ? item.getMaxIntentos() : 3)
                        .obligatoriaPC(esOblig)
                        .ponderacionCapacitacion(esOblig ? (item.getPonderacion() != null ? item.getPonderacion() : 100.0f) : 0.0f)
                        .umbralCapacitacion(item.getNotaMinima() != null ? item.getNotaMinima() : (cap.getUmbralAprobacionCapacitacion() != null ? cap.getUmbralAprobacionCapacitacion() : 75.0f))
                        .fechaAltaPC(now)
                        .usuarioAltaPC(user)
                        .build();

                ProgramaCapacitacion pcGuardado = programaCapacitacionRepository.save(pc);
                programa.getProgramaCapacitaciones().add(pcGuardado);

                if (item.getObjetivos() != null && !item.getObjetivos().isEmpty()) {
                    for (ObjetivoReconfiguradoDTO objDTO : item.getObjetivos()) {
                        ObjetivosCapacitacion oc = null;
                        if (objDTO.getIdObjetivo() != null) {
                            oc = objetivosCapacitacionRepository.findById(objDTO.getIdObjetivo()).orElse(null);
                        }
                        if (oc != null) {
                            ObjetivosCapacitacionPrograma ocp = ObjetivosCapacitacionPrograma.builder()
                                     .programaCapacitacion(pcGuardado)
                                     .objetivosCapacitacion(oc)
                                     .pesoObjetivoCapacitacionPrograma(objDTO.getPeso() != null ? objDTO.getPeso() : (oc.getPesoObjetivoDefault() != null ? oc.getPesoObjetivoDefault() : 0.0f))
                                     .esObligatorio(objDTO.getEsObligatorio() != null ? objDTO.getEsObligatorio() : true)
                                     .fechaAltaOCP(now)
                                     .build();
                            objetivosCapacitacionProgramaRepository.save(ocp);
                        }
                    }
                } else if (cap.getCapacitacionObjetivos() != null && !cap.getCapacitacionObjetivos().isEmpty()) {
                    for (CapacitacionObjetivos co : cap.getCapacitacionObjetivos()) {
                        if (co.getFechaBajaCapacitacionO() == null && co.getObjetivoscapacitacion() != null) {
                            ObjetivosCapacitacion oc = co.getObjetivoscapacitacion();
                            ObjetivosCapacitacionPrograma ocp = ObjetivosCapacitacionPrograma.builder()
                                    .programaCapacitacion(pcGuardado)
                                    .objetivosCapacitacion(oc)
                                    .pesoObjetivoCapacitacionPrograma(oc.getPesoObjetivoDefault() != null ? oc.getPesoObjetivoDefault() : 0.0f)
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

                boolean esOblig = item.getEsObligatorio() != null ? item.getEsObligatorio() : true;
                String politica = (programa.getPoliticaRevision() != null && !programa.getPoliticaRevision().isBlank())
                        ? programa.getPoliticaRevision()
                        : ((item.getPoliticaRevision() != null && !item.getPoliticaRevision().isBlank()) ? item.getPoliticaRevision() : "AL_FINALIZAR_INTENTOS");
                ProgramaExamen pe = ProgramaExamen.builder()
                        .programa(programa)
                        .examen(ex)
                        .ordenProgramaExamen(orden)
                        .maxIntentosProgramaExamen(item.getMaxIntentos() != null ? item.getMaxIntentos() : 3)
                        .notaMinimaProgramaExamen(item.getNotaMinima() != null ? item.getNotaMinima() : 75.0f)
                        .obligatorioProgramaExamen(esOblig)
                        .ponderacionExamen(esOblig ? (item.getPonderacion() != null ? item.getPonderacion() : 100.0f) : 0.0f)
                        .politicaRevision(politica)
                        .preguntasSecuenciales(item.getPreguntasSecuenciales() != null ? item.getPreguntasSecuenciales() : false)
                        .fechaAltaPE(now)
                        .build();

                ProgramaExamen peGuardado = programaExamenRepository.save(pe);
                programa.getProgramaExamenes().add(peGuardado);
            }
        }
    }

    private void guardarCoordinadores(Programa programa, List<Long> coordIds, AppUser user, LocalDateTime now, Set<Long> coordIdsANotificar) {
        if (coordIds != null && !coordIds.isEmpty()) {
            for (Long cId : coordIds) {
                Coordinador coord = coordinadorRepository.findById(cId).orElse(null);
                if (coord != null && coord.getFechaBajaCoordinador() == null) {
                    CoordinadorPrograma cp = CoordinadorPrograma.builder()
                            .programa(programa)
                            .coordinador(coord)
                            .fechaInicioCP(now)
                            .asignadoPor(user)
                            .build();
                    coordinadorProgramaRepository.save(cp);
                    if (coordIdsANotificar != null && coordIdsANotificar.contains(cId)) {
                        notificarCoordinadorAsignado(coord, programa);
                    }
                }
            }
        } else if (isUserCoordinator(user)) {
            Coordinador coord = obtenerOCrearCoordinadorParaUsuario(user);
            if (coord != null) {
                CoordinadorPrograma cp = CoordinadorPrograma.builder()
                        .programa(programa)
                        .coordinador(coord)
                        .fechaInicioCP(now)
                        .asignadoPor(user)
                        .build();
                coordinadorProgramaRepository.save(cp);
                if (coordIdsANotificar != null && (coordIdsANotificar.contains(coord.getIdCoordinador()) || coordIdsANotificar.contains(-1L))) {
                    notificarCoordinadorAsignado(coord, programa);
                }
            }
        }
    }

    private void notificarCoordinadorAsignado(Coordinador coord, Programa programa) {
        if (coord == null || programa == null) return;
        try {
            String coordEmail = null;
            if (coord.getUsuario() != null && coord.getUsuario().getEmail() != null && !coord.getUsuario().getEmail().isBlank()) {
                coordEmail = coord.getUsuario().getEmail().trim();
            } else if (coord.getEmailCoordinador() != null && !coord.getEmailCoordinador().isBlank()) {
                coordEmail = coord.getEmailCoordinador().trim();
            }

            log.info("Notificando por correo al coordinador ID={}, nombre={}, email={} para el programa #{} '{}'",
                    coord.getIdCoordinador(), coord.getNombreCoordinador(), coordEmail, programa.getIdPrograma(), programa.getNombrePrograma());

            if (coordEmail != null && !coordEmail.isBlank()) {
                String nomCoord = coord.getNombreCoordinador() != null ? coord.getNombreCoordinador().trim() : "Coordinador";
                String progName = programa.getNombrePrograma();
                String inicio = programa.getFechaInicioPrograma() != null ? programa.getFechaInicioPrograma().format(DATE_FORMATTER) : "Inmediata";
                String fin = programa.getFechaFinEstimadaPrograma() != null ? programa.getFechaFinEstimadaPrograma().format(DATE_FORMATTER) : "Sin fecha límite";

                String empNombre = programa.getEmpresa() != null ? programa.getEmpresa().getRazonSocialEmpresa() : "SafeMining VR";
                Map<String, String> vars = Map.of(
                        "nombreCoordinador", nomCoord,
                        "nombrePrograma", progName,
                        "descripcionPrograma", programa.getDescripcionPrograma() != null ? programa.getDescripcionPrograma() : "",
                        "empresa", empNombre,
                        "fechaInicio", inicio,
                        "fechaFin", fin,
                        "fechaLimite", fin
                );
                emailService.sendTemplatedEmail(org.example.enums.TipoCorreo.ASIGNACION_COORDINADOR, programa.getEmpresa(), coordEmail, vars);
                log.info("Correo de asignación enviado exitosamente a {} ({}) para programa {}", nomCoord, coordEmail, progName);
            } else {
                log.warn("El coordinador ID={} ({}) no posee dirección de email configurada.", coord.getIdCoordinador(), coord.getNombreCoordinador());
            }
        } catch (Exception e) {
            log.error("Error al enviar email de asignación al coordinador {}: {}", coord.getIdCoordinador(), e.getMessage(), e);
        }
    }

    private void limpiarContenidos(Programa programa, LocalDateTime now) {
        for (ProgramaCapacitacion pc : programa.getProgramaCapacitaciones()) {
            if (pc.getFechaBajaPC() == null) {
                pc.setFechaBajaPC(now);
                programaCapacitacionRepository.save(pc);
            }
        }
        for (ProgramaExamen pe : programa.getProgramaExamenes()) {
            if (pe.getFechaBajaPE() == null) {
                pe.setFechaBajaPE(now);
                programaExamenRepository.save(pe);
            }
        }
    }

    private void limpiarCoordinadores(Programa programa, LocalDateTime now) {
        for (CoordinadorPrograma cp : programa.getCoordinadorProgramas()) {
            if (cp.getFechaBajaCP() == null) {
                cp.setFechaBajaCP(now);
                coordinadorProgramaRepository.save(cp);
            }
        }
    }

    private Coordinador obtenerOCrearCoordinadorParaUsuario(AppUser user) {
        if (user == null) return null;
        return coordinadorRepository.findByUsuarioId(user.getId())
                .or(() -> coordinadorRepository.findByUsuarioUsername(user.getUsername()))
                .orElseGet(() -> {
                    String nombre = user.getUsername();
                    String email = user.getEmail() != null ? user.getEmail() : user.getUsername() + "@empresa.com";
                    Coordinador nuevo = Coordinador.builder()
                            .nombreCoordinador(nombre)
                            .apellidoCoordinador("")
                            .emailCoordinador(email)
                            .fechaAltaCoordinador(LocalDateTime.now())
                            .usuario(user)
                            .empresa(user.getEmpresa())
                            .build();
                    return coordinadorRepository.save(nuevo);
                });
    }

    @Transactional
    public Map<String, Object> habilitarRevisionExamenEmpleado(Long idPrograma, Long idCapacitado, boolean habilitar, Long idExamen, Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        Programa p = programaRepository.findById(idPrograma)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + idPrograma));

        if (currentUser.getEmpresa() != null && p.getEmpresa() != null && !currentUser.getEmpresa().getIdEmpresa().equals(p.getEmpresa().getIdEmpresa())) {
            throw new IllegalArgumentException("No tienes permisos para modificar este programa.");
        }

        // Actualizar asignación del capacitado para persistir estado aún si no tiene intentos todavía
        capacitadoProgramaRepository.findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(idPrograma, idCapacitado)
                .ifPresent(cp -> {
                    cp.setRevisionHabilitada(habilitar);
                    capacitadoProgramaRepository.save(cp);
                });

        List<IntentoExamenCapacitado> intentos = intentoExamenCapacitadoRepository
                .findByProgramaExamenProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaIECIsNull(idPrograma, idCapacitado);

        int updated = 0;
        for (IntentoExamenCapacitado intento : intentos) {
            if (idExamen == null || (intento.getExamen() != null && intento.getExamen().getIdExamen().equals(idExamen))) {
                intento.setRevisionHabilitada(habilitar);
                intentoExamenCapacitadoRepository.save(intento);
                updated++;
            }
        }

        return Map.of(
                "success", true,
                "habilitado", habilitar,
                "intentosActualizados", updated,
                "message", habilitar
                        ? "Revisión de examen habilitada exitosamente."
                        : "Revisión de examen deshabilitada exitosamente."
        );
    }

    @Transactional
    public Map<String, Object> habilitarRevisionExamenTodos(Long idPrograma, boolean habilitar, Long idExamen, Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        Programa p = programaRepository.findById(idPrograma)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + idPrograma));

        if (currentUser.getEmpresa() != null && p.getEmpresa() != null && !currentUser.getEmpresa().getIdEmpresa().equals(p.getEmpresa().getIdEmpresa())) {
            throw new IllegalArgumentException("No tienes permisos para modificar este programa.");
        }

        // Actualizar asignaciones de todos los participantes del programa
        List<CapacitadoPrograma> asignaciones = capacitadoProgramaRepository.findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(idPrograma);
        for (CapacitadoPrograma cp : asignaciones) {
            cp.setRevisionHabilitada(habilitar);
            capacitadoProgramaRepository.save(cp);
        }

        List<IntentoExamenCapacitado> intentos = intentoExamenCapacitadoRepository
                .findByProgramaExamenProgramaIdProgramaAndFechaBajaIECIsNull(idPrograma);

        int updated = 0;
        for (IntentoExamenCapacitado intento : intentos) {
            if (idExamen == null || (intento.getExamen() != null && intento.getExamen().getIdExamen().equals(idExamen))) {
                intento.setRevisionHabilitada(habilitar);
                intentoExamenCapacitadoRepository.save(intento);
                updated++;
            }
        }

        return Map.of(
                "success", true,
                "habilitado", habilitar,
                "intentosActualizados", updated,
                "message", habilitar
                        ? "Revisión de examen habilitada exitosamente para todos los participantes."
                        : "Revisión de examen deshabilitada exitosamente para todos los participantes."
        );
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
        if (user == null || user.getRoles() == null) return false;
        return user.getRoles().stream()
                .anyMatch(r -> "ROLE_COORDINATOR".equalsIgnoreCase(r.getName()) || "COORDINATOR".equalsIgnoreCase(r.getName()));
    }

    private boolean isUserAdmin(AppUser user) {
        if (user == null || user.getRoles() == null) return false;
        return user.getRoles().stream()
                .anyMatch(r -> "ROLE_ADMIN".equalsIgnoreCase(r.getName()) || "ADMIN".equalsIgnoreCase(r.getName()));
    }

    private boolean isUserAuthorizedToChangeCoordinator(AppUser user) {
        if (user == null || user.getRoles() == null) return false;
        return user.getRoles().stream()
                .anyMatch(r -> "ROLE_COMPANY".equalsIgnoreCase(r.getName())
                        || "COMPANY".equalsIgnoreCase(r.getName())
                        || "ROLE_ADMIN".equalsIgnoreCase(r.getName())
                        || "ADMIN".equalsIgnoreCase(r.getName())
                        || "ROLE_SYSADMIN".equalsIgnoreCase(r.getName())
                        || "SYSADMIN".equalsIgnoreCase(r.getName()));
    }
}
