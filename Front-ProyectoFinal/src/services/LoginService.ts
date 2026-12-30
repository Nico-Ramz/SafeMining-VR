
import type { User ,Token } from "../types/index";

import { apiService } from './ApiService';

export const LoginService = {
  
  loginUser: async (user: User): Promise<Token> => {
    try {
      const result = await apiService.post<{ token: string, roles: string[] }>('/auth/login', user, false);
      return {
        token: result.token,
        roles: result.roles || []
      };
    } catch (error) {
      console.error("Error en el login:", error);
      throw error;
    }
  },

  checkSystemStatus: async (): Promise<{ isDbEmpty: boolean }> => {
    return await apiService.get<{ isDbEmpty: boolean }>('/auth/status', false);
  },

  requestSetupCode: async (email: string): Promise<any> => {
    return await apiService.post('/auth/request-setup-code', { email }, false);
  },

  // Usamos 'any' aquí temporalmente para abarcar username, password, email y code
  registerAdmin: async (data: any): Promise<Token> => {
    try {
      const result = await apiService.post<{ token: string, roles: string[] }>('/auth/register-admin', data, false);
      return {
        token: result.token,
        roles: result.roles || []
      };
    } catch (error) {
      console.error("Error al registrar administrador:", error);
      throw error;
    }
  },
  requestPasswordReset: async (email: string): Promise<any> => {
    return await apiService.post('/auth/forgot-password', { email }, false);
  },

  resetPassword: async (data: any): Promise<any> => {
    return await apiService.post('/auth/reset-password', data, false);
  }
}