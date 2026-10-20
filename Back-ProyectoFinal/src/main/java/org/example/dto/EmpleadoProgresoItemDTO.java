package org.example.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmpleadoProgresoItemDTO {
    private String nombreItem;
    private String tipo; // "VR Sim" | "Exam"
    private String resultado; // "Aprobado" | "Desaprobado" | "Pendiente" | "Bloqueado"
    private Integer intentosUtilizados;
    private Integer intentosMaximos;
    private Float mejorNota;
    private String fechaCompletado;
    private Long itemId;
    private Long programaExamenId;
    private Long programaCapacitacionId;
    private Boolean revisionHabilitada;
    private String politicaRevision;
}
