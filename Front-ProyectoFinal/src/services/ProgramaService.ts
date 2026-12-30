import { apiService } from './ApiService';
import type { ExamenResultadoResponseDTO } from '../types/examenRendicion.types';
import type { SimulacionResultadoResponseDTO } from './SimulacionEjecucionService';

export interface ProgramaCardResponseDTO {
  id: number;
  name: string;
  status: 'borrador' | 'activo' | 'completado' | 'cerrado' | string;
  created: string;
  coordinator: string;
  simulations: number;
  exams: number;
  enrolled: number;
  completion: number;
  startDate?: string;
  endDate?: string;
  hasAttempts?: boolean;
  canEdit: boolean;
  canAssign: boolean;
  canClose: boolean;
  canClone: boolean;
  canViewProgress: boolean;
  canDelete?: boolean;
  isExpired?: boolean;
  canArchive?: boolean;
  canUnarchive?: boolean;
  canExtend?: boolean;
  rawStartDate?: string;
  rawEndDate?: string;
}



export interface ObjetivoReconfiguradoDTO {
  idObjetivo?: number;
  objetivoId?: number;
  id?: number;
  nombre?: string;
  peso?: number;
  pesoObjetivoPrograma?: number;
  umbralObjetivoPrograma?: number;
  esObligatorio?: boolean;
}

export interface ProgramaItemContenidoDTO {
  id: number;
  tipo: 'simulation' | 'exam';
  nombre: string;
  orden: number;
  maxIntentos: number;
  notaMinima?: number | null;
  ponderacion: number;
  esObligatorio: boolean;
  objetivos?: ObjetivoReconfiguradoDTO[];
  politicaRevision?: string;
  preguntasSecuenciales?: boolean;
}

export interface ProgramaCreateRequestDTO {
  nombrePrograma: string;
  descripcionPrograma?: string;
  fechaInicioPrograma: string;
  fechaFinEstimadaPrograma?: string;
  itemsContenido: ProgramaItemContenidoDTO[];
  coordinadorIds: number[];
  asignarTodos: boolean;
  notificarAlAsignar: boolean;
  rendicionSecuencial?: boolean;
  permitirReintentarAprobados?: boolean;
  politicaRevision?: string;
  activar?: boolean;
}

export interface ProgramaUpdateRequestDTO {
  nombrePrograma: string;
  descripcionPrograma?: string;
  fechaInicioPrograma: string;
  fechaFinEstimadaPrograma?: string;
  itemsContenido: ProgramaItemContenidoDTO[];
  coordinadorIds: number[];
  asignarTodos: boolean;
  notificarAlAsignar: boolean;
  rendicionSecuencial?: boolean;
  permitirReintentarAprobados?: boolean;
  politicaRevision?: string;
  activar?: boolean;
}

export interface ProgramaResponseDTO {
  idPrograma: number;
  nombrePrograma: string;
  descripcionPrograma?: string;
  fechaInicioPrograma: string;
  fechaFinEstimadaPrograma?: string;
  fechaAltaPrograma?: string;
  fechaModPrograma?: string;
  fechaBajaPrograma?: string;
  fechaCierrePrograma?: string;
  estado: string;
  codigoEstadoPrograma: string;
  idEmpresa?: number;
  nombreEmpresa?: string;
  creadoPorUsername?: string;
  asignarTodos: boolean;
  notificarAlAsignar: boolean;
  rendicionSecuencial?: boolean;
  permitirReintentarAprobados?: boolean;
  politicaRevision?: string;
  hasAttempts?: boolean;
  canEdit?: boolean;
  coordinadorIds: number[];
  coordinadorNombres: string[];
  itemsContenido: ProgramaItemContenidoDTO[];
}

export interface ObjCatalogoItem {
  id: number;
  name: string;
  weight: number;
  isMandatory: boolean;
}

export interface SimCatalogoItem {
  id: number;
  name: string;
  category: string;
  duration: string;
  objectives: ObjCatalogoItem[];
}

export interface ExamCatalogoItem {
  id: number;
  name: string;
  category?: string;
  questions: number;
}

export interface CatalogoContenidoResponseDTO {
  simulations: SimCatalogoItem[];
  exams: ExamCatalogoItem[];
}

export interface CoordinadorDisponibleDTO {
  id: number;
  nombre: string;
  apellido: string;
  email: string;
  username: string;
}

export interface EmpleadoProgresoItemDTO {
  nombreItem: string;
  tipo: string;
  resultado: string;
  intentosUtilizados: number;
  intentosMaximos: number;
  mejorNota?: number;
  fechaCompletado?: string;
  itemId?: number;
  programaExamenId?: number;
  programaCapacitacionId?: number;
  revisionHabilitada?: boolean;
  politicaRevision?: string;
}

export interface EmpleadoProgresoDTO {
  idEmpleado: number;
  nombreCompleto: string;
  email: string;
  estado: string;
  porcentajeProgreso: number;
  sesionesVREjecutadas: number;
  examenesRespondidos: number;
  ultimaActividad: string;
  certificadoDisponible: boolean;
  asignacionActiva?: boolean;
  items: EmpleadoProgresoItemDTO[];
}

export interface EmpleadoAsignacionDTO {
  idEmpleado: number;
  nombre: string;
  apellido: string;
  nombreCompleto: string;
  email: string;
  rol: string;
  yaAsignado: boolean;
}

export interface EmpleadoProgramaResumenDTO {
  id: number;
  name: string;
  description?: string;
  status: string;
  progress: number;
  deadline: string;
  daysLeft?: number | null;
  date: string;
  startDate?: string;
  endDate?: string;
  noIniciadoPorFecha?: boolean;
  finalizadoPorFecha?: boolean;
  isClosed?: boolean;
  isArchived?: boolean;
  programaCerrado?: boolean;
  alertaDias?: boolean;
  alertaUrgente?: boolean;
}

export interface EmpleadoDashboardDTO {
  programasCompletados: number;
  simulacionesPendientes: number;
  certificadosObtenidos: number;
  programas: EmpleadoProgramaResumenDTO[];
}

export interface EmpleadoItemDetalleDTO {
  id: number;
  itemId: number;
  tipo?: string;
  type: 'simulation' | 'exam';
  name: string;
  order: number;
  isMandatory: boolean;
  status: 'aprobado' | 'en progreso' | 'pendiente' | 'bloqueado' | 'agotado' | string;
  attempts: number;
  maxAttempts: number;
  bestScore?: number | null;
  locked: boolean;
  lockReason?: string;
  lastAttemptDate?: string | null;
}

export interface AsignacionProgramaResponseDTO {
  mensaje: string;
  totalAsignados?: number;
  asignadosCount?: number;
  omitidosCount?: number;
  empleadosAsignados?: any[];
  empleadosAsignadosIds?: number[];
  empleadosOmitidosIds?: number[];
  yaAsignadosOmitidos?: number;
}

export interface EmpleadoProgresoDetalleDTO {
  id: number;
  name: string;
  description?: string;
  status: string;
  startDate: string;
  endDate: string;
  noIniciadoPorFecha?: boolean;
  finalizadoPorFecha?: boolean;
  isClosed?: boolean;
  programaCerrado?: boolean;
  coordinator: string;
  overallProgress: number;
  progress?: number;
  deadline?: string;
  certificateAvailable: boolean;
  content: EmpleadoItemDetalleDTO[];
  items?: EmpleadoItemDetalleDTO[];
}

export interface EmpleadoCertificadoDTO {
  idCapacitadoPrograma: number;
  idPrograma: number;
  idCapacitado: number;
  nombrePrograma: string;
  nombreEmpresa: string;
  fechaFinalizacion: string;
  puntuacionFinal: number;
  nombreCoordinador: string;
  codigoValidacion?: string;
  hashSha256?: string;
}

export interface EmpleadoProgramaDetalleDTO {
  id: number;
  name: string;
  description?: string;
  status: string;
  startDate: string;
  endDate: string;
  noIniciadoPorFecha?: boolean;
  finalizadoPorFecha?: boolean;
  isClosed?: boolean;
  programaCerrado?: boolean;
  coordinator: string;
  overallProgress: number;
  progress?: number;
  deadline?: string;
  certificateAvailable: boolean;
  rendicionSecuencial?: boolean;
  permitirReintentarAprobados?: boolean;
  content: EmpleadoItemDetalleDTO[];
  items?: EmpleadoItemDetalleDTO[];
}

export const ProgramaService = {
  getAll: async (estado?: string, search?: string): Promise<ProgramaCardResponseDTO[]> => {
    const params = new URLSearchParams();
    if (estado && estado !== 'todos') {
      params.append('statusFilter', estado);
      params.append('estado', estado);
    }
    if (search && search.trim() !== '') {
      params.append('search', search.trim());
    }
    params.append('size', '100');
    const queryString = params.toString() ? `?${params.toString()}` : '';
    const res = await apiService.get<any>(`/programas${queryString}`);
    if (res && Array.isArray(res.content)) {
      return res.content;
    }
    if (Array.isArray(res)) {
      return res;
    }
    return [];
  },

  getById: async (id: number | string): Promise<ProgramaResponseDTO> => {
    return apiService.get<ProgramaResponseDTO>(`/programas/${id}`);
  },

  create: async (data: ProgramaCreateRequestDTO, activar = false): Promise<ProgramaResponseDTO> => {
    return apiService.post<ProgramaResponseDTO>(`/programas?activar=${activar}`, data);
  },

  update: async (id: number | string, data: ProgramaUpdateRequestDTO, activar = false): Promise<ProgramaResponseDTO> => {
    return apiService.put<ProgramaResponseDTO>(`/programas/${id}?activar=${activar}`, data);
  },

  activar: async (id: number | string): Promise<ProgramaResponseDTO> => {
    return apiService.patch<ProgramaResponseDTO>(`/programas/${id}/activar`);
  },

  cerrar: async (id: number | string): Promise<ProgramaResponseDTO> => {
    return apiService.patch<ProgramaResponseDTO>(`/programas/${id}/cerrar`);
  },

  archivar: async (id: number | string): Promise<ProgramaResponseDTO> => {
    return apiService.patch<ProgramaResponseDTO>(`/programas/${id}/archivar`);
  },

  desarchivar: async (id: number | string): Promise<ProgramaResponseDTO> => {
    return apiService.patch<ProgramaResponseDTO>(`/programas/${id}/desarchivar`);
  },

  extenderPlazo: async (id: number | string, data: { fechaInicioPrograma?: string; fechaFinEstimadaPrograma: string }): Promise<ProgramaResponseDTO> => {
    return apiService.patch<ProgramaResponseDTO>(`/programas/${id}/extender-plazo`, data);
  },

  delete: async (id: number | string): Promise<void> => {
    return apiService.delete<void>(`/programas/${id}`);
  },

  clonar: async (id: number | string): Promise<ProgramaResponseDTO> => {
    return apiService.post<ProgramaResponseDTO>(`/programas/${id}/clonar`);
  },

  getProgreso: async (id: number | string): Promise<EmpleadoProgresoDTO[]> => {
    return apiService.get<EmpleadoProgresoDTO[]>(`/programas/${id}/progreso`);
  },

  getCoordinadoresDisponibles: async (): Promise<CoordinadorDisponibleDTO[]> => {
    return apiService.get<CoordinadorDisponibleDTO[]>('/programas/coordinadores-disponibles');
  },

  cambiarCoordinador: async (id: number | string, coordinadorIds: number[] | number): Promise<ProgramaResponseDTO> => {
    const payload = Array.isArray(coordinadorIds)
      ? { coordinadorIds }
      : { coordinadorId: coordinadorIds, coordinadorIds: [coordinadorIds] };
    return apiService.put<ProgramaResponseDTO>(`/programas/${id}/coordinadores`, payload);
  },

  getCatalogoContenidos: async (): Promise<CatalogoContenidoResponseDTO> => {
    return apiService.get<CatalogoContenidoResponseDTO>('/programas/catalogo-contenidos');
  },

  getEmpleadosParaAsignacion: async (id: number | string): Promise<EmpleadoAsignacionDTO[]> => {
    return apiService.get<EmpleadoAsignacionDTO[]>(`/programas/${id}/empleados-asignacion`);
  },

  asignarEmpleados: async (id: number | string, empleadoIds: number[]): Promise<AsignacionProgramaResponseDTO> => {
    return apiService.post<AsignacionProgramaResponseDTO>(`/programas/${id}/asignar`, { empleadoIds });
  },

  asignarEmpleadosMasivo: async (id: number | string): Promise<AsignacionProgramaResponseDTO> => {
    return apiService.post<AsignacionProgramaResponseDTO>(`/programas/${id}/asignar-masivo`);
  },

  revocarAsignacion: async (id: number | string, capacitadoId: number | string): Promise<AsignacionProgramaResponseDTO> => {
    return apiService.post<AsignacionProgramaResponseDTO>(`/programas/${id}/capacitados/${capacitadoId}/revocar`);
  },

  descargarCertificado: async (id: number | string, capacitadoId?: number | string): Promise<Blob> => {
    if (!capacitadoId || capacitadoId === 'me') {
      return apiService.getBlob(`/programas/${id}/mi-certificado`);
    }
    return apiService.getBlob(`/programas/${id}/capacitados/${capacitadoId}/certificado`);
  },

  getMiDashboard: async (): Promise<EmpleadoDashboardDTO> => {
    return apiService.get<EmpleadoDashboardDTO>('/programas/mi-dashboard');
  },

  getMiProgramaDetalle: async (id: number | string): Promise<EmpleadoProgramaDetalleDTO> => {
    return apiService.get<EmpleadoProgramaDetalleDTO>(`/programas/mis-programas/${id}`);
  },

  habilitarIntentosAdicionales: async (
    id: number | string,
    capacitadoId: number | string,
    options?: {
      idExamen?: number | string;
      idCapacitacion?: number | string;
      programaExamenId?: number | string;
      programaCapacitacionId?: number | string;
    }
  ): Promise<AsignacionProgramaResponseDTO> => {
    const params = new URLSearchParams();
    if (options?.idExamen) params.append('idExamen', String(options.idExamen));
    if (options?.idCapacitacion) params.append('idCapacitacion', String(options.idCapacitacion));
    if (options?.programaExamenId) params.append('programaExamenId', String(options.programaExamenId));
    if (options?.programaCapacitacionId) params.append('programaCapacitacionId', String(options.programaCapacitacionId));
    const query = params.toString() ? `?${params.toString()}` : '';
    return apiService.post<AsignacionProgramaResponseDTO>(
      `/programas/${id}/capacitados/${capacitadoId}/habilitar-intentos${query}`
    );
  },

  getMisCertificados: async (): Promise<EmpleadoCertificadoDTO[]> => {
    return apiService.get<EmpleadoCertificadoDTO[]>('/programas/mis-certificados');
  },

  habilitarRevisionEmpleado: async (
    idPrograma: number | string,
    idCapacitado: number | string,
    habilitar = true,
    idExamen?: number | string
  ): Promise<any> => {
    const params = new URLSearchParams({ habilitar: String(habilitar) });
    if (idExamen) params.append('idExamen', String(idExamen));
    return apiService.put(`/programas/${idPrograma}/empleados/${idCapacitado}/habilitar-revision?${params.toString()}`);
  },

  habilitarRevisionTodos: async (
    idPrograma: number | string,
    habilitar = true,
    idExamen?: number | string
  ): Promise<any> => {
    const params = new URLSearchParams({ habilitar: String(habilitar) });
    if (idExamen) params.append('idExamen', String(idExamen));
    return apiService.put(`/programas/${idPrograma}/habilitar-revision-todos?${params.toString()}`);
  },

  getRevisionMejorIntentoExamen: async (
    idPrograma: number | string,
    idCapacitado: number | string,
    idExamen: number | string
  ): Promise<ExamenResultadoResponseDTO> => {
    return apiService.get<ExamenResultadoResponseDTO>(
      `/programas/${idPrograma}/capacitados/${idCapacitado}/examenes/${idExamen}/mejor-intento`
    );
  },

  getRevisionMejorIntentoSimulacion: async (
    idPrograma: number | string,
    idCapacitado: number | string,
    idCapacitacion: number | string
  ): Promise<SimulacionResultadoResponseDTO> => {
    return apiService.get<SimulacionResultadoResponseDTO>(
      `/programas/${idPrograma}/capacitados/${idCapacitado}/simulaciones/${idCapacitacion}/mejor-intento`
    );
  },

  getRevisionIntentosExamen: async (
    idPrograma: number | string,
    idCapacitado: number | string,
    idExamen: number | string
  ): Promise<ExamenResultadoResponseDTO[]> => {
    return apiService.get<ExamenResultadoResponseDTO[]>(
      `/programas/${idPrograma}/capacitados/${idCapacitado}/examenes/${idExamen}/intentos`
    );
  },

  getRevisionIntentosSimulacion: async (
    idPrograma: number | string,
    idCapacitado: number | string,
    idCapacitacion: number | string
  ): Promise<SimulacionResultadoResponseDTO[]> => {
    return apiService.get<SimulacionResultadoResponseDTO[]>(
      `/programas/${idPrograma}/capacitados/${idCapacitado}/simulaciones/${idCapacitacion}/intentos`
    );
  },
};

