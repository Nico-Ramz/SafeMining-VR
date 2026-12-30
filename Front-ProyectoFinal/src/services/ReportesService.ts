import { apiService } from './ApiService';
import {
  ReporteEmpleadoDTO,
  ReporteProgramaDTO,
  ReporteGlobalDTO,
  ReportesFilterParams,
  ReporteItemFilterParams,
} from '../types/reportes.types';

function validateDateRange(fechaInicio?: string, fechaFin?: string): void {
  if (fechaInicio && fechaFin && fechaInicio > fechaFin) {
    throw new Error("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
  }
}

function buildQueryString(params?: Record<string, string | number | undefined | null>): string {
  if (!params) return '';
  validateDateRange(
    typeof params.fechaInicio === 'string' ? params.fechaInicio : undefined,
    typeof params.fechaFin === 'string' ? params.fechaFin : undefined
  );
  const searchParams = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      searchParams.append(key, String(value));
    }
  });
  const qs = searchParams.toString();
  return qs ? `?${qs}` : '';
}

export const descargarArchivo = (blob: Blob, filename: string): void => {
  const url = window.URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  window.URL.revokeObjectURL(url);
};

export const ReportesService = {
  getReporteEmpleados: async (filters?: ReporteItemFilterParams): Promise<ReporteEmpleadoDTO[]> => {
    const qs = buildQueryString(filters as Record<string, string | number | undefined | null>);
    return apiService.get<ReporteEmpleadoDTO[]>(`/reportes/empleados${qs}`);
  },

  exportarReporteEmpleados: async (format: 'csv' | 'pdf', filters?: ReporteItemFilterParams): Promise<Blob> => {
    const qs = buildQueryString({
      format,
      ...(filters as Record<string, string | number | undefined | null>),
    });
    return apiService.getBlob(`/reportes/empleados/export${qs}`);
  },

  getReporteProgramas: async (filters?: ReporteItemFilterParams): Promise<ReporteProgramaDTO[]> => {
    const qs = buildQueryString(filters as Record<string, string | number | undefined | null>);
    return apiService.get<ReporteProgramaDTO[]>(`/reportes/programas${qs}`);
  },

  exportarReporteProgramas: async (format: 'csv' | 'pdf', filters?: ReporteItemFilterParams): Promise<Blob> => {
    const qs = buildQueryString({
      format,
      ...(filters as Record<string, string | number | undefined | null>),
    });
    return apiService.getBlob(`/reportes/programas/export${qs}`);
  },

  getReporteGlobal: async (filters?: ReportesFilterParams): Promise<ReporteGlobalDTO> => {
    const qs = buildQueryString(filters as Record<string, string | number | undefined | null>);
    return apiService.get<ReporteGlobalDTO>(`/reportes/global${qs}`);
  },

  exportarReporteGlobal: async (format: 'csv' | 'pdf', filters?: ReportesFilterParams): Promise<Blob> => {
    const qs = buildQueryString({
      format,
      ...(filters as Record<string, string | number | undefined | null>),
    });
    return apiService.getBlob(`/reportes/global/export${qs}`);
  },

  descargarArchivo,
};
