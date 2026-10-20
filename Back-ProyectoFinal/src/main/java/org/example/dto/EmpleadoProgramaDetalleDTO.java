package org.example.dto;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class EmpleadoProgramaDetalleDTO {
    private Long id;
    private String name;
    private String description;
    private String status;
    private Integer progress;
    private Integer overallProgress;
    private String coordinator;
    private String deadline;
    private Long daysLeft;
    private String startDate;
    private String endDate;
    private Boolean noIniciadoPorFecha;
    private Boolean finalizadoPorFecha;
    private Boolean isClosed;
    private Boolean programaCerrado;
    private Boolean certificateAvailable;
    private Float finalScore;
    private Float examScore;
    private Float simulationScore;
    private Boolean rendicionSecuencial;
    private Boolean permitirReintentarAprobados;
    
    @Builder.Default
    private List<EmpleadoItemDetalleDTO> content = new ArrayList<>();

    @Builder.Default
    private List<EmpleadoItemDetalleDTO> items = new ArrayList<>();
}
