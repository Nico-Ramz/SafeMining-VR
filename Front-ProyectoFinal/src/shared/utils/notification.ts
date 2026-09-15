import { toast as sonnerToast, ExternalToast } from "sonner";
import {
  extractBackendErrorInfo,
  extractErrorMessage,
  ApiError,
  ExtractedErrorInfo,
} from "./errorExtractor";

export type ToastOptions = ExternalToast;

export const setNotificationListener = () => {
  // Deprecated: Sonner maneja las notificaciones de manera reactiva global
};

export const notify = {
  /**
   * Muestra una notificación de éxito.
   */
  success: (message: string, options?: ToastOptions) => {
    return sonnerToast.success(message, options);
  },

  /**
   * Manejador unificado de errores.
   * Acepta:
   * - string: mensaje directo.
   * - Error / ApiError / AxiosError: extrae automáticamente toda la información devuelta por el backend.
   * - Opcionalmente recibe fallbackMessage para dar contexto a la acción del usuario.
   */
  error: (
    errorOrMessage: unknown,
    fallbackOrOptions?: string | ToastOptions,
    maybeOptions?: ToastOptions
  ) => {
    const fallbackMessage =
      typeof fallbackOrOptions === "string" ? fallbackOrOptions : undefined;
    const options: ToastOptions =
      (typeof fallbackOrOptions === "object" ? fallbackOrOptions : maybeOptions) || {};

    const errorInfo: ExtractedErrorInfo = extractBackendErrorInfo(
      errorOrMessage,
      fallbackMessage
    );

    let title: string;
    let description: string | undefined = options.description as string | undefined;

    if (fallbackMessage) {
      title = fallbackMessage;
      if (!description) {
        if (errorInfo.description) {
          description = errorInfo.description;
        } else if (errorInfo.title && errorInfo.title !== fallbackMessage) {
          description = errorInfo.title;
        }
      }
    } else {
      title = errorInfo.title;
      if (!description && errorInfo.description) {
        description = errorInfo.description;
      }
    }

    return sonnerToast.error(title, {
      description,
      duration: options.duration ?? (description ? 6000 : 4500),
      ...options,
    });
  },

  /**
   * Muestra una notificación de advertencia.
   */
  warning: (message: string, options?: ToastOptions) => {
    return sonnerToast.warning(message, options);
  },

  /**
   * Muestra una notificación informativa.
   */
  info: (message: string, options?: ToastOptions) => {
    return sonnerToast.info(message, options);
  },

  /**
   * Muestra una notificación de carga / proceso en curso.
   */
  loading: (message: string, options?: ToastOptions) => {
    return sonnerToast.loading(message, options);
  },

  /**
   * Cierra una notificación específica por su ID o todas si no se pasa ID.
   */
  dismiss: (id?: string | number) => {
    sonnerToast.dismiss(id);
  },

  /**
   * Vincula una promesa con estados de carga, éxito y error automáticos.
   */
  promise: sonnerToast.promise,
};

/**
 * Alias directo de notify para permitir `import { toast } from '@/shared/utils/notification'`
 */
export const toast = notify;

export { ApiError, extractBackendErrorInfo, extractErrorMessage };
export type { ExtractedErrorInfo };
