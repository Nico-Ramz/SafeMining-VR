import { apiService } from './ApiService';

export interface GlobalConfigDto {
  id?: number;
  jwtDurationMinutes: number;
  maxLoginAttempts: number;
  lockDurationMinutes: number;
}

export const GlobalConfigService = {
  getConfig: async (): Promise<GlobalConfigDto> => {
    return apiService.get<GlobalConfigDto>('/admin/global-config');
  },
  updateConfig: async (data: GlobalConfigDto): Promise<GlobalConfigDto> => {
    return apiService.put<GlobalConfigDto>('/admin/global-config', data);
  }
};
