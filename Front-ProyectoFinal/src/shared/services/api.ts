// src/shared/services/api.ts
import axios from 'axios';
import { notify } from '../utils/notification';
import { extractBackendErrorInfo } from '../utils/errorExtractor';

const API_BASE_URL = 'https://tracker-back.nimsys.cloud/api/v1';

const api = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

// ── Request Interceptor ─────────────────────────────────────────────
api.interceptors.request.use(
  (config) => {
    // Ya no inyectamos el token de localStorage. 
    // Axios enviará la cookie HttpOnly automáticamente gracias a withCredentials: true
    return config;
  },
  (error) => Promise.reject(error),
);

// ── Response Interceptor ────────────────────────────────────────────
// Manejo centralizado y exhaustivo de errores del backend
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (axios.isAxiosError(error) && error.response) {
      const { status, data } = error.response;
      const errorInfo = extractBackendErrorInfo(data);

      if (status === 409) {
        notify.warning(errorInfo.fullMessage || 'Conflicto: el recurso ya existe o está en uso.');
      } else {
        notify.error(error);
      }
    } else {
      notify.error('Error de conexión. Verificá que el servidor esté disponible.');
    }

    return Promise.reject(error);
  },
);

export default api;
