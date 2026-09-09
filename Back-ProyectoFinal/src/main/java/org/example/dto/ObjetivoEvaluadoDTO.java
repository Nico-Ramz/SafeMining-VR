package org.example.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ObjetivoEvaluadoDTO {
    private Long idObjetivoCapacitacion;
    private String codObjCapacitacion;
    private String enunciadoOC;
    private Float peso;
    private Float puntaje;
    private Float umbralObjetivo;
    private Boolean aprobado;
    private Boolean esObligatorio;
    private String observaciones;
}
