package org.example.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class EmpleadoItemDetalleDTO {
    private Long id;
    private Long itemId;
    private String type; // "simulation" | "exam"
    private String name;
    private Integer order;
    private Boolean isMandatory;
    private String status; // "aprobado" | "en progreso" | "pendiente" | "bloqueado" | "agotado"
    private Integer attempts;
    private Integer maxAttempts;
    private Float bestScore;
    private Boolean locked;
    private String lockReason;
    private String lastAttemptDate;

    public boolean isMandatory() {
        return Boolean.TRUE.equals(isMandatory);
    }
}
