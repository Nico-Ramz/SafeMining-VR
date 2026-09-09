package org.example.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetricaResultadoDTO {
    private Long idObjetivoCapacitacion;
    private Float puntajeObtenido;
    private Boolean completado;
    private String observaciones;
}
