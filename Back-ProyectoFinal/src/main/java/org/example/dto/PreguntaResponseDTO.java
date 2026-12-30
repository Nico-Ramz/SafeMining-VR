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
public class PreguntaResponseDTO {
    private Long idPregunta;
    private String enunciadoPregunta;
    private String categoria;
    private int opcionesCount;
    private int usedIn;
    private boolean hasAttempts;
    private Boolean esFija;
    private Float ponderacion;
    private List<OpcionPreguntaDTO> opciones;
}
