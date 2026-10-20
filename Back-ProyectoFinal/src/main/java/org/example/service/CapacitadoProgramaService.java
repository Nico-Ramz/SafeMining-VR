package org.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.*;
import org.example.entity.*;
import org.example.repository.*;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.example.security.service.EmailService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CapacitadoProgramaService {

    private final ProgramaRepository programaRepository;
    private final CapacitadoProgramaRepository capacitadoProgramaRepository;
    private final EstadoCapacitadoProgramaRepository estadoCapacitadoProgramaRepository;
    private final EstadoProgramaRepository estadoProgramaRepository;
    private final CapacitadoRepository capacitadoRepository;
    private final UserRepository userRepository;
    private final NotificacionesRepository notificacionesRepository;
    private final ProgramaCapacitacionRepository programaCapacitacionRepository;
    private final ProgramaExamenRepository programaExamenRepository;
    private final IntentoCapacitacionCapacitadoRepository intentoCapacitacionCapacitadoRepository;
    private final IntentoExamenCapacitadoRepository intentoExamenCapacitadoRepository;
    private final ProgresoProgramaService progresoProgramaService;
    private final EmailService emailService;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMM, yyyy", Locale.forLanguageTag("es-ES"));

    // =========================================================================
    // 1. OBTENER EMPLEADOS DISPONIBLES PARA ASIGNACIÓN (HU-100)
    // =========================================================================

    @Transactional
    public List<EmpleadoAsignacionDTO> obtenerEmpleadosParaAsignacion(Long programaId, Authentication authentication) {
        Programa p = programaRepository.findById(programaId)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + programaId));

        if (p.getFechaBajaPrograma() != null) {
            throw new IllegalArgumentException("El programa ha sido dado de baja.");
        }

        Empresa emp = p.getEmpresa();
        if (emp == null && authentication != null) {
            try {
                AppUser curr = getCurrentUser(authentication);
                if (curr != null) emp = curr.getEmpresa();
            } catch (Exception ignored) {}
        }
        if (emp != null) {
            sincronizarCapacitadosDeEmpresa(emp);
        }

        List<CapacitadoPrograma> asignacionesActivas = capacitadoProgramaRepository
                .findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(programaId);

        Set<Long> asignadosIds = asignacionesActivas.stream()
                .filter(cp -> cp.getCapacitado() != null)
                .map(cp -> cp.getCapacitado().getIdCapacitado())
                .collect(Collectors.toSet());

        final Long targetEmpresaId = emp != null ? emp.getIdEmpresa() : null;

        List<Capacitado> capacitados = capacitadoRepository.findByFechaBajaCapacitadoIsNull();
        capacitados = capacitados.stream()
                .filter(c -> c.getUsuario() != null && hasUserRole(c.getUsuario()))
                .filter(c -> targetEmpresaId == null || (c.getEmpresa() != null && targetEmpresaId.equals(c.getEmpresa().getIdEmpresa())))
                .collect(Collectors.toList());

        return capacitados.stream()
                .map(c -> {
                    String nom = c.getNombreCapacitado() != null ? c.getNombreCapacitado().trim() : "";
                    if (nom.toLowerCase().endsWith(" empleado")) nom = nom.substring(0, nom.length() - 9).trim();
                    if ("Empleado".equalsIgnoreCase(nom)) nom = "";
                    String ape = (c.getApellidoCapacitado() != null && !c.getApellidoCapacitado().isBlank() && !"Empleado".equalsIgnoreCase(c.getApellidoCapacitado().trim()))
                            ? c.getApellidoCapacitado().trim() : "";
                    String nombreComp = (nom + (ape.isEmpty() ? "" : " " + ape)).trim();
                    if (nombreComp.isEmpty() && c.getUsuario() != null) {
                        nombreComp = c.getUsuario().getUsername();
                    }
                    String email = c.getEmailCapacitado() != null && !c.getEmailCapacitado().isBlank()
                            ? c.getEmailCapacitado()
                            : (c.getUsuario() != null ? c.getUsuario().getEmail() : "");
                    String rol = "Empleado";
                    if (c.getUsuario() != null && c.getUsuario().getRoles() != null && !c.getUsuario().getRoles().isEmpty()) {
                        rol = c.getUsuario().getRoles().stream()
                                .map(r -> r.getName().replace("ROLE_", ""))
                                .collect(Collectors.joining(", "));
                    }

                    return EmpleadoAsignacionDTO.builder()
                            .idEmpleado(c.getIdCapacitado())
                            .nombre(nom)
                            .apellido(ape)
                            .nombreCompleto(nombreComp)
                            .email(email)
                            .rol(rol)
                            .yaAsignado(asignadosIds.contains(c.getIdCapacitado()))
                            .build();
                })
                .sorted(Comparator.comparing(EmpleadoAsignacionDTO::getNombreCompleto, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    // =========================================================================
    // 2. ASIGNAR EMPLEADOS INDIVIDUAL (HU-100)
    // =========================================================================

    @Transactional
    public AsignacionProgramaResponseDTO asignarEmpleadosIndividual(
            Long programaId,
            AsignarProgramaRequestDTO request,
            Authentication authentication
    ) {
        if (request == null || request.getEmpleadoIds() == null || request.getEmpleadoIds().isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar al menos un empleado para asignar.");
        }

        Programa programa = programaRepository.findById(programaId)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + programaId));

        if (programa.getFechaBajaPrograma() != null) {
            throw new IllegalArgumentException("No se pueden asignar empleados a un programa que ha sido dado de baja.");
        }

        String estadoCodigo = programa.getEstadoPrograma() != null ? programa.getEstadoPrograma().getCodigoEstadoPrograma() : "";
        if ("CERRADO".equalsIgnoreCase(estadoCodigo)) {
            throw new IllegalStateException("No se pueden asignar empleados a un programa en estado CERRADO.");
        }

        AppUser currentUser = getCurrentUser(authentication);
        LocalDateTime now = LocalDateTime.now();

        List<CapacitadoPrograma> activas = capacitadoProgramaRepository
                .findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(programaId);
        Set<Long> yaAsignadosIds = activas.stream()
                .filter(cp -> cp.getCapacitado() != null)
                .map(cp -> cp.getCapacitado().getIdCapacitado())
                .collect(Collectors.toSet());

        EstadoCapacitadoPrograma estadoPendiente = getOrCreateEstadoCapacitadoPrograma("PENDIENTE", "Pendiente");

        List<Long> asignados = new ArrayList<>();
        List<Long> omitidos = new ArrayList<>();
        List<String> nombresAsignados = new ArrayList<>();

        int simCount = (int) programa.getProgramaCapacitaciones().stream()
                .filter(pc -> pc.getFechaBajaPC() == null)
                .count();
        int examCount = (int) programa.getProgramaExamenes().stream()
                .filter(pe -> pe.getFechaBajaPE() == null)
                .count();
        String endStr = programa.getFechaFinEstimadaPrograma() != null
                ? programa.getFechaFinEstimadaPrograma().format(DATE_FORMATTER)
                : "Sin fecha límite";

        for (Long empId : request.getEmpleadoIds()) {
            if (empId == null) continue;

            if (yaAsignadosIds.contains(empId)) {
                omitidos.add(empId);
                continue;
            }

            Optional<Capacitado> optCap = capacitadoRepository.findById(empId);
            if (optCap.isEmpty() || optCap.get().getFechaBajaCapacitado() != null) {
                omitidos.add(empId);
                continue;
            }

            Capacitado c = optCap.get();

            CapacitadoPrograma cp = CapacitadoPrograma.builder()
                    .programa(programa)
                    .capacitado(c)
                    .estadoCapacitadoPrograma(estadoPendiente)
                    .fechaInicioCapacitadoP(now)
                    .fechaBajaCapacitadoP(null)
                    .notaFinalCapacitadoP(0.0f)
                    .asignadoPor(currentUser)
                    .build();
            capacitadoProgramaRepository.save(cp);

            asignados.add(empId);
            String nom = c.getNombreCapacitado() != null ? c.getNombreCapacitado().trim() : "";
            if (nom.toLowerCase().endsWith(" empleado")) nom = nom.substring(0, nom.length() - 9).trim();
            if ("Empleado".equalsIgnoreCase(nom)) nom = "";
            String ape = (c.getApellidoCapacitado() != null && !c.getApellidoCapacitado().isBlank() && !"Empleado".equalsIgnoreCase(c.getApellidoCapacitado().trim()))
                    ? c.getApellidoCapacitado().trim() : "";
            String nombreEmp = (nom + (ape.isEmpty() ? "" : " " + ape)).trim();
            if (nombreEmp.isEmpty() && c.getUsuario() != null) {
                nombreEmp = c.getUsuario().getUsername();
            }
            nombresAsignados.add(nombreEmp);

            if (c.getUsuario() != null) {
                String descNotif = "Se te ha asignado el programa de capacitación '" + programa.getNombrePrograma() +
                        "' compuesto por " + simCount + " simulaciones VR y " + examCount +
                        " evaluaciones teóricas. Fecha límite estimada: " + endStr + ".";

                Notificaciones notif = Notificaciones.builder()
                        .tituloN("Nuevo Programa Asignado: " + programa.getNombrePrograma())
                        .descripcionN(descNotif)
                        .fechaNotificacion(now)
                        .usuario(c.getUsuario())
                        .programa(programa)
                        .build();
                notificacionesRepository.save(notif);

                if (c.getUsuario().getEmail() != null && !c.getUsuario().getEmail().isBlank()) {
                    String empNombre = programa.getEmpresa() != null ? programa.getEmpresa().getRazonSocialEmpresa() : "SafeMining VR";
                    String fInicio = programa.getFechaInicioPrograma() != null ? programa.getFechaInicioPrograma().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "Inmediata";
                    String fFin = programa.getFechaFinEstimadaPrograma() != null ? programa.getFechaFinEstimadaPrograma().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : (endStr != null ? endStr : "Sin fecha límite");
                    Map<String, String> vars = Map.of(
                            "nombreEmpleado", nombreEmp.trim(),
                            "nombrePrograma", programa.getNombrePrograma(),
                            "descripcionPrograma", programa.getDescripcionPrograma() != null ? programa.getDescripcionPrograma() : "",
                            "empresa", empNombre,
                            "simulacionesCount", String.valueOf(simCount),
                            "examenesCount", String.valueOf(examCount),
                            "fechaInicio", fInicio,
                            "fechaFin", fFin,
                            "fechaLimite", fFin
                    );
                    emailService.sendTemplatedEmail(org.example.enums.TipoCorreo.ASIGNACION_EMPLEADO, programa.getEmpresa(), c.getUsuario().getEmail(), vars);
                }
            }
        }

        String mensaje;
        if (!asignados.isEmpty()) {
            if (programa.getEstadoPrograma() != null
                    && "COMPLETADO".equalsIgnoreCase(programa.getEstadoPrograma().getCodigoEstadoPrograma())) {
                programa.setEstadoPrograma(obtenerEstadoPrograma("ACTIVO"));
                programaRepository.save(programa);
                log.info("Programa #{} reactivado a ACTIVO tras la asignación de nuevos empleados", programaId);
            }

            mensaje = asignados.size() + " empleado" + (asignados.size() != 1 ? "s" : "") +
                    " asignado" + (asignados.size() != 1 ? "s" : "") + " exitosamente al programa.";
            if (!omitidos.isEmpty()) {
                mensaje += " (" + omitidos.size() + " ya estaban asignados y fueron omitidos).";
            }
        } else {
            mensaje = "Todos los empleados seleccionados ya poseían una asignación activa en este programa.";
        }

        log.info("HU-100 / HU-101 Asignación completada para programa #{}: {} asignados, {} omitidos por usuario {}",
                programaId, asignados.size(), omitidos.size(), currentUser.getUsername());

        return AsignacionProgramaResponseDTO.builder()
                .asignadosCount(asignados.size())
                .omitidosCount(omitidos.size())
                .empleadosAsignadosIds(asignados)
                .empleadosOmitidosIds(omitidos)
                .mensaje(mensaje)
                .build();
    }

    // =========================================================================
    // 3. ASIGNAR EMPLEADOS MASIVO (HU-101)
    // =========================================================================

    @Transactional
    public AsignacionProgramaResponseDTO asignarEmpleadosMasivo(Long programaId, Authentication authentication) {
        Programa programa = programaRepository.findById(programaId)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + programaId));

        if (programa.getFechaBajaPrograma() != null) {
            throw new IllegalArgumentException("No se pueden asignar empleados a un programa que ha sido dado de baja.");
        }

        String estadoCodigo = programa.getEstadoPrograma() != null ? programa.getEstadoPrograma().getCodigoEstadoPrograma() : "";
        if ("CERRADO".equalsIgnoreCase(estadoCodigo)) {
            throw new IllegalStateException("No se pueden asignar empleados a un programa en estado CERRADO.");
        }

        if (programa.getEmpresa() != null) {
            sincronizarCapacitadosDeEmpresa(programa.getEmpresa());
        }

        final Long targetEmpresaId = programa.getEmpresa() != null ? programa.getEmpresa().getIdEmpresa() : null;

        List<Capacitado> todos = capacitadoRepository.findByFechaBajaCapacitadoIsNull().stream()
                .filter(c -> c.getUsuario() != null && hasUserRole(c.getUsuario()))
                .filter(c -> targetEmpresaId == null || (c.getEmpresa() != null && targetEmpresaId.equals(c.getEmpresa().getIdEmpresa())))
                .collect(Collectors.toList());

        List<Long> todosIds = todos.stream().map(Capacitado::getIdCapacitado).collect(Collectors.toList());

        return asignarEmpleadosIndividual(
                programaId,
                AsignarProgramaRequestDTO.builder().empleadoIds(todosIds).build(),
                authentication
        );
    }

    // =========================================================================
    // 4. REVOCAR ASIGNACIÓN DE EMPLEADO (HU-102)
    // =========================================================================

    @Transactional
    public AsignacionProgramaResponseDTO revocarAsignacionEmpleado(Long programaId, Long capacitadoId, Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        LocalDateTime now = LocalDateTime.now();

        CapacitadoPrograma cp = capacitadoProgramaRepository
                .findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(programaId, capacitadoId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró una asignación activa para el empleado #" + capacitadoId + " en el programa #" + programaId));

        cp.setFechaBajaCapacitadoP(now);
        capacitadoProgramaRepository.save(cp);

        if (cp.getCapacitado() != null && cp.getCapacitado().getUsuario() != null) {
            String progName = cp.getPrograma() != null ? cp.getPrograma().getNombrePrograma() : "Programa #" + programaId;
            Notificaciones notif = Notificaciones.builder()
                    .tituloN("Asignación Revocada: " + progName)
                    .descripcionN("Tu asignación al programa de capacitación '" + progName + "' ha sido revocada por el administrador/coordinador.")
                    .fechaNotificacion(now)
                    .usuario(cp.getCapacitado().getUsuario())
                    .programa(cp.getPrograma())
                    .build();
            notificacionesRepository.save(notif);

            if (cp.getCapacitado().getUsuario().getEmail() != null && !cp.getCapacitado().getUsuario().getEmail().isBlank()) {
                Empresa emp = cp.getPrograma() != null ? cp.getPrograma().getEmpresa() : null;
                String nomEmp = emp != null ? emp.getRazonSocialEmpresa() : "SafeMining VR";
                String nomCap = resolverNombreCapacitado(cp.getCapacitado());
                Map<String, String> vars = Map.of(
                        "nombreEmpleado", nomCap,
                        "nombrePrograma", progName,
                        "empresa", nomEmp,
                        "fechaRevocacion", now.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                );
                emailService.sendTemplatedEmail(org.example.enums.TipoCorreo.ASIGNACION_REVOCADA, emp, cp.getCapacitado().getUsuario().getEmail(), vars);
            }
        }

        log.info("HU-102 Asignación de empleado #{} revocada del programa #{} por {}", capacitadoId, programaId, currentUser.getUsername());

        return AsignacionProgramaResponseDTO.builder()
                .mensaje("Asignación del empleado revocada exitosamente.")
                .omitidosCount(1)
                .build();
    }

    // =========================================================================
    // 5. HABILITAR INTENTOS ADICIONALES (HU-121)
    // =========================================================================

    @Transactional
    public AsignacionProgramaResponseDTO habilitarIntentosAdicionales(Long idPrograma, Long idCapacitado, Authentication authentication) {
        return habilitarIntentosAdicionales(idPrograma, idCapacitado, null, null, null, null, authentication);
    }

    @Transactional
    public AsignacionProgramaResponseDTO habilitarIntentosAdicionales(
            Long idPrograma,
            Long idCapacitado,
            Long idExamen,
            Long idCapacitacion,
            Long programaExamenId,
            Long programaCapacitacionId,
            Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        CapacitadoPrograma cp = capacitadoProgramaRepository
                .findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(idPrograma, idCapacitado)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Asignación no encontrada para el empleado especificado."));

        LocalDateTime now = LocalDateTime.now();
        Programa p = cp.getPrograma();
        List<String> actividadesHabilitadasList = new ArrayList<>();

        if (p != null) {
            boolean isExamenSpecific = (programaExamenId != null || idExamen != null);
            boolean isSimSpecific = (programaCapacitacionId != null || idCapacitacion != null);

            if (isExamenSpecific) {
                List<ProgramaExamen> pes = programaExamenRepository.findByProgramaIdProgramaAndFechaBajaPEIsNullOrderByOrdenProgramaExamenAsc(idPrograma);
                for (ProgramaExamen pe : pes) {
                    boolean match = (programaExamenId != null && pe.getIdProgramaExamen().equals(programaExamenId)) ||
                                    (idExamen != null && pe.getExamen() != null && pe.getExamen().getIdExamen().equals(idExamen));
                    if (match) {
                        List<IntentoExamenCapacitado> intentosEx = new ArrayList<>(intentoExamenCapacitadoRepository.findByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNullOrderByNumeroIntentoExamenDesc(pe.getIdProgramaExamen(), idCapacitado));
                        if (pe.getExamen() != null && pe.getExamen().getNombreExamen() != null) {
                            actividadesHabilitadasList.add("Examen: " + pe.getExamen().getNombreExamen().trim());
                        }
                        for (IntentoExamenCapacitado iec : intentosEx) {
                            iec.setFechaBajaIEC(now);
                            intentoExamenCapacitadoRepository.save(iec);
                        }
                        break;
                    }
                }
            } else if (isSimSpecific) {
                List<ProgramaCapacitacion> pcs = programaCapacitacionRepository.findByProgramaIdProgramaAndFechaBajaPCIsNullOrderByOrdenPCAsc(idPrograma);
                for (ProgramaCapacitacion pc : pcs) {
                    boolean match = (programaCapacitacionId != null && pc.getIdProgramaCapacitacion().equals(programaCapacitacionId)) ||
                                    (idCapacitacion != null && pc.getCapacitacion() != null && pc.getCapacitacion().getIdCapacitacion().equals(idCapacitacion));
                    if (match) {
                        List<IntentoCapacitacionCapacitado> intentosSim = new ArrayList<>(intentoCapacitacionCapacitadoRepository.findByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(pc.getIdProgramaCapacitacion(), idCapacitado));
                        if (pc.getCapacitacion() != null && pc.getCapacitacion().getNombreCapacitacion() != null) {
                            actividadesHabilitadasList.add("Simulación: " + pc.getCapacitacion().getNombreCapacitacion().trim());
                        }
                        for (IntentoCapacitacionCapacitado icc : intentosSim) {
                            icc.setFechaBajaIntentoCC(now);
                            intentoCapacitacionCapacitadoRepository.save(icc);
                        }
                        break;
                    }
                }
            } else {
                // Fallback: habilita todos los módulos y exámenes que aún no estén aprobados
                List<ProgramaCapacitacion> pcs = programaCapacitacionRepository.findByProgramaIdProgramaAndFechaBajaPCIsNullOrderByOrdenPCAsc(idPrograma);
                for (ProgramaCapacitacion pc : pcs) {
                    List<IntentoCapacitacionCapacitado> intentosSim = new ArrayList<>(intentoCapacitacionCapacitadoRepository.findByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(pc.getIdProgramaCapacitacion(), idCapacitado));
                    boolean yaAprobado = intentosSim.stream().anyMatch(i -> i.getEstadoIntentoCapacitacionCapacitado() != null && "APROBADO".equalsIgnoreCase(i.getEstadoIntentoCapacitacionCapacitado().getCodigoEstadoIntentoCC()));
                    if (!yaAprobado) {
                        if (pc.getCapacitacion() != null && pc.getCapacitacion().getNombreCapacitacion() != null) {
                            actividadesHabilitadasList.add("Simulación: " + pc.getCapacitacion().getNombreCapacitacion().trim());
                        }
                        for (IntentoCapacitacionCapacitado icc : intentosSim) {
                            icc.setFechaBajaIntentoCC(now);
                            intentoCapacitacionCapacitadoRepository.save(icc);
                        }
                    }
                }
                List<ProgramaExamen> pes = programaExamenRepository.findByProgramaIdProgramaAndFechaBajaPEIsNullOrderByOrdenProgramaExamenAsc(idPrograma);
                for (ProgramaExamen pe : pes) {
                    List<IntentoExamenCapacitado> intentosEx = new ArrayList<>(intentoExamenCapacitadoRepository.findByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNullOrderByNumeroIntentoExamenDesc(pe.getIdProgramaExamen(), idCapacitado));
                    boolean yaAprobado = intentosEx.stream().anyMatch(i -> i.getEstadoIntentoExamen() != null && "APROBADO".equalsIgnoreCase(i.getEstadoIntentoExamen().getCodigoEstadoIntentoExamen()));
                    if (!yaAprobado) {
                        if (pe.getExamen() != null && pe.getExamen().getNombreExamen() != null) {
                            actividadesHabilitadasList.add("Examen: " + pe.getExamen().getNombreExamen().trim());
                        }
                        for (IntentoExamenCapacitado iec : intentosEx) {
                            iec.setFechaBajaIEC(now);
                            intentoExamenCapacitadoRepository.save(iec);
                        }
                    }
                }
            }

            cp.setEstadoCapacitadoPrograma(getOrCreateEstadoCapacitadoPrograma("EN_PROGRESO", "En progreso"));
            cp.setFechaFinCapacitadoP(null);
            capacitadoProgramaRepository.save(cp);

            String actHabilitadas = actividadesHabilitadasList.isEmpty()
                    ? "Módulos y evaluaciones del programa"
                    : String.join(", ", actividadesHabilitadasList);
            String fechaLimiteHabilitada = p.getFechaFinEstimadaPrograma() != null
                    ? p.getFechaFinEstimadaPrograma().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    : (p.getFechaCierrePrograma() != null ? p.getFechaCierrePrograma().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "Sin fecha límite definida");
            String fechaHabilitacionStr = now.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));

            if (cp.getCapacitado() != null && cp.getCapacitado().getUsuario() != null) {
                Notificaciones notif = Notificaciones.builder()
                        .tituloN("Intentos Adicionales Habilitados: " + p.getNombrePrograma())
                        .descripcionN("El coordinador ha habilitado intentos adicionales para: " + actHabilitadas + ". Plazo para rendir hasta: " + fechaLimiteHabilitada)
                        .fechaNotificacion(now)
                        .usuario(cp.getCapacitado().getUsuario())
                        .programa(p)
                        .build();
                notificacionesRepository.save(notif);
                if (cp.getCapacitado().getUsuario().getEmail() != null && !cp.getCapacitado().getUsuario().getEmail().isBlank()) {
                    Empresa emp = p.getEmpresa();
                    String nomEmp = emp != null ? emp.getRazonSocialEmpresa() : "SafeMining VR";
                    String nomCap = resolverNombreCapacitado(cp.getCapacitado());
                    Map<String, String> vars = Map.of(
                            "nombreEmpleado", nomCap,
                            "nombrePrograma", p.getNombrePrograma(),
                            "empresa", nomEmp,
                            "actividadesHabilitadas", actHabilitadas,
                            "actividadFallida", actHabilitadas,
                            "fechaLimite", fechaLimiteHabilitada,
                            "fechaFin", fechaLimiteHabilitada,
                            "fechaHabilitacion", fechaHabilitacionStr
                    );
                    emailService.sendTemplatedEmail(org.example.enums.TipoCorreo.INTENTOS_HABILITADOS, emp, cp.getCapacitado().getUsuario().getEmail(), vars);
                }
            }
        }
        progresoProgramaService.evaluarYActualizarProgresoPrograma(idPrograma, idCapacitado);
        log.info("Usuario '{}' habilitó intentos adicionales ({}) en programa #{} para capacitado #{}",
                currentUser.getUsername(), actividadesHabilitadasList, idPrograma, idCapacitado);
        String mensajeOk = actividadesHabilitadasList.isEmpty()
                ? "Intentos adicionales habilitados exitosamente. El empleado puede reintentar la actividad."
                : "Intentos adicionales habilitados para: " + String.join(", ", actividadesHabilitadasList);

        return AsignacionProgramaResponseDTO.builder()
                .mensaje(mensajeOk)
                .asignadosCount(1)
                .build();
    }

    // =========================================================================
    // 6. ASIGNACIÓN AUTOMÁTICA EN ACTIVACIÓN (HU-084)
    // =========================================================================

    @Transactional
    public void asignarATodosLosEmpleados(Programa guardado, AppUser currentUser, LocalDateTime now) {
        if (guardado.getEmpresa() != null) {
            sincronizarCapacitadosDeEmpresa(guardado.getEmpresa());
        }

        final Long currentEmpresaId = guardado.getEmpresa() != null ? guardado.getEmpresa().getIdEmpresa() : null;

        List<Capacitado> todos = capacitadoRepository.findByFechaBajaCapacitadoIsNull().stream()
                .filter(c -> c.getUsuario() != null && hasUserRole(c.getUsuario()))
                .filter(c -> currentEmpresaId == null || (c.getEmpresa() != null && currentEmpresaId.equals(c.getEmpresa().getIdEmpresa())))
                .collect(Collectors.toList());

        EstadoCapacitadoPrograma estadoPendiente = getOrCreateEstadoCapacitadoPrograma("PENDIENTE", "Pendiente");

        for (Capacitado c : todos) {
            Optional<CapacitadoPrograma> existente = capacitadoProgramaRepository
                    .findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(
                            guardado.getIdPrograma(), c.getIdCapacitado()
                    );
            if (existente.isEmpty()) {
                CapacitadoPrograma cp = CapacitadoPrograma.builder()
                        .programa(guardado)
                        .capacitado(c)
                        .estadoCapacitadoPrograma(estadoPendiente)
                        .fechaInicioCapacitadoP(now)
                        .fechaBajaCapacitadoP(null)
                        .notaFinalCapacitadoP(0.0f)
                        .asignadoPor(currentUser)
                        .build();
                capacitadoProgramaRepository.save(cp);
            }
        }
    }

    private void sincronizarCapacitadosDeEmpresa(Empresa empresa) {
        if (empresa == null) return;
        List<AppUser> companyUsers = userRepository.findByEmpresaIdEmpresa(empresa.getIdEmpresa());
        for (AppUser u : companyUsers) {
            if (u.getFechaHoraBaja() == null && hasUserRole(u)) {
                getCapacitadoParaUsuario(u);
            }
        }
    }

    private EstadoCapacitadoPrograma getOrCreateEstadoCapacitadoPrograma(String codigo, String nombre) {
        return estadoCapacitadoProgramaRepository.findByCodigoEstadoCP(codigo)
                .orElseGet(() -> estadoCapacitadoProgramaRepository.save(EstadoCapacitadoPrograma.builder()
                        .codigoEstadoCP(codigo)
                        .nombreEstadoCP(nombre)
                        .build()));
    }

    private AppUser getCurrentUser(Authentication authentication) {
        if (authentication == null) {
            throw new IllegalStateException("No hay un usuario autenticado en la sesión.");
        }
        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Usuario autenticado no encontrado en base de datos."));
    }

    private Capacitado getCapacitadoParaUsuario(AppUser currentUser) {
        if (currentUser == null) {
            throw new IllegalStateException("Usuario no encontrado en la sesión.");
        }
        return capacitadoRepository.findByUsuario(currentUser)
                .or(() -> capacitadoRepository.findByUsuarioId(currentUser.getId()))
                .or(() -> {
                    if (currentUser.getEmail() != null && !currentUser.getEmail().isBlank()) {
                        return capacitadoRepository.findByEmailCapacitado(currentUser.getEmail());
                    }
                    return java.util.Optional.empty();
                })
                .orElseGet(() -> {
                    String username = currentUser.getUsername() != null ? currentUser.getUsername() : "Usuario";
                    String email = currentUser.getEmail() != null && !currentUser.getEmail().isBlank()
                            ? currentUser.getEmail()
                            : username + "@empresa.com";

                    Capacitado c = Capacitado.builder()
                            .nombreCapacitado(username)
                            .apellidoCapacitado("")
                            .emailCapacitado(email)
                            .fechaAltaCapacitado(LocalDateTime.now())
                            .usuario(currentUser)
                            .empresa(currentUser.getEmpresa())
                            .build();
                    return capacitadoRepository.save(c);
                });
    }

    private boolean hasUserRole(AppUser user) {
        if (user == null || user.getRoles() == null || user.getRoles().isEmpty()) return false;
        return user.getRoles().stream()
                .anyMatch(r -> "ROLE_USER".equalsIgnoreCase(r.getName()) || "USER".equalsIgnoreCase(r.getName()));
    }

    private EstadoPrograma obtenerEstadoPrograma(String codigo) {
        return estadoProgramaRepository.findByCodigoEstadoPrograma(codigo)
                .orElseGet(() -> estadoProgramaRepository.save(EstadoPrograma.builder()
                        .codigoEstadoPrograma(codigo)
                        .nombreEstadoPrograma(codigo)
                        .build()));
    }

    private String resolverNombreCapacitado(Capacitado c) {
        if (c == null) return "Participante";
        String nom = c.getNombreCapacitado() != null ? c.getNombreCapacitado().trim() : "";
        if (nom.toLowerCase().endsWith(" empleado")) nom = nom.substring(0, nom.length() - 9).trim();
        if ("Empleado".equalsIgnoreCase(nom)) nom = "";
        String ape = (c.getApellidoCapacitado() != null && !c.getApellidoCapacitado().isBlank() && !"Empleado".equalsIgnoreCase(c.getApellidoCapacitado().trim()))
                ? c.getApellidoCapacitado().trim() : "";
        String nombreEmp = (nom + (ape.isEmpty() ? "" : " " + ape)).trim();
        if (nombreEmp.isEmpty() && c.getUsuario() != null) {
            nombreEmp = c.getUsuario().getUsername();
        }
        return nombreEmp.isEmpty() ? "Participante" : nombreEmp;
    }
}

