import { apiService } from './ApiService';

export interface GlobalConfigDto {
  id?: number;
  jwtDurationMinutes: number;
  maxLoginAttempts: number;
  lockDurationMinutes: number;
  nombrePlataforma?: string;
  razonSocialEmisor?: string;
  correoContacto?: string;
  logoUrl?: string;
  mailPassword?: string;
  hasMailPassword?: boolean;
}

export interface PublicBrandingDto {
  nombrePlataforma: string;
  razonSocialEmisor: string;
  correoContacto: string;
  logoUrl?: string;
}

export const GlobalConfigService = {
  getConfig: async (): Promise<GlobalConfigDto> => {
    return apiService.get<GlobalConfigDto>('/admin/global-config');
  },
  updateConfig: async (data: GlobalConfigDto): Promise<GlobalConfigDto> => {
    return apiService.put<GlobalConfigDto>('/admin/global-config', data);
  },
  getPublicBranding: async (): Promise<PublicBrandingDto> => {
    return apiService.get<PublicBrandingDto>(`/public/branding?t=${Date.now()}`, false);
  },
  testEmail: async (params: {
    email?: string;
    senderEmail?: string;
    mailPassword?: string;
    nombrePlataforma?: string;
    razonSocialEmisor?: string;
    logoUrl?: string;
  }): Promise<{ message: string }> => {
    return apiService.post<{ message: string }>('/admin/global-config/test-email', params);
  }
};
