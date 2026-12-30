package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmpleadoAsignacionDTO {
    private Long idEmpleado;
    private String nombre;
    private String apellido;
    private String nombreCompleto;
    private String email;
    private String rol;
    private boolean yaAsignado;
}
