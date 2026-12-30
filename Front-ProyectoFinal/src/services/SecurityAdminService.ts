import { apiService } from './ApiService';
import type { ICreateUserRequest, IUser, IRole } from '../types';

export const SecurityAdminService = {
  
  // ==========================================
  // GESTIÓN DE USUARIOS
  // ==========================================
  
  getUsers: async (): Promise<IUser[]> => {
    return await apiService.get<IUser[]>('/admin/security/users', true);
  },

  createUser: async (data: ICreateUserRequest): Promise<{ message: string }> => {
    return await apiService.post<{ message: string }>('/admin/security/users', data, true);
  },

  updateUser: async (id: number, data: { username: string, email: string, roles: string[] }): Promise<{ message: string }> => {
    return await apiService.put<{ message: string }>(`/admin/security/users/${id}`, data, true);
  },

  toggleUserStatus: async (id: number): Promise<{ message: string }> => {
    return await apiService.delete<{ message: string }>(`/admin/security/users/${id}`, true);
  },

  // ==========================================
  // GESTIÓN DE ROLES
  // ==========================================
  
  getRoles: async (): Promise<IRole[]> => {
    return await apiService.get<IRole[]>('/admin/security/roles', true);
  },

  createRole: async (name: string): Promise<{ message: string }> => {
    return await apiService.post<{ message: string }>('/admin/security/roles', { name }, true);
  },

  updateRole: async (id: number, name: string): Promise<{ message: string }> => {
    return await apiService.put<{ message: string }>(`/admin/security/roles/${id}`, { name }, true);
  },

  toggleRoleStatus: async (id: number): Promise<{ message: string }> => {
    return await apiService.delete<{ message: string }>(`/admin/security/roles/${id}`, true);
  },

};