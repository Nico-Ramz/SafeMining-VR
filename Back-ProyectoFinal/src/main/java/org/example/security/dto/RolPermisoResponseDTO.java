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
public class RolPermisoResponseDTO {

    private Long id;
    private Long roleId;
    private String roleName;
    private Long permisoId;
    private String permisoModulo;
    private LocalDateTime fechaAltaRolPermiso;
    private LocalDateTime fechaBajaRolPermiso;
}
