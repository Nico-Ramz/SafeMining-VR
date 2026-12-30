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
public class AssignPermisosToRoleRequest {

    @NotNull(message = "El ID del rol es obligatorio")
    private Long roleId;

    @NotEmpty(message = "Debe proporcionar al menos un ID de permiso")
    private List<Long> permisoIds;
}
