package org.example.service;

import org.example.dto.CreateCompanyAdminDTO;
import org.example.dto.CreateCompanyUserDTO;
import org.example.dto.EmpresaRequestDTO;
import org.example.dto.EmpresaResponseDTO;
import org.example.entity.Capacitado;
import org.example.entity.Empresa;
import org.example.repository.CapacitadoRepository;
import org.example.repository.CoordinadorRepository;
import org.example.repository.EmpresaRepository;
import org.example.security.dto.UserResponseDTO;
import org.example.security.entity.AppUser;
import org.example.security.entity.Role;
import org.example.security.repository.RoleRepository;
import org.example.security.repository.UserRepository;
import org.example.security.service.ValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmpresaServiceTest {

    @Mock private EmpresaRepository empresaRepository;
    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private CapacitadoRepository capacitadoRepository;
    @Mock private CoordinadorRepository coordinadorRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private ValidationService validationService;

    @InjectMocks
    private EmpresaService empresaService;

    private Empresa empresa;
    private EmpresaRequestDTO requestDTO;
    private Role roleCompany;
    private Role roleUser;
    private AppUser user;

    @BeforeEach
    void setUp() {
        empresa = Empresa.builder()
                .idEmpresa(1L)
                .razonSocialEmpresa("Minera Andina S.A.")
                .nombreComercial("Minera Andina")
                .cuitEmpresa("30-71234567-8")
                .mailEmpresa("contacto@mineraandina.com")
                .fechaAltaEmpresa(LocalDateTime.now())
                .build();

        requestDTO = EmpresaRequestDTO.builder()
                .razonSocialEmpresa("Minera Andina S.A.")
                .nombreComercial("Minera Andina")
                .cuitEmpresa("30-71234567-8")
                .mailEmpresa("contacto@mineraandina.com")
                .activo(true)
                .build();

        roleCompany = Role.builder().id(1L).name("ROLE_COMPANY").descripcion("Admin Empresa").build();
        roleUser = Role.builder().id(2L).name("ROLE_USER").descripcion("Usuario Empleado").build();

        user = new AppUser();
        user.setId(10L);
        user.setUsername("juan.admin");
        user.setEmail("juan@andina.com");
        user.setEmpresa(empresa);
        user.addRole(roleCompany, null);
    }

    @Test
    @DisplayName("findAll retorna lista mapeada de empresas")
    void findAll_retornaLista() {
        when(empresaRepository.findAll()).thenReturn(List.of(empresa));

        List<EmpresaResponseDTO> result = empresaService.findAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getIdEmpresa()).isEqualTo(1L);
        assertThat(result.get(0).getRazonSocialEmpresa()).isEqualTo("Minera Andina S.A.");
    }

    @Test
    @DisplayName("findById retorna DTO cuando existe")
    void findById_existe_retornaDTO() {
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa));

        EmpresaResponseDTO result = empresaService.findById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getIdEmpresa()).isEqualTo(1L);
        assertThat(result.getCuitEmpresa()).isEqualTo("30-71234567-8");
    }

    @Test
    @DisplayName("findById lanza excepción cuando no existe")
    void findById_noExiste_lanzaExcepcion() {
        when(empresaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> empresaService.findById(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Empresa no encontrada");
    }

    @Test
    @DisplayName("create guarda empresa exitosamente cuando CUIT es único")
    void create_cuitUnico_guardaExitoso() {
        when(empresaRepository.existsByCuitEmpresa("30-71234567-8")).thenReturn(false);
        when(empresaRepository.save(any(Empresa.class))).thenReturn(empresa);

        EmpresaResponseDTO result = empresaService.create(requestDTO);

        assertThat(result).isNotNull();
        assertThat(result.getCuitEmpresa()).isEqualTo("30-71234567-8");
        verify(empresaRepository).save(any(Empresa.class));
    }

    @Test
    @DisplayName("create lanza IllegalArgumentException si CUIT ya está registrado")
    void create_cuitDuplicado_lanzaExcepcion() {
        when(empresaRepository.existsByCuitEmpresa("30-71234567-8")).thenReturn(true);

        assertThatThrownBy(() -> empresaService.create(requestDTO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Ya existe una empresa registrada con el CUIT");
    }

    @Test
    @DisplayName("update actualiza datos de empresa correctamente")
    void update_datosValidos_actualizaExitoso() {
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa));
        when(empresaRepository.findByCuitEmpresa("30-71234567-8")).thenReturn(Optional.of(empresa));
        when(empresaRepository.save(any(Empresa.class))).thenReturn(empresa);

        requestDTO.setRazonSocialEmpresa("Minera Andina Actualizada");
        EmpresaResponseDTO result = empresaService.update(1L, requestDTO);

        assertThat(result).isNotNull();
        verify(empresaRepository).save(empresa);
        assertThat(empresa.getRazonSocialEmpresa()).isEqualTo("Minera Andina Actualizada");
    }

    @Test
    @DisplayName("update lanza excepción si otro registro ya tiene el nuevo CUIT")
    void update_cuitDeOtraEmpresa_lanzaExcepcion() {
        Empresa otraEmpresa = Empresa.builder().idEmpresa(2L).cuitEmpresa("30-99999999-9").build();

        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa));
        when(empresaRepository.findByCuitEmpresa("30-99999999-9")).thenReturn(Optional.of(otraEmpresa));

        requestDTO.setCuitEmpresa("30-99999999-9");
        assertThatThrownBy(() -> empresaService.update(1L, requestDTO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Ya existe otra empresa registrada");
    }

    @Test
    @DisplayName("toggleStatus desactiva y activa en cascada")
    void toggleStatus_alternaEstadoYUsuarios() {
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa));
        when(userRepository.findByEmpresaIdEmpresa(1L)).thenReturn(List.of(user));
        when(empresaRepository.save(any(Empresa.class))).thenReturn(empresa);

        // Desactivar
        EmpresaResponseDTO desact = empresaService.toggleStatus(1L);
        assertThat(desact).isNotNull();
        assertThat(empresa.getFechaBajaEmpresa()).isNotNull();
        assertThat(user.getFechaHoraBaja()).isNotNull();

        // Reactivar
        EmpresaResponseDTO react = empresaService.toggleStatus(1L);
        assertThat(react).isNotNull();
        assertThat(empresa.getFechaBajaEmpresa()).isNull();
        assertThat(user.getFechaHoraBaja()).isNull();
    }

    @Test
    @DisplayName("getCompanyAdmins retorna solo usuarios con ROLE_COMPANY")
    void getCompanyAdmins_retornaAdmins() {
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa));
        when(userRepository.findByEmpresaIdEmpresa(1L)).thenReturn(List.of(user));

        List<UserResponseDTO> admins = empresaService.getCompanyAdmins(1L);

        assertThat(admins).hasSize(1);
        assertThat(admins.get(0).getUsername()).isEqualTo("juan.admin");
    }

    @Test
    @DisplayName("createCompanyAdmin crea un nuevo admin de empresa")
    void createCompanyAdmin_nuevoUsuario_creaExitoso() {
        CreateCompanyAdminDTO dto = CreateCompanyAdminDTO.builder()
                .username("nuevo.admin")
                .email("admin@andina.com")
                .password("Password123@")
                .build();

        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa));
        when(roleRepository.findByName("ROLE_COMPANY")).thenReturn(Optional.of(roleCompany));
        when(passwordEncoder.encode("Password123@")).thenReturn("encodedPassword");
        when(userRepository.save(any(AppUser.class))).thenAnswer(i -> {
            AppUser u = i.getArgument(0);
            u.setId(50L);
            return u;
        });

        UserResponseDTO result = empresaService.createCompanyAdmin(1L, dto, "admin.global");

        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo("nuevo.admin");
        verify(validationService).validateUserCreation("nuevo.admin", "admin@andina.com", "Password123@");
    }

    @Test
    @DisplayName("createCompanyUser crea un nuevo empleado para la empresa")
    void createCompanyUser_nuevoEmpleado_creaExitoso() {
        CreateCompanyUserDTO dto = CreateCompanyUserDTO.builder()
                .username("empleado.nuevo")
                .email("empleado@andina.com")
                .password("Password123@")
                .roles(List.of("ROLE_USER"))
                .build();

        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa));
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.of(roleUser));
        when(passwordEncoder.encode("Password123@")).thenReturn("encodedPassword");
        when(userRepository.save(any(AppUser.class))).thenAnswer(i -> {
            AppUser u = i.getArgument(0);
            u.setId(60L);
            return u;
        });

        UserResponseDTO result = empresaService.createCompanyUser(1L, dto, "admin.global");

        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo("empleado.nuevo");
        verify(capacitadoRepository).save(any(Capacitado.class));
    }
}
