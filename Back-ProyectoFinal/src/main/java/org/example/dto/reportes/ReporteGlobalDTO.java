package org.example.dto.reportes;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReporteGlobalDTO {
    private Integer totalEmpresasActivas;
    private Integer totalEmpleadosRegistrados;
    private Integer totalProgramasActivos;
    private Integer totalSimulacionesEjecutadas;
    private Integer totalExamenesRendidos;
    private Double tasaAprobacionVR;
    private Double tasaAprobacionExamenes;

    @Builder.Default
    private List<EmpresaResumenReporteDTO> empresasDesglose = new ArrayList<>();

    @Builder.Default
    private List<SimulacionUsoReporteDTO> simulacionesDesglose = new ArrayList<>();
}
