package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificacionResponseDTO {
    private Long id;
    private String titulo;
    private String descripcion;
    private LocalDateTime fechaNotificacion;
    private Boolean leida;
    private String link;
    private Long programaId;
    private String programaNombre;
}

