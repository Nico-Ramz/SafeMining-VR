package org.example.security.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.entity.Empresa;
import org.example.repository.EmpresaRepository;
import org.example.security.dto.AuthRequest;
import org.example.security.entity.Role;
import org.example.security.repository.RoleRepository;
import org.example.security.repository.UserRepository;
import org.example.security.service.JwtService;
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

import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:authdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE;MODE=PostgreSQL")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AuthControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private EmpresaRepository empresaRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    private final String USERNAME = "coordinador.demo@safemining.vr";
    private final String PASSWORD = "Coord#2026Segura!";

    @BeforeEach
    void setUp() {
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

        Empresa empresa = Empresa.builder()
                .razonSocialEmpresa("Minera Andina S.A.")
                .nombreComercial("Minera Andina")
                .mailEmpresa("contacto@andina.cl")
                .cuitEmpresa("30-12345678-1")
                .fechaAltaEmpresa(java.time.LocalDateTime.now())
                .build();
        empresa = empresaRepository.save(empresa);

        Role coord = Role.builder().name("ROLE_COORDINATOR").descripcion("Coordinador de Empresa").adminOnly(false).build();
        coord = roleRepository.save(coord);

        org.example.security.entity.AppUser user = new org.example.security.entity.AppUser();
        user.setUsername(USERNAME);
        user.setEmail(USERNAME);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setEmpresa(empresa);
        user.addRole(coord, null);
        userRepository.save(user);
    }

    @Test
    @DisplayName("PRU-01: login valido con usuario y contrasena retorna JWT y roles")
    void pru01_loginValido_retornaTokenYRol() throws Exception {
        AuthRequest req = AuthRequest.builder().username(USERNAME).password(PASSWORD).build();
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.token", not(emptyString())))
                .andExpect(jsonPath("$.roles", hasItem("ROLE_COORDINATOR")))
                .andExpect(jsonPath("$.token", matchesPattern("^[A-Za-z0-9-_]+\\.[A-Za-z0-9-_]+\\.[A-Za-z0-9-_]+$")));
    }

    @Test
    @DisplayName("PRU-01: login valida firma JWT y expiracion configurada")
    void pru01_jwtValidoYExpiracion() throws Exception {
        AuthRequest req = AuthRequest.builder().username(USERNAME).password(PASSWORD).build();
        String body = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(body).get("token").asText();
        org.springframework.security.core.userdetails.UserDetails ud =
                new org.springframework.security.core.userdetails.User(USERNAME, PASSWORD, java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_COORDINATOR")));
        org.junit.jupiter.api.Assertions.assertTrue(jwtService.isTokenValid(token, ud));
        org.junit.jupiter.api.Assertions.assertEquals(USERNAME, jwtService.extractUsername(token));
    }

    @Test
    @DisplayName("PRU-01 negativo: password incorrecto retorna 401 sin token")
    void loginConPasswordIncorrecto_retorna401() throws Exception {
        AuthRequest req = AuthRequest.builder().username(USERNAME).password("Wrong#123").build();
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", containsString("Credenciales")));
    }

    @Test
    @DisplayName("PRU-01 negativo: usuario inexistente retorna 401")
    void loginConUsuarioInexistente_retorna401() throws Exception {
        AuthRequest req = AuthRequest.builder().username("noexiste@safemining.vr").password(PASSWORD).build();
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("PRU-01 negativo: usuario dado de baja retorna 403")
    void loginConUsuarioBajaLogica_retorna403() throws Exception {
        var user = userRepository.findByUsername(USERNAME).orElseThrow();
        user.setFechaHoraBaja(java.time.LocalDateTime.now());
        userRepository.save(user);
        AuthRequest req = AuthRequest.builder().username(USERNAME).password(PASSWORD).build();
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PRU-01: multi-rol retorna todos los roles en JWT")
    void loginMultiRol_retornaTodosLosRoles() throws Exception {
        Role company = roleRepository.save(Role.builder().name("ROLE_COMPANY").descripcion("Admin Empresa").adminOnly(false).build());
        var user = userRepository.findByUsername(USERNAME).orElseThrow();
        user.addRole(company, null);
        userRepository.save(user);
        AuthRequest req = AuthRequest.builder().username(USERNAME).password(PASSWORD).build();
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles", hasItems("ROLE_COORDINATOR", "ROLE_COMPANY")));
    }
}
