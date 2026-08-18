import { apiService } from './ApiService';
import type { ICreateUserRequest, IUser, IRole, IEndpoint, IPermiso } from '../types';

// DATOS MOCK TEMPORALES
let mockEndpoints: IEndpoint[] = [
  { id: 1, metodo: 'GET', path: '/api/users', adminOnly: true, descripcion: 'Obtener usuarios' },
  { id: 2, metodo: 'POST', path: '/api/users', adminOnly: true, descripcion: 'Crear usuario' },
  { id: 3, metodo: 'GET', path: '/api/companies', adminOnly: false, descripcion: 'Obtener empresas' }
];

let mockPermisos: IPermiso[] = [
  { id: 1, modulo: 'Usuarios', endpoints: [mockEndpoints[0], mockEndpoints[1]] },
  { id: 2, modulo: 'Empresas', endpoints: [mockEndpoints[2]] }
];

let mockRoles: IRole[] = [
  { id: 1, name: 'ROLE_ADMIN', descripcion: 'Administrador del Sistema', permisos: [mockPermisos[0], mockPermisos[1]] },
  { id: 2, name: 'ROLE_COMPANY', descripcion: 'Administrador de Empresa', permisos: [mockPermisos[1]] }
];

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
  // GESTIÓN DE ENDPOINTS (MOCK)
  // ==========================================
  getEndpoints: async (): Promise<IEndpoint[]> => {
    return new Promise((resolve) => setTimeout(() => resolve([...mockEndpoints]), 300));
  },
  createEndpoint: async (data: IEndpoint): Promise<{ message: string }> => {
    return new Promise((resolve) => {
      const newEndpoint = { ...data, id: Date.now() };
      mockEndpoints.push(newEndpoint);
      setTimeout(() => resolve({ message: "Endpoint creado correctamente" }), 300);
    });
  },
  updateEndpoint: async (id: number, data: IEndpoint): Promise<{ message: string }> => {
    return new Promise((resolve) => {
      mockEndpoints = mockEndpoints.map(e => e.id === id ? { ...data, id } : e);
      setTimeout(() => resolve({ message: "Endpoint actualizado correctamente" }), 300);
    });
  },

  // ==========================================
  // GESTIÓN DE PERMISOS (MOCK)
  // ==========================================
  getPermisos: async (): Promise<IPermiso[]> => {
    return new Promise((resolve) => setTimeout(() => resolve([...mockPermisos]), 300));
  },
  createPermiso: async (data: IPermiso): Promise<{ message: string }> => {
    return new Promise((resolve) => {
      const newPermiso = { ...data, id: Date.now(), endpoints: data.endpoints || [] };
      mockPermisos.push(newPermiso);
      setTimeout(() => resolve({ message: "Permiso creado correctamente" }), 300);
    });
  },
  updatePermiso: async (id: number, data: IPermiso): Promise<{ message: string }> => {
    return new Promise((resolve) => {
      mockPermisos = mockPermisos.map(p => p.id === id ? { ...data, id } : p);
      setTimeout(() => resolve({ message: "Permiso actualizado correctamente" }), 300);
    });
  },

  // ==========================================
  // GESTIÓN DE ROLES (MOCK)
  // ==========================================
  getRoles: async (): Promise<IRole[]> => {
    return new Promise((resolve) => setTimeout(() => resolve([...mockRoles]), 300));
  },
  createRole: async (data: IRole): Promise<{ message: string }> => {
    return new Promise((resolve) => {
      const newRole = { ...data, id: Date.now(), permisos: data.permisos || [] };
      mockRoles.push(newRole);
      setTimeout(() => resolve({ message: "Rol creado correctamente" }), 300);
    });
  },
  updateRole: async (id: number, data: IRole): Promise<{ message: string }> => {
    return new Promise((resolve) => {
      mockRoles = mockRoles.map(r => r.id === id ? { ...data, id } : r);
      setTimeout(() => resolve({ message: "Rol actualizado correctamente" }), 300);
    });
  },
  toggleRoleStatus: async (id: number): Promise<{ message: string }> => {
    return new Promise((resolve) => {
      setTimeout(() => resolve({ message: "Estado de rol cambiado" }), 300);
    });
  },
};