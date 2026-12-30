import { apiService } from './ApiService';
import type { IExamenListItem, IExamenCreateRequest } from '../types';
import type {
  ExamenRendirResponseDTO,
  ExamenEntregaRequestDTO,
  ExamenResultadoResponseDTO
} from '../types/examenRendicion.types';

export const ExamenService = {
  // ==========================================
  // GESTIÓN DE EXÁMENES (CRUD / COORDINADOR)
  // ==========================================

  getAll: async (): Promise<IExamenListItem[]> => {
    return apiService.get<IExamenListItem[]>('/examenes');
  },

  getById: async (id: number | string): Promise<IExamenListItem> => {
    return apiService.get<IExamenListItem>(`/examenes/${id}`);
  },

  create: async (data: IExamenCreateRequest): Promise<IExamenListItem> => {
    return apiService.post<IExamenListItem>('/examenes', data);
  },

  update: async (id: number | string, data: IExamenCreateRequest): Promise<IExamenListItem> => {
    return apiService.put<IExamenListItem>(`/examenes/${id}`, data);
  },

  delete: async (id: number | string): Promise<IExamenListItem> => {
    return apiService.delete<IExamenListItem>(`/examenes/${id}`);
  },

  duplicar: async (id: number | string): Promise<IExamenListItem> => {
    return apiService.post<IExamenListItem>(`/examenes/${id}/duplicar`);
  },

  desactivar: async (id: number | string): Promise<IExamenListItem> => {
    return apiService.post<IExamenListItem>(`/examenes/${id}/desactivar`);
  },

  activar: async (id: number | string): Promise<IExamenListItem> => {
    return apiService.post<IExamenListItem>(`/examenes/${id}/activar`);
  },


  // ==========================================
  // RENDICIÓN DE EXAMEN (ALUMNO / CAPACITADO)
  // ==========================================

  iniciarIntento: async (
    idExamen: number | string,
    idProgramaExamen?: number | string
  ): Promise<ExamenRendirResponseDTO> => {
    const url = idProgramaExamen
      ? `/examenes/${idExamen}/iniciar-intento?programaExamenId=${idProgramaExamen}`
      : `/examenes/${idExamen}/iniciar-intento`;
    return apiService.post<ExamenRendirResponseDTO>(url);
  },

  finalizarIntento: async (
    idExamen: number | string,
    payload: ExamenEntregaRequestDTO
  ): Promise<ExamenResultadoResponseDTO> => {
    return apiService.post<ExamenResultadoResponseDTO>(`/examenes/${idExamen}/finalizar-intento`, payload);
  },

  obtenerResultado: async (
    idExamen: number | string,
    idIntento: number | string
  ): Promise<ExamenResultadoResponseDTO> => {
    return apiService.get<ExamenResultadoResponseDTO>(`/examenes/${idExamen}/resultados/${idIntento}`);
  },

  obtenerUltimoResultado: async (
    idExamen: number | string,
    idProgramaExamen?: number | string
  ): Promise<ExamenResultadoResponseDTO> => {
    const url = idProgramaExamen
      ? `/examenes/${idExamen}/ultimo-resultado?programaExamenId=${idProgramaExamen}`
      : `/examenes/${idExamen}/ultimo-resultado`;
    return apiService.get<ExamenResultadoResponseDTO>(url);
  },
};
