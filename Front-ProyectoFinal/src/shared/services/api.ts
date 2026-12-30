// src/shared/services/api.ts
import axios from 'axios';
import { notify as toast } from '../utils/notification';

const API_BASE_URL = 'https://tracker-back.nimsys.cloud/api/v1';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

// ── Request Interceptor ─────────────────────────────────────────────
// Inyecta el token JWT si existe (preparado para autenticación futura)
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error),
);

// ── Response Interceptor ────────────────────────────────────────────
// Manejo centralizado de errores del backend
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (axios.isAxiosError(error) && error.response) {
      const { status, data } = error.response;

      // Extraer mensaje del backend
      const backendMessage =
        data?.message || data?.error || data?.details?.[0] || null;

      switch (status) {
        case 400:
          toast.error(backendMessage ?? 'Error de validación. Verificá los datos ingresados.');
          break;
        case 404:
          toast.error(backendMessage ?? 'Recurso no encontrado.');
          break;
        case 409:
          toast.warning(backendMessage ?? 'Conflicto: el recurso está en uso.');
          break;
        case 401:
          toast.error('Sesión expirada. Por favor, volvé a iniciar sesión.');
          break;
        case 403:
          toast.error('No tenés permisos para realizar esta acción.');
          break;
        default:
          toast.error(backendMessage ?? 'Ocurrió un error inesperado.');
      }
    } else {
      toast.error('Error de conexión. Verificá que el servidor esté disponible.');
    }

    return Promise.reject(error);
  },
);

export default api;
