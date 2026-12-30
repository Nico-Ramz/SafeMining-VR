package org.example.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoordinatorDashboardDTO {
    private Long coordinadorId;
    private String coordinadorNombre;

    // KPI Cards
    private Long misProgramasActivos;
    private Long totalEmpleadosInscriptos;
    private Double finalizacionPromedio;
    private Long certificadosEmitidos;

    // Tendencias
    private TrendDTO tendenciaFinalizacion;
    private TrendDTO tendenciaCertificados;

    // Listas y Gráficos
    private List<CoordinatorProgramItemDTO> misProgramas;
    private List<AttentionNeededDTO> atencionRequerida;
    private List<StatusDistributionDTO> distribucionEmpleados;
}
