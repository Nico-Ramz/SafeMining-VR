package org.example.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.example.dto.reportes.ReporteEmpleadoDTO;
import org.example.dto.reportes.ReporteGlobalDTO;
import org.example.dto.reportes.ReporteProgramaDTO;
import org.example.entity.*;
import org.example.repository.*;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportesServiceTest {

    @Mock private EntityManager entityManager;
    @Mock private ExportacionService exportacionService;
    @Mock private UserRepository userRepository;
    @Mock private EmpresaRepository empresaRepository;
    @Mock private ProgramaRepository programaRepository;
    @Mock private CapacitadoRepository capacitadoRepository;
    @Mock private CapacitadoProgramaRepository capacitadoProgramaRepository;
    @Mock private CapacitacionRepository capacitacionRepository;
    @Mock private IntentoCapacitacionCapacitadoRepository intentoCapacitacionRepository;
    @Mock private IntentoExamenCapacitadoRepository intentoExamenRepository;
    @Mock private Authentication authentication;

    @Mock private TypedQuery<CapacitadoPrograma> typedQueryCapProg;
    @Mock private TypedQuery<Programa> typedQueryProg;
    @Mock private TypedQuery<Long> typedQueryLong;
    @Mock private TypedQuery<Double> typedQueryDouble;
    @Mock private TypedQuery<IntentoCapacitacionCapacitado> typedQueryIntentoCap;
    @Mock private TypedQuery<IntentoExamenCapacitado> typedQueryIntentoEx;
    @Mock private TypedQuery<Empresa> typedQueryEmpresa;
    @Mock private TypedQuery<Capacitacion> typedQueryCapacitacion;

    @InjectMocks
    private ReportesService reportesService;

    private Empresa testEmpresa;
    private Capacitado testCapacitado;
    private Programa testPrograma;
    private CapacitadoPrograma testCapacitadoPrograma;
    private EstadoCapacitadoPrograma estadoEnProgreso;

    @BeforeEach
    void setUp() {
        testEmpresa = Empresa.builder()
                .idEmpresa(1L)
                .razonSocialEmpresa("Minera San Juan S.A.")
                .build();

        testCapacitado = Capacitado.builder()
                .idCapacitado(100L)
                .nombreCapacitado("Carlos")
                .apellidoCapacitado("Gonzalez")
                .emailCapacitado("carlos@minerasj.com")
                .empresa(testEmpresa)
                .build();

        estadoEnProgreso = EstadoCapacitadoPrograma.builder()
                .idEstadoCP(1L)
                .codigoEstadoCP("EN_PROGRESO")
                .nombreEstadoCP("En Progreso")
                .build();

        ProgramaCapacitacion pc = ProgramaCapacitacion.builder()
                .idProgramaCapacitacion(201L)
                .build();

        ProgramaExamen pe = ProgramaExamen.builder()
                .idProgramaExamen(301L)
                .build();

        testPrograma = Programa.builder()
                .idPrograma(50L)
                .nombrePrograma("Seguridad en Túneles")
                .empresa(testEmpresa)
                .programaCapacitaciones(List.of(pc))
                .programaExamenes(List.of(pe))
                .build();

        testCapacitadoPrograma = CapacitadoPrograma.builder()
                .idCapacitadoPrograma(1L)
                .capacitado(testCapacitado)
                .programa(testPrograma)
                .estadoCapacitadoPrograma(estadoEnProgreso)
                .notaFinalCapacitadoP(85.0f)
                .notaSimulacion(90.0f)
                .notaExamen(80.0f)
                .fechaInicioCapacitadoP(LocalDateTime.of(2026, 8, 1, 10, 0))
                .fechaFinCapacitadoP(LocalDateTime.of(2026, 8, 10, 16, 0))
                .build();
    }

    // =========================================================================
    // 1. REPORTE EMPLEADOS
    // =========================================================================

    @Test
    @DisplayName("Reporte Empleados: Rol Empresa mapea métricas correctamente respetando aislamiento")
    void testObtenerReporteEmpleados_CompanyRole_Success() {
        // Setup authentication as ROLE_COMPANY
        List authorities = List.of(new SimpleGrantedAuthority("ROLE_COMPANY"));
        when(authentication.getAuthorities()).thenReturn(authorities);
        when(authentication.getName()).thenReturn("admin@minerasj.com");

        when(entityManager.createQuery(anyString(), eq(CapacitadoPrograma.class)))
                .thenReturn(typedQueryCapProg);
        when(typedQueryCapProg.getResultList()).thenReturn(List.of(testCapacitadoPrograma));

        // Mock simulation and exam attempts
        when(intentoCapacitacionRepository
                .existsByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNull(
                        eq(201L), eq(100L), eq("APROBADO"))).thenReturn(true);
        when(intentoExamenRepository
                .existsByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndEstadoIntentoExamenCodigoEstadoIntentoExamenAndFechaBajaIECIsNull(
                        eq(301L), eq(100L), eq("APROBADO"))).thenReturn(true);

        when(intentoCapacitacionRepository
                .countByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNull(
                        eq(201L), eq(100L))).thenReturn(2L);
        when(intentoExamenRepository
                .countByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNull(
                        eq(301L), eq(100L))).thenReturn(1L);

        List<ReporteEmpleadoDTO> reporte = reportesService.obtenerReporteEmpleados(authentication);

        assertNotNull(reporte);
        assertEquals(1, reporte.size());

        ReporteEmpleadoDTO emp = reporte.get(0);
        assertEquals(100L, emp.getIdEmpleado());
        assertEquals("Carlos Gonzalez", emp.getNombreCompleto());
        assertEquals("carlos@minerasj.com", emp.getEmail());
        assertEquals("Minera San Juan S.A.", emp.getEmpresaNombre());
        assertEquals(50L, emp.getIdPrograma());
        assertEquals("Seguridad en Túneles", emp.getNombrePrograma());
        assertEquals(100.0, emp.getProgresoPorcentaje()); // 2 approved / 2 total = 100%
        assertEquals(85.0f, emp.getNotaFinal());
        assertEquals(90.0f, emp.getNotaSimulacion());
        assertEquals(80.0f, emp.getNotaExamen());
        assertEquals(1, emp.getSimulacionesAprobadas());
        assertEquals(1, emp.getTotalSimulaciones());
        assertEquals(1, emp.getExamenesAprobados());
        assertEquals(1, emp.getTotalExamenes());
        assertEquals(3, emp.getTotalIntentos());
    }

    @Test
    @DisplayName("Reporte Empleados: Rol Coordinador aplica restricción de programas asignados")
    void testObtenerReporteEmpleados_CoordinatorRole_RestrictsToCoordinator() {
        List authorities = List.of(new SimpleGrantedAuthority("ROLE_COORDINATOR"));
        when(authentication.getAuthorities()).thenReturn(authorities);
        when(authentication.getName()).thenReturn("coord@minerasj.com");

        AppUser coordUser = new AppUser();
        coordUser.setId(77L);
        coordUser.setUsername("coord@minerasj.com");
        when(userRepository.findByUsername("coord@minerasj.com")).thenReturn(Optional.of(coordUser));

        when(entityManager.createQuery(anyString(), eq(CapacitadoPrograma.class)))
                .thenReturn(typedQueryCapProg);
        when(typedQueryCapProg.getResultList()).thenReturn(Collections.emptyList());

        List<ReporteEmpleadoDTO> reporte = reportesService.obtenerReporteEmpleados(authentication);

        assertNotNull(reporte);
        verify(typedQueryCapProg).setParameter("coordUserId", 77L);
    }

    // =========================================================================
    // 2. REPORTE PROGRAMAS
    // =========================================================================

    @Test
    @DisplayName("Reporte Programas: Calcula inscriptos, completados, tasa de completitud y notas promedio")
    void testObtenerReporteProgramas_Calculations() {
        List authorities = List.of(new SimpleGrantedAuthority("ROLE_COMPANY"));
        when(authentication.getAuthorities()).thenReturn(authorities);
        when(authentication.getName()).thenReturn("admin@minerasj.com");

        when(entityManager.createQuery(anyString(), eq(Programa.class))).thenReturn(typedQueryProg);
        when(typedQueryProg.getResultList()).thenReturn(List.of(testPrograma));

        EstadoCapacitadoPrograma estadoCompletado = EstadoCapacitadoPrograma.builder()
                .codigoEstadoCP("COMPLETADO")
                .nombreEstadoCP("Completado")
                .build();

        CapacitadoPrograma cpCompletado = CapacitadoPrograma.builder()
                .idCapacitadoPrograma(10L)
                .estadoCapacitadoPrograma(estadoCompletado)
                .notaFinalCapacitadoP(90.0f)
                .notaSimulacion(95.0f)
                .notaExamen(85.0f)
                .build();

        CapacitadoPrograma cpEnProgreso = CapacitadoPrograma.builder()
                .idCapacitadoPrograma(11L)
                .estadoCapacitadoPrograma(estadoEnProgreso)
                .notaFinalCapacitadoP(70.0f)
                .notaSimulacion(75.0f)
                .notaExamen(65.0f)
                .build();

        when(capacitadoProgramaRepository.findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(50L))
                .thenReturn(List.of(cpCompletado, cpEnProgreso));

        List<ReporteProgramaDTO> resultado = reportesService.obtenerReporteProgramas(authentication);

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        ReporteProgramaDTO prog = resultado.get(0);

        assertEquals(50L, prog.getIdPrograma());
        assertEquals("Seguridad en Túneles", prog.getNombrePrograma());
        assertEquals("Minera San Juan S.A.", prog.getEmpresaNombre());
        assertEquals(2, prog.getTotalInscriptos());
        assertEquals(1, prog.getTotalCompletados());
        assertEquals(1, prog.getTotalEnProgreso());
        assertEquals(50.0, prog.getTasaCompletitud());
        assertEquals(80.0, prog.getPromedioNotaFinal()); // (90 + 70) / 2
        assertEquals(85.0, prog.getPromedioNotaSimulacion()); // (95 + 75) / 2
        assertEquals(75.0, prog.getPromedioNotaExamen()); // (85 + 65) / 2
        assertEquals(2, prog.getTotalModulos());
    }

    @Test
    @DisplayName("Reporte Empleados: Filtros de texto, estado y fechas aplicados en consulta directa")
    void testObtenerReporteEmpleados_ConFiltros() {
        List authorities = List.of(new SimpleGrantedAuthority("ROLE_COMPANY"));
        when(authentication.getAuthorities()).thenReturn(authorities);
        when(authentication.getName()).thenReturn("admin@minerasj.com");

        when(entityManager.createQuery(anyString(), eq(CapacitadoPrograma.class))).thenReturn(typedQueryCapProg);
        when(typedQueryCapProg.getResultList()).thenReturn(List.of(testCapacitadoPrograma));

        // 1. Filtrar con un término que no coincide
        List<ReporteEmpleadoDTO> resultadoVacio = reportesService.obtenerReporteEmpleados(
                "NoExiste", null, null, null, authentication);
        assertTrue(resultadoVacio.isEmpty());

        // 2. Filtrar con término que coincide con el nombre
        List<ReporteEmpleadoDTO> resultadoCoincide = reportesService.obtenerReporteEmpleados(
                "Carlos", "EN_PROGRESO", LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31), authentication);
        assertEquals(1, resultadoCoincide.size());
        assertEquals("Carlos Gonzalez", resultadoCoincide.get(0).getNombreCompleto());
    }

    @Test
    @DisplayName("Reporte Programas: Filtros de texto y fechas aplicados en consulta")
    void testObtenerReporteProgramas_ConFiltros() {
        List authorities = List.of(new SimpleGrantedAuthority("ROLE_COMPANY"));
        when(authentication.getAuthorities()).thenReturn(authorities);
        when(authentication.getName()).thenReturn("admin@minerasj.com");

        when(entityManager.createQuery(anyString(), eq(Programa.class))).thenReturn(typedQueryProg);
        when(typedQueryProg.getResultList()).thenReturn(List.of(testPrograma));

        // 1. Filtrar con término que no coincide
        List<ReporteProgramaDTO> vacio = reportesService.obtenerReporteProgramas(
                "Inexistente", null, null, null, authentication);
        assertTrue(vacio.isEmpty());

        // 2. Filtrar con término que coincide
        List<ReporteProgramaDTO> coincide = reportesService.obtenerReporteProgramas(
                "Túneles", null, null, null, authentication);
        assertEquals(1, coincide.size());
        assertEquals("Seguridad en Túneles", coincide.get(0).getNombrePrograma());
    }

    // =========================================================================
    // 3. REPORTE GLOBAL (SYSADMIN)
    // =========================================================================

    @Test
    @DisplayName("Reporte Global: Calcula métricas consolidadas, tasas de aprobación y desgloses")
    void testObtenerReporteGlobal_PlatformMetricsAndBreakdowns() {
        when(entityManager.createQuery(contains("COUNT(e) FROM Empresa"), eq(Long.class)))
                .thenReturn(typedQueryLong);
        when(typedQueryLong.getSingleResult()).thenReturn(3L);

        TypedQuery<Long> qEmpl = mock(TypedQuery.class);
        when(entityManager.createQuery(contains("COUNT(c) FROM Capacitado"), eq(Long.class)))
                .thenReturn(qEmpl);
        when(qEmpl.getSingleResult()).thenReturn(45L);

        TypedQuery<Long> qProg = mock(TypedQuery.class);
        when(entityManager.createQuery(contains("COUNT(p) FROM Programa"), eq(Long.class)))
                .thenReturn(qProg);
        when(qProg.getSingleResult()).thenReturn(8L);

        // Mock VR Attempts
        EstadoIntentoCapacitacionCapacitado estadoAprobadoVR = EstadoIntentoCapacitacionCapacitado.builder()
                .codigoEstadoIntentoCC("APROBADO")
                .build();
        EstadoIntentoCapacitacionCapacitado estadoDesaprobadoVR = EstadoIntentoCapacitacionCapacitado.builder()
                .codigoEstadoIntentoCC("DESAPROBADO")
                .build();

        IntentoCapacitacionCapacitado i1 = IntentoCapacitacionCapacitado.builder()
                .empresa(testEmpresa)
                .capacitacion(Capacitacion.builder().idCapacitacion(1L).build())
                .estadoIntentoCapacitacionCapacitado(estadoAprobadoVR)
                .build();
        IntentoCapacitacionCapacitado i2 = IntentoCapacitacionCapacitado.builder()
                .empresa(testEmpresa)
                .capacitacion(Capacitacion.builder().idCapacitacion(1L).build())
                .estadoIntentoCapacitacionCapacitado(estadoDesaprobadoVR)
                .build();

        when(entityManager.createQuery(contains("FROM IntentoCapacitacionCapacitado"), eq(IntentoCapacitacionCapacitado.class)))
                .thenReturn(typedQueryIntentoCap);
        when(typedQueryIntentoCap.getResultList()).thenReturn(List.of(i1, i2));

        // Mock Exam Attempts
        EstadoIntentoExamen estadoAprobadoEx = EstadoIntentoExamen.builder()
                .codigoEstadoIntentoExamen("APROBADO")
                .build();
        IntentoExamenCapacitado ie1 = IntentoExamenCapacitado.builder()
                .estadoIntentoExamen(estadoAprobadoEx)
                .build();

        when(entityManager.createQuery(contains("FROM IntentoExamenCapacitado"), eq(IntentoExamenCapacitado.class)))
                .thenReturn(typedQueryIntentoEx);
        when(typedQueryIntentoEx.getResultList()).thenReturn(List.of(ie1));

        // Mock Companies breakdown
        when(entityManager.createQuery(contains("SELECT e FROM Empresa"), eq(Empresa.class)))
                .thenReturn(typedQueryEmpresa);
        when(typedQueryEmpresa.getResultList()).thenReturn(List.of(testEmpresa));

        TypedQuery<Long> qEmpCount = mock(TypedQuery.class);
        when(entityManager.createQuery(contains("FROM Capacitado c WHERE c.fechaBajaCapacitado IS NULL AND c.empresa.idEmpresa = :eId"), eq(Long.class)))
                .thenReturn(qEmpCount);
        when(qEmpCount.getSingleResult()).thenReturn(20L);

        TypedQuery<Long> qProgCount = mock(TypedQuery.class);
        when(entityManager.createQuery(contains("FROM Programa p WHERE p.fechaBajaPrograma IS NULL AND p.empresa.idEmpresa = :eId"), eq(Long.class)))
                .thenReturn(qProgCount);
        when(qProgCount.getSingleResult()).thenReturn(3L);

        TypedQuery<Double> qNotaProm = mock(TypedQuery.class);
        when(entityManager.createQuery(contains("AVG(cp.notaFinalCapacitadoP)"), eq(Double.class)))
                .thenReturn(qNotaProm);
        when(qNotaProm.getSingleResult()).thenReturn(82.5);

        // Mock Capacitaciones breakdown
        Capacitacion cap = Capacitacion.builder()
                .idCapacitacion(1L)
                .nombreCapacitacion("Evacuación en Mina")
                .dificultadCapacitacion("MEDIA")
                .build();
        when(entityManager.createQuery(contains("FROM Capacitacion c WHERE c.fechaBajaCapacitacion IS NULL"), eq(Capacitacion.class)))
                .thenReturn(typedQueryCapacitacion);
        when(typedQueryCapacitacion.getResultList()).thenReturn(List.of(cap));

        ReporteGlobalDTO global = reportesService.obtenerReporteGlobal(
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), null, null);

        assertNotNull(global);
        assertEquals(3, global.getTotalEmpresasActivas());
        assertEquals(45, global.getTotalEmpleadosRegistrados());
        assertEquals(8, global.getTotalProgramasActivos());
        assertEquals(2, global.getTotalSimulacionesEjecutadas());
        assertEquals(1, global.getTotalExamenesRendidos());
        assertEquals(50.0, global.getTasaAprobacionVR()); // 1 approved out of 2
        assertEquals(100.0, global.getTasaAprobacionExamenes()); // 1 approved out of 1

        assertEquals(1, global.getEmpresasDesglose().size());
        assertEquals("Minera San Juan S.A.", global.getEmpresasDesglose().get(0).getRazonSocial());
        assertEquals(20, global.getEmpresasDesglose().get(0).getTotalEmpleados());
        assertEquals(2, global.getEmpresasDesglose().get(0).getEjecucionesVR());

        assertEquals(1, global.getSimulacionesDesglose().size());
        assertEquals("Evacuación en Mina", global.getSimulacionesDesglose().get(0).getNombre());
        assertEquals(2, global.getSimulacionesDesglose().get(0).getTotalEjecuciones());
        assertEquals(50.0, global.getSimulacionesDesglose().get(0).getTasaAprobacion());
    }

    // =========================================================================
    // 4. DELEGACIÓN A EXPORTACIONSERVICE
    // =========================================================================

    @Test
    @DisplayName("Exportar Empleados delega a CSV y PDF según formato")
    void testExportarReporteEmpleados_DelegatesCorrectly() {
        when(entityManager.createQuery(anyString(), eq(CapacitadoPrograma.class)))
                .thenReturn(typedQueryCapProg);
        when(typedQueryCapProg.getResultList()).thenReturn(Collections.emptyList());

        byte[] fakeCsv = new byte[]{1, 2, 3};
        byte[] fakePdf = new byte[]{4, 5, 6};
        when(exportacionService.exportarEmpleadosCsv(anyList())).thenReturn(fakeCsv);
        when(exportacionService.exportarEmpleadosPdf(anyList())).thenReturn(fakePdf);

        byte[] csvRes = reportesService.exportarReporteEmpleados("csv", authentication);
        byte[] pdfRes = reportesService.exportarReporteEmpleados("pdf", authentication);

        assertArrayEquals(fakeCsv, csvRes);
        assertArrayEquals(fakePdf, pdfRes);
        verify(exportacionService).exportarEmpleadosCsv(anyList());
        verify(exportacionService).exportarEmpleadosPdf(anyList());
    }

    // =========================================================================
    // 5. TEST GENUINO DE EXPORTACION SERVICE (CSV con BOM & PDF con magia %PDF-)
    // =========================================================================

    @Test
    @DisplayName("ExportacionService: Genera CSV con BOM UTF-8 y PDF válido con magic bytes")
    void testExportacionService_GenuineOutput() {
        ExportacionService realExportService = new ExportacionService();

        ReporteEmpleadoDTO emp = ReporteEmpleadoDTO.builder()
                .idEmpleado(1L)
                .nombreCompleto("Juan Perez")
                .email("juan@minera.com")
                .empresaNombre("Minera Andina")
                .idPrograma(10L)
                .nombrePrograma("Inducción Mina")
                .estadoPrograma("COMPLETADO")
                .progresoPorcentaje(100.0)
                .notaFinal(90.5f)
                .notaSimulacion(92.0f)
                .notaExamen(89.0f)
                .simulacionesAprobadas(2)
                .totalSimulaciones(2)
                .examenesAprobados(1)
                .totalExamenes(1)
                .totalIntentos(3)
                .ultimaActividad(LocalDateTime.now())
                .build();

        // 1. CSV Empleados
        byte[] csvBytes = realExportService.exportarEmpleadosCsv(List.of(emp));
        assertNotNull(csvBytes);
        assertTrue(csvBytes.length > 3);
        // Validar BOM UTF-8 (0xEF, 0xBB, 0xBF)
        assertEquals((byte) 0xEF, csvBytes[0]);
        assertEquals((byte) 0xBB, csvBytes[1]);
        assertEquals((byte) 0xBF, csvBytes[2]);

        String csvContent = new String(csvBytes, java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(csvContent.contains("Juan Perez"));
        assertTrue(csvContent.contains("Inducción Mina"));
        assertTrue(csvContent.contains("90.50"));

        // 2. PDF Empleados
        byte[] pdfBytes = realExportService.exportarEmpleadosPdf(List.of(emp));
        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 10);
        // Validar cabecera PDF (%PDF-)
        String pdfHeader = new String(Arrays.copyOfRange(pdfBytes, 0, 5));
        assertEquals("%PDF-", pdfHeader);

        // 3. PDF Programas
        ReporteProgramaDTO prog = ReporteProgramaDTO.builder()
                .idPrograma(10L)
                .nombrePrograma("Inducción Mina")
                .empresaNombre("Minera Andina")
                .estado("ACTIVO")
                .fechaInicio(LocalDate.of(2026, 8, 1))
                .fechaFinEstimada(LocalDate.of(2026, 10, 1))
                .totalInscriptos(15)
                .totalCompletados(10)
                .totalEnProgreso(5)
                .tasaCompletitud(66.7)
                .promedioNotaFinal(85.0)
                .totalModulos(4)
                .coordinadores("Carlos Gomez")
                .build();

        byte[] progPdf = realExportService.exportarProgramasPdf(List.of(prog));
        assertNotNull(progPdf);
        assertEquals("%PDF-", new String(Arrays.copyOfRange(progPdf, 0, 5)));

        // 4. PDF Global
        ReporteGlobalDTO globalDTO = ReporteGlobalDTO.builder()
                .totalEmpresasActivas(3)
                .totalEmpleadosRegistrados(50)
                .totalProgramasActivos(5)
                .totalSimulacionesEjecutadas(120)
                .totalExamenesRendidos(40)
                .tasaAprobacionVR(85.0)
                .tasaAprobacionExamenes(90.0)
                .build();

        byte[] globalPdf = realExportService.exportarGlobalPdf(globalDTO);
        assertNotNull(globalPdf);
        assertEquals("%PDF-", new String(Arrays.copyOfRange(globalPdf, 0, 5)));
    }

    @Test
    @DisplayName("Reporte Global: Lanza IllegalArgumentException si fechaInicio es posterior a fechaFin")
    void testObtenerReporteGlobal_FechaInicioPosteriorAFechaFin_ThrowsException() {
        LocalDate inicio = LocalDate.of(2026, 10, 15);
        LocalDate fin = LocalDate.of(2026, 10, 10);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                reportesService.obtenerReporteGlobal(inicio, fin, null, null)
        );

        assertTrue(ex.getMessage().contains("no puede ser posterior"));
    }
}
