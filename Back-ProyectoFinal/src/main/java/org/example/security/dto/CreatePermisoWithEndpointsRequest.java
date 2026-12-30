package org.example.security.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreatePermisoWithEndpointsRequest {

    @NotBlank(message = "El nombre del módulo o permiso es obligatorio")
    private String modulo;

    private Boolean adminOnly;
    private List<Long> endpointIds;
    private List<Long> frontendPathIds;
}
