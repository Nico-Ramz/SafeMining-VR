package org.example.dto;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmpleadoProgresoDTO {
    private Long idEmpleado;
    private String nombreCompleto;
    private String email;
    private String estado; // "En progreso" | "Completado" | "Sin comenzar" | "Fallado"
    private Integer porcentajeProgreso;
    private Integer sesionesVREjecutadas;
    private Integer examenesRespondidos;
    private String ultimaActividad;
    private Boolean certificadoDisponible;
    private Boolean asignacionActiva;

    @Builder.Default
    private List<EmpleadoProgresoItemDTO> items = new ArrayList<>();
}
