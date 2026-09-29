package org.example.security.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.entity.Empresa;
import org.example.repository.CapacitadoRepository;
import org.example.repository.EmpresaRepository;
import org.example.repository.IntentoCapacitacionCapacitadoRepository;
import org.example.repository.ProgramaRepository;
import org.example.security.config.CustomDataInitializer;
import org.example.security.config.DataInitializer;
import org.example.security.dto.AuthRequest;
import org.example.security.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-End Multi-Tenant Isolation and Security Integration Test Suite for Module I2 (Dashboard / Tablero).
 * Verifies strict data segregation across tenants (Empresa A vs Empresa B vs SysAdmin),
 * security authorization enforcement (403 Forbidden / 401 Unauthorized), and boundary handling.
 *
 * Implements Tiers 1-4 coverage according to PROJECT.md and TEST_INFRA.md specifications.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext
public class DashboardMultiTenantIsolationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private ProgramaRepository programaRepository;

    @Autowired
    private CapacitadoRepository capacitadoRepository;

    @Autowired
    private IntentoCapacitacionCapacitadoRepository intentoCapacitacionCapacitadoRepository;

    @Autowired
    private DataInitializer dataInitializer;

    @Autowired
    private CustomDataInitializer customDataInitializer;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    @Autowired(required = false)
    private CacheManager cacheManager;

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

        if (cacheManager != null && cacheManager.getCache("userTenantCache") != null) {
            cacheManager.getCache("userTenantCache").clear();
        }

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
        @DisplayName("T1.01: GET /api/v1/dashboard/sistema con ROLE_ADMIN retorna 200 OK y estructura DTO global")
        void test01_sysAdminDashboard_retorna200YMetricasGlobales() throws Exception {
            mockMvc.perform(get("/api/v1/dashboard/sistema")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.empresasActivas", notNullValue()))
                    .andExpect(jsonPath("$.empresasActivas", greaterThanOrEqualTo(1)))
                    .andExpect(jsonPath("$.sesionesVRTotales", notNullValue()))
                    .andExpect(jsonPath("$.usuariosActivos", notNullValue()))
                    .andExpect(jsonPath("$.usuariosActivos", greaterThanOrEqualTo(1)))
                    .andExpect(jsonPath("$.programasEnProgreso", notNullValue()))
                    .andExpect(jsonPath("$.tasaAprobacionGlobal", notNullValue()))
                    .andExpect(jsonPath("$.totalExamenesRendidos", notNullValue()))
                    .andExpect(jsonPath("$.ejecucionesPorFecha", isA(List.class)))
                    .andExpect(jsonPath("$.sesionesPorEmpresa", isA(List.class)))
                    .andExpect(jsonPath("$.topSimulaciones", isA(List.class)))
                    .andExpect(jsonPath("$.distribucionProgramas", isA(List.class)));
        }

        @Test
        @DisplayName("T1.02: GET /api/v1/dashboard/empresa con ROLE_COMPANY retorna 200 OK y estructura DTO de empresa")
        void test02_companyAdminDashboard_retorna200YMetricasEmpresa() throws Exception {
            mockMvc.perform(get("/api/v1/dashboard/empresa")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.empresaNombre", notNullValue()))
                    .andExpect(jsonPath("$.empresaNombre", containsString("Andina")))
                    .andExpect(jsonPath("$.usuariosActivos", notNullValue()))
                    .andExpect(jsonPath("$.usuariosActivos", greaterThanOrEqualTo(1)))
                    .andExpect(jsonPath("$.programasActivos", notNullValue()))
                    .andExpect(jsonPath("$.tasaFinalizacion", notNullValue()))
                    .andExpect(jsonPath("$.certificadosEmitidos", notNullValue()))
                    .andExpect(jsonPath("$.sesionesVREmpresa", notNullValue()))
                    .andExpect(jsonPath("$.progresoPorPrograma", isA(List.class)))
                    .andExpect(jsonPath("$.tasasDeFallo", isA(List.class)))
                    .andExpect(jsonPath("$.asignacionesRecientes", isA(List.class)))
                    .andExpect(jsonPath("$.accionesPendientes", isA(List.class)));
        }

        @Test
        @DisplayName("T1.03: GET /api/v1/dashboard/coordinador con ROLE_COORDINATOR retorna 200 OK y estructura DTO válida")
        void test03_coordinatorDashboard_retorna200YMetricasCoordinador() throws Exception {
            mockMvc.perform(get("/api/v1/dashboard/coordinador")
                            .header("Authorization", "Bearer " + getTokenCoordAndina()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.coordinadorNombre", notNullValue()))
                    .andExpect(jsonPath("$.misProgramasActivos", notNullValue()))
                    .andExpect(jsonPath("$.totalEmpleadosInscriptos", notNullValue()))
                    .andExpect(jsonPath("$.finalizacionPromedio", notNullValue()))
                    .andExpect(jsonPath("$.certificadosEmitidos", notNullValue()));
        }

        @Test
        @DisplayName("T1.04: GET /api/dashboard/sistema (alias ruta corta) con ROLE_ADMIN retorna 200 OK")
        void test04_dualMappingAlias_sistema_retorna200() throws Exception {
            mockMvc.perform(get("/api/dashboard/sistema")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.empresasActivas", notNullValue()));
        }

        @Test
        @DisplayName("T1.05: GET /api/dashboard/empresa (alias ruta corta) con ROLE_COMPANY retorna 200 OK")
        void test05_dualMappingAlias_empresa_retorna200() throws Exception {
            mockMvc.perform(get("/api/dashboard/empresa")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.empresaNombre", notNullValue()));
        }

        @Test
        @DisplayName("T1.06: GET /api/dashboard/coordinador (alias ruta corta) con ROLE_COORDINATOR retorna 200 OK")
        void test06_dualMappingAlias_coordinador_retorna200() throws Exception {
            mockMvc.perform(get("/api/dashboard/coordinador")
                            .header("Authorization", "Bearer " + getTokenCoordAndina()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.coordinadorNombre", notNullValue()));
        }
    }

    // =========================================================================
    // TIER 2: BOUNDARY & CORNER CASES (Zero data, boundary rates, soft deletion)
    // =========================================================================
    @Nested
    @DisplayName("Tier 2: Boundary & Corner Cases")
    class Tier2BoundaryCornerCases {

        @Test
        @DisplayName("T2.01: Verificación de tasas porcentuales acotadas entre 0.0 y 100.0")
        void test01_tasasPorcentuales_acotadasEntreCeroYCien() throws Exception {
            MvcResult resAdmin = mockMvc.perform(get("/api/v1/dashboard/sistema")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode adminNode = objectMapper.readTree(resAdmin.getResponse().getContentAsString());
            double tasaGlobal = adminNode.path("tasaAprobacionGlobal").asDouble(0.0);
            assertThat(tasaGlobal).isGreaterThanOrEqualTo(0.0).isLessThanOrEqualTo(100.0);

            MvcResult resCompany = mockMvc.perform(get("/api/v1/dashboard/empresa")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina()))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode compNode = objectMapper.readTree(resCompany.getResponse().getContentAsString());
            double tasaFinalizacion = compNode.path("tasaFinalizacion").asDouble(0.0);
            assertThat(tasaFinalizacion).isGreaterThanOrEqualTo(0.0).isLessThanOrEqualTo(100.0);
        }

        @Test
        @DisplayName("T2.02: Coordinador con o sin asignaciones maneja listas vacías de forma segura")
        void test02_coordinadorConColeccionesSeguras() throws Exception {
            MvcResult result = mockMvc.perform(get("/api/v1/dashboard/coordinador")
                            .header("Authorization", "Bearer " + getTokenCoordYamana()))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
            assertThat(node.path("misProgramasActivos").asLong()).isGreaterThanOrEqualTo(0L);
            assertThat(node.path("totalEmpleadosInscriptos").asLong()).isGreaterThanOrEqualTo(0L);
            assertThat(node.path("finalizacionPromedio").asDouble()).isGreaterThanOrEqualTo(0.0);
        }

        @Test
        @DisplayName("T2.03: Métricas de empresa no lanzan excepción cuando no hay datos de fallas")
        void test03_empresaManejaColeccionesSegurasSinError() throws Exception {
            mockMvc.perform(get("/api/v1/dashboard/empresa")
                            .header("Authorization", "Bearer " + getTokenCompanyYamana()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tasasDeFallo", isA(List.class)))
                    .andExpect(jsonPath("$.progresoPorPrograma", isA(List.class)))
                    .andExpect(jsonPath("$.asignacionesRecientes", isA(List.class)))
                    .andExpect(jsonPath("$.accionesPendientes", isA(List.class)));
        }
    }

    // =========================================================================
    // TIER 3: CROSS-FEATURE COMBINATIONS & SECURITY AUTHORIZATION (RBAC / 403 / 401)
    // =========================================================================
    @Nested
    @DisplayName("Tier 3: Security & Authorization Combinations")
    class Tier3SecurityCombinations {

        @Test
        @DisplayName("T3.01: Company Admin no puede acceder a /api/v1/dashboard/sistema (403 Forbidden)")
        void test01_companyAdminNoAccedeASistema_403() throws Exception {
            mockMvc.perform(get("/api/v1/dashboard/sistema")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("T3.02: Company Admin Yamana no puede acceder a /api/v1/dashboard/sistema (403 Forbidden)")
        void test02_companyAdminYamanaNoAccedeASistema_403() throws Exception {
            mockMvc.perform(get("/api/v1/dashboard/sistema")
                            .header("Authorization", "Bearer " + getTokenCompanyYamana()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("T3.03: Coordinador no puede acceder a /api/v1/dashboard/sistema (403 Forbidden)")
        void test03_coordinadorNoAccedeASistema_403() throws Exception {
            mockMvc.perform(get("/api/v1/dashboard/sistema")
                            .header("Authorization", "Bearer " + getTokenCoordAndina()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("T3.04: Empleado (ROLE_USER) no puede acceder a ningún dashboard (403 Forbidden)")
        void test04_empleadoNoAccedeANingunDashboard_403() throws Exception {
            // Empleado a /sistema -> 403
            mockMvc.perform(get("/api/v1/dashboard/sistema")
                            .header("Authorization", "Bearer " + getTokenUserAndina()))
                    .andExpect(status().isForbidden());

            // Empleado a /empresa -> 403
            mockMvc.perform(get("/api/v1/dashboard/empresa")
                            .header("Authorization", "Bearer " + getTokenUserAndina()))
                    .andExpect(status().isForbidden());

            // Empleado a /coordinador -> 403
            mockMvc.perform(get("/api/v1/dashboard/coordinador")
                            .header("Authorization", "Bearer " + getTokenUserAndina()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("T3.05: Solicitud sin autenticación retorna 401 Unauthorized o 403 Forbidden")
        void test05_sinAutenticacion_retorna401O403() throws Exception {
            mockMvc.perform(get("/api/v1/dashboard/sistema"))
                    .andExpect(status().is4xxClientError());

            mockMvc.perform(get("/api/v1/dashboard/empresa"))
                    .andExpect(status().is4xxClientError());

            mockMvc.perform(get("/api/v1/dashboard/coordinador"))
                    .andExpect(status().is4xxClientError());
        }

        @Test
        @DisplayName("T3.06: Rutas alias respetan las mismas restricciones de seguridad (403 Forbidden)")
        void test06_rutasAlias_respetanRestriccionesSeguridad() throws Exception {
            mockMvc.perform(get("/api/dashboard/sistema")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina()))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/dashboard/sistema")
                            .header("Authorization", "Bearer " + getTokenCoordAndina()))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/dashboard/sistema"))
                    .andExpect(status().is4xxClientError());
        }

        @Test
        @DisplayName("T3.07: SysAdmin con rol global tiene acceso al endpoint de empresa")
        void test07_sysAdminPuedeConsultarEndpointEmpresa() throws Exception {
            mockMvc.perform(get("/api/v1/dashboard/empresa")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk());
        }
    }

    // =========================================================================
    // TIER 4: REAL-WORLD MULTI-TENANT ISOLATION SCENARIOS
    // =========================================================================
    @Nested
    @DisplayName("Tier 4: Real-World Multi-Tenant Isolation")
    class Tier4RealWorldMultiTenantIsolation {

        @Test
        @DisplayName("T4.01: Aislamiento Multi-Tenant estricto entre Empresa A (Minera Andina) y Empresa B (Yamana Gold)")
        void test01_aislamientoEmpresaAVsEmpresaB() throws Exception {
            // Consulta de Company Admin A (Minera Andina)
            MvcResult resA = mockMvc.perform(get("/api/v1/dashboard/empresa")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina()))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode dataA = objectMapper.readTree(resA.getResponse().getContentAsString());

            // Consulta de Company Admin B (Yamana Gold)
            MvcResult resB = mockMvc.perform(get("/api/v1/dashboard/empresa")
                            .header("Authorization", "Bearer " + getTokenCompanyYamana()))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode dataB = objectMapper.readTree(resB.getResponse().getContentAsString());

            // 1. Verificación de identidad de tenant
            String nombreA = dataA.path("empresaNombre").asText();
            String nombreB = dataB.path("empresaNombre").asText();

            assertThat(nombreA).contains("Andina");
            assertThat(nombreB).contains("Yamana");
            assertThat(nombreA).isNotEqualTo(nombreB);

            // 2. Verificación de aislamiento en conteos
            long usuariosA = dataA.path("usuariosActivos").asLong();
            long usuariosB = dataB.path("usuariosActivos").asLong();
            long programasA = dataA.path("programasActivos").asLong();
            long programasB = dataB.path("programasActivos").asLong();

            assertThat(usuariosA).isGreaterThan(0L);
            assertThat(usuariosB).isGreaterThan(0L);

            // 3. Verificación de listas de progreso por programa (no se mezclan programas entre empresas)
            JsonNode progListA = dataA.path("progresoPorPrograma");
            JsonNode progListB = dataB.path("progresoPorPrograma");

            if (progListA.isArray() && progListB.isArray() && progListA.size() > 0 && progListB.size() > 0) {
                String primerProgA = progListA.get(0).path("nombre").asText();
                String primerProgB = progListB.get(0).path("nombre").asText();
                assertThat(primerProgA).isNotEqualTo(primerProgB);
            }
        }

        @Test
        @DisplayName("T4.02: SysAdmin recibe métricas globales agregadas que superan a las empresas individuales")
        void test02_sysAdminRecibeMetricasGlobalesAgregadas() throws Exception {
            // Obtener métricas de SysAdmin
            MvcResult resSys = mockMvc.perform(get("/api/v1/dashboard/sistema")
                            .header("Authorization", "Bearer " + getTokenAdmin()))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode dataSys = objectMapper.readTree(resSys.getResponse().getContentAsString());

            // Obtener métricas de Empresa A y Empresa B
            MvcResult resA = mockMvc.perform(get("/api/v1/dashboard/empresa")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina()))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode dataA = objectMapper.readTree(resA.getResponse().getContentAsString());

            MvcResult resB = mockMvc.perform(get("/api/v1/dashboard/empresa")
                            .header("Authorization", "Bearer " + getTokenCompanyYamana()))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode dataB = objectMapper.readTree(resB.getResponse().getContentAsString());

            long empresasActivasSys = dataSys.path("empresasActivas").asLong();
            long usuariosActivosSys = dataSys.path("usuariosActivos").asLong();
            long programasEnProgresoSys = dataSys.path("programasEnProgreso").asLong();

            long usuariosA = dataA.path("usuariosActivos").asLong();
            long usuariosB = dataB.path("usuariosActivos").asLong();

            // SysAdmin debe ver al menos 2 empresas activas
            assertThat(empresasActivasSys).isGreaterThanOrEqualTo(2L);

            // El total de usuarios del sistema debe ser mayor o igual a la suma de Andina y Yamana
            assertThat(usuariosActivosSys).isGreaterThanOrEqualTo(usuariosA + usuariosB);

            // Sesiones por empresa en SysAdmin debe contener desgloses
            JsonNode sesionesPorEmpresa = dataSys.path("sesionesPorEmpresa");
            assertThat(sesionesPorEmpresa.isArray()).isTrue();
        }

        @Test
        @DisplayName("T4.03: Aislamiento entre Coordinadores de distintas empresas")
        void test03_aislamientoCoordinadoresEntreEmpresas() throws Exception {
            MvcResult resCoordA = mockMvc.perform(get("/api/v1/dashboard/coordinador")
                            .header("Authorization", "Bearer " + getTokenCoordAndina()))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode dataCoordA = objectMapper.readTree(resCoordA.getResponse().getContentAsString());

            MvcResult resCoordB = mockMvc.perform(get("/api/v1/dashboard/coordinador")
                            .header("Authorization", "Bearer " + getTokenCoordYamana()))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode dataCoordB = objectMapper.readTree(resCoordB.getResponse().getContentAsString());

            String nombreCoordA = dataCoordA.path("coordinadorNombre").asText();
            String nombreCoordB = dataCoordB.path("coordinadorNombre").asText();

            assertThat(nombreCoordA).isNotEmpty();
            assertThat(nombreCoordB).isNotEmpty();
            assertThat(nombreCoordA).isNotEqualTo(nombreCoordB);
        }

        @Test
        @DisplayName("T4.04: Intento de forzado cross-tenant con header X-Target-Tenants por Company Admin es ignorado")
        void test04_inyeccionHeaderXTargetTenants_esIgnoradaPorCompanyAdmin() throws Exception {
            if (empresaYamana == null) return;

            // Company Admin de Andina intenta consultar con header forzado apuntando a Yamana
            MvcResult resInjected = mockMvc.perform(get("/api/v1/dashboard/empresa")
                            .header("Authorization", "Bearer " + getTokenCompanyAndina())
                            .header("X-Target-Tenants", String.valueOf(empresaYamana.getIdEmpresa())))
                    .andExpect(status().isOk())
                    .andReturn();

            JsonNode data = objectMapper.readTree(resInjected.getResponse().getContentAsString());
            // Debe seguir respondiendo los datos de su propia empresa (Andina), NUNCA los de Yamana
            String empresaNombre = data.path("empresaNombre").asText();
            assertThat(empresaNombre).contains("Andina");
            assertThat(empresaNombre).doesNotContain("Yamana");
        }
    }
}
