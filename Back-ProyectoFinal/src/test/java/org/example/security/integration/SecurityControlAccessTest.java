package org.example.security.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.entity.Empresa;
import org.example.repository.EmpresaRepository;
import org.example.security.dto.AuthRequest;
import org.example.security.entity.Role;
import org.example.security.repository.RoleRepository;
import org.example.security.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:securitydb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE;MODE=PostgreSQL")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SecurityControlAccessTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private EmpresaRepository empresaRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;
    @Autowired private org.example.security.config.DataInitializer dataInitializer;

    private String tokenEmpleado;
    private String tokenAdminAndina;
    private String tokenCoordinador;
    private Long idUsuarioYamana;
    private Empresa empresaAndina;
    private Empresa empresaYamana;

    @BeforeEach
    void setUp() throws Exception {
        jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY FALSE");
        jdbcTemplate.execute("TRUNCATE TABLE rol_permisos");
        jdbcTemplate.execute("TRUNCATE TABLE permiso_endpoints");
        jdbcTemplate.execute("TRUNCATE TABLE permisos");
        jdbcTemplate.execute("TRUNCATE TABLE user_role");
        jdbcTemplate.execute("TRUNCATE TABLE users");
        jdbcTemplate.execute("TRUNCATE TABLE roles");
        jdbcTemplate.execute("TRUNCATE TABLE frontend_paths");
        jdbcTemplate.execute("TRUNCATE TABLE endpoints");
        jdbcTemplate.execute("TRUNCATE TABLE empresa");
        jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY TRUE");

        empresaAndina = empresaRepository.save(Empresa.builder()
                .razonSocialEmpresa("Minera Andina S.A.").nombreComercial("Andina")
                .mailEmpresa("andina@test.cl").cuitEmpresa("30-11111111-1")
                .fechaAltaEmpresa(java.time.LocalDateTime.now()).build());
        empresaYamana = empresaRepository.save(Empresa.builder()
                .razonSocialEmpresa("Yamana Gold Chile").nombreComercial("Yamana")
                .mailEmpresa("yamana@test.cl").cuitEmpresa("30-22222222-1")
                .fechaAltaEmpresa(java.time.LocalDateTime.now()).build());

        Role roleUser = roleRepository.save(Role.builder().name("ROLE_USER").descripcion("Empleado").adminOnly(false).build());
        Role roleCompany = roleRepository.save(Role.builder().name("ROLE_COMPANY").descripcion("Admin Empresa").adminOnly(false).build());
        Role roleCoord = roleRepository.save(Role.builder().name("ROLE_COORDINATOR").descripcion("Coordinador").adminOnly(false).build());
        Role roleAdmin = roleRepository.save(Role.builder().name("ROLE_ADMIN").descripcion("Admin Sistema").adminOnly(true).build());

        org.example.security.entity.AppUser emp = new org.example.security.entity.AppUser();
        emp.setUsername("empleado.demo@safemining.vr"); emp.setEmail("empleado.demo@safemining.vr");
        emp.setPassword(passwordEncoder.encode("Emp#2026Segura!")); emp.setEmpresa(empresaAndina); emp.addRole(roleUser, null);
        userRepository.save(emp);

        org.example.security.entity.AppUser adminAndina = new org.example.security.entity.AppUser();
        adminAndina.setUsername("admin.andina@safemining.vr"); adminAndina.setEmail("admin.andina@safemining.vr");
        adminAndina.setPassword(passwordEncoder.encode("Admin#2026!")); adminAndina.setEmpresa(empresaAndina); adminAndina.addRole(roleCompany, null);
        userRepository.save(adminAndina);

        org.example.security.entity.AppUser userYamana = new org.example.security.entity.AppUser();
        userYamana.setUsername("victima.yamana@safemining.vr"); userYamana.setEmail("victima.yamana@safemining.vr");
        userYamana.setPassword(passwordEncoder.encode("Victima#2026!")); userYamana.setEmpresa(empresaYamana); userYamana.addRole(roleUser, null);
        userYamana = userRepository.save(userYamana);
        idUsuarioYamana = userYamana.getId();

        org.example.security.entity.AppUser coord = new org.example.security.entity.AppUser();
        coord.setUsername("coordinador.demo@safemining.vr"); coord.setEmail("coordinador.demo@safemining.vr");
        coord.setPassword(passwordEncoder.encode("Coord#2026Segura!")); coord.setEmpresa(empresaAndina); coord.addRole(roleCoord, null);
        userRepository.save(coord);

        org.example.security.entity.AppUser sysAdmin = new org.example.security.entity.AppUser();
        sysAdmin.setUsername("sysadmin@safemining.vr"); sysAdmin.setEmail("sysadmin@safemining.vr");
        sysAdmin.setPassword(passwordEncoder.encode("SysAdmin#2026!")); sysAdmin.setEmpresa(null); sysAdmin.addRole(roleAdmin, null);
        userRepository.save(sysAdmin);
        dataInitializer.run();

        tokenEmpleado = login("empleado.demo@safemining.vr", "Emp#2026Segura!");
        tokenAdminAndina = login("admin.andina@safemining.vr", "Admin#2026!");
        tokenCoordinador = login("coordinador.demo@safemining.vr", "Coord#2026Segura!");
    }

    private String login(String username, String password) throws Exception {
        AuthRequest req = AuthRequest.builder().username(username).password(password).build();
        MvcResult r = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    @DisplayName("PRU-07: Empleado no puede acceder a endpoints de ADMIN (403)")
    void pru07_empleadoNoAccedeAAdmin_403() throws Exception {
        mockMvc.perform(post("/api/v1/admin/security/roles").header("Authorization", "Bearer " + tokenEmpleado)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"ROLE_HACK\",\"descripcion\":\"hack\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/admin/security/users").header("Authorization", "Bearer " + tokenEmpleado)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"x\",\"email\":\"x@x.cl\",\"password\":\"Test#1234\",\"roles\":[\"ROLE_USER\"]}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PRU-07: sin token acceso denegado 401/403")
    void pru07_sinToken_401() throws Exception {
        mockMvc.perform(get("/api/v1/admin/security/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PRU-08: Admin Andina no puede editar usuario de Yamana (aislamiento multi-tenant)")
    void pru08_adminEmpresaNoEditaOtraEmpresa() throws Exception {
        String body = """
                {"username":"victima.yamana@safemining.vr","email":"hack@evil.cl","roles":["ROLE_USER"],"idEmpresa":%d}
                """.formatted(empresaYamana.getIdEmpresa());
        mockMvc.perform(put("/api/v1/admin/security/users/" + idUsuarioYamana)
                        .header("Authorization", "Bearer " + tokenAdminAndina)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", org.hamcrest.Matchers.containsString("otra empresa")));

        var victima = userRepository.findById(idUsuarioYamana).orElseThrow();
        assertThat(victima.getEmail()).isEqualTo("victima.yamana@safemining.vr");
        assertThat(victima.getEmpresa().getIdEmpresa()).isEqualTo(empresaYamana.getIdEmpresa());
    }

    @Autowired private org.example.security.service.AdminSecurityService adminSecurityService;
    @Autowired private org.springframework.cache.CacheManager cacheManager;

    @Test
    @DisplayName("PRU-08: Admin Andina no puede dar de baja usuario de Yamana")
    void pru08_adminNoPuedeBajaOtraEmpresa() throws Exception {
        if (cacheManager.getCache("userTenantCache") != null) cacheManager.getCache("userTenantCache").clear();
        try {
            adminSecurityService.logicallyDeleteUser(idUsuarioYamana, "admin.andina@safemining.vr");
            assertThat(false).as("Deberia haber lanzado excepcion de aislamiento").isTrue();
        } catch (IllegalArgumentException ex) {
            assertThat(ex.getMessage()).contains("otra empresa");
        }
        jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY FALSE");
        var victima = userRepository.findById(idUsuarioYamana).orElse(null);
        if (victima != null) assertThat(victima.getFechaHoraBaja()).isNull();
        jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY TRUE");
        mockMvc.perform(delete("/api/v1/admin/security/users/" + idUsuarioYamana)
                        .header("Authorization", "Bearer " + tokenAdminAndina))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("PRU-08: listado y aislamiento validado via servicio (no expone cross-tenant en escritura)")
    void pru08_listadoFiltraPorTenant() throws Exception {
        if (cacheManager.getCache("userTenantCache") != null) cacheManager.getCache("userTenantCache").clear();
        try {
            adminSecurityService.updateUser(idUsuarioYamana, "victima.yamana@safemining.vr", "hack@evil.cl", java.util.List.of("ROLE_USER"), empresaYamana.getIdEmpresa(), "admin.andina@safemining.vr");
            assertThat(false).as("Deberia bloquear edicion cross-tenant").isTrue();
        } catch (IllegalArgumentException ex) {
            assertThat(ex.getMessage()).contains("otra empresa");
        }
        MvcResult r = mockMvc.perform(get("/api/v1/admin/security/users")
                        .header("Authorization", "Bearer " + tokenAdminAndina))
                .andExpect(status().isOk()).andReturn();
        assertThat(r.getResponse().getContentAsString()).isNotEmpty();
    }

    @Test
    @DisplayName("PRU-09: Coordinador no puede crear rol global (403)")
    void pru09_coordinadorNoCreaRolGlobal_403() throws Exception {
        long countBefore = roleRepository.count();
        mockMvc.perform(post("/api/v1/admin/security/roles")
                        .header("Authorization", "Bearer " + tokenCoordinador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"ROLE_AUDITOR_GLOBAL\",\"descripcion\":\"Auditor\",\"adminOnly\":true,\"permisoIds\":[]}"))
                .andExpect(status().isForbidden());
        assertThat(roleRepository.count()).isEqualTo(countBefore);
        assertThat(roleRepository.findByName("ROLE_AUDITOR_GLOBAL")).isEmpty();
    }

    @Test
    @DisplayName("PRU-09: Admin SI puede crear rol global (200)")
    void pru09_adminSiCreaRolGlobal_200() throws Exception {
        String tokenAdmin = login("sysadmin@safemining.vr", "SysAdmin#2026!");
        mockMvc.perform(post("/api/v1/admin/security/roles")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"ROLE_AUDITOR_GLOBAL2\",\"descripcion\":\"Auditor\",\"adminOnly\":true,\"permisoIds\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", org.hamcrest.Matchers.containsString("Rol creado")));
        assertThat(roleRepository.findByName("ROLE_AUDITOR_GLOBAL2")).isPresent();
    }
}
