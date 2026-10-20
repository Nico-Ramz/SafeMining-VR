package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamenRendirResponseDTO {
    private Long idIntento;
    private Long idExamen;
    private String nombreExamen;
    private String descripcionExamen;
    private Integer tiempoLimiteExamen;
    private Integer numeroIntento;
    private Integer maxIntentos;
    private Float notaMinima;
    private LocalDateTime fechaInicio;
    private Boolean preguntasSecuenciales;
    private List<PreguntaRendirDTO> preguntas;
}
