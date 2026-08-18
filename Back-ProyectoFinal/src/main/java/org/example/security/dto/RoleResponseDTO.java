package org.example.security.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleResponseDTO {
    private Long id;
    private String name;
    private String descripcion;
    private LocalDateTime fechaHoraBaja;
    private List<PermisoResponseDTO> permisos;
    private List<FrontendPathDto> frontendPaths;
}