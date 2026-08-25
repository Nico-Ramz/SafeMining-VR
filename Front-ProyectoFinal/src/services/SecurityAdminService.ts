import { apiService } from './ApiService';
import type { ICreateUserRequest, IUser, IRole, IEndpoint, IPermiso } from '../types';

export const SecurityAdminService = {
  // ==========================================
  // GESTIÓN DE USUARIOS
  // ==========================================
  getUsers: async (): Promise<IUser[]> => {
    return apiService.get<IUser[]>('/admin/security/users');
  },

  createUser: async (data: ICreateUserRequest): Promise<{ message: string }> => {
    return apiService.post<{ message: string }>('/admin/security/users', data);
  },

  updateUser: async (id: number, data: { username: string; email: string; roles: string[]; idEmpresa?: number | null }): Promise<{ message: string }> => {
    return apiService.put<{ message: string }>(`/admin/security/users/${id}`, data);
  },

  toggleUserStatus: async (id: number): Promise<{ message: string }> => {
    return apiService.delete<{ message: string }>(`/admin/security/users/${id}`);
  },

  // ==========================================
  // GESTIÓN DE ENDPOINTS
  // ==========================================
  getEndpoints: async (): Promise<IEndpoint[]> => {
    return apiService.get<IEndpoint[]>('/admin/security/endpoints');
  },

  getEndpointById: async (id: number): Promise<IEndpoint> => {
    return apiService.get<IEndpoint>(`/admin/security/endpoints/${id}`);
  },

  createEndpoint: async (data: IEndpoint): Promise<IEndpoint> => {
    return apiService.post<IEndpoint>('/admin/security/endpoints', data);
  },

  updateEndpoint: async (id: number, data: IEndpoint): Promise<IEndpoint> => {
    return apiService.put<IEndpoint>(`/admin/security/endpoints/${id}`, data);
  },

  deleteEndpoint: async (id: number): Promise<{ message: string }> => {
    return apiService.delete<{ message: string }>(`/admin/security/endpoints/${id}`);
  },

  // ==========================================
  // GESTIÓN DE PERMISOS
  // ==========================================
  getPermisos: async (): Promise<IPermiso[]> => {
    return apiService.get<IPermiso[]>('/admin/security/permisos');
  },

  getActivePermisos: async (): Promise<IPermiso[]> => {
    return apiService.get<IPermiso[]>('/admin/security/permisos/active');
  },

  getPermisoById: async (id: number): Promise<IPermiso> => {
    return apiService.get<IPermiso>(`/admin/security/permisos/${id}`);
  },

  createPermiso: async (data: { modulo: string; endpointIds?: number[]; frontendPathIds?: number[]; adminOnly?: boolean }): Promise<IPermiso> => {
    return apiService.post<IPermiso>('/admin/security/permisos', data);
  },

  updatePermiso: async (id: number, data: { modulo: string; endpointIds?: number[]; frontendPathIds?: number[]; adminOnly?: boolean }): Promise<IPermiso> => {
    return apiService.put<IPermiso>(`/admin/security/permisos/${id}`, data);
  },

  togglePermisoStatus: async (id: number): Promise<{ message: string }> => {
    return apiService.delete<{ message: string }>(`/admin/security/permisos/${id}`);
  },

  // ==========================================
  // ASIGNACIÓN DE ENDPOINTS A PERMISOS
  // ==========================================
  assignEndpointsToPermiso: async (permisoId: number, endpointIds: number[]): Promise<any> => {
    return apiService.post('/admin/security/permiso-endpoints/assign', { permisoId, endpointIds });
  },

  removeEndpointFromPermiso: async (permisoId: number, endpointId: number): Promise<any> => {
    return apiService.delete(`/admin/security/permiso-endpoints/permiso/${permisoId}/endpoint/${endpointId}`);
  },

  // ==========================================
  // GESTIÓN DE ROLES
  // ==========================================
  getRoles: async (): Promise<IRole[]> => {
    return apiService.get<IRole[]>('/admin/security/roles');
  },

  createRole: async (data: { name: string; descripcion?: string; adminOnly?: boolean; permisoIds?: number[] }): Promise<{ message: string }> => {
    return apiService.post<{ message: string }>('/admin/security/roles', data);
  },

  updateRole: async (id: number, data: { name: string; descripcion?: string; adminOnly?: boolean; permisoIds?: number[] }): Promise<{ message: string }> => {
    return apiService.put<{ message: string }>(`/admin/security/roles/${id}`, data);
  },

  // ==========================================
  // RUTAS FRONTEND
  // ==========================================
  getFrontendPaths: async (): Promise<any[]> => {
    return apiService.get<any[]>('/paths');
  },

  syncFrontendPaths: async (paths: string[]): Promise<any> => {
    return apiService.post('/paths/sync', paths);
  },

  toggleRoleStatus: async (id: number): Promise<{ message: string }> => {
    return apiService.delete<{ message: string }>(`/admin/security/roles/${id}`);
  },

  // ==========================================
  // ASIGNACIÓN DE PERMISOS A ROLES
  // ==========================================
  assignPermisosToRole: async (roleId: number, permisoIds: number[]): Promise<any> => {
    return apiService.post('/admin/security/rol-permisos/assign', { roleId, permisoIds });
  },

  removePermisoFromRole: async (roleId: number, permisoId: number): Promise<any> => {
    return apiService.delete(`/admin/security/rol-permisos/role/${roleId}/permiso/${permisoId}`);
  },
};