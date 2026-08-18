package org.example.security.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PermisoEndpointResponseDTO {

    private Long id;
    private Long permisoId;
    private String modulo;
    private Long endpointId;
    private String metodo;
    private String path;
    private LocalDateTime fechaAsignacion;
    private LocalDateTime fechaBaja;
    private String asignadoPorUsername;
    private String revocadoPorUsername;
}
