import { apiService } from "./ApiService";
import {
  DashboardFilterParams,
  SysAdminDashboardDTO,
  CompanyDashboardDTO,
  CoordinatorDashboardDTO,
} from "../types/dashboard.types";

function buildQueryString(params?: DashboardFilterParams): string {
  if (!params) return "";
  const searchParams = new URLSearchParams();
  if (params.startDate) searchParams.append("startDate", params.startDate);
  if (params.endDate) searchParams.append("endDate", params.endDate);
  if (params.empresaId !== undefined && params.empresaId !== null) {
    searchParams.append("empresaId", String(params.empresaId));
  }
  const qs = searchParams.toString();
  return qs ? `?${qs}` : "";
}

export const DashboardService = {
  getSysAdminDashboard: async (
    filters?: DashboardFilterParams,
  ): Promise<SysAdminDashboardDTO> => {
    const qs = buildQueryString(filters);
    return apiService.get<SysAdminDashboardDTO>(`/dashboard/sistema${qs}`);
  },

  getCompanyDashboard: async (
    filters?: DashboardFilterParams,
  ): Promise<CompanyDashboardDTO> => {
    const qs = buildQueryString(filters);
    return apiService.get<CompanyDashboardDTO>(`/dashboard/empresa${qs}`);
  },

  getCoordinatorDashboard: async (
    filters?: DashboardFilterParams,
  ): Promise<CoordinatorDashboardDTO> => {
    const qs = buildQueryString(filters);
    return apiService.get<CoordinatorDashboardDTO>(
      `/dashboard/coordinador${qs}`,
    );
  },
};
