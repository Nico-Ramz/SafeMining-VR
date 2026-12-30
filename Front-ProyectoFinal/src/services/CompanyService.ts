import { apiService } from './ApiService';
import type { IEmpresa, IEmpresaRequest, IUser } from '../types';

export const CompanyService = {
  getAll: async (): Promise<IEmpresa[]> => {
    return apiService.get<IEmpresa[]>('/empresa');
  },

  getById: async (id: number | string): Promise<IEmpresa> => {
    return apiService.get<IEmpresa>(`/empresa/${id}`);
  },

  create: async (data: IEmpresaRequest): Promise<IEmpresa> => {
    return apiService.post<IEmpresa>('/empresa', data);
  },

  update: async (id: number | string, data: IEmpresaRequest): Promise<IEmpresa> => {
    return apiService.put<IEmpresa>(`/empresa/${id}`, data);
  },

  toggleStatus: async (id: number | string): Promise<IEmpresa> => {
    return apiService.delete<IEmpresa>(`/empresa/${id}`);
  },

  // ==========================================
  // ADMINISTRADORES DE EMPRESA
  // ==========================================
  getCompanyAdmins: async (empresaId: number | string): Promise<IUser[]> => {
    return apiService.get<IUser[]>(`/empresa/${empresaId}/admins`);
  },

  createCompanyAdmin: async (
    empresaId: number | string,
    data: { userId?: number | string; username: string; email?: string; password?: string }
  ): Promise<IUser> => {
    return apiService.post<IUser>(`/empresa/${empresaId}/admins`, data);
  },

  toggleCompanyAdminStatus: async (
    empresaId: number | string,
    userId: number | string
  ): Promise<IUser> => {
    return apiService.delete<IUser>(`/empresa/${empresaId}/admins/${userId}`);
  },

  // ==========================================
  // USUARIOS / EMPLEADOS DE EMPRESA
  // ==========================================
  getCompanyUsers: async (empresaId: number | string): Promise<IUser[]> => {
    return apiService.get<IUser[]>(`/empresa/${empresaId}/users`);
  },

  createCompanyUser: async (
    empresaId: number | string,
    data: { username: string; email: string; password: string; roles: string[] }
  ): Promise<IUser> => {
    return apiService.post<IUser>(`/empresa/${empresaId}/users`, data);
  },

  toggleCompanyUserStatus: async (
    empresaId: number | string,
    userId: number | string
  ): Promise<IUser> => {
    return apiService.delete<IUser>(`/empresa/${empresaId}/users/${userId}`);
  },

  // ==========================================
  // AUTOGESTIÓN DE LA EMPRESA AUTENTICADA
  // ==========================================
  getMyCompany: async (): Promise<IEmpresa> => {
    return apiService.get<IEmpresa>('/empresa/my-company');
  },

  getMyCompanyUsers: async (): Promise<IUser[]> => {
    return apiService.get<IUser[]>('/empresa/my-company/users');
  },

  createMyCompanyUser: async (
    data: { username: string; email: string; password: string; roles: string[] }
  ): Promise<IUser> => {
    return apiService.post<IUser>('/empresa/my-company/users', data);
  },

  toggleMyCompanyUserStatus: async (
    userId: number | string
  ): Promise<IUser> => {
    return apiService.delete<IUser>(`/empresa/my-company/users/${userId}`);
  },
};
