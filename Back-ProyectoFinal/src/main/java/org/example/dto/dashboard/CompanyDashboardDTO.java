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
public class CompanyDashboardDTO {
    private Long empresaId;
    private String empresaNombre;

    // KPI Cards
    private Long usuariosActivos;
    private Long programasActivos;
    private Double tasaFinalizacion;
    private Long certificadosEmitidos;
    private Long sesionesVREmpresa;
    private Double tasaAprobacionExamenes;

    // Tendencias
    private TrendDTO tendenciaUsuarios;
    private TrendDTO tendenciaFinalizacion;
    private TrendDTO tendenciaCertificados;

    // Gráficos y Tablas
    private List<ProgramProgressDataDTO> progresoPorPrograma;
    private List<FailureRateDataDTO> tasasDeFallo;
    private List<RecentAssignmentDTO> asignacionesRecientes;
    private List<PendingActionDTO> accionesPendientes;
}
