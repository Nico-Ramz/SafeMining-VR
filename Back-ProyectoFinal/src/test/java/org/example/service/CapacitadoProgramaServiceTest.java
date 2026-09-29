package org.example.service;

import org.example.dto.AsignacionProgramaResponseDTO;
import org.example.dto.AsignarProgramaRequestDTO;
import org.example.dto.EmpleadoAsignacionDTO;
import org.example.entity.*;
import org.example.repository.*;
import org.example.security.entity.AppUser;
import org.example.security.entity.Role;
import org.example.security.repository.UserRepository;
import org.example.security.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CapacitadoProgramaServiceTest {

    @Mock private ProgramaRepository programaRepository;
    @Mock private CapacitadoProgramaRepository capacitadoProgramaRepository;
    @Mock private EstadoCapacitadoProgramaRepository estadoCapacitadoProgramaRepository;
    @Mock private EstadoProgramaRepository estadoProgramaRepository;
    @Mock private CapacitadoRepository capacitadoRepository;
    @Mock private UserRepository userRepository;
    @Mock private NotificacionesRepository notificacionesRepository;
    @Mock private ProgramaCapacitacionRepository programaCapacitacionRepository;
    @Mock private ProgramaExamenRepository programaExamenRepository;
    @Mock private IntentoCapacitacionCapacitadoRepository intentoCapacitacionCapacitadoRepository;
    @Mock private IntentoExamenCapacitadoRepository intentoExamenCapacitadoRepository;
    @Mock private ProgresoProgramaService progresoProgramaService;
    @Mock private EmailService emailService;
    @Mock private Authentication authentication;

    @InjectMocks
    private CapacitadoProgramaService service;

    private Empresa empresa;
    private AppUser adminUser;
    private AppUser user1;
    private Capacitado capacitado1;
    private Programa programa;
    private EstadoPrograma estadoActivo;
    private EstadoCapacitadoPrograma estadoPendiente;

    @BeforeEach
    void setUp() {
        empresa = Empresa.builder()
                .idEmpresa(1L)
                .razonSocialEmpresa("Minera Andina S.A.")
                .build();

        Role roleUser = Role.builder().name("ROLE_USER").build();

        adminUser = new AppUser();
        adminUser.setId(1L);
        adminUser.setUsername("marcos");
        adminUser.setEmpresa(empresa);

        user1 = new AppUser();
        user1.setId(2L);
        user1.setUsername("esteban");
        user1.setEmail("esteban@andina.com");
        user1.setEmpresa(empresa);
        user1.addRole(roleUser, null);

        capacitado1 = Capacitado.builder()
                .idCapacitado(10L)
                .nombreCapacitado("Esteban")
                .apellidoCapacitado("Morales")
                .emailCapacitado("esteban@andina.com")
                .usuario(user1)
                .empresa(empresa)
                .build();

        estadoActivo = EstadoPrograma.builder()
                .idEstadoPrograma(1L)
                .codigoEstadoPrograma("ACTIVO")
                .nombreEstadoPrograma("Activo")
                .build();

        estadoPendiente = EstadoCapacitadoPrograma.builder()
                .idEstadoCP(1L)
                .codigoEstadoCP("PENDIENTE")
                .nombreEstadoCP("Pendiente")
                .build();

        programa = Programa.builder()
                .idPrograma(100L)
                .nombrePrograma("Seguridad Subterránea")
                .empresa(empresa)
                .estadoPrograma(estadoActivo)
                .programaCapacitaciones(new ArrayList<>())
                .programaExamenes(new ArrayList<>())
                .build();
    }

    @Test
    @DisplayName("obtenerEmpleadosParaAsignacion retorna lista filtrada de empleados disponibles")
    void obtenerEmpleadosParaAsignacion_exitoso() {
        when(programaRepository.findById(100L)).thenReturn(Optional.of(programa));
        when(capacitadoProgramaRepository.findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(100L))
                .thenReturn(new ArrayList<>());
        when(capacitadoRepository.findByFechaBajaCapacitadoIsNull())
                .thenReturn(new ArrayList<>(List.of(capacitado1)));
        when(userRepository.findByEmpresaIdEmpresa(1L)).thenReturn(new ArrayList<>());

        List<EmpleadoAsignacionDTO> result = service.obtenerEmpleadosParaAsignacion(100L, authentication);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getIdEmpleado()).isEqualTo(10L);
        assertThat(result.get(0).getNombreCompleto()).contains("Esteban");
        assertThat(result.get(0).isYaAsignado()).isFalse();
    }

    @Test
    @DisplayName("obtenerEmpleadosParaAsignacion lanza excepción si programa fue dado de baja")
    void obtenerEmpleadosParaAsignacion_programaBaja_lanzaExcepcion() {
        programa.setFechaBajaPrograma(LocalDateTime.now());
        when(programaRepository.findById(100L)).thenReturn(Optional.of(programa));

        assertThatThrownBy(() -> service.obtenerEmpleadosParaAsignacion(100L, authentication))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ha sido dado de baja");
    }

    @Test
    @DisplayName("asignarEmpleadosIndividual asigna empleado correctamente")
    void asignarEmpleadosIndividual_exitoso() {
        AsignarProgramaRequestDTO req = AsignarProgramaRequestDTO.builder()
                .empleadoIds(List.of(10L))
                .build();

        when(programaRepository.findById(100L)).thenReturn(Optional.of(programa));
        when(authentication.getName()).thenReturn("marcos");
        when(userRepository.findByUsername("marcos")).thenReturn(Optional.of(adminUser));
        when(capacitadoProgramaRepository.findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(100L))
                .thenReturn(new ArrayList<>());
        when(estadoCapacitadoProgramaRepository.findByCodigoEstadoCP("PENDIENTE"))
                .thenReturn(Optional.of(estadoPendiente));
        when(capacitadoRepository.findById(10L)).thenReturn(Optional.of(capacitado1));

        AsignacionProgramaResponseDTO response = service.asignarEmpleadosIndividual(100L, req, authentication);

        assertThat(response.getAsignadosCount()).isEqualTo(1);
        assertThat(response.getOmitidosCount()).isEqualTo(0);
        assertThat(response.getEmpleadosAsignadosIds()).contains(10L);
        verify(capacitadoProgramaRepository).save(any(CapacitadoPrograma.class));
        verify(notificacionesRepository).save(any(Notificaciones.class));
    }

    @Test
    @DisplayName("asignarEmpleadosIndividual lanza excepción si lista de empleados está vacía")
    void asignarEmpleadosIndividual_vacio_lanzaExcepcion() {
        AsignarProgramaRequestDTO req = AsignarProgramaRequestDTO.builder().empleadoIds(List.of()).build();

        assertThatThrownBy(() -> service.asignarEmpleadosIndividual(100L, req, authentication))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Debe seleccionar al menos un empleado");
    }

    @Test
    @DisplayName("asignarEmpleadosIndividual omite empleados ya asignados")
    void asignarEmpleadosIndividual_yaAsignado_omite() {
        AsignarProgramaRequestDTO req = AsignarProgramaRequestDTO.builder()
                .empleadoIds(List.of(10L))
                .build();

        CapacitadoPrograma cpExistente = CapacitadoPrograma.builder()
                .idCapacitadoPrograma(50L)
                .capacitado(capacitado1)
                .programa(programa)
                .build();

        when(programaRepository.findById(100L)).thenReturn(Optional.of(programa));
        when(authentication.getName()).thenReturn("marcos");
        when(userRepository.findByUsername("marcos")).thenReturn(Optional.of(adminUser));
        when(capacitadoProgramaRepository.findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(100L))
                .thenReturn(List.of(cpExistente));
        when(estadoCapacitadoProgramaRepository.findByCodigoEstadoCP("PENDIENTE"))
                .thenReturn(Optional.of(estadoPendiente));

        AsignacionProgramaResponseDTO response = service.asignarEmpleadosIndividual(100L, req, authentication);

        assertThat(response.getAsignadosCount()).isEqualTo(0);
        assertThat(response.getOmitidosCount()).isEqualTo(1);
        verify(capacitadoProgramaRepository, never()).save(any(CapacitadoPrograma.class));
    }

    @Test
    @DisplayName("asignarEmpleadosIndividual lanza excepción si programa está cerrado")
    void asignarEmpleadosIndividual_programaCerrado_lanzaExcepcion() {
        EstadoPrograma estadoCerrado = EstadoPrograma.builder()
                .codigoEstadoPrograma("CERRADO")
                .build();
        programa.setEstadoPrograma(estadoCerrado);

        AsignarProgramaRequestDTO req = AsignarProgramaRequestDTO.builder()
                .empleadoIds(List.of(10L))
                .build();

        when(programaRepository.findById(100L)).thenReturn(Optional.of(programa));

        assertThatThrownBy(() -> service.asignarEmpleadosIndividual(100L, req, authentication))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("en estado CERRADO");
    }

    @Test
    @DisplayName("revocarAsignacionEmpleado da de baja la asignación correctamente")
    void revocarAsignacionEmpleado_exitoso() {
        CapacitadoPrograma cp = CapacitadoPrograma.builder()
                .idCapacitadoPrograma(50L)
                .capacitado(capacitado1)
                .programa(programa)
                .build();

        when(authentication.getName()).thenReturn("marcos");
        when(userRepository.findByUsername("marcos")).thenReturn(Optional.of(adminUser));
        when(capacitadoProgramaRepository.findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(100L, 10L))
                .thenReturn(Optional.of(cp));

        AsignacionProgramaResponseDTO response = service.revocarAsignacionEmpleado(100L, 10L, authentication);

        assertThat(response).isNotNull();
        assertThat(response.getMensaje()).contains("revocada exitosamente");
        assertThat(cp.getFechaBajaCapacitadoP()).isNotNull();
        verify(capacitadoProgramaRepository).save(cp);
    }
}
