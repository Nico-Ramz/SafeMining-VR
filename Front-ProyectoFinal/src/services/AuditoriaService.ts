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
  getHistorial: async (): Promise<AuditRecordDto[]> => {
    return apiService.get<AuditRecordDto[]>('/auditoria');
  },
};
