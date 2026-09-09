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
  }
};