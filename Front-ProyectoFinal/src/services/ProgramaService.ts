import { apiService } from './ApiService';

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
  canEdit: boolean;
  canAssign: boolean;
  canClose: boolean;
  canClone: boolean;
  canViewProgress: boolean;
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
  items: EmpleadoProgresoItemDTO[];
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

  getCatalogoContenidos: async (): Promise<CatalogoContenidoResponseDTO> => {
    return apiService.get<CatalogoContenidoResponseDTO>('/programas/catalogo-contenidos');
  },
};
