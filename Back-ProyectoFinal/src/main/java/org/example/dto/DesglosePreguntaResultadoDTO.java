package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DesglosePreguntaResultadoDTO {
    private Long idPregunta;
    private String enunciadoPregunta;
    private Long idOpcionSeleccionada;
    private String textoOpcionSeleccionada;
    private Long idOpcionCorrecta;
    private String textoOpcionCorrecta;
    private Boolean esCorrecta;
    private Float ponderacion;
    private Float puntajeObtenido;
    private List<OpcionRendirDTO> opciones;
}
