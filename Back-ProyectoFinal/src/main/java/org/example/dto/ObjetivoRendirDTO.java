package org.example.dto;

import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ObjetivoRendirDTO {
    private Long idObjetivoCapacitacion;
    private String codObjCapacitacion;
    private String enunciadoOC;
    private String descripcionOC;
    private Float peso;
    private Float umbralObjetivo;
    private Boolean esObligatorio;
}
