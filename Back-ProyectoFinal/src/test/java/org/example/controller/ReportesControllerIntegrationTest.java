package org.example.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.entity.Empresa;
import org.example.repository.EmpresaRepository;
import org.example.security.config.CustomDataInitializer;
import org.example.security.config.DataInitializer;
import org.example.security.dto.AuthRequest;
import org.example.security.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-End Integration Test Suite for Module I1 (Reports & Exports).
 * Covers Tiers 1-4 according to PROJECT.md and TEST_INFRA.md specifications.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportesControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private DataInitializer dataInitializer;

    @Autowired
    private CustomDataInitializer customDataInitializer;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    private String tokenAdmin;
    private String tokenCompanyAndina;
    private String tokenCoordAndina;
    private String tokenCompanyYamana;
    private String tokenCoordYamana;
    private String tokenUserAndina;
    private Empresa empresaAndina;
    private Empresa empresaYamana;

    @BeforeEach
    void setUp() throws Exception {
        org.example.security.tenant.TenantContext.clear();
        try {
            org.hibernate.Session session = entityManager.unwrap(org.hibernate.Session.class);
            session.disableFilter("tenantColumnFilter");
            session.disableFilter("empresaFilter");
            session.disableFilter("tenantFilter");
        } catch (Exception ignored) {}

        if (userRepository.findByUsername("admin").isEmpty()) {
            dataInitializer.run();
        }
        if (userRepository.findByUsername("marcos").isEmpty()) {
            customDataInitializer.run();
        }

        empresaAndina = empresaRepository.findAll().stream()
                .filter(e -> "30-71234567-8".equals(e.getCuitEmpresa()))
                .findFirst()
                .orElse(null);

        empresaYamana = empresaRepository.findAll().stream()
                .filter(e -> "30-70567890-1".equals(e.getCuitEmpresa()))
                .findFirst()
                .orElse(null);
    }

    @org.junit.jupiter.api.AfterEach
    void tearDown() {
        org.example.security.tenant.TenantContext.clear();
        try {
            org.hibernate.Session session = entityManager.unwrap(org.hibernate.Session.class);
            session.disableFilter("tenantColumnFilter");
            session.disableFilter("empresaFilter");
            session.disableFilter("tenantFilter");
        } catch (Exception ignored) {}
    }

    private String obtainToken(String username, String password) throws Exception {
        AuthRequest req = AuthRequest.builder().username(username).password(password).build();
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    private String getTokenAdmin() throws Exception {
        if (tokenAdmin == null) tokenAdmin = obtainToken("admin", "Admin123@");
        return tokenAdmin;
    }

    private String getTokenCompanyAndina() throws Exception {
        if (tokenCompanyAndina == null) tokenCompanyAndina = obtainToken("marcos", "Marcos123@");
        return tokenCompanyAndina;
    }

    private String getTokenCoordAndina() throws Exception {
        if (tokenCoordAndina == null) tokenCoordAndina = obtainToken("lucia", "Lucia123@");
        return tokenCoordAndina;
    }

    private String getTokenCompanyYamana() throws Exception {
        if (tokenCompanyYamana == null) tokenCompanyYamana = obtainToken("rodrigo", "Rodrigo123@");
        return tokenCompanyYamana;
    }

    private String getTokenCoordYamana() throws Exception {
        if (tokenCoordYamana == null) tokenCoordYamana = obtainToken("daniela", "Daniela123@");
        return tokenCoordYamana;
    }

    private String getTokenUserAndina() throws Exception {
        if (tokenUserAndina == null) tokenUserAndina = obtainToken("esteban", "Esteban123@");
        return tokenUserAndina;
    }

    // =========================================================================
    // TIER 1: FEATURE COVERAGE (Endpoints return 200 OK & valid DTO structures)
    // =========================================================================
    @Nested
    @DisplayName("Tier 1: Feature Coverage (Happy Paths)")
    class Tier1FeatureCoverage {

        @Test
        @DisplayName("T1.01: GET /api/v1/reportes/empleados con ROLE_ADMIN retorna 200 OK y estructura DTO válida")
        void test01_obtenerReporteEmpleados_admin_retorna200YListaValida() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/empleados")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$", isA(List.class)))
                    .andExpect(jsonPath("$.length()", greaterThan(0)))
                    .andExpect(jsonPath("$[0].idEmpleado", notNullValue()))
                    .andExpect(jsonPath("$[0].nombreCompleto", notNullValue()))
                    .andExpect(jsonPath("$[0].email", notNullValue()))
                    .andExpect(jsonPath("$[0].empresaNombre", notNullValue()))
                    .andExpect(jsonPath("$[0].idPrograma", notNullValue()))
                    .andExpect(jsonPath("$[0].nombrePrograma", notNullValue()))
                    .andExpect(jsonPath("$[0].estadoPrograma", notNullValue()));
        }

        @Test
        @DisplayName("T1.02: GET /api/v1/reportes/empleados con ROLE_COMPANY retorna 200 OK")
        void test02_obtenerReporteEmpleados_company_retorna200() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/empleados")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$", isA(List.class)))
                    .andExpect(jsonPath("$.length()", greaterThan(0)));
        }

        @Test
        @DisplayName("T1.03: GET /api/v1/reportes/empleados con ROLE_COORDINATOR retorna 200 OK")
        void test03_obtenerReporteEmpleados_coordinator_retorna200() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/empleados")
                            .header("Authorization", "Bearer " + getTokenCoordAndina()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$", isA(List.class)));
        }

        @Test
        @DisplayName("T1.04: GET /api/reportes/empleados (alias de ruta) retorna 200 OK")
        void test04_obtenerReporteEmpleados_rutaCorta_retorna200() throws Exception {
            mockMvc.perform(get("/api/reportes/empleados")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$", isA(List.class)));
        }

        @Test
        @DisplayName("T1.05: GET /api/v1/reportes/programas con ROLE_ADMIN retorna 200 OK y estructura DTO válida")
        void test05_obtenerReporteProgramas_admin_retorna200YListaValida() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/programas")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$", isA(List.class)))
                    .andExpect(jsonPath("$.length()", greaterThan(0)))
                    .andExpect(jsonPath("$[0].idPrograma", notNullValue()))
                    .andExpect(jsonPath("$[0].nombrePrograma", notNullValue()))
                    .andExpect(jsonPath("$[0].empresaNombre", notNullValue()))
                    .andExpect(jsonPath("$[0].estado", notNullValue()))
                    .andExpect(jsonPath("$[0].totalInscriptos", notNullValue()));
        }

        @Test
        @DisplayName("T1.06: GET /api/v1/reportes/programas con ROLE_COMPANY retorna 200 OK")
        void test06_obtenerReporteProgramas_company_retorna200() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/programas")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$", isA(List.class)))
                    .andExpect(jsonPath("$.length()", greaterThan(0)));
        }

        @Test
        @DisplayName("T1.07: GET /api/v1/reportes/programas con ROLE_COORDINATOR retorna 200 OK")
        void test07_obtenerReporteProgramas_coordinator_retorna200() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/programas")
                            .header("Authorization", "Bearer " + getTokenCoordAndina()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$", isA(List.class)));
        }

        @Test
        @DisplayName("T1.08: GET /api/reportes/programas (alias de ruta) retorna 200 OK")
        void test08_obtenerReporteProgramas_rutaCorta_retorna200() throws Exception {
            mockMvc.perform(get("/api/reportes/programas")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$", isA(List.class)));
        }

        @Test
        @DisplayName("T1.09: GET /api/v1/reportes/global con ROLE_ADMIN retorna 200 OK y DTO con KPIs")
        void test09_obtenerReporteGlobal_admin_retorna200YDtoEstructurado() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.totalEmpresasActivas", greaterThanOrEqualTo(1)))
                    .andExpect(jsonPath("$.totalEmpleadosRegistrados", greaterThanOrEqualTo(1)))
                    .andExpect(jsonPath("$.totalProgramasActivos", greaterThanOrEqualTo(1)))
                    .andExpect(jsonPath("$.empresasDesglose", isA(List.class)))
                    .andExpect(jsonPath("$.simulacionesDesglose", isA(List.class)));
        }

        @Test
        @DisplayName("T1.10: GET /api/reportes/global (alias de ruta) con ROLE_ADMIN retorna 200 OK")
        void test10_obtenerReporteGlobal_rutaCorta_admin_retorna200() throws Exception {
            mockMvc.perform(get("/api/reportes/global")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
        }

        @Test
        @DisplayName("T1.11: GET /api/v1/reportes/empleados/export?format=csv retorna 200 OK y Content-Type CSV")
        void test11_exportarEmpleadosCsv_retorna200YContentTypeCsv() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/empleados/export?format=csv")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", containsString("text/csv")))
                    .andExpect(header().string("Content-Disposition", containsString("reporte_empleados.csv")));
        }

        @Test
        @DisplayName("T1.12: GET /api/v1/reportes/empleados/export?format=pdf retorna 200 OK y Content-Type PDF")
        void test12_exportarEmpleadosPdf_retorna200YContentTypePdf() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/empleados/export?format=pdf")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", is("application/pdf")))
                    .andExpect(header().string("Content-Disposition", containsString("reporte_empleados.pdf")));
        }

        @Test
        @DisplayName("T1.13: GET /api/v1/reportes/programas/export?format=csv retorna 200 OK y Content-Type CSV")
        void test13_exportarProgramasCsv_retorna200YContentTypeCsv() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/programas/export?format=csv")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", containsString("text/csv")))
                    .andExpect(header().string("Content-Disposition", containsString("reporte_programas.csv")));
        }

        @Test
        @DisplayName("T1.14: GET /api/v1/reportes/programas/export?format=pdf retorna 200 OK y Content-Type PDF")
        void test14_exportarProgramasPdf_retorna200YContentTypePdf() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/programas/export?format=pdf")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", is("application/pdf")))
                    .andExpect(header().string("Content-Disposition", containsString("reporte_programas.pdf")));
        }

        @Test
        @DisplayName("T1.15: GET /api/v1/reportes/global/export?format=csv retorna 200 OK y Content-Type CSV")
        void test15_exportarGlobalCsv_retorna200YContentTypeCsv() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global/export?format=csv")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", containsString("text/csv")))
                    .andExpect(header().string("Content-Disposition", containsString("reporte_global.csv")));
        }

        @Test
        @DisplayName("T1.16: GET /api/v1/reportes/global/export?format=pdf retorna 200 OK y Content-Type PDF")
        void test16_exportarGlobalPdf_retorna200YContentTypePdf() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global/export?format=pdf")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", is("application/pdf")))
                    .andExpect(header().string("Content-Disposition", containsString("reporte_global.pdf")));
        }
    }

    // =========================================================================
    // TIER 2: BOUNDARY & CORNER CASES (Null dates, empty datasets, invalid params)
    // =========================================================================
    @Nested
    @DisplayName("Tier 2: Boundary & Corner Cases")
    class Tier2BoundaryCornerCases {

        @Test
        @DisplayName("T2.17: Reporte Global con rango de fechas válido retorna 200 OK")
        void test17_reporteGlobal_conFiltroFechasValido_retorna200() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global")
                            .header("Authorization", "Bearer " + getTokenAdmin())
                            .param("fechaInicio", "2026-01-01")
                            .param("fechaFin", "2026-12-31"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalEmpresasActivas", notNullValue()));
        }

        @Test
        @DisplayName("T2.18: Reporte Global con fechas nulas aplica defaults y retorna 200 OK")
        void test18_reporteGlobal_conFechasNulas_aplicaDefaultsYRetorna200() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalEmpresasActivas", notNullValue()));
        }

        @Test
        @DisplayName("T2.19: Reporte Global con rango de fechas futuras retorna 200 OK sin errores")
        void test19_reporteGlobal_conRangoFechasFuturas_retorna200SinError() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global")
                            .header("Authorization", "Bearer " + getTokenAdmin())
                            .param("fechaInicio", "2099-01-01")
                            .param("fechaFin", "2099-12-31"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalSimulacionesEjecutadas", is(0)))
                    .andExpect(jsonPath("$.totalExamenesRendidos", is(0)));
        }

        @Test
        @DisplayName("T2.20: Reporte Global con empresaId existente retorna 200 OK y filtra desglose")
        void test20_reporteGlobal_conFiltroEmpresaExistente_retorna200YDesgloseFiltrado() throws Exception {
            Long andinaId = (empresaAndina != null) ? empresaAndina.getIdEmpresa() : 1L;
            mockMvc.perform(get("/api/v1/reportes/global")
                            .header("Authorization", "Bearer " + getTokenAdmin())
                            .param("empresaId", String.valueOf(andinaId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.empresasDesglose.length()", is(1)))
                    .andExpect(jsonPath("$.empresasDesglose[0].empresaId", is(andinaId.intValue())));
        }

        @Test
        @DisplayName("T2.21: Reporte Global con empresaId inexistente retorna 200 OK con desglose vacío")
        void test21_reporteGlobal_conFiltroEmpresaInexistente_retorna200YDesgloseVacio() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global")
                            .header("Authorization", "Bearer " + getTokenAdmin())
                            .param("empresaId", "999999"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.empresasDesglose", hasSize(0)));
        }

        @Test
        @DisplayName("T2.22: Reporte Global con filtro de categoría retorna 200 OK")
        void test22_reporteGlobal_conFiltroCategoria_retorna200() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global")
                            .header("Authorization", "Bearer " + getTokenAdmin())
                            .param("categoria", "Seguridad"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.simulacionesDesglose", isA(List.class)));
        }

        @Test
        @DisplayName("T2.23: Reporte Global con categoría vacía retorna 200 OK")
        void test23_reporteGlobal_conFiltroCategoriaVacia_retorna200() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global")
                            .header("Authorization", "Bearer " + getTokenAdmin())
                            .param("categoria", ""))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.simulacionesDesglose", isA(List.class)));
        }

        @ParameterizedTest(name = "T2.24: Exportación con formato inválido ''{0}'' defaultea graciosamente a PDF")
        @ValueSource(strings = {"invalid_format", "xyz", "docx", "xml"})
        void test24_exportar_formatoInvalido_defaulteaAPdf(String formatoInvalido) throws Exception {
            mockMvc.perform(get("/api/v1/reportes/empleados/export")
                            .header("Authorization", "Bearer " + getTokenAdmin())
                            .param("format", formatoInvalido))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", is("application/pdf")));
        }

        @Test
        @DisplayName("T2.25: Exportación de programas con formato desconocido defaultea a PDF")
        void test25_exportarProgramas_formatoDesconocido_defaulteaAPdf() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/programas/export?format=unknown")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", is("application/pdf")));
        }

        @Test
        @DisplayName("T2.26: Exportación global con formato desconocido defaultea a PDF")
        void test26_exportarGlobal_formatoDesconocido_defaulteaAPdf() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global/export?format=unknown")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", is("application/pdf")));
        }

        @Test
        @DisplayName("T2.27: Exportación de empleados sin parámetro format defaultea a PDF")
        void test27_exportarEmpleados_sinParametroFormato_defaulteaAPdf() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/empleados/export")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", is("application/pdf")));
        }

        @Test
        @DisplayName("T2.28: Reporte de empleados para empresa sin asignaciones retorna lista vacía (200 OK)")
        void test28_reporteEmpleados_empresaSinDatos_retornaListaVacia200() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/empleados")
                            .header("Authorization", "Bearer " + getTokenCompanyYamana()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        @DisplayName("T2.29: Reporte de programas para empresa sin programas retorna lista vacía (200 OK)")
        void test29_reporteProgramas_empresaSinDatos_retornaListaVacia200() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/programas")
                            .header("Authorization", "Bearer " + getTokenCompanyYamana()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        @DisplayName("T2.30: Exportación CSV de empleados para empresa sin datos retorna CSV válido con cabeceras")
        void test30_exportarEmpleados_empresaSinDatos_retornaCsvValidoConHeaders() throws Exception {
            MvcResult result = mockMvc.perform(get("/api/v1/reportes/empleados/export?format=csv")
                            .header("Authorization", "Bearer " + getTokenCompanyYamana()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", containsString("text/csv")))
                    .andReturn();

            byte[] bytes = result.getResponse().getContentAsByteArray();
            assertThat(bytes).isNotEmpty();
            String csvContent = new String(bytes, StandardCharsets.UTF_8);
            assertThat(csvContent).contains("ID Empleado", "Nombre Completo", "Empresa", "Programa");
        }

        @Test
        @DisplayName("T2.31: Exportación PDF de programas para empresa sin datos retorna PDF válido con aviso")
        void test31_exportarProgramas_empresaSinDatos_retornaPdfValido() throws Exception {
            MvcResult result = mockMvc.perform(get("/api/v1/reportes/programas/export?format=pdf")
                            .header("Authorization", "Bearer " + getTokenCompanyYamana()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", is("application/pdf")))
                    .andReturn();

            byte[] bytes = result.getResponse().getContentAsByteArray();
            assertThat(bytes).isNotNull();
            assertThat(bytes.length).isGreaterThan(50);
            // Magic bytes PDF "%PDF-"
            assertThat(new String(bytes, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        }
    }

    // =========================================================================
    // TIER 3: CROSS-FEATURE & SECURITY COMBINATIONS (Role-based access)
    // =========================================================================
    @Nested
    @DisplayName("Tier 3: Cross-Feature & Security Combinations")
    class Tier3SecurityCombinations {

        @Test
        @DisplayName("T3.32: Solicitud no autenticada a /empleados retorna 401 o 403")
        void test32_reporteEmpleados_sinAutenticacion_retorna401o403() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/empleados"))
                    .andExpect(status().is(anyOf(is(401), is(403))));
        }

        @Test
        @DisplayName("T3.33: Solicitud no autenticada a /programas retorna 401 o 403")
        void test33_reporteProgramas_sinAutenticacion_retorna401o403() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/programas"))
                    .andExpect(status().is(anyOf(is(401), is(403))));
        }

        @Test
        @DisplayName("T3.34: Solicitud no autenticada a /global retorna 401 o 403")
        void test34_reporteGlobal_sinAutenticacion_retorna401o403() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global"))
                    .andExpect(status().is(anyOf(is(401), is(403))));
        }

        @Test
        @DisplayName("T3.35: ROLE_COMPANY accediendo a /global recibe 403 Forbidden")
        void test35_reporteGlobal_rolCompany_accesoDenegado403() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("T3.36: ROLE_COORDINATOR accediendo a /global recibe 403 Forbidden")
        void test36_reporteGlobal_rolCoordinator_accesoDenegado403() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global")
                            .header("Authorization", "Bearer " + getTokenCoordAndina()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("T3.37: ROLE_COMPANY accediendo a /global/export recibe 403 Forbidden")
        void test37_reporteGlobalExport_rolCompany_accesoDenegado403() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global/export?format=csv")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("T3.38: ROLE_COORDINATOR accediendo a /global/export recibe 403 Forbidden")
        void test38_reporteGlobalExport_rolCoordinator_accesoDenegado403() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/global/export?format=pdf")
                            .header("Authorization", "Bearer " + getTokenCoordAndina()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("T3.39: ROLE_USER (empleado) accediendo a /empleados recibe 403 Forbidden")
        void test39_reporteEmpleados_rolUser_accesoDenegado403() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/empleados")
                            .header("Authorization", "Bearer " + getTokenUserAndina()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("T3.40: ROLE_USER (empleado) accediendo a /programas recibe 403 Forbidden")
        void test40_reporteProgramas_rolUser_accesoDenegado403() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/programas")
                            .header("Authorization", "Bearer " + getTokenUserAndina()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("T3.41: Combinatoria: exportar global CSV con fechas y empresaId")
        void test41_combinatoria_exportGlobalCsv_conFechasYEmpresa() throws Exception {
            Long andinaId = (empresaAndina != null) ? empresaAndina.getIdEmpresa() : 1L;
            mockMvc.perform(get("/api/v1/reportes/global/export")
                            .header("Authorization", "Bearer " + getTokenAdmin())
                            .param("format", "csv")
                            .param("fechaInicio", "2026-01-01")
                            .param("fechaFin", "2026-12-31")
                            .param("empresaId", String.valueOf(andinaId)))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", containsString("text/csv")));
        }

        @Test
        @DisplayName("T3.42: Combinatoria: exportar global PDF con fechas y empresaId")
        void test42_combinatoria_exportGlobalPdf_conFechasYEmpresa() throws Exception {
            Long andinaId = (empresaAndina != null) ? empresaAndina.getIdEmpresa() : 1L;
            mockMvc.perform(get("/api/v1/reportes/global/export")
                            .header("Authorization", "Bearer " + getTokenAdmin())
                            .param("format", "pdf")
                            .param("fechaInicio", "2026-01-01")
                            .param("fechaFin", "2026-12-31")
                            .param("empresaId", String.valueOf(andinaId)))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", is("application/pdf")));
        }

        @Test
        @DisplayName("T3.43: Combinatoria: ROLE_COORDINATOR exportando empleados en CSV")
        void test43_combinatoria_exportEmpleadosCsv_rolCoordinator() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/empleados/export?format=csv")
                            .header("Authorization", "Bearer " + getTokenCoordAndina()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", containsString("text/csv")));
        }

        @Test
        @DisplayName("T3.44: Combinatoria: ROLE_COMPANY exportando programas en PDF")
        void test44_combinatoria_exportProgramasPdf_rolCompany() throws Exception {
            mockMvc.perform(get("/api/v1/reportes/programas/export?format=pdf")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", is("application/pdf")));
        }
    }

    // =========================================================================
    // TIER 4: REAL-WORLD SCENARIOS (Multi-tenant isolation & export verification)
    // =========================================================================
    @Nested
    @DisplayName("Tier 4: Real-World Scenarios")
    class Tier4RealWorldScenarios {

        @Test
        @DisplayName("T4.45: Aislamiento Multi-Tenant en Reporte de Empleados")
        void test45_escenarioMultiTenant_aislamientoEmpleados() throws Exception {
            // 1. Admin de Andina consulta empleados
            MvcResult andinaResult = mockMvc.perform(get("/api/v1/reportes/empleados")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina()))
                    .andExpect(status().isOk())
                    .andReturn();

            JsonNode andinaNodes = objectMapper.readTree(andinaResult.getResponse().getContentAsString());
            assertThat(andinaNodes.size()).isGreaterThan(0);

            // Verificar que TODOS los registros pertenezcan a Minera Andina
            for (JsonNode row : andinaNodes) {
                String empresaNombre = row.get("empresaNombre").asText();
                assertThat(empresaNombre).containsIgnoringCase("Andina");
                assertThat(empresaNombre).doesNotContainIgnoringCase("Yamana");
                assertThat(empresaNombre).doesNotContainIgnoringCase("Cerro Vanguardia");
            }

            // 2. Admin de Yamana consulta empleados: no debe ver empleados de Andina
            MvcResult yamanaResult = mockMvc.perform(get("/api/v1/reportes/empleados")
                            .header("Authorization", "Bearer " + getTokenCompanyYamana()))
                    .andExpect(status().isOk())
                    .andReturn();

            JsonNode yamanaNodes = objectMapper.readTree(yamanaResult.getResponse().getContentAsString());
            for (JsonNode row : yamanaNodes) {
                String empresaNombre = row.get("empresaNombre").asText();
                assertThat(empresaNombre).doesNotContainIgnoringCase("Andina");
            }
        }

        @Test
        @DisplayName("T4.46: Aislamiento Multi-Tenant en Reporte de Programas")
        void test46_escenarioMultiTenant_aislamientoProgramas() throws Exception {
            MvcResult andinaResult = mockMvc.perform(get("/api/v1/reportes/programas")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina()))
                    .andExpect(status().isOk())
                    .andReturn();

            JsonNode andinaNodes = objectMapper.readTree(andinaResult.getResponse().getContentAsString());
            assertThat(andinaNodes.size()).isGreaterThan(0);

            for (JsonNode prog : andinaNodes) {
                String empresaNombre = prog.get("empresaNombre").asText();
                assertThat(empresaNombre).containsIgnoringCase("Andina");
                assertThat(empresaNombre).doesNotContainIgnoringCase("Yamana");
            }

            MvcResult yamanaResult = mockMvc.perform(get("/api/v1/reportes/programas")
                            .header("Authorization", "Bearer " + getTokenCompanyYamana()))
                    .andExpect(status().isOk())
                    .andReturn();

            JsonNode yamanaNodes = objectMapper.readTree(yamanaResult.getResponse().getContentAsString());
            for (JsonNode prog : yamanaNodes) {
                String empresaNombre = prog.get("empresaNombre").asText();
                assertThat(empresaNombre).doesNotContainIgnoringCase("Andina");
            }
        }

        @Test
        @DisplayName("T4.47: SysAdmin posee Visibilidad Global y desglose de todas las empresas")
        void test47_escenarioSysAdmin_visibilidadGlobal() throws Exception {
            MvcResult result = mockMvc.perform(get("/api/v1/reportes/global")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andReturn();

            JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
            assertThat(root.get("totalEmpresasActivas").asInt()).isGreaterThanOrEqualTo(3);
            assertThat(root.get("totalEmpleadosRegistrados").asInt()).isGreaterThanOrEqualTo(6);

            JsonNode desglose = root.get("empresasDesglose");
            assertThat(desglose.size()).isGreaterThanOrEqualTo(3);

            boolean tieneAndina = false;
            boolean tieneCerro = false;
            boolean tieneYamana = false;

            for (JsonNode emp : desglose) {
                String razon = emp.get("razonSocial").asText();
                if (razon.contains("Andina")) tieneAndina = true;
                if (razon.contains("Vanguardia") || razon.contains("Cerro")) tieneCerro = true;
                if (razon.contains("Yamana")) tieneYamana = true;
            }

            assertThat(tieneAndina).as("Debe incluir Minera Andina").isTrue();
            assertThat(tieneCerro).as("Debe incluir Cerro Vanguardia").isTrue();
            assertThat(tieneYamana).as("Debe incluir Yamana Gold").isTrue();
        }

        @Test
        @DisplayName("T4.48: Verificación exhaustiva de Exportación CSV (BOM, Filas y Cabeceras)")
        void test48_escenarioExportacionCsv_verificacionContenido() throws Exception {
            MvcResult result = mockMvc.perform(get("/api/v1/reportes/empleados/export?format=csv")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", containsString("text/csv")))
                    .andExpect(header().string("Content-Disposition", is("attachment; filename=\"reporte_empleados.csv\"")))
                    .andReturn();

            byte[] bytes = result.getResponse().getContentAsByteArray();
            assertThat(bytes).isNotNull();
            assertThat(bytes.length).isGreaterThan(10);

            // Verificación de UTF-8 BOM: 0xEF, 0xBB, 0xBF
            assertThat(bytes[0]).isEqualTo((byte) 0xEF);
            assertThat(bytes[1]).isEqualTo((byte) 0xBB);
            assertThat(bytes[2]).isEqualTo((byte) 0xBF);

            String csvText = new String(bytes, StandardCharsets.UTF_8);
            String[] lines = csvText.split("\\r?\\n");
            assertThat(lines.length).isGreaterThan(1);

            // Cabecera CSV
            String header = lines[0];
            assertThat(header).contains("ID Empleado");
            assertThat(header).contains("Nombre Completo");
            assertThat(header).contains("Email");
            assertThat(header).contains("Empresa");
            assertThat(header).contains("Programa");
            assertThat(header).contains("Estado Programa");

            // Fila de datos contiene información real de Minera Andina
            assertThat(csvText).contains("Minera Andina S.A.");
        }

        @Test
        @DisplayName("T4.49: Verificación exhaustiva de Exportación PDF (Magic Bytes, Headers y Tamaño)")
        void test49_escenarioExportacionPdf_verificacionContenido() throws Exception {
            MvcResult result = mockMvc.perform(get("/api/v1/reportes/empleados/export?format=pdf")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", is("application/pdf")))
                    .andExpect(header().string("Content-Disposition", is("attachment; filename=\"reporte_empleados.pdf\"")))
                    .andReturn();

            byte[] pdfBytes = result.getResponse().getContentAsByteArray();
            assertThat(pdfBytes).isNotNull();
            assertThat(pdfBytes.length).isGreaterThan(100);

            // Verificación de Magic Bytes: "%PDF-" (0x25, 0x50, 0x44, 0x46, 0x2D)
            assertThat(pdfBytes[0]).isEqualTo((byte) '%');
            assertThat(pdfBytes[1]).isEqualTo((byte) 'P');
            assertThat(pdfBytes[2]).isEqualTo((byte) 'D');
            assertThat(pdfBytes[3]).isEqualTo((byte) 'F');
            assertThat(pdfBytes[4]).isEqualTo((byte) '-');
        }

        @Test
        @DisplayName("T4.50: Verificación de Exportación PDF de Reporte Global (Magic Bytes y Tamaño)")
        void test50_escenarioExportacionGlobalPdf_verificacionMagicBytes() throws Exception {
            MvcResult result = mockMvc.perform(get("/api/v1/reportes/global/export?format=pdf")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", is("application/pdf")))
                    .andExpect(header().string("Content-Disposition", is("attachment; filename=\"reporte_global.pdf\"")))
                    .andReturn();

            byte[] pdfBytes = result.getResponse().getContentAsByteArray();
            assertThat(pdfBytes).isNotNull();
            assertThat(pdfBytes.length).isGreaterThan(500);

            // Magic Bytes "%PDF-"
            String prefix = new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII);
            assertThat(prefix).isEqualTo("%PDF-");
        }
    }
}
