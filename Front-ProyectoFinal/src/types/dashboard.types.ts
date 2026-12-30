// TypeScript DTOs for SafeMining VR Dashboard (Module I2)

export interface TrendDTO {
  value: string;
  up: boolean;
}

export interface TimelineDataDTO {
  day: string;
  label: string;
  sessions: number;
}

export interface CompanySessionDataDTO {
  company: string;
  sessions: number;
}

export interface TopSimulationDTO {
  rank: number;
  id?: number;
  name: string;
  category: string;
  executions: number;
  approvalRate: number;
  status: string;
}

export interface StatusDistributionDTO {
  name: string;
  value: number;
  color?: string;
}

export interface RecentActivityDTO {
  time: string;
  text: string;
}

export interface ProgramProgressDataDTO {
  id?: number;
  name: string;
  completion: number;
  enrolled?: number;
  completed?: number;
  date?: string;
}

export interface FailureRateDataDTO {
  id?: number;
  name: string;
  rate: number;
}

export interface RecentAssignmentDTO {
  id?: number;
  name: string;
  program: string;
  dateStr?: string;
  date?: string;
  status: string;
}

export interface PendingActionDTO {
  id?: number;
  name: string;
  program: string;
  daysLeft: number;
  reason?: string;
  urgency?: string;
}

export interface CoordinatorProgramItemDTO {
  id?: number;
  name: string;
  status: string;
  completion: number;
  enrolled: number;
  completed?: number;
  date?: string;
  deadline?: string;
}

export interface AttentionNeededDTO {
  id?: number;
  name: string;
  issue: string;
  program: string;
  urgency: 'high' | 'medium' | 'low' | string;
}

export interface DashboardFilterParams {
  startDate?: string;
  endDate?: string;
  empresaId?: number;
}

// Global Dashboard (SysAdmin)
export interface SysAdminDashboardDTO {
  empresasActivas: number;
  sesionesVRTotales: number;
  usuariosActivos: number;
  programasEnProgreso: number;
  tasaAprobacionGlobal: number;
  totalExamenesRendidos?: number;
  tendenciaEmpresas?: TrendDTO;
  tendenciaSesiones?: TrendDTO;
  tendenciaUsuarios?: TrendDTO;
  tendenciaProgramas?: TrendDTO;
  ejecucionesPorFecha: TimelineDataDTO[];
  sesionesPorEmpresa: CompanySessionDataDTO[];
  topSimulaciones: TopSimulationDTO[];
  distribucionProgramas: StatusDistributionDTO[];
  actividadReciente: RecentActivityDTO[];
}

// Company Dashboard (Multi-Tenant Admin Empresa)
export interface CompanyDashboardDTO {
  empresaId?: number;
  empresaNombre?: string;
  usuariosActivos: number;
  programasActivos: number;
  tasaFinalizacion: number;
  certificadosEmitidos: number;
  sesionesVREmpresa: number;
  tasaAprobacionExamenes?: number;
  tendenciaUsuarios?: TrendDTO;
  tendenciaFinalizacion?: TrendDTO;
  tendenciaCertificados?: TrendDTO;
  progresoPorPrograma: ProgramProgressDataDTO[];
  tasasDeFallo: FailureRateDataDTO[];
  asignacionesRecientes: RecentAssignmentDTO[];
  accionesPendientes: PendingActionDTO[];
}

// Coordinator Dashboard (Táctico)
export interface CoordinatorDashboardDTO {
  coordinadorId?: number;
  coordinadorNombre?: string;
  misProgramasActivos: number;
  totalEmpleadosInscriptos: number;
  finalizacionPromedio: number;
  certificadosEmitidos: number;
  tendenciaFinalizacion?: TrendDTO;
  tendenciaCertificados?: TrendDTO;
  misProgramas: CoordinatorProgramItemDTO[];
  atencionRequerida: AttentionNeededDTO[];
  distribucionEmpleados?: StatusDistributionDTO[];
}
