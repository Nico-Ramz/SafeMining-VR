import { apiService } from './ApiService';

export interface ChangePasswordData {
  currentPassword: string;
  newPassword: string;
}

export const ProfileService = {
  changePassword: async (data: ChangePasswordData): Promise<{ message: string }> => {
    // El 'true' final indica que este request requiere el header Authorization con el JWT
    return await apiService.post<{ message: string }>('/profile/change-password', data, true);
  }
};