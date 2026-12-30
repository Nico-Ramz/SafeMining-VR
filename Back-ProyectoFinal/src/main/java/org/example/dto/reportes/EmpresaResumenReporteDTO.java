package org.example.dto.reportes;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmpresaResumenReporteDTO {
    private Long empresaId;
    private String razonSocial;
    private Integer totalEmpleados;
    private Integer totalProgramas;
    private Integer ejecucionesVR;
    private Double promedioNota;
}
