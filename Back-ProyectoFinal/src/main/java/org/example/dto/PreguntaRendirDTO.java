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
public class PreguntaRendirDTO {
    private Long idPregunta;
    private String enunciadoPregunta;
    private String categoria;
    private Integer orden;
    private Float ponderacion;
    private List<OpcionRendirDTO> opciones;
}
