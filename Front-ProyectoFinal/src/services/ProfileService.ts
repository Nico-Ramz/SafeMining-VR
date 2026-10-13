import { apiService } from './ApiService';

export interface UserProfileResponse {
  id: number;
  username: string;
  email: string;
  nombre: string;
  apellido: string;
  nombreCompleto: string;
  empresa: string;
  empresaId?: number;
  roles: string[];
  firmaDigital?: string;
  cargoFirmante?: string;
}

export interface ChangePasswordData {
  currentPassword: string;
  newPassword: string;
}

export const ProfileService = {
  getMyProfile: async (): Promise<UserProfileResponse> => {
    return await apiService.get<UserProfileResponse>('/profile', true);
  },

  changePassword: async (data: ChangePasswordData): Promise<{ message: string }> => {
    return await apiService.post<{ message: string }>('/profile/change-password', data, true);
  },

  updateMySignature: async (data: { firmaDigital?: string; cargoFirmante?: string }): Promise<{ message: string }> => {
    return await apiService.put<{ message: string }>('/profile/firma', data, true);
  }
};