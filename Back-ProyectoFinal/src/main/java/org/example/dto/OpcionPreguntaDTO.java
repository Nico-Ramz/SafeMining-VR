package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OpcionPreguntaDTO {
    private Long idOpcionPregunta;
    private String textoOpcionPregunta;
    private Boolean esCorrecta;
    private Integer ordenOpcionPregunta;
}
