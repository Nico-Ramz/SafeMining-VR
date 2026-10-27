export interface ReporteEmpleadoDTO {
  idEmpleado: number;
  nombreCompleto: string;
  email: string;
  empresaNombre?: string;
  idPrograma: number;
  nombrePrograma: string;
  estadoPrograma: string;
  progresoPorcentaje: number;
  notaFinal?: number;
  notaSimulacion?: number;
  notaExamen?: number;
  simulacionesAprobadas?: number;
  totalSimulaciones?: number;
  examenesAprobados?: number;
  totalExamenes?: number;
  totalIntentos?: number;
  ultimaActividad?: string;
}

export interface ReporteProgramaDTO {
  idPrograma: number;
  nombrePrograma: string;
  empresaNombre?: string;
  estado: string;
  fechaInicio?: string;
  fechaFinEstimada?: string;
  totalInscriptos: number;
  totalCompletados: number;
  totalEnProgreso: number;
  totalNoIniciados: number;
  totalReprobados: number;
  tasaCompletitud: number;
  promedioNotaFinal?: number;
  promedioNotaSimulacion?: number;
  promedioNotaExamen?: number;
  totalModulos?: number;
  coordinadores?: string;
}

export interface EmpresaResumenReporteDTO {
  empresaId: number;
  razonSocial: string;
  totalEmpleados: number;
  totalProgramas: number;
  ejecucionesVR: number;
  promedioNota?: number;
}

export interface SimulacionUsoReporteDTO {
  idCapacitacion: number;
  nombre: string;
  dificultad: string;
  totalEjecuciones: number;
  tasaAprobacion?: number;
}

export interface ReporteGlobalDTO {
  totalEmpresasActivas: number;
  totalEmpleadosRegistrados: number;
  totalProgramasActivos: number;
  totalSimulacionesEjecutadas: number;
  totalExamenesRendidos: number;
  tasaAprobacionVR?: number;
  tasaAprobacionExamenes?: number;
  empresasDesglose: EmpresaResumenReporteDTO[];
  simulacionesDesglose: SimulacionUsoReporteDTO[];
}

export interface ReportesFilterParams {
  fechaInicio?: string;
  fechaFin?: string;
  empresaId?: number;
  categoria?: string;
}

export interface ReporteItemFilterParams {
  search?: string;
  estado?: string;
  fechaInicio?: string;
  fechaFin?: string;
}
