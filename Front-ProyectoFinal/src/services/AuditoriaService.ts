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
  attribute?: string;
  previousValue?: string;
  newValue?: string;
}

function validateDateRange(from?: string, to?: string): void {
  if (from && to && from > to) {
    throw new Error("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
  }
}

export const AuditoriaService = {
  getHistorial: async (from?: string, to?: string, eventType?: string, entityType?: string, responsible?: string): Promise<AuditRecordDto[]> => {
    validateDateRange(from, to);
    const params = new URLSearchParams();
    if (from) params.append('from', from);
    if (to) params.append('to', to);
    if (eventType && eventType !== 'Todos' && eventType !== 'all') params.append('eventType', eventType);
    if (entityType && entityType !== 'Todos' && entityType !== 'all') params.append('entityType', entityType);
    if (responsible) params.append('responsible', responsible);
    const queryString = params.toString();
    const url = `/auditoria${queryString ? `?${queryString}` : ''}`;
    return apiService.get<AuditRecordDto[]>(url);
  },
  getDetalle: async (recordId: string): Promise<{ attribute: string; previousValue: string; newValue: string } | null> => {
    return apiService.get<{ attribute: string; previousValue: string; newValue: string } | null>(`/auditoria/${recordId}/detalle`);
  },
};
