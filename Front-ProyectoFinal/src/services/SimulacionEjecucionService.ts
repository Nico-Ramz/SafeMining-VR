import { apiService } from './ApiService';

export interface ObjetivoRendirDTO {
  idObjetivoCapacitacion: number;
  codObjCapacitacion: string;
  enunciadoOC: string;
  descripcionOC?: string;
  peso: number;
  umbralObjetivo: number;
  esObligatorio: boolean;
}

export interface SimulacionRendirResponseDTO {
  idIntentoCapacitacion: number;
  idCapacitacion: number;
  codCapacitacion: string;
  nombreCapacitacion: string;
  descripcionCapacitacion?: string;
  dificultadCapacitacion?: string;
  tiempoLimiteCapacitacion?: number;
  versionActualCapacitacion?: number;
  versionTexto?: string;
  umbralAprobacion: number;

  idPrograma?: number;
  nombrePrograma?: string;
  idProgramaCapacitacion?: number;

  nroDeIntento: number;
  maxIntentos: number;
  intentosRestantes: number;
  fechaInicio: string;

  objetivos: ObjetivoRendirDTO[];
}

export interface MetricaResultadoDTO {
  idObjetivoCapacitacion: number;
  puntajeObtenido: number;
  completado: boolean;
  observaciones?: string;
}

export interface SimulacionResultadoSubmitDTO {
  idIntentoCapacitacion: number;
  idCapacitacion: number;
  idProgramaCapacitacion?: number;
  duracionSegundos?: number;
  erroresCriticos?: number;
  fechaFin?: string;
  estadoFinalizacion?: 'COMPLETADA' | 'ABANDONADA' | 'ERROR_TECNICO';
  metricas?: MetricaResultadoDTO[];
}

export interface ObjetivoEvaluadoDTO {
  idObjetivoCapacitacion: number;
  codObjCapacitacion: string;
  enunciadoOC: string;
  peso: number;
  puntaje: number;
  umbralObjetivo: number;
  aprobado: boolean;
  esObligatorio: boolean;
  observaciones?: string;
}

export interface SimulacionResultadoResponseDTO {
  idIntentoCapacitacion: number;
  idCapacitacion: number;
  idProgramaCapacitacion?: number;
  nombreCapacitacion: string;
  versionCapacitacion?: string;
  versionActualCapacitacion?: number;
  idPrograma?: number;
  nombrePrograma?: string;

  nroDeIntento: number;
  maxIntentos: number;
  intentosRestantes: number;

  puntajeObtenido: number;
  umbralAprobacion: number;
  estado: string; // "APROBADO", "REPROBADO", "ABANDONADA"
  aprobado: boolean;

  duracionSegundos: number;
  erroresCriticos: number;

  fechaInicio: string;
  fechaFin?: string;

  puedeReintentar: boolean;
  programaCompletado: boolean;

  desgloseObjetivos: ObjetivoEvaluadoDTO[];
}

export interface SimulacionVrNivelesSubmitDTO {
  epp: number;
  limpieza: number;
  loto: number;
  duracion_epp?: number;
  duracion_limpieza?: number;
  duracion_loto?: number;
  duracion_total?: number;
}

export const SimulacionEjecucionService = {
  iniciarIntento: async (
    idCapacitacion: number | string,
    idProgramaCapacitacion?: number | string
  ): Promise<SimulacionRendirResponseDTO> => {
    const params = idProgramaCapacitacion ? `?programaCapacitacionId=${idProgramaCapacitacion}` : '';
    return apiService.post<SimulacionRendirResponseDTO>(`/simulaciones/${idCapacitacion}/iniciar${params}`);
  },

  finalizarIntento: async (
    dto: SimulacionResultadoSubmitDTO
  ): Promise<SimulacionResultadoResponseDTO> => {
    return apiService.post<SimulacionResultadoResponseDTO>('/simulaciones/finalizar', dto);
  },

  registrarResultadoVr: async (
    idVr: string | number,
    dto: SimulacionVrNivelesSubmitDTO
  ): Promise<SimulacionResultadoResponseDTO> => {
    return apiService.post<SimulacionResultadoResponseDTO>(`/result/${idVr}`, dto);
  },

  sincronizarOffline: async (
    list: SimulacionResultadoSubmitDTO[]
  ): Promise<SimulacionResultadoResponseDTO[]> => {
    return apiService.post<SimulacionResultadoResponseDTO[]>('/simulaciones/sincronizar-offline', list);
  },

  obtenerResultadoIntento: async (
    idIntento: number | string
  ): Promise<SimulacionResultadoResponseDTO> => {
    return apiService.get<SimulacionResultadoResponseDTO>(`/simulaciones/intentos/${idIntento}`);
  },

  obtenerUltimoResultado: async (
    idCapacitacion: number | string,
    idProgramaCapacitacion?: number | string
  ): Promise<SimulacionResultadoResponseDTO> => {
    const params = idProgramaCapacitacion ? `?programaCapacitacionId=${idProgramaCapacitacion}` : '';
    return apiService.get<SimulacionResultadoResponseDTO>(`/simulaciones/${idCapacitacion}/ultimo-resultado${params}`);
  }
};
