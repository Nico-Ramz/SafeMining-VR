package org.example.service;

import org.example.entity.Capacitado;
import org.example.entity.Coordinador;
import org.example.entity.CoordinadorPrograma;
import org.example.entity.Empresa;
import org.example.entity.Programa;
import org.example.repository.CapacitadoRepository;
import org.example.repository.CoordinadorProgramaRepository;
import org.example.repository.CoordinadorRepository;
import org.example.repository.EmpresaRepository;
import org.example.security.dto.UserResponseDTO;
import org.example.security.entity.AppUser;
import org.example.security.entity.Role;
import org.example.security.repository.PermisoRepository;
import org.example.security.repository.RolPermisoRepository;
import org.example.security.repository.RoleRepository;
import org.example.security.repository.UserRepository;
import org.example.security.repository.UsuarioRolRepository;
import org.example.security.service.AdminSecurityService;
import org.example.security.service.PermisoService;
import org.example.security.service.ValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BajaLogicaCoordinadorTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private EmpresaRepository empresaRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private RolPermisoRepository rolPermisoRepository;
    @Mock private PermisoRepository permisoRepository;
    @Mock private PermisoService permisoService;
    @Mock private UsuarioRolRepository usuarioRolRepository;
    @Mock private org.example.security.repository.FrontendPathRepository frontendPathRepository;
    @Mock private CapacitadoRepository capacitadoRepository;
    @Mock private CoordinadorRepository coordinadorRepository;
    @Mock private CoordinadorProgramaRepository coordinadorProgramaRepository;

    private ValidationService validationService;
    private AdminSecurityService adminSecurityService;
    private EmpresaService empresaService;

    private Empresa empresaTest;
    private Role roleCoordinator;
    private Role roleUser;
    private Role roleAdmin;
    private AppUser userCoordinator;
    private AppUser userEmployee;
    private Coordinador coordinadorEntity;
    private Programa programaSeguridad;

    @BeforeEach
    void setUp() {
        validationService = new ValidationService(
                userRepository,
                roleRepository,
                coordinadorRepository,
                coordinadorProgramaRepository
        );

        adminSecurityService = new AdminSecurityService(
                userRepository,
                roleRepository,
                empresaRepository,
                passwordEncoder,
                rolPermisoRepository,
                permisoRepository,
                permisoService,
                validationService,
                usuarioRolRepository,
                frontendPathRepository,
                capacitadoRepository,
                coordinadorRepository
        );

        empresaService = new EmpresaService(
                empresaRepository,
                userRepository,
                roleRepository,
                capacitadoRepository,
                coordinadorRepository,
                passwordEncoder,
                validationService
        );

        empresaTest = Empresa.builder()
                .idEmpresa(1L)
                .razonSocialEmpresa("Minera Andina S.A.")
                .build();

        roleCoordinator = Role.builder().id(10L).name("ROLE_COORDINATOR").descripcion("Coordinador de programas").adminOnly(false).build();
        roleUser = Role.builder().id(20L).name("ROLE_USER").descripcion("Usuario capacitado").adminOnly(false).build();
        roleAdmin = Role.builder().id(30L).name("ROLE_ADMIN").descripcion("Administrador global").adminOnly(true).build();

        userCoordinator = new AppUser();
        userCoordinator.setId(100L);
        userCoordinator.setUsername("coord.andina");
        userCoordinator.setEmail("coord@andina.com");
        userCoordinator.setPassword("encoded_pass");
        userCoordinator.setEmpresa(empresaTest);
        userCoordinator.addRole(roleCoordinator, null);

        coordinadorEntity = Coordinador.builder()
                .idCoordinador(500L)
                .nombreCoordinador("Carlos")
                .apellidoCoordinador("Gómez")
                .emailCoordinador("coord@andina.com")
                .usuario(userCoordinator)
                .empresa(empresaTest)
                .build();

        userEmployee = new AppUser();
        userEmployee.setId(200L);
        userEmployee.setUsername("empleado.juan");
        userEmployee.setEmail("juan@andina.com");
        userEmployee.setPassword("encoded_pass");
        userEmployee.setEmpresa(empresaTest);
        userEmployee.addRole(roleUser, null);

        programaSeguridad = Programa.builder()
                .idPrograma(1000L)
                .nombrePrograma("Seguridad Minera y Rescate")
                .empresa(empresaTest)
                .build();
    }

    @Nested
    @DisplayName("Regla en ValidationService: validateUserDeactivation")
    class ValidationServiceTests {

        @Test
        @DisplayName("Lanza IllegalArgumentException si el coordinador tiene un programa asignado activo")
        void testCoordinadorConProgramaAsignadoFalla() {
            when(coordinadorRepository.findByUsuarioId(100L)).thenReturn(Optional.of(coordinadorEntity));

            CoordinadorPrograma cp = CoordinadorPrograma.builder()
                    .idCoordinadorPrograma(1L)
                    .coordinador(coordinadorEntity)
                    .programa(programaSeguridad)
                    .fechaInicioCP(LocalDateTime.now().minusMonths(1))
                    .fechaBajaCP(null)
                    .build();

            when(coordinadorProgramaRepository.findActiveAssignments(100L, 500L))
                    .thenReturn(List.of(cp));

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                    validationService.validateUserDeactivation(userCoordinator)
            );

            assertTrue(ex.getMessage().contains("No se puede dar de baja al usuario coordinador"));
            assertTrue(ex.getMessage().contains("Seguridad Minera y Rescate"));
        }

        @Test
        @DisplayName("Permite la baja si el coordinador NO tiene programas asignados")
        void testCoordinadorSinProgramasPasa() {
            when(coordinadorRepository.findByUsuarioId(100L)).thenReturn(Optional.of(coordinadorEntity));
            when(coordinadorProgramaRepository.findActiveAssignments(100L, 500L))
                    .thenReturn(Collections.emptyList());

            assertDoesNotThrow(() -> validationService.validateUserDeactivation(userCoordinator));
        }

        @Test
        @DisplayName("Permite la baja si el usuario NO es coordinador (es empleado ordinario)")
        void testUsuarioNoCoordinadorPasa() {
            when(coordinadorRepository.findByUsuarioId(200L)).thenReturn(Optional.empty());

            assertDoesNotThrow(() -> validationService.validateUserDeactivation(userEmployee));
            verify(coordinadorProgramaRepository, never()).findActiveAssignments(anyLong(), any());
        }

        @Test
        @DisplayName("Permite la operación si el usuario ya estaba dado de baja (caso de reactivación / alta lógica)")
        void testUsuarioYaDadoDeBajaPasaReactivacion() {
            userCoordinator.setFechaHoraBaja(LocalDateTime.now().minusDays(5));

            assertDoesNotThrow(() -> validationService.validateUserDeactivation(userCoordinator));
            verify(coordinadorProgramaRepository, never()).findActiveAssignments(anyLong(), any());
        }
    }

    @Nested
    @DisplayName("Integración de la regla en AdminSecurityService.logicallyDeleteUser")
    class AdminSecurityServiceTests {

        @Test
        @DisplayName("Bloquea la baja lógica de un coordinador si tiene un programa asignado")
        void testAdminSecurityServiceBloqueaBajaCoordinadorConPrograma() {
            when(userRepository.findById(100L)).thenReturn(Optional.of(userCoordinator));
            when(coordinadorRepository.findByUsuarioId(100L)).thenReturn(Optional.of(coordinadorEntity));

            CoordinadorPrograma cp = CoordinadorPrograma.builder()
                    .idCoordinadorPrograma(1L)
                    .coordinador(coordinadorEntity)
                    .programa(programaSeguridad)
                    .fechaInicioCP(LocalDateTime.now().minusMonths(1))
                    .fechaBajaCP(null)
                    .build();

            when(coordinadorProgramaRepository.findActiveAssignments(100L, 500L))
                    .thenReturn(List.of(cp));

            AppUser admin = new AppUser();
            admin.setUsername("admin.global");
            admin.addRole(roleAdmin, null);
            when(userRepository.findByUsername("admin.global")).thenReturn(Optional.of(admin));

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                    adminSecurityService.logicallyDeleteUser(100L, "admin.global")
            );

            assertTrue(ex.getMessage().contains("No se puede dar de baja al usuario coordinador"));
            assertNull(userCoordinator.getFechaHoraBaja(), "No debe haberse seteado la fechaHoraBaja");
            verify(userRepository, never()).save(userCoordinator);
        }

        @Test
        @DisplayName("Permite la baja lógica y sincroniza entidades si el coordinador no tiene programas")
        void testAdminSecurityServicePermiteBajaYSincroniza() {
            when(userRepository.findById(100L)).thenReturn(Optional.of(userCoordinator));
            when(userRepository.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));
            when(coordinadorRepository.findByUsuarioId(100L)).thenReturn(Optional.of(coordinadorEntity));
            when(coordinadorProgramaRepository.findActiveAssignments(100L, 500L))
                    .thenReturn(Collections.emptyList());

            AppUser admin = new AppUser();
            admin.setUsername("admin.global");
            admin.addRole(roleAdmin, null);
            when(userRepository.findByUsername("admin.global")).thenReturn(Optional.of(admin));

            adminSecurityService.logicallyDeleteUser(100L, "admin.global");

            assertNotNull(userCoordinator.getFechaHoraBaja());
            verify(userRepository).save(userCoordinator);
            verify(coordinadorRepository).save(coordinadorEntity);
            assertEquals(userCoordinator.getFechaHoraBaja(), coordinadorEntity.getFechaBajaCoordinador());
        }
    }

    @Nested
    @DisplayName("Integración de la regla en EmpresaService.toggleCompanyUserStatus")
    class EmpresaServiceTests {

        @Test
        @DisplayName("Bloquea la baja lógica en EmpresaService si el coordinador tiene un programa asignado")
        void testEmpresaServiceBloqueaBajaCoordinadorConPrograma() {
            when(userRepository.findById(100L)).thenReturn(Optional.of(userCoordinator));
            when(coordinadorRepository.findByUsuarioId(100L)).thenReturn(Optional.of(coordinadorEntity));

            CoordinadorPrograma cp = CoordinadorPrograma.builder()
                    .idCoordinadorPrograma(1L)
                    .coordinador(coordinadorEntity)
                    .programa(programaSeguridad)
                    .fechaInicioCP(LocalDateTime.now().minusMonths(1))
                    .fechaBajaCP(null)
                    .build();

            when(coordinadorProgramaRepository.findActiveAssignments(100L, 500L))
                    .thenReturn(List.of(cp));

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                    empresaService.toggleCompanyUserStatus(1L, 100L)
            );

            assertTrue(ex.getMessage().contains("No se puede dar de baja al usuario coordinador"));
            assertNull(userCoordinator.getFechaHoraBaja());
            verify(userRepository, never()).save(userCoordinator);
        }

        @Test
        @DisplayName("Permite la baja lógica en EmpresaService si el coordinador no tiene programas asignados")
        void testEmpresaServicePermiteBajaSinProgramas() {
            when(userRepository.findById(100L)).thenReturn(Optional.of(userCoordinator));
            when(userRepository.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));
            when(coordinadorRepository.findByUsuarioId(100L)).thenReturn(Optional.of(coordinadorEntity));
            when(coordinadorProgramaRepository.findActiveAssignments(100L, 500L))
                    .thenReturn(Collections.emptyList());

            UserResponseDTO response = empresaService.toggleCompanyUserStatus(1L, 100L);

            assertNotNull(response);
            assertNotNull(userCoordinator.getFechaHoraBaja());
            verify(userRepository).save(userCoordinator);
            verify(coordinadorRepository).save(coordinadorEntity);
            assertEquals(userCoordinator.getFechaHoraBaja(), coordinadorEntity.getFechaBajaCoordinador());
        }
    }
}
