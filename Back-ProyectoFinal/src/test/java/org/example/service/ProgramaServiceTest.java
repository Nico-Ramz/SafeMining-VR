package org.example.service;

import org.example.dto.*;
import org.example.entity.*;
import org.example.repository.*;
import org.example.security.entity.AppUser;
import org.example.security.entity.Role;
import org.example.security.entity.UsuarioRol;
import org.example.security.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProgramaServiceTest {

    @Mock private ProgramaRepository programaRepository;
    @Mock private EstadoProgramaRepository estadoProgramaRepository;
    @Mock private ProgramaCapacitacionRepository programaCapacitacionRepository;
    @Mock private ProgramaExamenRepository programaExamenRepository;
    @Mock private ObjetivosCapacitacionProgramaRepository objetivosCapacitacionProgramaRepository;
    @Mock private ObjetivosCapacitacionRepository objetivosCapacitacionRepository;
    @Mock private CoordinadorRepository coordinadorRepository;
    @Mock private CoordinadorProgramaRepository coordinadorProgramaRepository;
    @Mock private CapacitadoProgramaRepository capacitadoProgramaRepository;
    @Mock private EstadoCapacitadoProgramaRepository estadoCapacitadoProgramaRepository;
    @Mock private CapacitadoRepository capacitadoRepository;
    @Mock private CapacitacionRepository capacitacionRepository;
    @Mock private ExamenRepository examenRepository;
    @Mock private UserRepository userRepository;
    @Mock private Authentication authentication;
    @Mock private IntentoCapacitacionCapacitadoRepository intentoCapacitacionCapacitadoRepository;
    @Mock private IntentoExamenCapacitadoRepository intentoExamenCapacitadoRepository;
    @Mock private CapacitacionEmpresaRepository capacitacionEmpresaRepository;
    @Mock private org.example.security.service.EmailService emailService;
    @Mock private CapacitadoProgramaService capacitadoProgramaService;
    @Mock private ProgresoProgramaService progresoProgramaService;
    @Mock private CertificadoService certificadoService;
    @Mock private UsuarioProgramaArchivadoRepository usuarioProgramaArchivadoRepository;

    @InjectMocks
    private ProgramaService programaService;

    private Empresa testEmpresa;
    private AppUser companyUser;
    private AppUser coordinatorUser;
    private EstadoPrograma estadoBorrador;
    private EstadoPrograma estadoActivo;
    private EstadoPrograma estadoCerrado;

    @BeforeEach
    void setUp() {
        testEmpresa = Empresa.builder()
                .idEmpresa(1L)
                .razonSocialEmpresa("Minera Test S.A.")
                .build();

        Role roleCompany = Role.builder().id(1L).name("ROLE_COMPANY").build();
        Role roleCoord = Role.builder().id(2L).name("ROLE_COORDINATOR").build();

        companyUser = new AppUser();
        companyUser.setId(10L);
        companyUser.setUsername("admin@minera.com");
        companyUser.setEmail("admin@minera.com");
        companyUser.setEmpresa(testEmpresa);
        companyUser.setUsuarioRoles(new HashSet<>());
        companyUser.addRole(roleCompany, null);

        coordinatorUser = new AppUser();
        coordinatorUser.setId(20L);
        coordinatorUser.setUsername("coord@minera.com");
        coordinatorUser.setEmail("coord@minera.com");
        coordinatorUser.setEmpresa(testEmpresa);
        coordinatorUser.setUsuarioRoles(new HashSet<>());
        coordinatorUser.addRole(roleCoord, null);

        estadoBorrador = EstadoPrograma.builder().idEstadoPrograma(1L).codigoEstadoPrograma("BORRADOR").nombreEstadoPrograma("Borrador").build();
        estadoActivo = EstadoPrograma.builder().idEstadoPrograma(2L).codigoEstadoPrograma("ACTIVO").nombreEstadoPrograma("Activo").build();
        estadoCerrado = EstadoPrograma.builder().idEstadoPrograma(3L).codigoEstadoPrograma("CERRADO").nombreEstadoPrograma("Cerrado").build();
    }

    @Test
    @DisplayName("Crear programa en estado BORRADOR exitosamente")
    void testCrearProgramaBorrador() {
        when(authentication.getName()).thenReturn("admin@minera.com");
        when(userRepository.findByUsername("admin@minera.com")).thenReturn(Optional.of(companyUser));
        when(programaRepository.findByNombreProgramaIgnoreCaseAndFechaBajaProgramaIsNull("Seguridad y Evacuación")).thenReturn(Optional.empty());
        when(estadoProgramaRepository.findByCodigoEstadoPrograma("BORRADOR")).thenReturn(Optional.of(estadoBorrador));
        when(programaRepository.save(any(Programa.class))).thenAnswer(inv -> {
            Programa p = inv.getArgument(0);
            p.setIdPrograma(100L);
            return p;
        });

        ProgramaCreateRequestDTO dto = ProgramaCreateRequestDTO.builder()
                .nombrePrograma("Seguridad y Evacuación")
                .descripcionPrograma("Programa de inducción y rescate")
                .fechaInicioPrograma(LocalDate.now().plusDays(1))
                .fechaFinEstimadaPrograma(LocalDate.now().plusMonths(2))
                .activar(false)
                .build();

        ProgramaResponseDTO response = programaService.crearPrograma(dto, authentication);

        assertNotNull(response);
        assertEquals("Seguridad y Evacuación", response.getNombrePrograma());
        assertEquals("borrador", response.getEstado());
        verify(programaRepository).save(any(Programa.class));
    }

    @Test
    @DisplayName("Crear programa activo falla si no se asigna coordinador")
    void testCrearProgramaActivoFallaSinCoordinador() {
        when(authentication.getName()).thenReturn("admin@minera.com");
        when(userRepository.findByUsername("admin@minera.com")).thenReturn(Optional.of(companyUser));
        when(programaRepository.findByNombreProgramaIgnoreCaseAndFechaBajaProgramaIsNull(anyString())).thenReturn(Optional.empty());

        ProgramaItemContenidoDTO item1 = ProgramaItemContenidoDTO.builder()
                .id(1L)
                .tipo("simulation")
                .nombre("Simulación LOTO")
                .ponderacion(40.0f)
                .build();

        ProgramaCreateRequestDTO dto = ProgramaCreateRequestDTO.builder()
                .nombrePrograma("Programa Invalido")
                .fechaInicioPrograma(LocalDate.now())
                .activar(true)
                .coordinadorIds(Collections.emptyList())
                .itemsContenido(List.of(item1))
                .build();

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                programaService.crearPrograma(dto, authentication)
        );
        assertTrue(ex.getMessage().contains("coordinador"));
    }

    @Test
    @DisplayName("Crear programa falla si ya existe otro con el mismo nombre en la empresa")
    void testCrearProgramaNombreDuplicado() {
        when(authentication.getName()).thenReturn("admin@minera.com");
        when(userRepository.findByUsername("admin@minera.com")).thenReturn(Optional.of(companyUser));
        when(programaRepository.findByNombreProgramaIgnoreCaseAndFechaBajaProgramaIsNull("Programa Existente"))
                .thenReturn(Optional.of(Programa.builder().idPrograma(99L).nombrePrograma("Programa Existente").build()));

        ProgramaCreateRequestDTO dto = ProgramaCreateRequestDTO.builder()
                .nombrePrograma("Programa Existente")
                .fechaInicioPrograma(LocalDate.now())
                .build();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                programaService.crearPrograma(dto, authentication)
        );
        assertTrue(ex.getMessage().contains("Ya existe un programa activo"));
    }

    @Test
    @DisplayName("Cerrar programa activo actualiza estado a CERRADO y congela inscriptos")
    void testCerrarProgramaActivo() {
        when(authentication.getName()).thenReturn("admin@minera.com");
        when(userRepository.findByUsername("admin@minera.com")).thenReturn(Optional.of(companyUser));

        Programa p = Programa.builder()
                .idPrograma(50L)
                .nombrePrograma("Programa a Cerrar")
                .estadoPrograma(estadoActivo)
                .programaCapacitaciones(new ArrayList<>())
                .programaExamenes(new ArrayList<>())
                .coordinadorProgramas(new ArrayList<>())
                .capacitadoProgramas(new ArrayList<>())
                .build();

        when(programaRepository.findById(50L)).thenReturn(Optional.of(p));
        when(estadoProgramaRepository.findByCodigoEstadoPrograma("CERRADO")).thenReturn(Optional.of(estadoCerrado));
        when(programaRepository.save(any(Programa.class))).thenAnswer(inv -> inv.getArgument(0));

        CapacitadoPrograma cp1 = CapacitadoPrograma.builder()
                .idCapacitadoPrograma(1L)
                .programa(p)
                .build();
        when(capacitadoProgramaRepository.findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(50L))
                .thenReturn(List.of(cp1));

        ProgramaResponseDTO response = programaService.cerrarPrograma(50L, authentication);

        assertNotNull(response);
        assertEquals("cerrado", response.getEstado());
        assertNotNull(p.getFechaCierrePrograma());
        assertNotNull(cp1.getFechaFinCapacitadoP());
        verify(capacitadoProgramaRepository).save(cp1);
    }

    @Test
    @DisplayName("Cerrar programa en estado BORRADOR lanza IllegalStateException")
    void testCerrarProgramaBorradorLanzaExcepcion() {
        when(authentication.getName()).thenReturn("admin@minera.com");
        when(userRepository.findByUsername("admin@minera.com")).thenReturn(Optional.of(companyUser));

        Programa p = Programa.builder()
                .idPrograma(50L)
                .nombrePrograma("Programa Borrador")
                .estadoPrograma(estadoBorrador)
                .build();

        when(programaRepository.findById(50L)).thenReturn(Optional.of(p));

        assertThrows(IllegalStateException.class, () ->
                programaService.cerrarPrograma(50L, authentication)
        );
    }

    @Test
    @DisplayName("Clonar programa crea nuevo borrador con sufijo (Copia)")
    void testClonarPrograma() {
        when(authentication.getName()).thenReturn("admin@minera.com");
        when(userRepository.findByUsername("admin@minera.com")).thenReturn(Optional.of(companyUser));

        Capacitacion cap = Capacitacion.builder().idCapacitacion(1L).nombreCapacitacion("Simulación VR Minera").build();
        ProgramaCapacitacion pc = ProgramaCapacitacion.builder()
                .idProgramaCapacitacion(10L)
                .capacitacion(cap)
                .ordenPC(1)
                .ponderacionCapacitacion(100.0f)
                .objetivosCapacitacionPrograma(new ArrayList<>())
                .build();

        Programa origen = Programa.builder()
                .idPrograma(30L)
                .nombrePrograma("Programa Original")
                .descripcionPrograma("Descripción")
                .estadoPrograma(estadoActivo)
                .empresa(testEmpresa)
                .programaCapacitaciones(List.of(pc))
                .programaExamenes(new ArrayList<>())
                .coordinadorProgramas(new ArrayList<>())
                .build();

        when(programaRepository.findById(30L)).thenReturn(Optional.of(origen));
        when(programaRepository.findByNombreProgramaIgnoreCaseAndFechaBajaProgramaIsNull("Programa Original (Copia)"))
                .thenReturn(Optional.empty());
        when(estadoProgramaRepository.findByCodigoEstadoPrograma("BORRADOR")).thenReturn(Optional.of(estadoBorrador));
        when(programaRepository.save(any(Programa.class))).thenAnswer(inv -> {
            Programa p = inv.getArgument(0);
            p.setIdPrograma(31L);
            return p;
        });

        ProgramaResponseDTO clon = programaService.clonarPrograma(30L, authentication);

        assertNotNull(clon);
        assertEquals("Programa Original (Copia)", clon.getNombrePrograma());
        assertEquals("borrador", clon.getEstado());
        verify(programaCapacitacionRepository).save(any(ProgramaCapacitacion.class));
    }

    @Test
    @DisplayName("Listar programas para Coordinador consulta solo sus programas asignados o creados")
    void testListarProgramasCoordinador() {
        when(authentication.getName()).thenReturn("coord@minera.com");
        when(userRepository.findByUsername("coord@minera.com")).thenReturn(Optional.of(coordinatorUser));

        Programa p = Programa.builder()
                .idPrograma(1L)
                .nombrePrograma("Programa Asignado")
                .estadoPrograma(estadoActivo)
                .programaCapacitaciones(new ArrayList<>())
                .programaExamenes(new ArrayList<>())
                .coordinadorProgramas(new ArrayList<>())
                .build();

        Page<Programa> page = new PageImpl<>(List.of(p));
        Pageable pageable = PageRequest.of(0, 10);

        when(programaRepository.findProgramasCoordinator(eq(20L), eq(1L), isNull(), isNull(), eq(pageable)))
                .thenReturn(page);
        when(capacitadoProgramaRepository.countByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(1L)).thenReturn(5L);
        when(capacitadoProgramaRepository.countByProgramaIdProgramaAndEstadoCapacitadoProgramaCodigoEstadoCPAndFechaBajaCapacitadoPIsNull(1L, "COMPLETADO")).thenReturn(4L);

        Page<ProgramaCardResponseDTO> result = programaService.listarProgramas("todos", null, pageable, authentication);

        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        ProgramaCardResponseDTO card = result.getContent().get(0);
        assertEquals("Programa Asignado", card.getName());
        assertEquals(5, card.getEnrolled());
        assertEquals(80, card.getCompletion());
        verify(programaRepository).findProgramasCoordinator(eq(20L), eq(1L), isNull(), isNull(), eq(pageable));
    }
}
