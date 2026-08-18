package org.example.security.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignEndpointsToPermisoRequest {

    @NotNull(message = "El ID del permiso es obligatorio")
    private Long permisoId;

    @NotEmpty(message = "Debe proporcionar al menos un ID de endpoint")
    private List<Long> endpointIds;
}
