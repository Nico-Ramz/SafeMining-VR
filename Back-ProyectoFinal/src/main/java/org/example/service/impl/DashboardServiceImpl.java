package org.example.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.dashboard.*;
import org.example.entity.*;
import org.example.repository.*;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.example.service.DashboardService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class DashboardServiceImpl implements DashboardService {

    private final EmpresaRepository empresaRepository;
    private final UserRepository userRepository;
    private final CapacitadoRepository capacitadoRepository;
    private final CoordinadorRepository coordinadorRepository;
    private final ProgramaRepository programaRepository;
    private final CapacitacionRepository capacitacionRepository;
    private final CapacitadoProgramaRepository capacitadoProgramaRepository;
    private final IntentoCapacitacionCapacitadoRepository intentoCapacitacionCapacitadoRepository;
    private final IntentoExamenCapacitadoRepository intentoExamenCapacitadoRepository;
    private final CoordinadorProgramaRepository coordinadorProgramaRepository;

    @Override
    public SysAdminDashboardDTO getSysAdminDashboard() {
        return getSysAdminDashboard(null, null);
    }

    @Override
    public CompanyDashboardDTO getCompanyDashboard(Authentication authentication) {
        return getCompanyDashboard(null, null, null, authentication);
    }

    @Override
    public CoordinatorDashboardDTO getCoordinatorDashboard(Authentication authentication) {
        return getCoordinatorDashboard(null, null, authentication);
    }

    private void validarRangoFechas(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'");
        }
    }

    @Override
    public SysAdminDashboardDTO getSysAdminDashboard(LocalDate startDate, LocalDate endDate) {
        validarRangoFechas(startDate, endDate);
        log.info("Generando Dashboard SysAdmin: {} a {}", startDate, endDate);

        LocalDate effectiveEnd = (endDate != null) ? endDate : LocalDate.now();
        LocalDate effectiveStart = (startDate != null) ? startDate : effectiveEnd.minusDays(29);
        LocalDateTime startDateTime = effectiveStart.atStartOfDay();
        LocalDateTime endDateTime = effectiveEnd.atTime(LocalTime.MAX);

        // 1. Intentos y Exámenes dentro del período
        List<IntentoCapacitacionCapacitado> intentosPeriodo = intentoCapacitacionCapacitadoRepository
                .findByFechaInicioIntentoCCBetweenAndFechaBajaIntentoCCIsNull(startDateTime, endDateTime);
        List<IntentoExamenCapacitado> examenesPeriodo = intentoExamenCapacitadoRepository
                .findByFechaInicioIECBetweenAndFechaBajaIECIsNull(startDateTime, endDateTime);

        // 2. KPI Cards (respetando filtros de fecha)
        long empresasActivas = empresaRepository.countByFechaAltaEmpresaBetweenAndFechaBajaEmpresaIsNull(startDateTime, endDateTime);

        long usuariosActivos = capacitadoRepository.countByFechaAltaCapacitadoBetweenAndFechaBajaCapacitadoIsNull(startDateTime, endDateTime);

        List<Programa> todosProgramas = programaRepository.findByFechaBajaProgramaIsNull();
        long programasEnProgreso = todosProgramas.stream()
                .filter(p -> p.getEstadoPrograma() != null && "ACTIVO".equalsIgnoreCase(p.getEstadoPrograma().getCodigoEstadoPrograma()))
                .filter(p -> (p.getFechaInicioPrograma() == null || !p.getFechaInicioPrograma().isAfter(effectiveEnd)) &&
                             (p.getFechaFinEstimadaPrograma() == null || !p.getFechaFinEstimadaPrograma().isBefore(effectiveStart)))
                .count();

        long sesionesVRTotales = intentosPeriodo.size();
        long totalExamenesRendidos = examenesPeriodo.size();
        long aprobadosVR = intentosPeriodo.stream()
                .filter(i -> i.getEstadoIntentoCapacitacionCapacitado() != null &&
                        "APROBADO".equalsIgnoreCase(i.getEstadoIntentoCapacitacionCapacitado().getCodigoEstadoIntentoCC()))
                .count();
        double tasaAprobacionGlobal = sesionesVRTotales > 0 ? Math.round((aprobadosVR * 100.0 / sesionesVRTotales) * 10.0) / 10.0 : 0.0;

        // 3. Gráfico: Sesiones VR por Fecha (Timeline)
        Map<LocalDate, Long> sesionesPorDia = intentosPeriodo.stream()
                .filter(i -> i.getFechaInicioIntentoCC() != null)
                .collect(Collectors.groupingBy(
                        i -> i.getFechaInicioIntentoCC().toLocalDate(),
                        Collectors.counting()
                ));

        List<TimelineDataDTO> ejecucionesPorFecha = new ArrayList<>();
        LocalDate cur = effectiveStart;
        while (!cur.isAfter(effectiveEnd)) {
            long count = sesionesPorDia.getOrDefault(cur, 0L);
            String label = cur.getDayOfMonth() + " " + cur.getMonth().getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("es"));
            ejecucionesPorFecha.add(TimelineDataDTO.builder()
                    .day(cur.toString())
                    .label(label)
                    .sessions(count)
                    .build());
            cur = cur.plusDays(1);
        }

        // 4. Gráfico: Sesiones por Empresa (calculadas sobre el período)
        Map<Long, Long> sesionesPorEmpresaMap = intentosPeriodo.stream()
                .filter(i -> i.getEmpresa() != null && i.getEmpresa().getIdEmpresa() != null)
                .collect(Collectors.groupingBy(i -> i.getEmpresa().getIdEmpresa(), Collectors.counting()));

        List<Empresa> empresas = empresaRepository.findByFechaBajaEmpresaIsNull();
        List<CompanySessionDataDTO> sesionesPorEmpresa = empresas.stream()
                .filter(emp -> sesionesPorEmpresaMap.containsKey(emp.getIdEmpresa()) ||
                               (emp.getFechaAltaEmpresa() != null && !emp.getFechaAltaEmpresa().isAfter(endDateTime)))
                .map(emp -> {
                    long count = sesionesPorEmpresaMap.getOrDefault(emp.getIdEmpresa(), 0L);
                    String name = emp.getNombreComercial() != null && !emp.getNombreComercial().isBlank()
                            ? emp.getNombreComercial()
                            : emp.getRazonSocialEmpresa();
                    return CompanySessionDataDTO.builder()
                            .company(name)
                            .sessions(count)
                            .build();
                })
                .filter(cs -> cs.getSessions() > 0 || sesionesPorEmpresaMap.isEmpty())
                .sorted(Comparator.comparing(CompanySessionDataDTO::getSessions).reversed())
                .limit(10)
                .collect(Collectors.toList());

        // 5. Tabla: Simulaciones Más Usadas (calculadas sobre el período)
        Map<Long, List<IntentoCapacitacionCapacitado>> intentosPorCap = intentosPeriodo.stream()
                .filter(i -> i.getCapacitacion() != null && i.getCapacitacion().getIdCapacitacion() != null)
                .collect(Collectors.groupingBy(i -> i.getCapacitacion().getIdCapacitacion()));

        List<Capacitacion> capacitaciones = capacitacionRepository.findByFechaBajaCapacitacionIsNull();
        List<TopSimulationDTO> topSimulaciones = new ArrayList<>();
        for (Capacitacion cap : capacitaciones) {
            List<IntentoCapacitacionCapacitado> capIntentos = intentosPorCap.getOrDefault(cap.getIdCapacitacion(), Collections.emptyList());
            long executions = capIntentos.size();
            long aprobadas = capIntentos.stream()
                    .filter(i -> i.getEstadoIntentoCapacitacionCapacitado() != null &&
                            "APROBADO".equalsIgnoreCase(i.getEstadoIntentoCapacitacionCapacitado().getCodigoEstadoIntentoCC()))
                    .count();
            double rate = executions > 0 ? Math.round((aprobadas * 100.0 / executions) * 10.0) / 10.0 : 0.0;

            topSimulaciones.add(TopSimulationDTO.builder()
                    .id(cap.getIdCapacitacion())
                    .name(cap.getNombreCapacitacion())
                    .category(cap.getDificultadCapacitacion() != null ? cap.getDificultadCapacitacion() : "General")
                    .executions(executions)
                    .approvalRate(rate)
                    .status("active")
                    .build());
        }

        // Si hay ejecuciones en el período, priorizar las que tuvieron ejecuciones
        topSimulaciones.sort(Comparator.comparing(TopSimulationDTO::getExecutions).reversed());
        for (int i = 0; i < topSimulaciones.size(); i++) {
            topSimulaciones.get(i).setRank(i + 1);
        }
        if (topSimulaciones.size() > 5) {
            topSimulaciones = topSimulaciones.subList(0, 5);
        }

        // 6. Gráfico: Distribución de Programas
        long countActivos = programasEnProgreso;
        long countBorrador = programaRepository.countByEstadoProgramaCodigoEstadoProgramaIgnoreCaseAndFechaBajaProgramaIsNull("BORRADOR");
        long countCerrado = programaRepository.countByEstadoProgramaCodigoEstadoProgramaIgnoreCaseAndFechaBajaProgramaIsNull("CERRADO");

        List<StatusDistributionDTO> distribucionProgramas = List.of(
                StatusDistributionDTO.builder().name("Activo").value(countActivos).color("#10B981").build(),
                StatusDistributionDTO.builder().name("Borrador").value(countBorrador).color("#64748B").build(),
                StatusDistributionDTO.builder().name("Cerrado").value(countCerrado).color("#EF4444").build()
        );

        // 7. Actividad Reciente (dentro del período)
        List<RecentActivityDTO> actividadReciente = intentosPeriodo.stream()
                .sorted(Comparator.comparing(IntentoCapacitacionCapacitado::getFechaInicioIntentoCC, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(7)
                .map(i -> {
                    String empName = i.getCapacitado() != null
                            ? i.getCapacitado().getNombreCapacitado() + " " + i.getCapacitado().getApellidoCapacitado()
                            : "Usuario";
                    String capName = i.getCapacitacion() != null ? i.getCapacitacion().getNombreCapacitacion() : "Simulación VR";
                    String timeStr = i.getFechaInicioIntentoCC() != null
                            ? i.getFechaInicioIntentoCC().toLocalDate().toString()
                            : "Reciente";
                    return RecentActivityDTO.builder()
                            .time(timeStr)
                            .text(empName + " completó intento en " + capName)
                            .build();
                })
                .collect(Collectors.toList());

        return SysAdminDashboardDTO.builder()
                .empresasActivas(empresasActivas)
                .sesionesVRTotales(sesionesVRTotales)
                .usuariosActivos(usuariosActivos)
                .programasEnProgreso(programasEnProgreso)
                .tasaAprobacionGlobal(tasaAprobacionGlobal)
                .totalExamenesRendidos(totalExamenesRendidos)
                .tendenciaEmpresas(TrendDTO.builder().value("+" + empresasActivas + " registradas").up(true).build())
                .tendenciaSesiones(TrendDTO.builder().value("+" + sesionesVRTotales + " en período").up(true).build())
                .tendenciaUsuarios(TrendDTO.builder().value("+" + usuariosActivos + " activos").up(true).build())
                .tendenciaProgramas(TrendDTO.builder().value(programasEnProgreso + " en ejecución").up(true).build())
                .ejecucionesPorFecha(ejecucionesPorFecha)
                .sesionesPorEmpresa(sesionesPorEmpresa)
                .topSimulaciones(topSimulaciones)
                .distribucionProgramas(distribucionProgramas)
                .actividadReciente(actividadReciente)
                .build();
    }

    @Override
    public CompanyDashboardDTO getCompanyDashboard(LocalDate startDate, LocalDate endDate, Long empresaId, Authentication authentication) {
        validarRangoFechas(startDate, endDate);
        log.info("Generando Dashboard Empresa. empresaId={}, usuario={}", empresaId,
                authentication != null ? authentication.getName() : "anónimo");

        // Determinar nombre de empresa
        String empresaNombre = "Panel de Empresa";
        Long resolvedEmpresaId = empresaId;

        if (authentication != null) {
            Optional<AppUser> userOpt = userRepository.findByUsername(authentication.getName());
            if (userOpt.isPresent() && userOpt.get().getEmpresa() != null) {
                empresaNombre = userOpt.get().getEmpresa().getRazonSocialEmpresa();
                if (resolvedEmpresaId == null) {
                    resolvedEmpresaId = userOpt.get().getEmpresa().getIdEmpresa();
                }
            }
        }
        if (resolvedEmpresaId != null && "Panel de Empresa".equals(empresaNombre)) {
            Optional<Empresa> empOpt = empresaRepository.findById(resolvedEmpresaId);
            if (empOpt.isPresent()) {
                empresaNombre = empOpt.get().getRazonSocialEmpresa();
            }
        }

        LocalDate effectiveEnd = (endDate != null) ? endDate : LocalDate.now();
        LocalDate effectiveStart = (startDate != null) ? startDate : effectiveEnd.minusDays(29);
        LocalDateTime startDateTime = effectiveStart.atStartOfDay();
        LocalDateTime endDateTime = effectiveEnd.atTime(LocalTime.MAX);

        final Long finalEmpresaId = resolvedEmpresaId;

        // 1. Intentos y Exámenes dentro del período (respetando tenantId)
        List<IntentoCapacitacionCapacitado> intentosPeriodo = intentoCapacitacionCapacitadoRepository
                .findByFechaInicioIntentoCCBetweenAndFechaBajaIntentoCCIsNull(startDateTime, endDateTime);
        if (finalEmpresaId != null) {
            intentosPeriodo = intentosPeriodo.stream()
                    .filter(i -> i.getEmpresa() != null && finalEmpresaId.equals(i.getEmpresa().getIdEmpresa()))
                    .collect(Collectors.toList());
        }

        List<IntentoExamenCapacitado> examenesPeriodo = intentoExamenCapacitadoRepository
                .findByFechaInicioIECBetweenAndFechaBajaIECIsNull(startDateTime, endDateTime);
        if (finalEmpresaId != null) {
            examenesPeriodo = examenesPeriodo.stream()
                    .filter(e -> e.getEmpresa() != null && finalEmpresaId.equals(e.getEmpresa().getIdEmpresa()))
                    .collect(Collectors.toList());
        }

        // 2. KPI Cards
        long usuariosActivos = capacitadoRepository.countByFechaBajaCapacitadoIsNull();

        List<Programa> todosProgramas = programaRepository.findByFechaBajaProgramaIsNull();
        List<Programa> programas = todosProgramas.stream()
                .filter(p -> (p.getFechaInicioPrograma() == null || !p.getFechaInicioPrograma().isAfter(effectiveEnd)) &&
                             (p.getFechaFinEstimadaPrograma() == null || !p.getFechaFinEstimadaPrograma().isBefore(effectiveStart)))
                .collect(Collectors.toList());

        long programasActivos = programas.stream()
                .filter(p -> p.getEstadoPrograma() != null && "ACTIVO".equalsIgnoreCase(p.getEstadoPrograma().getCodigoEstadoPrograma()))
                .count();

        List<Long> progIds = programas.stream().map(Programa::getIdPrograma).toList();

        long totalInscriptos = 0L;
        long certificadosEmitidos = 0L;
        if (!progIds.isEmpty()) {
            totalInscriptos = capacitadoProgramaRepository.countByProgramaIdProgramaInAndFechaBajaCapacitadoPIsNull(progIds);
            certificadosEmitidos = capacitadoProgramaRepository
                    .countByProgramaIdProgramaInAndEstadoCapacitadoProgramaCodigoEstadoCPAndFechaFinCapacitadoPBetweenAndFechaBajaCapacitadoPIsNull(
                            progIds, "COMPLETADO", startDateTime, endDateTime);
        }
        double tasaFinalizacion = totalInscriptos > 0
                ? Math.round((certificadosEmitidos * 100.0 / totalInscriptos) * 10.0) / 10.0
                : 0.0;

        long sesionesVREmpresa = intentosPeriodo.size();
        long totalExamenes = examenesPeriodo.size();
        long aprobadosExamenes = examenesPeriodo.stream()
                .filter(e -> e.getEstadoIntentoExamen() != null &&
                        "APROBADO".equalsIgnoreCase(e.getEstadoIntentoExamen().getCodigoEstadoIntentoExamen()))
                .count();
        double tasaAprobacionExamenes = totalExamenes > 0
                ? Math.round((aprobadosExamenes * 100.0 / totalExamenes) * 10.0) / 10.0
                : 0.0;

        // 3. Gráfico: Progreso por Programa
        List<ProgramProgressDataDTO> progresoPorPrograma = programas.stream()
                .map(p -> {
                    long enrolled = capacitadoProgramaRepository.countByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(p.getIdPrograma());
                    long completed = capacitadoProgramaRepository
                            .countByProgramaIdProgramaAndEstadoCapacitadoProgramaCodigoEstadoCPAndFechaBajaCapacitadoPIsNull(p.getIdPrograma(), "COMPLETADO");
                    int completion = enrolled > 0 ? (int) Math.round((completed * 100.0) / enrolled) : 0;
                    String dateStr = p.getFechaInicioPrograma() != null ? p.getFechaInicioPrograma().toString() : "";

                    return ProgramProgressDataDTO.builder()
                            .id(p.getIdPrograma())
                            .name(p.getNombrePrograma())
                            .completion(completion)
                            .enrolled(enrolled)
                            .completed(completed)
                            .date(dateStr)
                            .build();
                })
                .collect(Collectors.toList());

        // 4. Gráfico: Tasas de Fallo en Simulaciones (calculadas sobre el período)
        Map<Long, List<IntentoCapacitacionCapacitado>> intentosPorCap = intentosPeriodo.stream()
                .filter(i -> i.getCapacitacion() != null && i.getCapacitacion().getIdCapacitacion() != null)
                .collect(Collectors.groupingBy(i -> i.getCapacitacion().getIdCapacitacion()));

        List<Capacitacion> capacitaciones = capacitacionRepository.findByFechaBajaCapacitacionIsNull();
        List<FailureRateDataDTO> tasasDeFallo = new ArrayList<>();
        for (Capacitacion cap : capacitaciones) {
            List<IntentoCapacitacionCapacitado> capIntentos = intentosPorCap.getOrDefault(cap.getIdCapacitacion(), Collections.emptyList());
            long executions = capIntentos.size();
            if (executions > 0) {
                long reprobados = capIntentos.stream()
                        .filter(i -> i.getEstadoIntentoCapacitacionCapacitado() != null &&
                                "REPROBADO".equalsIgnoreCase(i.getEstadoIntentoCapacitacionCapacitado().getCodigoEstadoIntentoCC()))
                        .count();
                double rate = Math.round((reprobados * 100.0 / executions) * 10.0) / 10.0;
                tasasDeFallo.add(FailureRateDataDTO.builder()
                        .id(cap.getIdCapacitacion())
                        .name(cap.getNombreCapacitacion())
                        .rate(rate)
                        .build());
            }
        }
        tasasDeFallo.sort(Comparator.comparing(FailureRateDataDTO::getRate).reversed());
        if (tasasDeFallo.size() > 5) {
            tasasDeFallo = tasasDeFallo.subList(0, 5);
        }

        // 5. Tabla: Asignaciones Recientes (dentro del período)
        List<CapacitadoPrograma> asignaciones = capacitadoProgramaRepository
                .findTop10ByProgramaFechaBajaProgramaIsNullAndFechaBajaCapacitadoPIsNullOrderByFechaInicioCapacitadoPDesc();
        List<RecentAssignmentDTO> asignacionesRecientes = asignaciones.stream()
                .filter(cp -> cp.getFechaInicioCapacitadoP() == null ||
                        (!cp.getFechaInicioCapacitadoP().isBefore(startDateTime) && !cp.getFechaInicioCapacitadoP().isAfter(endDateTime)))
                .map(cp -> {
                    String empName = cp.getCapacitado() != null
                            ? cp.getCapacitado().getNombreCapacitado() + " " + cp.getCapacitado().getApellidoCapacitado()
                            : "Empleado";
                    String progName = cp.getPrograma() != null ? cp.getPrograma().getNombrePrograma() : "Programa";
                    LocalDate fInicio = cp.getFechaInicioCapacitadoP() != null
                            ? cp.getFechaInicioCapacitadoP().toLocalDate()
                            : LocalDate.now();
                    String dateStr = fInicio.getDayOfMonth() + " "
                            + fInicio.getMonth().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es"))
                            + ", " + fInicio.getYear();
                    String statusStr = cp.getEstadoCapacitadoPrograma() != null
                            ? cp.getEstadoCapacitadoPrograma().getNombreEstadoCP()
                            : "Asignado";

                    return RecentAssignmentDTO.builder()
                            .id(cp.getIdCapacitadoPrograma())
                            .name(empName)
                            .program(progName)
                            .dateStr(dateStr)
                            .date(fInicio.toString())
                            .status(statusStr)
                            .build();
                })
                .limit(5)
                .collect(Collectors.toList());

        // 6. Lista: Acciones Pendientes (Próximos Vencimientos relativos a la fecha de consulta)
        List<PendingActionDTO> accionesPendientes = new ArrayList<>();
        LocalDate fechaReferencia = effectiveEnd;
        for (Programa prog : programas) {
            if (prog.getFechaFinEstimadaPrograma() != null) {
                LocalDate fechaFin = prog.getFechaFinEstimadaPrograma();
                long daysLeft = ChronoUnit.DAYS.between(fechaReferencia, fechaFin);
                if (daysLeft <= 14) {
                    List<CapacitadoPrograma> cpProg = capacitadoProgramaRepository
                            .findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(prog.getIdPrograma());
                    for (CapacitadoPrograma cp : cpProg) {
                        String st = cp.getEstadoCapacitadoPrograma() != null
                                ? cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP()
                                : "";
                        if (!"COMPLETADO".equalsIgnoreCase(st)) {
                            String empName = cp.getCapacitado() != null
                                    ? cp.getCapacitado().getNombreCapacitado() + " " + cp.getCapacitado().getApellidoCapacitado()
                                    : "Empleado";
                            accionesPendientes.add(PendingActionDTO.builder()
                                    .id(cp.getIdCapacitadoPrograma())
                                    .name(empName)
                                    .program(prog.getNombrePrograma())
                                    .daysLeft(Math.max(0, daysLeft))
                                    .reason(daysLeft <= 0 ? "Fecha límite vencida" : daysLeft + " días para fecha límite")
                                    .urgency(daysLeft <= 3 ? "high" : "medium")
                                    .build());
                        }
                    }
                }
            }
        }
        accionesPendientes.sort(Comparator.comparing(PendingActionDTO::getDaysLeft));
        if (accionesPendientes.size() > 5) {
            accionesPendientes = accionesPendientes.subList(0, 5);
        }

        return CompanyDashboardDTO.builder()
                .empresaId(resolvedEmpresaId)
                .empresaNombre(empresaNombre)
                .usuariosActivos(usuariosActivos)
                .programasActivos(programasActivos)
                .tasaFinalizacion(tasaFinalizacion)
                .certificadosEmitidos(certificadosEmitidos)
                .sesionesVREmpresa(sesionesVREmpresa)
                .tasaAprobacionExamenes(tasaAprobacionExamenes)
                .tendenciaUsuarios(TrendDTO.builder().value("+" + usuariosActivos + " activos").up(true).build())
                .tendenciaFinalizacion(TrendDTO.builder().value(tasaFinalizacion + "% alcanzado").up(true).build())
                .tendenciaCertificados(TrendDTO.builder().value("+" + certificadosEmitidos + " emitidos").up(true).build())
                .progresoPorPrograma(progresoPorPrograma)
                .tasasDeFallo(tasasDeFallo)
                .asignacionesRecientes(asignacionesRecientes)
                .accionesPendientes(accionesPendientes)
                .build();
    }

    @Override
    public CoordinatorDashboardDTO getCoordinatorDashboard(LocalDate startDate, LocalDate endDate, Authentication authentication) {
        validarRangoFechas(startDate, endDate);
        log.info("Generando Dashboard Coordinador. usuario={}",
                authentication != null ? authentication.getName() : "anónimo");

        String coordinadorNombre = "Coordinador";
        Long coordinadorId = null;

        if (authentication != null) {
            Optional<Coordinador> coordOpt = coordinadorRepository.findByUsuarioUsername(authentication.getName());
            if (coordOpt.isPresent()) {
                Coordinador coord = coordOpt.get();
                coordinadorId = coord.getIdCoordinador();
                coordinadorNombre = coord.getNombreCoordinador() + " " + coord.getApellidoCoordinador();
            } else {
                coordinadorNombre = authentication.getName();
            }
        }

        LocalDate effectiveEnd = (endDate != null) ? endDate : LocalDate.now();
        LocalDate effectiveStart = (startDate != null) ? startDate : effectiveEnd.minusDays(29);

        // Programas asignados al coordinador activos durante el período
        List<Programa> misProgs = new ArrayList<>();
        if (authentication != null) {
            List<CoordinadorPrograma> cpList = coordinadorProgramaRepository
                    .findByCoordinadorUsuarioUsernameAndFechaBajaCPIsNull(authentication.getName());
            misProgs = cpList.stream()
                    .map(CoordinadorPrograma::getPrograma)
                    .filter(p -> p != null && p.getFechaBajaPrograma() == null)
                    .filter(p -> (p.getFechaInicioPrograma() == null || !p.getFechaInicioPrograma().isAfter(effectiveEnd)) &&
                                 (p.getFechaFinEstimadaPrograma() == null || !p.getFechaFinEstimadaPrograma().isBefore(effectiveStart)))
                    .distinct()
                    .collect(Collectors.toList());
        }

        // 1. KPI Cards
        long misProgramasActivos = misProgs.stream()
                .filter(p -> p.getEstadoPrograma() != null && "ACTIVO".equalsIgnoreCase(p.getEstadoPrograma().getCodigoEstadoPrograma()))
                .count();

        List<Long> progIds = misProgs.stream().map(Programa::getIdPrograma).toList();
        long totalEmpleadosInscriptos = 0L;
        long certificadosEmitidos = 0L;
        if (!progIds.isEmpty()) {
            totalEmpleadosInscriptos = capacitadoProgramaRepository.countByProgramaIdProgramaInAndFechaBajaCapacitadoPIsNull(progIds);
            certificadosEmitidos = capacitadoProgramaRepository
                    .countByProgramaIdProgramaInAndEstadoCapacitadoProgramaCodigoEstadoCPAndFechaFinCapacitadoPBetweenAndFechaBajaCapacitadoPIsNull(
                            progIds, "COMPLETADO", effectiveStart.atStartOfDay(), effectiveEnd.atTime(LocalTime.MAX));
        }

        double finalizacionPromedio = totalEmpleadosInscriptos > 0
                ? Math.round((certificadosEmitidos * 100.0 / totalEmpleadosInscriptos) * 10.0) / 10.0
                : 0.0;

        // 2. Lista: Mis Programas
        List<CoordinatorProgramItemDTO> misProgramasItems = misProgs.stream()
                .map(p -> {
                    long enrolled = capacitadoProgramaRepository.countByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(p.getIdPrograma());
                    long completed = capacitadoProgramaRepository
                            .countByProgramaIdProgramaAndEstadoCapacitadoProgramaCodigoEstadoCPAndFechaBajaCapacitadoPIsNull(p.getIdPrograma(), "COMPLETADO");
                    int completion = enrolled > 0 ? (int) Math.round((completed * 100.0) / enrolled) : 0;
                    String dateStr = p.getFechaInicioPrograma() != null ? p.getFechaInicioPrograma().toString() : "";
                    String deadlineStr = p.getFechaFinEstimadaPrograma() != null ? p.getFechaFinEstimadaPrograma().toString() : "";
                    String st = p.getEstadoPrograma() != null ? p.getEstadoPrograma().getNombreEstadoPrograma() : "Activo";

                    return CoordinatorProgramItemDTO.builder()
                            .id(p.getIdPrograma())
                            .name(p.getNombrePrograma())
                            .status(st)
                            .completion(completion)
                            .enrolled(enrolled)
                            .completed(completed)
                            .date(dateStr)
                            .deadline(deadlineStr)
                            .build();
                })
                .collect(Collectors.toList());

        // 3. Lista: Atención Requerida (relativo a la fecha de consulta)
        List<AttentionNeededDTO> atencionRequerida = new ArrayList<>();
        LocalDate fechaReferenciaCoord = effectiveEnd;

        for (Programa p : misProgs) {
            List<CapacitadoPrograma> cpList = capacitadoProgramaRepository
                    .findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(p.getIdPrograma());
            for (CapacitadoPrograma cp : cpList) {
                String empName = cp.getCapacitado() != null
                        ? cp.getCapacitado().getNombreCapacitado() + " " + cp.getCapacitado().getApellidoCapacitado()
                        : "Empleado";
                String st = cp.getEstadoCapacitadoPrograma() != null
                        ? cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP()
                        : "";

                if ("SIN_COMENZAR".equalsIgnoreCase(st)) {
                    atencionRequerida.add(AttentionNeededDTO.builder()
                            .id(cp.getIdCapacitadoPrograma())
                            .name(empName)
                            .issue("Aún no ha comenzado")
                            .program(p.getNombrePrograma())
                            .urgency("medium")
                            .build());
                } else if (p.getFechaFinEstimadaPrograma() != null && !"COMPLETADO".equalsIgnoreCase(st)) {
                    long days = ChronoUnit.DAYS.between(fechaReferenciaCoord, p.getFechaFinEstimadaPrograma());
                    if (days <= 5 && days >= 0) {
                        atencionRequerida.add(AttentionNeededDTO.builder()
                                .id(cp.getIdCapacitadoPrograma())
                                .name(empName)
                                .issue(days + " días para fecha límite")
                                .program(p.getNombrePrograma())
                                .urgency(days <= 3 ? "high" : "medium")
                                .build());
                    }
                }
            }
        }
        if (atencionRequerida.size() > 5) {
            atencionRequerida = atencionRequerida.subList(0, 5);
        }

        // 4. Gráfico: Distribución de Estados de Empleados
        long countCompletado = certificadosEmitidos;
        long countEnProgreso = 0L;
        long countSinComenzar = 0L;
        if (!progIds.isEmpty()) {
            countEnProgreso = capacitadoProgramaRepository
                    .countByProgramaIdProgramaInAndEstadoCapacitadoProgramaCodigoEstadoCPAndFechaBajaCapacitadoPIsNull(progIds, "EN_PROGRESO");
            countSinComenzar = capacitadoProgramaRepository
                    .countByProgramaIdProgramaInAndEstadoCapacitadoProgramaCodigoEstadoCPAndFechaBajaCapacitadoPIsNull(progIds, "SIN_COMENZAR");
        }

        List<StatusDistributionDTO> distribucionEmpleados = List.of(
                StatusDistributionDTO.builder().name("Completado").value(countCompletado).color("#10B981").build(),
                StatusDistributionDTO.builder().name("En Progreso").value(countEnProgreso).color("#3B82F6").build(),
                StatusDistributionDTO.builder().name("Sin Comenzar").value(countSinComenzar).color("#F59E0B").build()
        );

        return CoordinatorDashboardDTO.builder()
                .coordinadorId(coordinadorId)
                .coordinadorNombre(coordinadorNombre)
                .misProgramasActivos(misProgramasActivos)
                .totalEmpleadosInscriptos(totalEmpleadosInscriptos)
                .finalizacionPromedio(finalizacionPromedio)
                .certificadosEmitidos(certificadosEmitidos)
                .tendenciaFinalizacion(TrendDTO.builder().value(finalizacionPromedio + "% promedio").up(true).build())
                .tendenciaCertificados(TrendDTO.builder().value("+" + certificadosEmitidos + " emitidos").up(true).build())
                .misProgramas(misProgramasItems)
                .atencionRequerida(atencionRequerida)
                .distribucionEmpleados(distribucionEmpleados)
                .build();
    }
}
