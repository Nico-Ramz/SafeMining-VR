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
public class SysAdminDashboardDTO {
    // KPI Cards
    private Long empresasActivas;
    private Long sesionesVRTotales;
    private Long usuariosActivos;
    private Long programasEnProgreso;
    private Double tasaAprobacionGlobal;
    private Long totalExamenesRendidos;

    // Tendencias
    private TrendDTO tendenciaEmpresas;
    private TrendDTO tendenciaSesiones;
    private TrendDTO tendenciaUsuarios;
    private TrendDTO tendenciaProgramas;

    // Gráficos y Tablas
    private List<TimelineDataDTO> ejecucionesPorFecha;
    private List<CompanySessionDataDTO> sesionesPorEmpresa;
    private List<TopSimulationDTO> topSimulaciones;
    private List<StatusDistributionDTO> distribucionProgramas;
    private List<RecentActivityDTO> actividadReciente;
}
