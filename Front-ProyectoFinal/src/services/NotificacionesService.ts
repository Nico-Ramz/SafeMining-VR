import { apiService } from './ApiService';

export interface NotificacionItem {
  id: number;
  titulo: string;
  descripcion: string;
  fechaNotificacion: string | number[];
  leida: boolean;
  link?: string;
  programaId?: number;
  programaNombre?: string;
}

export interface UnreadCountResponse {
  unreadCount: number;
}

export const NotificacionesService = {
  getMisNotificaciones: async (): Promise<NotificacionItem[]> => {
    return apiService.get<NotificacionItem[]>('/notificaciones');
  },

  getUnreadCount: async (): Promise<number> => {
    const res = await apiService.get<UnreadCountResponse>('/notificaciones/no-leidas/count');
    return res.unreadCount;
  },

  marcarComoLeida: async (id: number): Promise<NotificacionItem> => {
    return apiService.put<NotificacionItem>(`/notificaciones/${id}/leer`);
  },

  marcarTodasComoLeidas: async (): Promise<void> => {
    return apiService.put<void>('/notificaciones/leer-todas');
  },
};

