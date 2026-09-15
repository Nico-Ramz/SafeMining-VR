package org.example.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProgramaCardResponseDTO {

    private Long id;
    private String name;
    private String status; // "borrador", "activo", "completado", "cerrado"
    private String created;
    private String coordinator; // Nombres de coordinadores concatenados
    private Integer simulations;
    private Integer exams;
    private Integer enrolled;
    private Integer completion; // 0 - 100
    private String startDate;
    private String endDate;

    // Flags de visibilidad de botones según estado (HU-080 CA1)
    private Boolean hasAttempts;
    private Boolean canEdit;
    private Boolean canAssign;
    private Boolean canClose;
    private Boolean canClone;
    private Boolean canViewProgress;
    private Boolean canDelete;
    private Boolean isExpired;
    private Boolean canArchive;
    private Boolean canUnarchive;
    private Boolean canExtend;
    private Boolean isArchived;
    private String rawStartDate;
    private String rawEndDate;
}



