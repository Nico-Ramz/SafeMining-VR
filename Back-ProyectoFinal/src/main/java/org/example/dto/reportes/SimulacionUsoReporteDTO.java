package org.example.dto.reportes;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SimulacionUsoReporteDTO {
    private Long idCapacitacion;
    private String nombre;
    private String dificultad;
    private Integer totalEjecuciones;
    private Double tasaAprobacion;
}
