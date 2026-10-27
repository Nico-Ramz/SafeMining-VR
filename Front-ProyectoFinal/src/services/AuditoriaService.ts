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

export interface AuditDiffItem {
  attribute: string;
  previousValue: string;
  newValue: string;
}

export interface AuditDetailDto {
  attribute: string;
  previousValue: string;
  newValue: string;
  recordId?: string;
  date?: string;
  eventType?: string;
  entityType?: string;
  entityName?: string;
  responsible?: string;
  detail?: string;
  differences?: AuditDiffItem[];
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first: boolean;
  last: boolean;
  empty: boolean;
}

function validateDateRange(from?: string, to?: string): void {
  if (from && to && from > to) {
    throw new Error("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
  }
}

export const AuditoriaService = {
  getHistorial: async (
    from?: string,
    to?: string,
    eventType?: string,
    entityType?: string,
    responsible?: string,
    page: number = 0,
    size: number = 15
  ): Promise<PageResponse<AuditRecordDto>> => {
    validateDateRange(from, to);
    const params = new URLSearchParams();
    if (from) params.append('from', from);
    if (to) params.append('to', to);
    if (eventType && eventType !== 'Todos' && eventType !== 'all') params.append('eventType', eventType);
    if (entityType && entityType !== 'Todos' && entityType !== 'all') params.append('entityType', entityType);
    if (responsible) params.append('responsible', responsible);
    params.append('page', String(page));
    params.append('size', String(size));
    const queryString = params.toString();
    const url = `/auditoria${queryString ? `?${queryString}` : ''}`;
    const res = await apiService.get<any>(url);
    if (Array.isArray(res)) {
      return {
        content: res,
        totalElements: res.length,
        totalPages: 1,
        size: res.length,
        number: 0,
        first: true,
        last: true,
        empty: res.length === 0,
      };
    }
    return res;
  },
  getDetalle: async (recordId: string): Promise<AuditDetailDto | null> => {
    return apiService.get<AuditDetailDto | null>(`/auditoria/${recordId}/detalle`);
  },
  getEntidades: async (): Promise<string[]> => {
    return apiService.get<string[]>('/auditoria/entidades');
  },
  exportarAuditoria: async (
    format: 'csv' | 'pdf' = 'csv',
    from?: string,
    to?: string,
    eventType?: string,
    entityType?: string,
    responsible?: string
  ): Promise<Blob> => {
    validateDateRange(from, to);
    const params = new URLSearchParams();
    params.append('format', format);
    if (from) params.append('from', from);
    if (to) params.append('to', to);
    if (eventType && eventType !== 'Todos' && eventType !== 'all') params.append('eventType', eventType);
    if (entityType && entityType !== 'Todos' && entityType !== 'all') params.append('entityType', entityType);
    if (responsible) params.append('responsible', responsible);
    const queryString = params.toString();
    return apiService.getBlob(`/auditoria/export${queryString ? `?${queryString}` : ''}`);
  },
};
