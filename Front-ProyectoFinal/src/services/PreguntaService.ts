import { apiService } from './ApiService';
import type { IPreguntaListItem, IPreguntaRequest } from '../types';

export const PreguntaService = {
  getAll: async (): Promise<IPreguntaListItem[]> => {
    return apiService.get<IPreguntaListItem[]>('/preguntas');
  },

  getById: async (id: number | string): Promise<IPreguntaListItem> => {
    return apiService.get<IPreguntaListItem>(`/preguntas/${id}`);
  },

  create: async (data: IPreguntaRequest): Promise<IPreguntaListItem> => {
    return apiService.post<IPreguntaListItem>('/preguntas', data);
  },

  update: async (id: number | string, data: IPreguntaRequest): Promise<IPreguntaListItem> => {
    return apiService.put<IPreguntaListItem>(`/preguntas/${id}`, data);
  },

  delete: async (id: number | string): Promise<IPreguntaListItem> => {
    return apiService.delete<IPreguntaListItem>(`/preguntas/${id}`);
  },
};
