package org.example.service;

import org.example.dto.EmpleadoCertificadoDTO;
import org.example.entity.*;
import org.example.repository.CapacitadoProgramaRepository;
import org.example.repository.CapacitadoRepository;
import org.example.repository.ProgramaRepository;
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

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CertificadoServiceTest {

    @Mock
    private ProgramaRepository programaRepository;

    @Mock
    private CapacitadoProgramaRepository capacitadoProgramaRepository;

    @Mock
    private CapacitadoRepository capacitadoRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private Authentication authentication;

    @Mock
    private org.example.security.service.GlobalConfigService globalConfigService;

    @InjectMocks
    private CertificadoService certificadoService;

    private AppUser appUser;
    private Empresa empresa;
    private Capacitado capacitado;
    private Programa programa;
    private EstadoCapacitadoPrograma estadoCompletado;
    private EstadoCapacitadoPrograma estadoEnCurso;
    private CapacitadoPrograma capacitadoPrograma;

    @BeforeEach
    void setUp() {
        empresa = Empresa.builder()
                .idEmpresa(1L)
                .razonSocialEmpresa("Minera Andina S.A.")
                .nombreComercial("Minera Andina")
                .build();

        appUser = new AppUser();
        appUser.setId(10L);
        appUser.setUsername("empleado.test");
        appUser.setEmail("empleado@andina.com");
        appUser.setEmpresa(empresa);

        capacitado = Capacitado.builder()
                .idCapacitado(20L)
                .nombreCapacitado("Juan")
                .apellidoCapacitado("Pérez")
                .emailCapacitado("empleado@andina.com")
                .usuario(appUser)
                .empresa(empresa)
                .build();

        Coordinador coordinador = Coordinador.builder()
                .idCoordinador(30L)
                .nombreCoordinador("Lucía")
                .apellidoCoordinador("Méndez")
                .usuario(appUser)
                .build();

        CoordinadorPrograma coordProg = CoordinadorPrograma.builder()
                .idCoordinadorPrograma(40L)
                .coordinador(coordinador)
                .build();

        programa = Programa.builder()
                .idPrograma(100L)
                .nombrePrograma("Seguridad y Rescate Subterráneo")
                .empresa(empresa)
                .coordinadorProgramas(new ArrayList<>(List.of(coordProg)))
                .build();

        estadoCompletado = EstadoCapacitadoPrograma.builder()
                .idEstadoCP(1L)
                .codigoEstadoCP("COMPLETADO")
                .nombreEstadoCP("Completado")
                .build();

        estadoEnCurso = EstadoCapacitadoPrograma.builder()
                .idEstadoCP(2L)
                .codigoEstadoCP("EN_CURSO")
                .nombreEstadoCP("En Curso")
                .build();

        capacitadoPrograma = CapacitadoPrograma.builder()
                .idCapacitadoPrograma(200L)
                .programa(programa)
                .capacitado(capacitado)
                .estadoCapacitadoPrograma(estadoCompletado)
                .fechaFinCapacitadoP(LocalDateTime.of(2026, 9, 10, 15, 30))
                .notaFinalCapacitadoP(95.0f)
                .build();
    }

    @Test
    @DisplayName("obtenerMisCertificados retorna certificados de programas completados")
    void obtenerMisCertificados_conCompletados_retornaLista() {
        when(authentication.getName()).thenReturn("empleado.test");
        when(userRepository.findByUsername("empleado.test")).thenReturn(Optional.of(appUser));
        when(capacitadoRepository.findByUsuario(appUser)).thenReturn(Optional.of(capacitado));
        when(capacitadoProgramaRepository.findByCapacitadoIdCapacitado(20L))
                .thenReturn(List.of(capacitadoPrograma));

        List<EmpleadoCertificadoDTO> result = certificadoService.obtenerMisCertificados(authentication);

        assertThat(result).hasSize(1);
        EmpleadoCertificadoDTO dto = result.get(0);
        assertThat(dto.getIdCapacitadoPrograma()).isEqualTo(200L);
        assertThat(dto.getNombrePrograma()).isEqualTo("Seguridad y Rescate Subterráneo");
        assertThat(dto.getNombreEmpresa()).isEqualTo("Minera Andina S.A.");
        assertThat(dto.getPuntuacionFinal()).isEqualTo(95.0f);
        assertThat(dto.getNombreCoordinador()).contains("Lucía");
    }

    @Test
    @DisplayName("obtenerMisCertificados ignora programas no completados o dados de baja")
    void obtenerMisCertificados_noCompletados_ignora() {
        capacitadoPrograma.setEstadoCapacitadoPrograma(estadoEnCurso);

        when(authentication.getName()).thenReturn("empleado.test");
        when(userRepository.findByUsername("empleado.test")).thenReturn(Optional.of(appUser));
        when(capacitadoRepository.findByUsuario(appUser)).thenReturn(Optional.of(capacitado));
        when(capacitadoProgramaRepository.findByCapacitadoIdCapacitado(20L))
                .thenReturn(List.of(capacitadoPrograma));

        List<EmpleadoCertificadoDTO> result = certificadoService.obtenerMisCertificados(authentication);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("obtenerMisCertificados sin autenticación lanza IllegalStateException")
    void obtenerMisCertificados_sinAutenticacion_lanzaExcepcion() {
        assertThatThrownBy(() -> certificadoService.obtenerMisCertificados(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No hay un usuario autenticado");
    }

    @Test
    @DisplayName("generarCertificadoPDF retorna bytes de PDF válidos para programa completado")
    void generarCertificadoPDF_completado_retornaBytes() {
        when(authentication.getName()).thenReturn("empleado.test");
        when(userRepository.findByUsername("empleado.test")).thenReturn(Optional.of(appUser));
        when(programaRepository.findById(100L)).thenReturn(Optional.of(programa));
        when(capacitadoProgramaRepository.findByProgramaIdProgramaAndCapacitadoIdCapacitado(100L, 20L))
                .thenReturn(Optional.of(capacitadoPrograma));

        byte[] pdfBytes = certificadoService.generarCertificadoPDF(100L, 20L, authentication);

        assertThat(pdfBytes).isNotEmpty();
        String pdfHeader = new String(pdfBytes, 0, Math.min(pdfBytes.length, 8));
        assertThat(pdfHeader).startsWith("%PDF-1.4");
    }

    @Test
    @DisplayName("generarCertificadoPDF lanza IllegalStateException si el programa no está completado")
    void generarCertificadoPDF_noCompletado_lanzaExcepcion() {
        capacitadoPrograma.setEstadoCapacitadoPrograma(estadoEnCurso);

        when(programaRepository.findById(100L)).thenReturn(Optional.of(programa));
        when(capacitadoProgramaRepository.findByProgramaIdProgramaAndCapacitadoIdCapacitado(100L, 20L))
                .thenReturn(Optional.of(capacitadoPrograma));

        assertThatThrownBy(() -> certificadoService.generarCertificadoPDF(100L, 20L, authentication))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("aún no ha completado el programa");
    }

    @Test
    @DisplayName("generarCertificadoPDF lanza IllegalArgumentException si programa no existe")
    void generarCertificadoPDF_programaInexistente_lanzaExcepcion() {
        when(programaRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> certificadoService.generarCertificadoPDF(999L, 20L, authentication))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Programa no encontrado con ID: 999");
    }

    @Test
    @DisplayName("generarCertificadoPDF lanza IllegalArgumentException si capacitado no tiene asignación")
    void generarCertificadoPDF_sinAsignacion_lanzaExcepcion() {
        when(programaRepository.findById(100L)).thenReturn(Optional.of(programa));
        when(capacitadoProgramaRepository.findByProgramaIdProgramaAndCapacitadoIdCapacitado(100L, 999L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> certificadoService.generarCertificadoPDF(100L, 999L, authentication))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no posee asignación en este programa");
    }

    @Test
    @DisplayName("generarMiCertificadoPDF genera PDF para el usuario autenticado")
    void generarMiCertificadoPDF_exitoso() {
        when(authentication.getName()).thenReturn("empleado.test");
        when(userRepository.findByUsername("empleado.test")).thenReturn(Optional.of(appUser));
        when(capacitadoRepository.findByUsuario(appUser)).thenReturn(Optional.of(capacitado));
        when(programaRepository.findById(100L)).thenReturn(Optional.of(programa));
        when(capacitadoProgramaRepository.findByProgramaIdProgramaAndCapacitadoIdCapacitado(100L, 20L))
                .thenReturn(Optional.of(capacitadoPrograma));

        byte[] pdfBytes = certificadoService.generarMiCertificadoPDF(100L, authentication);

        assertThat(pdfBytes).isNotEmpty();
    }

    @Test
    @DisplayName("getCapacitadoParaUsuario crea un nuevo registro si no existe ninguno")
    void getCapacitadoParaUsuario_noExiste_creaNuevo() {
        when(authentication.getName()).thenReturn("empleado.test");
        when(userRepository.findByUsername("empleado.test")).thenReturn(Optional.of(appUser));
        when(capacitadoRepository.findByUsuario(appUser)).thenReturn(Optional.empty());
        when(capacitadoRepository.findByUsuarioId(appUser.getId())).thenReturn(Optional.empty());
        when(capacitadoRepository.findByEmailCapacitado("empleado@andina.com")).thenReturn(Optional.empty());
        when(capacitadoRepository.save(any(Capacitado.class))).thenAnswer(i -> {
            Capacitado c = i.getArgument(0);
            c.setIdCapacitado(55L);
            return c;
        });
        when(capacitadoProgramaRepository.findByCapacitadoIdCapacitado(55L)).thenReturn(List.of());

        List<EmpleadoCertificadoDTO> result = certificadoService.obtenerMisCertificados(authentication);

        assertThat(result).isEmpty();
        verify(capacitadoRepository).save(any(Capacitado.class));
    }
}
