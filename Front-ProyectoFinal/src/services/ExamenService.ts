import { apiService } from './ApiService';
import type { IExamenListItem, IExamenCreateRequest } from '../types';

export const ExamenService = {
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
};
