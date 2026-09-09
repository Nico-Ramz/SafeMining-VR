import { handleResponse } from './common/handleResponse';

// const BASE_URL = 'http://localhost:8080/api/v1'; // No longer needed

interface RequestOptions {
  method?: string;
  headers?: Record<string, string>;
  body?: any;
  requiresAuth?: boolean;
}

class ApiService {
  private getAuthHeaders(): Record<string, string> {
    const token = localStorage.getItem('token');
    const currentRole = localStorage.getItem('currentRole');
    const headers: Record<string, string> = {};
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }
    if (currentRole) {
      headers['X-Current-Role'] = currentRole;
    }
    return headers;
  }

  private getApiBaseUrl(): string {
    return 'http://localhost:8080/api/v1';
  }

  private async makeRequest<T>(
    endpoint: string,
    options: RequestOptions = {}
  ): Promise<T> {
    const {
      method = 'GET',
      headers = {},
      body,
      requiresAuth = true
    } = options;

    const requestHeaders: Record<string, string> = {
      'Content-Type': 'application/json',
      ...headers
    };

    // Agregar token de autenticación si es requerido
    if (requiresAuth) {
      Object.assign(requestHeaders, this.getAuthHeaders());
    }

    const config: RequestInit = {
      method,
      headers: requestHeaders,
    };

    if (body) {
      config.body = typeof body === 'string' ? body : JSON.stringify(body);
    }

    try {
      const baseURL = this.getApiBaseUrl();
      const response = await fetch(`${baseURL}${endpoint}`, config);
      return await handleResponse(response);
    } catch (error) {
      console.error(`Error en ${method} ${endpoint}:`, error);
      throw error;
    }
  }

  // Métodos HTTP
  async get<T>(endpoint: string, requiresAuth: boolean = true): Promise<T> {
    return this.makeRequest<T>(endpoint, { method: 'GET', requiresAuth });
  }

  async post<T>(endpoint: string, data?: any, requiresAuth: boolean = true): Promise<T> {
    return this.makeRequest<T>(endpoint, {
      method: 'POST',
      body: data,
      requiresAuth
    });
  }

  async put<T>(endpoint: string, data?: any, requiresAuth: boolean = true): Promise<T> {
    return this.makeRequest<T>(endpoint, {
      method: 'PUT',
      body: data,
      requiresAuth
    });
  }

  async delete<T>(endpoint: string, requiresAuth: boolean = true, data?: any): Promise<T> {
    return this.makeRequest<T>(endpoint, { method: 'DELETE', body: data, requiresAuth });
  }

  async patch<T>(endpoint: string, data?: any, requiresAuth: boolean = true): Promise<T> {
    return this.makeRequest<T>(endpoint, {
      method: 'PATCH',
      body: data,
      requiresAuth
    });
  }

  async getBlob(endpoint: string, requiresAuth: boolean = true): Promise<Blob> {
    const baseURL = this.getApiBaseUrl();
    const headers: Record<string, string> = requiresAuth ? this.getAuthHeaders() : {};
    const response = await fetch(`${baseURL}${endpoint}`, {
      method: 'GET',
      headers,
    });
    if (!response.ok) {
      const errorText = await response.text();
      throw new Error(errorText || `Error ${response.status}: No se pudo descargar el archivo`);
    }
    return response.blob();
  }
}


export const apiService = new ApiService();
