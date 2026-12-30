package org.example.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.reportes.*;
import org.example.entity.*;
import org.example.repository.*;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReportesService {

    @PersistenceContext
    private final EntityManager entityManager;

    private final ExportacionService exportacionService;
    private final UserRepository userRepository;
    private final EmpresaRepository empresaRepository;
    private final ProgramaRepository programaRepository;
    private final CapacitadoRepository capacitadoRepository;
    private final CapacitadoProgramaRepository capacitadoProgramaRepository;
    private final CapacitacionRepository capacitacionRepository;
    private final IntentoCapacitacionCapacitadoRepository intentoCapacitacionRepository;
    private final IntentoExamenCapacitadoRepository intentoExamenRepository;

    // =========================================================================
    // 1. REPORTE EMPLEADOS (RF01)
    // =========================================================================

    @Transactional(readOnly = true)
    public List<ReporteEmpleadoDTO> obtenerReporteEmpleados(Authentication authentication) {
        return obtenerReporteEmpleados(null, null, null, null, authentication);
    }

    @Transactional(readOnly = true)
    public List<ReporteEmpleadoDTO> obtenerReporteEmpleados(String search, String estado, LocalDate fechaInicio, LocalDate fechaFin, Authentication authentication) {
        if (fechaInicio != null && fechaFin != null && fechaInicio.isAfter(fechaFin)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'");
        }
        log.info("Obteniendo reporte de desempeño de empleados para usuario: {}. Filtros: search={}, estado={}, fechaInicio={}, fechaFin={}",
                authentication != null ? authentication.getName() : "anónimo", search, estado, fechaInicio, fechaFin);

        boolean isCoordinatorOnly = isCoordinatorOnly(authentication);
        Long coordinatorUserId = isCoordinatorOnly ? getAuthenticatedUserId(authentication) : null;

        StringBuilder jpql = new StringBuilder();
        jpql.append("SELECT cp FROM CapacitadoPrograma cp ")
                .append("JOIN FETCH cp.capacitado c ")
                .append("JOIN FETCH cp.programa p ")
                .append("LEFT JOIN FETCH c.empresa ce ")
                .append("LEFT JOIN FETCH p.empresa pe ")
                .append("LEFT JOIN FETCH cp.estadoCapacitadoPrograma ecp ")
                .append("WHERE cp.fechaBajaCapacitadoP IS NULL ")
                .append("AND c.fechaBajaCapacitado IS NULL ")
                .append("AND p.fechaBajaPrograma IS NULL ")
                .append("AND c.idCapacitado IN (SELECT c2.idCapacitado FROM Capacitado c2 WHERE c2.fechaBajaCapacitado IS NULL) ")
                .append("AND p.idPrograma IN (SELECT p2.idPrograma FROM Programa p2 WHERE p2.fechaBajaPrograma IS NULL) ");

        if (isCoordinatorOnly && coordinatorUserId != null) {
            jpql.append("AND (p.creadoPor.id = :coordUserId OR EXISTS (")
                    .append("  SELECT coordProg FROM CoordinadorPrograma coordProg ")
                    .append("  WHERE coordProg.programa = p ")
                    .append("  AND coordProg.coordinador.usuario.id = :coordUserId ")
                    .append("  AND coordProg.fechaBajaCP IS NULL")
                    .append(")) ");
        }

        jpql.append("ORDER BY c.apellidoCapacitado ASC, c.nombreCapacitado ASC, p.nombrePrograma ASC");

        TypedQuery<CapacitadoPrograma> query = entityManager.createQuery(jpql.toString(), CapacitadoPrograma.class);
        if (isCoordinatorOnly && coordinatorUserId != null) {
            query.setParameter("coordUserId", coordinatorUserId);
        }

        List<CapacitadoPrograma> enrollments = query.getResultList();
        List<ReporteEmpleadoDTO> reportList = new ArrayList<>(enrollments.size());

        for (CapacitadoPrograma cp : enrollments) {
            Capacitado c = cp.getCapacitado();
            Programa p = cp.getPrograma();

            // Total modules in program
            int totalSimulaciones = p.getProgramaCapacitaciones() != null ?
                    (int) p.getProgramaCapacitaciones().stream().filter(pc -> pc.getFechaBajaPC() == null).count() : 0;
            int totalExamenes = p.getProgramaExamenes() != null ?
                    (int) p.getProgramaExamenes().stream().filter(pe -> pe.getFechaBajaPE() == null).count() : 0;
            int totalModulos = totalSimulaciones + totalExamenes;

            // Approved modules in program for this employee
            int simulacionesAprobadas = 0;
            if (p.getProgramaCapacitaciones() != null) {
                for (ProgramaCapacitacion pc : p.getProgramaCapacitaciones()) {
                    if (pc.getFechaBajaPC() == null) {
                        boolean aprobada = intentoCapacitacionRepository
                                .existsByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNull(
                                        pc.getIdProgramaCapacitacion(), c.getIdCapacitado(), "APROBADO");
                        if (aprobada) {
                            simulacionesAprobadas++;
                        }
                    }
                }
            }

            int examenesAprobados = 0;
            if (p.getProgramaExamenes() != null) {
                for (ProgramaExamen pe : p.getProgramaExamenes()) {
                    if (pe.getFechaBajaPE() == null) {
                        boolean aprobado = intentoExamenRepository
                                .existsByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndEstadoIntentoExamenCodigoEstadoIntentoExamenAndFechaBajaIECIsNull(
                                        pe.getIdProgramaExamen(), c.getIdCapacitado(), "APROBADO");
                        if (aprobado) {
                            examenesAprobados++;
                        }
                    }
                }
            }

            // Total attempts for this employee in this program
            long intentosVR = 0;
            if (p.getProgramaCapacitaciones() != null) {
                for (ProgramaCapacitacion pc : p.getProgramaCapacitaciones()) {
                    if (pc.getFechaBajaPC() == null) {
                        intentosVR += intentoCapacitacionRepository
                                .countByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNull(
                                        pc.getIdProgramaCapacitacion(), c.getIdCapacitado());
                    }
                }
            }

            long intentosExamen = 0;
            if (p.getProgramaExamenes() != null) {
                for (ProgramaExamen pe : p.getProgramaExamenes()) {
                    if (pe.getFechaBajaPE() == null) {
                        intentosExamen += intentoExamenRepository
                                .countByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNull(
                                        pe.getIdProgramaExamen(), c.getIdCapacitado());
                    }
                }
            }

            // Progress percentage
            double progresoPorcentaje = 0.0;
            if (totalModulos > 0) {
                progresoPorcentaje = ((double) (simulacionesAprobadas + examenesAprobados) / totalModulos) * 100.0;
                if (progresoPorcentaje > 100.0) progresoPorcentaje = 100.0;
            } else if (cp.getEstadoCapacitadoPrograma() != null &&
                    "COMPLETADO".equalsIgnoreCase(cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP())) {
                progresoPorcentaje = 100.0;
            }

            // Ultima actividad
            LocalDateTime ultimaActividad = cp.getFechaFinCapacitadoP();
            if (ultimaActividad == null) {
                ultimaActividad = cp.getFechaInicioCapacitadoP();
            }

            // Company name
            String empresaNombre = "-";
            if (c.getEmpresa() != null && c.getEmpresa().getRazonSocialEmpresa() != null) {
                empresaNombre = c.getEmpresa().getRazonSocialEmpresa();
            } else if (p.getEmpresa() != null && p.getEmpresa().getRazonSocialEmpresa() != null) {
                empresaNombre = p.getEmpresa().getRazonSocialEmpresa();
            }

            String estadoDesc = cp.getEstadoCapacitadoPrograma() != null ?
                    (cp.getEstadoCapacitadoPrograma().getNombreEstadoCP() != null ?
                            cp.getEstadoCapacitadoPrograma().getNombreEstadoCP() :
                            cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP()) : "SIN_COMENZAR";

            ReporteEmpleadoDTO dto = ReporteEmpleadoDTO.builder()
                    .idEmpleado(c.getIdCapacitado())
                    .nombreCompleto(c.getNombreCapacitado() + " " + c.getApellidoCapacitado())
                    .email(c.getEmailCapacitado())
                    .empresaNombre(empresaNombre)
                    .idPrograma(p.getIdPrograma())
                    .nombrePrograma(p.getNombrePrograma())
                    .estadoPrograma(estadoDesc)
                    .progresoPorcentaje(Math.round(progresoPorcentaje * 10.0) / 10.0)
                    .notaFinal(cp.getNotaFinalCapacitadoP())
                    .notaSimulacion(cp.getNotaSimulacion())
                    .notaExamen(cp.getNotaExamen())
                    .simulacionesAprobadas(simulacionesAprobadas)
                    .totalSimulaciones(totalSimulaciones)
                    .examenesAprobados(examenesAprobados)
                    .totalExamenes(totalExamenes)
                    .totalIntentos((int) (intentosVR + intentosExamen))
                    .ultimaActividad(ultimaActividad)
                    .build();

            // Aplicar filtros
            if (search != null && !search.trim().isEmpty()) {
                String term = search.trim().toLowerCase();
                boolean match = (dto.getNombreCompleto() != null && dto.getNombreCompleto().toLowerCase().contains(term))
                        || (dto.getEmail() != null && dto.getEmail().toLowerCase().contains(term))
                        || (dto.getNombrePrograma() != null && dto.getNombrePrograma().toLowerCase().contains(term));
                if (!match) continue;
            }

            if (estado != null && !estado.trim().isEmpty() && !"ALL".equalsIgnoreCase(estado.trim())) {
                String statusFilterNorm = estado.trim();
                String cod = (cp.getEstadoCapacitadoPrograma() != null && cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP() != null)
                        ? cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP() : "";
                String nom = (cp.getEstadoCapacitadoPrograma() != null && cp.getEstadoCapacitadoPrograma().getNombreEstadoCP() != null)
                        ? cp.getEstadoCapacitadoPrograma().getNombreEstadoCP() : "";
                if (!statusFilterNorm.equalsIgnoreCase(cod) && !statusFilterNorm.equalsIgnoreCase(nom) && !statusFilterNorm.equalsIgnoreCase(dto.getEstadoPrograma())) {
                    continue;
                }
            }

            if (fechaInicio != null || fechaFin != null) {
                if (dto.getUltimaActividad() == null) {
                    continue;
                }
                LocalDate actDate = dto.getUltimaActividad().toLocalDate();
                if (fechaInicio != null && actDate.isBefore(fechaInicio)) {
                    continue;
                }
                if (fechaFin != null && actDate.isAfter(fechaFin)) {
                    continue;
                }
            }

            reportList.add(dto);
        }

        return reportList;
    }

    @Transactional(readOnly = true)
    public byte[] exportarReporteEmpleados(String format, Authentication authentication) {
        return exportarReporteEmpleados(format, null, null, null, null, authentication);
    }

    @Transactional(readOnly = true)
    public byte[] exportarReporteEmpleados(String format, String search, String estado, LocalDate fechaInicio, LocalDate fechaFin, Authentication authentication) {
        List<ReporteEmpleadoDTO> data = obtenerReporteEmpleados(search, estado, fechaInicio, fechaFin, authentication);
        if ("csv".equalsIgnoreCase(format)) {
            return exportacionService.exportarEmpleadosCsv(data);
        }
        return exportacionService.exportarEmpleadosPdf(data);
    }

    // =========================================================================
    // 2. REPORTE PROGRAMAS (RF02)
    // =========================================================================

    @Transactional(readOnly = true)
    public List<ReporteProgramaDTO> obtenerReporteProgramas(Authentication authentication) {
        return obtenerReporteProgramas(null, null, null, null, authentication);
    }

    @Transactional(readOnly = true)
    public List<ReporteProgramaDTO> obtenerReporteProgramas(String search, String estado, LocalDate fechaInicio, LocalDate fechaFin, Authentication authentication) {
        if (fechaInicio != null && fechaFin != null && fechaInicio.isAfter(fechaFin)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'");
        }
        log.info("Obteniendo reporte consolidado de programas para usuario: {}. Filtros: search={}, estado={}, fechaInicio={}, fechaFin={}",
                authentication != null ? authentication.getName() : "anónimo", search, estado, fechaInicio, fechaFin);

        boolean isCoordinatorOnly = isCoordinatorOnly(authentication);
        Long coordinatorUserId = isCoordinatorOnly ? getAuthenticatedUserId(authentication) : null;

        StringBuilder jpql = new StringBuilder();
        jpql.append("SELECT DISTINCT p FROM Programa p ")
                .append("LEFT JOIN FETCH p.empresa e ")
                .append("LEFT JOIN FETCH p.estadoPrograma ep ")
                .append("WHERE p.fechaBajaPrograma IS NULL ");

        if (isCoordinatorOnly && coordinatorUserId != null) {
            jpql.append("AND (p.creadoPor.id = :coordUserId OR EXISTS (")
                    .append("  SELECT cp FROM CoordinadorPrograma cp ")
                    .append("  WHERE cp.programa = p ")
                    .append("  AND cp.coordinador.usuario.id = :coordUserId ")
                    .append("  AND cp.fechaBajaCP IS NULL")
                    .append(")) ");
        }

        jpql.append("ORDER BY p.nombrePrograma ASC");

        TypedQuery<Programa> query = entityManager.createQuery(jpql.toString(), Programa.class);
        if (isCoordinatorOnly && coordinatorUserId != null) {
            query.setParameter("coordUserId", coordinatorUserId);
        }

        List<Programa> programas = query.getResultList();
        List<ReporteProgramaDTO> reportList = new ArrayList<>(programas.size());

        for (Programa p : programas) {
            List<CapacitadoPrograma> cpList = capacitadoProgramaRepository
                    .findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(p.getIdPrograma());

            int inscriptos = cpList.size();
            int completados = 0;
            int enProgreso = 0;
            int noIniciados = 0;
            int reprobados = 0;

            double sumaNotaFinal = 0.0;
            int countNotaFinal = 0;

            double sumaNotaSim = 0.0;
            int countNotaSim = 0;

            double sumaNotaExamen = 0.0;
            int countNotaExamen = 0;

            for (CapacitadoPrograma cp : cpList) {
                String codEstado = (cp.getEstadoCapacitadoPrograma() != null && cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP() != null)
                        ? cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP().toUpperCase()
                        : "SIN_COMENZAR";

                if ("COMPLETADO".equals(codEstado)) {
                    completados++;
                } else if ("EN_PROGRESO".equals(codEstado)) {
                    enProgreso++;
                } else if ("PENDIENTE".equals(codEstado) || "SIN_COMENZAR".equals(codEstado)) {
                    noIniciados++;
                } else if ("REPROBADO".equals(codEstado) || "FALLADO".equals(codEstado)) {
                    reprobados++;
                }

                if (cp.getNotaFinalCapacitadoP() != null) {
                    sumaNotaFinal += cp.getNotaFinalCapacitadoP();
                    countNotaFinal++;
                }
                if (cp.getNotaSimulacion() != null) {
                    sumaNotaSim += cp.getNotaSimulacion();
                    countNotaSim++;
                }
                if (cp.getNotaExamen() != null) {
                    sumaNotaExamen += cp.getNotaExamen();
                    countNotaExamen++;
                }
            }

            double tasaCompletitud = inscriptos > 0 ? ((double) completados / inscriptos) * 100.0 : 0.0;
            Double promNotaFinal = countNotaFinal > 0 ? (Math.round((sumaNotaFinal / countNotaFinal) * 10.0) / 10.0) : null;
            Double promNotaSim = countNotaSim > 0 ? (Math.round((sumaNotaSim / countNotaSim) * 10.0) / 10.0) : null;
            Double promNotaExamen = countNotaExamen > 0 ? (Math.round((sumaNotaExamen / countNotaExamen) * 10.0) / 10.0) : null;

            int totalSimulaciones = p.getProgramaCapacitaciones() != null ?
                    (int) p.getProgramaCapacitaciones().stream().filter(pc -> pc.getFechaBajaPC() == null).count() : 0;
            int totalExamenes = p.getProgramaExamenes() != null ?
                    (int) p.getProgramaExamenes().stream().filter(pe -> pe.getFechaBajaPE() == null).count() : 0;

            String coordNames = "-";
            if (p.getCoordinadorProgramas() != null) {
                List<String> names = p.getCoordinadorProgramas().stream()
                        .filter(cp -> cp.getFechaBajaCP() == null && cp.getCoordinador() != null)
                        .map(cp -> cp.getCoordinador().getNombreCoordinador() + " " + cp.getCoordinador().getApellidoCoordinador())
                        .distinct()
                        .collect(Collectors.toList());
                if (!names.isEmpty()) {
                    coordNames = String.join(", ", names);
                }
            }

            ReporteProgramaDTO dto = ReporteProgramaDTO.builder()
                    .idPrograma(p.getIdPrograma())
                    .nombrePrograma(p.getNombrePrograma())
                    .empresaNombre(p.getEmpresa() != null ? p.getEmpresa().getRazonSocialEmpresa() : "-")
                    .estado(p.getEstadoPrograma() != null ? p.getEstadoPrograma().getNombreEstadoPrograma() : "-")
                    .fechaInicio(p.getFechaInicioPrograma())
                    .fechaFinEstimada(p.getFechaFinEstimadaPrograma())
                    .totalInscriptos(inscriptos)
                    .totalCompletados(completados)
                    .totalEnProgreso(enProgreso)
                    .totalNoIniciados(noIniciados)
                    .totalReprobados(reprobados)
                    .tasaCompletitud(Math.round(tasaCompletitud * 10.0) / 10.0)
                    .promedioNotaFinal(promNotaFinal)
                    .promedioNotaSimulacion(promNotaSim)
                    .promedioNotaExamen(promNotaExamen)
                    .totalModulos(totalSimulaciones + totalExamenes)
                    .coordinadores(coordNames)
                    .build();

            // Aplicar filtros
            if (search != null && !search.trim().isEmpty()) {
                String term = search.trim().toLowerCase();
                boolean match = (dto.getNombrePrograma() != null && dto.getNombrePrograma().toLowerCase().contains(term))
                        || (dto.getCoordinadores() != null && dto.getCoordinadores().toLowerCase().contains(term));
                if (!match) continue;
            }

            if (estado != null && !estado.trim().isEmpty() && !"ALL".equalsIgnoreCase(estado.trim())) {
                String statusFilterNorm = estado.trim();
                String cod = (p.getEstadoPrograma() != null && p.getEstadoPrograma().getCodigoEstadoPrograma() != null)
                        ? p.getEstadoPrograma().getCodigoEstadoPrograma() : "";
                String nom = (p.getEstadoPrograma() != null && p.getEstadoPrograma().getNombreEstadoPrograma() != null)
                        ? p.getEstadoPrograma().getNombreEstadoPrograma() : "";
                if (!statusFilterNorm.equalsIgnoreCase(cod) && !statusFilterNorm.equalsIgnoreCase(nom) && !statusFilterNorm.equalsIgnoreCase(dto.getEstado())) {
                    continue;
                }
            }

            if (fechaInicio != null || fechaFin != null) {
                if (fechaInicio != null && dto.getFechaFinEstimada() != null && dto.getFechaFinEstimada().isBefore(fechaInicio)) {
                    continue;
                }
                if (fechaFin != null && dto.getFechaInicio() != null && dto.getFechaInicio().isAfter(fechaFin)) {
                    continue;
                }
            }

            reportList.add(dto);
        }

        return reportList;
    }

    @Transactional(readOnly = true)
    public byte[] exportarReporteProgramas(String format, Authentication authentication) {
        return exportarReporteProgramas(format, null, null, null, null, authentication);
    }

    @Transactional(readOnly = true)
    public byte[] exportarReporteProgramas(String format, String search, String estado, LocalDate fechaInicio, LocalDate fechaFin, Authentication authentication) {
        List<ReporteProgramaDTO> data = obtenerReporteProgramas(search, estado, fechaInicio, fechaFin, authentication);
        if ("csv".equalsIgnoreCase(format)) {
            return exportacionService.exportarProgramasCsv(data);
        }
        return exportacionService.exportarProgramasPdf(data);
    }

    // =========================================================================
    // 3. REPORTE GLOBAL SYSADMIN (RF04 & RF05)
    // =========================================================================

    @Transactional(readOnly = true)
    public ReporteGlobalDTO obtenerReporteGlobal(LocalDate fechaInicio, LocalDate fechaFin, Long empresaId, String categoria) {
        if (fechaInicio != null && fechaFin != null && fechaInicio.isAfter(fechaFin)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'");
        }
        log.info("Generando reporte global de plataforma. Filtros: fechaInicio={}, fechaFin={}, empresaId={}, categoria={}",
                fechaInicio, fechaFin, empresaId, categoria);

        LocalDate effectiveEnd = (fechaFin != null) ? fechaFin : LocalDate.now();
        LocalDate effectiveStart = (fechaInicio != null) ? fechaInicio : effectiveEnd.minusDays(29);
        LocalDateTime fechaDesde = effectiveStart.atStartOfDay();
        LocalDateTime fechaHasta = effectiveEnd.atTime(23, 59, 59);
        String catNormalized = (categoria != null && !categoria.isBlank()) ? categoria.trim().toLowerCase() : null;

        // 1. Total Empresas Activas (registradas en el período)
        StringBuilder jpqlEmpresas = new StringBuilder("SELECT COUNT(e) FROM Empresa e WHERE e.fechaBajaEmpresa IS NULL ");
        if (empresaId != null) {
            jpqlEmpresas.append("AND e.idEmpresa = :empresaId ");
        }
        if (fechaDesde != null) {
            jpqlEmpresas.append("AND e.fechaAltaEmpresa >= :fechaDesde ");
        }
        if (fechaHasta != null) {
            jpqlEmpresas.append("AND e.fechaAltaEmpresa <= :fechaHasta ");
        }
        TypedQuery<Long> qEmp = entityManager.createQuery(jpqlEmpresas.toString(), Long.class);
        if (empresaId != null) qEmp.setParameter("empresaId", empresaId);
        if (fechaDesde != null) qEmp.setParameter("fechaDesde", fechaDesde);
        if (fechaHasta != null) qEmp.setParameter("fechaHasta", fechaHasta);
        int totalEmpresasActivas = qEmp.getSingleResult().intValue();

        // 2. Total Empleados Registrados (dados de alta en el período)
        StringBuilder jpqlEmpleados = new StringBuilder("SELECT COUNT(c) FROM Capacitado c WHERE c.fechaBajaCapacitado IS NULL ");
        if (empresaId != null) {
            jpqlEmpleados.append("AND c.empresa.idEmpresa = :empresaId ");
        }
        if (fechaDesde != null) {
            jpqlEmpleados.append("AND c.fechaAltaCapacitado >= :fechaDesde ");
        }
        if (fechaHasta != null) {
            jpqlEmpleados.append("AND c.fechaAltaCapacitado <= :fechaHasta ");
        }
        TypedQuery<Long> qEmpl = entityManager.createQuery(jpqlEmpleados.toString(), Long.class);
        if (empresaId != null) qEmpl.setParameter("empresaId", empresaId);
        if (fechaDesde != null) qEmpl.setParameter("fechaDesde", fechaDesde);
        if (fechaHasta != null) qEmpl.setParameter("fechaHasta", fechaHasta);
        int totalEmpleadosRegistrados = qEmpl.getSingleResult().intValue();

        // 3. Total Programas Activos (vigentes en el período)
        StringBuilder jpqlProgramas = new StringBuilder("SELECT COUNT(p) FROM Programa p WHERE p.fechaBajaPrograma IS NULL ")
                .append("AND LOWER(p.estadoPrograma.codigoEstadoPrograma) = 'activo' ");
        if (empresaId != null) {
            jpqlProgramas.append("AND p.empresa.idEmpresa = :empresaId ");
        }
        if (effectiveEnd != null) {
            jpqlProgramas.append("AND (p.fechaInicioPrograma IS NULL OR p.fechaInicioPrograma <= :effectiveEnd) ");
        }
        if (effectiveStart != null) {
            jpqlProgramas.append("AND (p.fechaFinEstimadaPrograma IS NULL OR p.fechaFinEstimadaPrograma >= :effectiveStart) ");
        }
        TypedQuery<Long> qProg = entityManager.createQuery(jpqlProgramas.toString(), Long.class);
        if (empresaId != null) qProg.setParameter("empresaId", empresaId);
        if (effectiveEnd != null) qProg.setParameter("effectiveEnd", effectiveEnd);
        if (effectiveStart != null) qProg.setParameter("effectiveStart", effectiveStart);
        int totalProgramasActivos = qProg.getSingleResult().intValue();

        // 4. Simulaciones VR Ejecutadas y Aprobadas
        StringBuilder jpqlVR = new StringBuilder("SELECT icc FROM IntentoCapacitacionCapacitado icc ")
                .append("WHERE icc.fechaBajaIntentoCC IS NULL ");
        if (empresaId != null) {
            jpqlVR.append("AND icc.empresa.idEmpresa = :empresaId ");
        }
        if (fechaDesde != null) {
            jpqlVR.append("AND icc.fechaInicioIntentoCC >= :fechaDesde ");
        }
        if (fechaHasta != null) {
            jpqlVR.append("AND icc.fechaInicioIntentoCC <= :fechaHasta ");
        }
        if (catNormalized != null) {
            jpqlVR.append("AND LOWER(icc.capacitacion.dificultadCapacitacion) = :catNormalized ");
        }

        TypedQuery<IntentoCapacitacionCapacitado> qVR = entityManager.createQuery(jpqlVR.toString(), IntentoCapacitacionCapacitado.class);
        if (empresaId != null) qVR.setParameter("empresaId", empresaId);
        if (fechaDesde != null) qVR.setParameter("fechaDesde", fechaDesde);
        if (fechaHasta != null) qVR.setParameter("fechaHasta", fechaHasta);
        if (catNormalized != null) qVR.setParameter("catNormalized", catNormalized);

        List<IntentoCapacitacionCapacitado> intentosVR = qVR.getResultList();
        int totalSimulacionesEjecutadas = intentosVR.size();
        long simulacionesAprobadas = intentosVR.stream()
                .filter(i -> i.getEstadoIntentoCapacitacionCapacitado() != null &&
                        "APROBADO".equalsIgnoreCase(i.getEstadoIntentoCapacitacionCapacitado().getCodigoEstadoIntentoCC()))
                .count();
        double tasaAprobacionVR = totalSimulacionesEjecutadas > 0 ?
                ((double) simulacionesAprobadas / totalSimulacionesEjecutadas) * 100.0 : 0.0;

        // 5. Exámenes Rendidos y Aprobados
        StringBuilder jpqlEx = new StringBuilder("SELECT iec FROM IntentoExamenCapacitado iec ")
                .append("WHERE iec.fechaBajaIEC IS NULL ");
        if (empresaId != null) {
            jpqlEx.append("AND iec.empresa.idEmpresa = :empresaId ");
        }
        if (fechaDesde != null) {
            jpqlEx.append("AND iec.fechaInicioIEC >= :fechaDesde ");
        }
        if (fechaHasta != null) {
            jpqlEx.append("AND iec.fechaInicioIEC <= :fechaHasta ");
        }

        TypedQuery<IntentoExamenCapacitado> qEx = entityManager.createQuery(jpqlEx.toString(), IntentoExamenCapacitado.class);
        if (empresaId != null) qEx.setParameter("empresaId", empresaId);
        if (fechaDesde != null) qEx.setParameter("fechaDesde", fechaDesde);
        if (fechaHasta != null) qEx.setParameter("fechaHasta", fechaHasta);

        List<IntentoExamenCapacitado> intentosEx = qEx.getResultList();
        int totalExamenesRendidos = intentosEx.size();
        long examenesAprobados = intentosEx.stream()
                .filter(i -> i.getEstadoIntentoExamen() != null &&
                        "APROBADO".equalsIgnoreCase(i.getEstadoIntentoExamen().getCodigoEstadoIntentoExamen()))
                .count();
        double tasaAprobacionExamenes = totalExamenesRendidos > 0 ?
                ((double) examenesAprobados / totalExamenesRendidos) * 100.0 : 0.0;

        // 6. Desglose por Empresa
        String jpqlListEmp = "SELECT e FROM Empresa e WHERE e.fechaBajaEmpresa IS NULL " +
                (empresaId != null ? "AND e.idEmpresa = :empresaId " : "") +
                "ORDER BY e.razonSocialEmpresa ASC";
        TypedQuery<Empresa> qListEmp = entityManager.createQuery(jpqlListEmp, Empresa.class);
        if (empresaId != null) qListEmp.setParameter("empresaId", empresaId);
        List<Empresa> empresas = qListEmp.getResultList();

        List<EmpresaResumenReporteDTO> empresasDesglose = new ArrayList<>();
        for (Empresa emp : empresas) {
            Long eId = emp.getIdEmpresa();

            // Total empleados dados de alta en esta empresa en el período
            TypedQuery<Long> qEmpCount = entityManager.createQuery(
                    "SELECT COUNT(c) FROM Capacitado c WHERE c.fechaBajaCapacitado IS NULL AND c.empresa.idEmpresa = :eId " +
                    (fechaDesde != null ? "AND c.fechaAltaCapacitado >= :fechaDesde " : "") +
                    (fechaHasta != null ? "AND c.fechaAltaCapacitado <= :fechaHasta " : ""), Long.class);
            qEmpCount.setParameter("eId", eId);
            if (fechaDesde != null) qEmpCount.setParameter("fechaDesde", fechaDesde);
            if (fechaHasta != null) qEmpCount.setParameter("fechaHasta", fechaHasta);
            int empCount = qEmpCount.getSingleResult().intValue();

            // Total programas activos en esta empresa vigentes en el período
            TypedQuery<Long> qProgCount = entityManager.createQuery(
                    "SELECT COUNT(p) FROM Programa p WHERE p.fechaBajaPrograma IS NULL AND p.empresa.idEmpresa = :eId " +
                    "AND LOWER(p.estadoPrograma.codigoEstadoPrograma) = 'activo' " +
                    (effectiveEnd != null ? "AND (p.fechaInicioPrograma IS NULL OR p.fechaInicioPrograma <= :effectiveEnd) " : "") +
                    (effectiveStart != null ? "AND (p.fechaFinEstimadaPrograma IS NULL OR p.fechaFinEstimadaPrograma >= :effectiveStart) " : ""), Long.class);
            qProgCount.setParameter("eId", eId);
            if (effectiveEnd != null) qProgCount.setParameter("effectiveEnd", effectiveEnd);
            if (effectiveStart != null) qProgCount.setParameter("effectiveStart", effectiveStart);
            int progCount = qProgCount.getSingleResult().intValue();

            // Ejecuciones VR en esta empresa (filtradas por fecha y categoría si aplica)
            long vrExecs = intentosVR.stream()
                    .filter(i -> i.getEmpresa() != null && eId.equals(i.getEmpresa().getIdEmpresa()))
                    .count();

            // Promedio nota en esta empresa
            TypedQuery<Double> qNotaProm = entityManager.createQuery(
                    "SELECT AVG(cp.notaFinalCapacitadoP) FROM CapacitadoPrograma cp " +
                            "WHERE cp.fechaBajaCapacitadoP IS NULL AND cp.programa.empresa.idEmpresa = :eId AND cp.notaFinalCapacitadoP IS NOT NULL", Double.class);
            qNotaProm.setParameter("eId", eId);
            Double notaProm = qNotaProm.getSingleResult();

            empresasDesglose.add(EmpresaResumenReporteDTO.builder()
                    .empresaId(eId)
                    .razonSocial(emp.getRazonSocialEmpresa())
                    .totalEmpleados(empCount)
                    .totalProgramas(progCount)
                    .ejecucionesVR((int) vrExecs)
                    .promedioNota(notaProm != null ? Math.round(notaProm * 10.0) / 10.0 : 0.0)
                    .build());
        }

        // 7. Desglose por Simulación VR
        StringBuilder jpqlCap = new StringBuilder("SELECT c FROM Capacitacion c WHERE c.fechaBajaCapacitacion IS NULL ");
        if (catNormalized != null) {
            jpqlCap.append("AND LOWER(c.dificultadCapacitacion) = :catNormalized ");
        }
        jpqlCap.append("ORDER BY c.nombreCapacitacion ASC");

        TypedQuery<Capacitacion> qCap = entityManager.createQuery(jpqlCap.toString(), Capacitacion.class);
        if (catNormalized != null) qCap.setParameter("catNormalized", catNormalized);
        List<Capacitacion> capacitaciones = qCap.getResultList();

        List<SimulacionUsoReporteDTO> simulacionesDesglose = new ArrayList<>();
        for (Capacitacion cap : capacitaciones) {
            List<IntentoCapacitacionCapacitado> intentosCap = intentosVR.stream()
                    .filter(i -> i.getCapacitacion() != null && cap.getIdCapacitacion().equals(i.getCapacitacion().getIdCapacitacion()))
                    .toList();

            int totalEjecuciones = intentosCap.size();
            long aprobados = intentosCap.stream()
                    .filter(i -> i.getEstadoIntentoCapacitacionCapacitado() != null &&
                            "APROBADO".equalsIgnoreCase(i.getEstadoIntentoCapacitacionCapacitado().getCodigoEstadoIntentoCC()))
                    .count();
            double tasaAprobacion = totalEjecuciones > 0 ? ((double) aprobados / totalEjecuciones) * 100.0 : 0.0;

            simulacionesDesglose.add(SimulacionUsoReporteDTO.builder()
                    .idCapacitacion(cap.getIdCapacitacion())
                    .nombre(cap.getNombreCapacitacion())
                    .dificultad(cap.getDificultadCapacitacion() != null ? cap.getDificultadCapacitacion() : "-")
                    .totalEjecuciones(totalEjecuciones)
                    .tasaAprobacion(Math.round(tasaAprobacion * 10.0) / 10.0)
                    .build());
        }

        return ReporteGlobalDTO.builder()
                .totalEmpresasActivas(totalEmpresasActivas)
                .totalEmpleadosRegistrados(totalEmpleadosRegistrados)
                .totalProgramasActivos(totalProgramasActivos)
                .totalSimulacionesEjecutadas(totalSimulacionesEjecutadas)
                .totalExamenesRendidos(totalExamenesRendidos)
                .tasaAprobacionVR(Math.round(tasaAprobacionVR * 10.0) / 10.0)
                .tasaAprobacionExamenes(Math.round(tasaAprobacionExamenes * 10.0) / 10.0)
                .empresasDesglose(empresasDesglose)
                .simulacionesDesglose(simulacionesDesglose)
                .build();
    }

    @Transactional(readOnly = true)
    public byte[] exportarReporteGlobal(String format, LocalDate fechaInicio, LocalDate fechaFin, Long empresaId, String categoria) {
        ReporteGlobalDTO data = obtenerReporteGlobal(fechaInicio, fechaFin, empresaId, categoria);
        if ("csv".equalsIgnoreCase(format)) {
            return exportacionService.exportarGlobalCsv(data);
        }
        return exportacionService.exportarGlobalPdf(data);
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================

    private boolean isCoordinatorOnly(Authentication authentication) {
        if (authentication == null) return false;
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        boolean hasCoordinator = authorities.stream().anyMatch(a -> "ROLE_COORDINATOR".equalsIgnoreCase(a.getAuthority()));
        boolean hasAdminOrCompany = authorities.stream()
                .anyMatch(a -> "ROLE_ADMIN".equalsIgnoreCase(a.getAuthority()) || "ROLE_COMPANY".equalsIgnoreCase(a.getAuthority()));
        return hasCoordinator && !hasAdminOrCompany;
    }

    private Long getAuthenticatedUserId(Authentication authentication) {
        if (authentication == null) return null;
        return userRepository.findByUsername(authentication.getName())
                .map(AppUser::getId)
                .orElse(null);
    }
}
