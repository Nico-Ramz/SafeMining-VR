package org.example.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmpleadoProgramaResumenDTO {
    private Long id;
    private String name;
    private String description;
    private String status; // "en progreso" | "no iniciado" | "completado" | "reprobado"
    private Integer progress; // 0 to 100
    private String deadline;
    private Long daysLeft;
    private String date; // "YYYY-MM-DD"
    private String startDate;
    private String endDate;
    private Boolean noIniciadoPorFecha;
    private Boolean finalizadoPorFecha;
    private Boolean isClosed;
    private Boolean alertaDias; // true if <= 7 days
    private Boolean alertaUrgente; // true if <= 3 days
    private Boolean isArchived;
}
