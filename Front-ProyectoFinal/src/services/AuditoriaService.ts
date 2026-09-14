import { apiService } from './ApiService';

export interface AuditRecordDto {
  id: string;
  date: string;
  eventType: string;
  entityType: string;
  entityName: string;
  company: string;
  responsible: string;
  detail: string;
}

export const AuditoriaService = {
  getHistorial: async (from?: string, to?: string): Promise<AuditRecordDto[]> => {
    const params = new URLSearchParams();
    if (from) params.append('from', from);
    if (to) params.append('to', to);
    const queryString = params.toString();
    const url = `/auditoria${queryString ? `?${queryString}` : ''}`;
    return apiService.get<AuditRecordDto[]>(url);
  },
};
