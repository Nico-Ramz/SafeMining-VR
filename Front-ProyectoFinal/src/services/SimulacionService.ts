import { apiService } from './ApiService';

export interface IMetricaEvaluacion {
  id?: number;
  name: string;
  description: string;
  weight: number;
  threshold: number;
}

export interface ISimulacionCreacion {
  nombre: string;
  descripcion: string;
  dificultad: string;
  duracion: number;
  version: string;
  idEscenaUnity: string;
  urlAssetBundle?: string;
  status: boolean;
  metricas: IMetricaEvaluacion[];
  empresaIds: number[];
}

export interface ISimulacionResumen {
  id: number;
  name: string;
  category: string;
  difficulty: string;
  duration: string;
  version: string;
  status: string;
  repoVrUrl?: string;
  implemented?: boolean;
}

export interface ISimulacionDetalle {
  id: number;
  name: string;
  description: string;
  category: string;
  difficulty: string;
  duration: number;
  version: string;
  sceneId: string;
  assetUrl?: string;
  repoVrUrl?: string;
  implemented?: boolean;
  status: boolean;
  metrics: IMetricaEvaluacion[];
  selectedCompanyIds: number[];
}

export interface ISincronizacionResultado {
  total: number;
  nuevas: number;
  actualizadas: number;
  sinCambios: number;
  message: string;
}

export const SimulacionService = {
  getAll: async (): Promise<ISimulacionResumen[]> => {
    return apiService.get<ISimulacionResumen[]>('/simulaciones');
  },

  getById: async (id: number | string): Promise<ISimulacionDetalle> => {
    return apiService.get<ISimulacionDetalle>(`/simulaciones/${id}`);
  },

  create: async (data: ISimulacionCreacion): Promise<ISimulacionDetalle> => {
    return apiService.post<ISimulacionDetalle>('/simulaciones', data);
  },

  update: async (id: number | string, data: ISimulacionCreacion): Promise<ISimulacionDetalle> => {
    return apiService.put<ISimulacionDetalle>(`/simulaciones/${id}`, data);
  },

  sincronizarCatalogo: async (): Promise<ISincronizacionResultado> => {
    return apiService.post<ISincronizacionResultado>('/simulaciones/sync', {});
  },
};
