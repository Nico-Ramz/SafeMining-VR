package org.example.service;

import org.example.dto.OpcionPreguntaDTO;
import org.example.dto.PreguntaRequestDTO;
import org.example.dto.PreguntaResponseDTO;
import org.example.entity.Examen;
import org.example.entity.ExamenPregunta;
import org.example.entity.OpcionPregunta;
import org.example.entity.Pregunta;
import org.example.repository.IntentoExamenCapacitadoRepository;
import org.example.repository.PreguntaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PreguntaServiceTest {

    @Mock
    private PreguntaRepository preguntaRepository;

    @Mock
    private IntentoExamenCapacitadoRepository intentoExamenCapacitadoRepository;

    @InjectMocks
    private PreguntaService preguntaService;

    private Pregunta pregunta;
    private PreguntaRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        OpcionPregunta opc1 = OpcionPregunta.builder()
                .idOpcionPregunta(1L)
                .textoOpcionPregunta("Opción A")
                .esCorrecta(true)
                .ordenOpcionPregunta(1)
                .build();
        OpcionPregunta opc2 = OpcionPregunta.builder()
                .idOpcionPregunta(2L)
                .textoOpcionPregunta("Opción B")
                .esCorrecta(false)
                .ordenOpcionPregunta(2)
                .build();

        pregunta = Pregunta.builder()
                .idPregunta(100L)
                .enunciadoPregunta("¿Cuál es el protocolo de seguridad?")
                .categoria("Seguridad")
                .opciones(new ArrayList<>(List.of(opc1, opc2)))
                .examenPreguntas(new ArrayList<>())
                .build();

        OpcionPreguntaDTO dtoOpt1 = OpcionPreguntaDTO.builder()
                .textoOpcionPregunta("Opción A")
                .esCorrecta(true)
                .ordenOpcionPregunta(1)
                .build();
        OpcionPreguntaDTO dtoOpt2 = OpcionPreguntaDTO.builder()
                .textoOpcionPregunta("Opción B")
                .esCorrecta(false)
                .ordenOpcionPregunta(2)
                .build();

        requestDTO = PreguntaRequestDTO.builder()
                .enunciadoPregunta("¿Cuál es el protocolo de seguridad?")
                .categoria("Seguridad")
                .opciones(new ArrayList<>(List.of(dtoOpt1, dtoOpt2)))
                .build();
    }

    @Test
    @DisplayName("findAllActive retorna lista mapeada a DTO")
    void findAllActive_retornaLista() {
        when(preguntaRepository.findByFechaBajaPreguntaIsNullOrderByEnunciadoPreguntaAsc())
                .thenReturn(List.of(pregunta));
        when(intentoExamenCapacitadoRepository
                .existsByExamenExamenPreguntasPreguntaIdPreguntaAndFechaBajaIECIsNullAndExamenExamenPreguntasFechaBajaExamenPreguntaIsNull(100L))
                .thenReturn(false);

        List<PreguntaResponseDTO> result = preguntaService.findAllActive();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getIdPregunta()).isEqualTo(100L);
        assertThat(result.get(0).getEnunciadoPregunta()).isEqualTo("¿Cuál es el protocolo de seguridad?");
        assertThat(result.get(0).getOpcionesCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("findById retorna DTO cuando existe")
    void findById_existe_retornaDTO() {
        when(preguntaRepository.findById(100L)).thenReturn(Optional.of(pregunta));
        when(intentoExamenCapacitadoRepository
                .existsByExamenExamenPreguntasPreguntaIdPreguntaAndFechaBajaIECIsNullAndExamenExamenPreguntasFechaBajaExamenPreguntaIsNull(100L))
                .thenReturn(false);

        PreguntaResponseDTO result = preguntaService.findById(100L);

        assertThat(result).isNotNull();
        assertThat(result.getIdPregunta()).isEqualTo(100L);
    }

    @Test
    @DisplayName("findById lanza excepción cuando no existe")
    void findById_noExiste_lanzaExcepcion() {
        when(preguntaRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> preguntaService.findById(999L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Pregunta no encontrada");
    }

    @Test
    @DisplayName("createPregunta exitoso cuando datos son válidos")
    void createPregunta_valido_retornaDTO() {
        when(preguntaRepository.save(any(Pregunta.class))).thenAnswer(invocation -> {
            Pregunta p = invocation.getArgument(0);
            p.setIdPregunta(101L);
            return p;
        });

        PreguntaResponseDTO result = preguntaService.createPregunta(requestDTO);

        assertThat(result).isNotNull();
        assertThat(result.getIdPregunta()).isEqualTo(101L);
        assertThat(result.getEnunciadoPregunta()).isEqualTo("¿Cuál es el protocolo de seguridad?");
        assertThat(result.getOpcionesCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("createPregunta lanza excepción con enunciado vacío o nulo")
    void createPregunta_enunciadoInvalido_lanzaExcepcion() {
        requestDTO.setEnunciadoPregunta("   ");

        assertThatThrownBy(() -> preguntaService.createPregunta(requestDTO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("El enunciado de la pregunta es obligatorio");

        requestDTO.setEnunciadoPregunta(null);
        assertThatThrownBy(() -> preguntaService.createPregunta(requestDTO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("createPregunta lanza excepción si tiene menos de 2 o más de 5 opciones")
    void createPregunta_opcionesCantidadInvalida_lanzaExcepcion() {
        requestDTO.setOpciones(List.of(requestDTO.getOpciones().get(0)));

        assertThatThrownBy(() -> preguntaService.createPregunta(requestDTO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("entre 2 y 5 opciones");
    }

    @Test
    @DisplayName("createPregunta lanza excepción si opción tiene texto vacío")
    void createPregunta_opcionTextoVacio_lanzaExcepcion() {
        requestDTO.getOpciones().get(0).setTextoOpcionPregunta(" ");

        assertThatThrownBy(() -> preguntaService.createPregunta(requestDTO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("texto válido");
    }

    @Test
    @DisplayName("createPregunta lanza excepción si no hay o hay múltiples respuestas correctas")
    void createPregunta_respuestasCorrectasInvalidas_lanzaExcepcion() {
        // Ninguna correcta
        requestDTO.getOpciones().forEach(o -> o.setEsCorrecta(false));
        assertThatThrownBy(() -> preguntaService.createPregunta(requestDTO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exactamente UNA opción");

        // Dos correctas
        requestDTO.getOpciones().forEach(o -> o.setEsCorrecta(true));
        assertThatThrownBy(() -> preguntaService.createPregunta(requestDTO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exactamente UNA opción");
    }

    @Test
    @DisplayName("updatePregunta sin intentos actualiza enunciado y opciones")
    void updatePregunta_sinIntentos_actualizaTodo() {
        when(preguntaRepository.findById(100L)).thenReturn(Optional.of(pregunta));
        when(intentoExamenCapacitadoRepository
                .existsByExamenExamenPreguntasPreguntaIdPreguntaAndFechaBajaIECIsNullAndExamenExamenPreguntasFechaBajaExamenPreguntaIsNull(100L))
                .thenReturn(false);
        when(preguntaRepository.save(any(Pregunta.class))).thenReturn(pregunta);

        requestDTO.setEnunciadoPregunta("Nuevo enunciado");
        requestDTO.setCategoria("Nueva categoria");

        PreguntaResponseDTO result = preguntaService.updatePregunta(100L, requestDTO);

        assertThat(result).isNotNull();
        assertThat(pregunta.getEnunciadoPregunta()).isEqualTo("Nuevo enunciado");
        assertThat(pregunta.getCategoria()).isEqualTo("Nueva categoria");
    }

    @Test
    @DisplayName("updatePregunta con intentos previos solo actualiza la categoría")
    void updatePregunta_conIntentos_soloActualizaCategoria() {
        when(preguntaRepository.findById(100L)).thenReturn(Optional.of(pregunta));
        when(intentoExamenCapacitadoRepository
                .existsByExamenExamenPreguntasPreguntaIdPreguntaAndFechaBajaIECIsNullAndExamenExamenPreguntasFechaBajaExamenPreguntaIsNull(100L))
                .thenReturn(true);
        when(preguntaRepository.save(any(Pregunta.class))).thenReturn(pregunta);

        requestDTO.setEnunciadoPregunta("Intento de cambio de enunciado");
        requestDTO.setCategoria("Nueva categoria protegida");

        PreguntaResponseDTO result = preguntaService.updatePregunta(100L, requestDTO);

        assertThat(result).isNotNull();
        // El enunciado original no debe haber cambiado
        assertThat(pregunta.getEnunciadoPregunta()).isEqualTo("¿Cuál es el protocolo de seguridad?");
        assertThat(pregunta.getCategoria()).isEqualTo("Nueva categoria protegida");
    }

    @Test
    @DisplayName("deletePregunta exitoso cuando no está en exámenes activos ni tiene intentos")
    void deletePregunta_valido_marcaFechaBaja() {
        when(preguntaRepository.findById(100L)).thenReturn(Optional.of(pregunta));
        when(intentoExamenCapacitadoRepository
                .existsByExamenExamenPreguntasPreguntaIdPreguntaAndFechaBajaIECIsNullAndExamenExamenPreguntasFechaBajaExamenPreguntaIsNull(100L))
                .thenReturn(false);
        when(preguntaRepository.save(any(Pregunta.class))).thenReturn(pregunta);

        PreguntaResponseDTO result = preguntaService.deletePregunta(100L);

        assertThat(result).isNotNull();
        assertThat(pregunta.getFechaBajaPregunta()).isNotNull();
    }

    @Test
    @DisplayName("deletePregunta lanza excepción si está siendo usada en exámenes activos")
    void deletePregunta_usadaEnExamenes_lanzaExcepcion() {
        Examen examen = Examen.builder().idExamen(1L).fechaBajaExamen(null).build();
        ExamenPregunta ep = ExamenPregunta.builder().idExamenPregunta(10L).examen(examen).pregunta(pregunta).fechaBajaExamenPregunta(null).build();
        pregunta.getExamenPreguntas().add(ep);

        when(preguntaRepository.findById(100L)).thenReturn(Optional.of(pregunta));

        assertThatThrownBy(() -> preguntaService.deletePregunta(100L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("está siendo utilizada en 1 examen(es) activo(s)");
    }

    @Test
    @DisplayName("deletePregunta lanza excepción si tiene intentos previos")
    void deletePregunta_conIntentos_lanzaExcepcion() {
        when(preguntaRepository.findById(100L)).thenReturn(Optional.of(pregunta));
        when(intentoExamenCapacitadoRepository
                .existsByExamenExamenPreguntasPreguntaIdPreguntaAndFechaBajaIECIsNullAndExamenExamenPreguntasFechaBajaExamenPreguntaIsNull(100L))
                .thenReturn(true);

        assertThatThrownBy(() -> preguntaService.deletePregunta(100L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cuenta con intentos de examen registrados");
    }

    @Test
    @DisplayName("mapToDTO con null retorna null")
    void mapToDTO_null_retornaNull() {
        assertThat(preguntaService.mapToDTO(null)).isNull();
    }
}
