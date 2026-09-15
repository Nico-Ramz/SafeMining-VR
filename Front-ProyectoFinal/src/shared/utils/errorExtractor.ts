/**
 * Motor centralizado para la extracción y parseo exhaustivo de errores provenientes del backend.
 * Soporta estándares comunes: Spring Boot default / Bean Validation, RFC 7807 (Problem Details),
 * NestJS, FastAPI, Express, payloads en español (mensaje, detalle, errores), strings planos y HTML.
 */

export class ApiError extends Error {
  public status: number;
  public statusText: string;
  public data: any;
  public details: string[];

  constructor(
    message: string,
    status: number = 0,
    statusText: string = '',
    data?: any,
    details?: string[]
  ) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.statusText = statusText;
    this.data = data;
    this.details = details || [];
    Object.setPrototypeOf(this, ApiError.prototype);
  }
}

export interface ExtractedErrorInfo {
  title: string;
  description?: string;
  details: string[];
  status?: number;
  fullMessage: string;
}

export function extractBackendErrorInfo(
  error: unknown,
  fallbackMessage?: string
): ExtractedErrorInfo {
  if (!error) {
    const title = fallbackMessage || 'Ocurrió un error inesperado';
    return {
      title,
      details: [],
      fullMessage: title,
    };
  }

  // Si el error recibido es un string directo
  if (typeof error === 'string') {
    const trimmed = error.trim();
    if (
      (trimmed.startsWith('{') && trimmed.endsWith('}')) ||
      (trimmed.startsWith('[') && trimmed.endsWith(']'))
    ) {
      try {
        const parsed = JSON.parse(trimmed);
        return extractBackendErrorInfo(parsed, fallbackMessage);
      } catch {
        // No es JSON válido, continúa como string
      }
    }
    const title = fallbackMessage || trimmed;
    return {
      title,
      description: fallbackMessage && fallbackMessage !== trimmed ? trimmed : undefined,
      details: [trimmed],
      fullMessage: fallbackMessage && fallbackMessage !== trimmed ? `${fallbackMessage}: ${trimmed}` : trimmed,
    };
  }

  let status: number | undefined;
  let statusText: string | undefined;
  let data: any;
  let rawMessage: string | undefined;

  if (error instanceof ApiError) {
    status = error.status;
    statusText = error.statusText;
    data = error.data;
    rawMessage = error.message;
  } else if (typeof error === 'object' && error !== null && 'isAxiosError' in error) {
    const axiosErr = error as any;
    status = axiosErr.response?.status;
    statusText = axiosErr.response?.statusText;
    data = axiosErr.response?.data;
    rawMessage = axiosErr.message;
  } else if (error instanceof Error) {
    rawMessage = error.message;
    if ('status' in error && typeof (error as any).status === 'number') {
      status = (error as any).status;
    }
    if ('data' in error && (error as any).data) {
      data = (error as any).data;
    } else {
      const trimmed = error.message.trim();
      if (
        (trimmed.startsWith('{') && trimmed.endsWith('}')) ||
        (trimmed.startsWith('[') && trimmed.endsWith(']'))
      ) {
        try {
          data = JSON.parse(trimmed);
        } catch {
          // No es JSON
        }
      }
    }
  } else if (typeof error === 'object' && error !== null) {
    const obj = error as any;
    status = typeof obj.status === 'number' ? obj.status : undefined;
    data = obj.data !== undefined ? obj.data : obj;
    rawMessage = obj.message || obj.mensaje;
  }

  const details: string[] = [];
  let extractedTitle: string | undefined;

  if (data !== undefined && data !== null) {
    if (typeof data === 'string') {
      const trimmed = data.trim();
      if (
        (trimmed.startsWith('{') && trimmed.endsWith('}')) ||
        (trimmed.startsWith('[') && trimmed.endsWith(']'))
      ) {
        try {
          data = JSON.parse(trimmed);
        } catch {
          if (trimmed.length > 0 && !trimmed.startsWith('<!DOCTYPE') && !trimmed.startsWith('<html')) {
            details.push(trimmed);
            extractedTitle = trimmed;
          }
        }
      } else if (trimmed.length > 0 && !trimmed.startsWith('<!DOCTYPE') && !trimmed.startsWith('<html')) {
        details.push(trimmed);
        extractedTitle = trimmed;
      }
    }

    if (Array.isArray(data)) {
      data.forEach((item) => {
        if (typeof item === 'string' && item.trim()) {
          details.push(item.trim());
        } else if (typeof item === 'object' && item !== null) {
          const itemMsg = item.message || item.mensaje || item.defaultMessage || item.detail || item.error;
          if (item.field && itemMsg) {
            details.push(`${item.field}: ${itemMsg}`);
          } else if (itemMsg) {
            details.push(String(itemMsg));
          } else {
            details.push(JSON.stringify(item));
          }
        }
      });
      if (details.length > 0) {
        extractedTitle = details[0];
      }
    } else if (typeof data === 'object' && data !== null) {
      // 1. Extraer errores de colecciones (Bean Validation, Spring, FastApi, etc.)
      const errs =
        data.errors ||
        data.errores ||
        data.violations ||
        data.violaciones ||
        data.invalidParams;

      if (Array.isArray(errs)) {
        errs.forEach((e) => {
          if (typeof e === 'string' && e.trim()) {
            details.push(e.trim());
          } else if (typeof e === 'object' && e !== null) {
            const field =
              e.field ||
              e.campo ||
              e.name ||
              (Array.isArray(e.loc) ? e.loc[e.loc.length - 1] : undefined);
            const msg =
              e.defaultMessage ||
              e.message ||
              e.mensaje ||
              e.msg ||
              e.error ||
              e.reason;
            if (field && msg) {
              details.push(`${field}: ${msg}`);
            } else if (msg) {
              details.push(String(msg));
            } else {
              details.push(JSON.stringify(e));
            }
          }
        });
      } else if (typeof errs === 'object' && errs !== null) {
        Object.entries(errs).forEach(([field, val]) => {
          if (typeof val === 'string' && val.trim()) {
            details.push(`${field}: ${val.trim()}`);
          } else if (Array.isArray(val)) {
            details.push(`${field}: ${val.join(', ')}`);
          } else if (typeof val === 'object' && val !== null) {
            const innerMsg = (val as any).message || (val as any).defaultMessage || JSON.stringify(val);
            details.push(`${field}: ${innerMsg}`);
          }
        });
      }

      // 2. Extraer detalles complementarios (details / detalle)
      const dtls = data.details || data.detalle;
      if (Array.isArray(dtls)) {
        dtls.forEach((d) => {
          if (typeof d === 'string' && d.trim() && !details.includes(d.trim())) {
            details.push(d.trim());
          } else if (typeof d === 'object' && d !== null) {
            const dStr = d.message || d.mensaje || d.defaultMessage || JSON.stringify(d);
            if (!details.includes(dStr)) details.push(dStr);
          }
        });
      } else if (typeof dtls === 'string' && dtls.trim() && !details.includes(dtls.trim())) {
        details.push(dtls.trim());
      }

      // 3. Obtener el mensaje principal o título específico
      const specificDetail = typeof data.detail === 'string' && data.detail.trim() ? data.detail.trim() : undefined;
      const backendMsg = data.message || data.mensaje || data.msg || data.error_description;
      const backendErr = typeof data.error === 'string' ? data.error : undefined;
      const backendTitle = typeof data.title === 'string' ? data.title : undefined;

      if (specificDetail && !isGenericHttpError(specificDetail)) {
        extractedTitle = specificDetail;
      } else if (backendMsg && typeof backendMsg === 'string' && !isGenericHttpError(backendMsg)) {
        extractedTitle = backendMsg.trim();
      } else if (backendErr && !isGenericHttpError(backendErr)) {
        extractedTitle = backendErr.trim();
      } else if (backendTitle && !isGenericHttpError(backendTitle)) {
        extractedTitle = backendTitle.trim();
      } else if (specificDetail) {
        extractedTitle = specificDetail;
      } else if (backendMsg && typeof backendMsg === 'string') {
        extractedTitle = backendMsg.trim();
      } else if (backendErr) {
        extractedTitle = backendErr;
      } else if (backendTitle) {
        extractedTitle = backendTitle;
      }
    }
  }

  // Si no tenemos un título extraído, pero tenemos el mensaje original del Error
  if (!extractedTitle && rawMessage && typeof rawMessage === 'string') {
    const cleanMsg = rawMessage.replace(/^Error:\s*/i, '').trim();
    if (cleanMsg && !isGenericHttpError(cleanMsg)) {
      extractedTitle = cleanMsg;
    } else if (cleanMsg) {
      extractedTitle = cleanMsg;
    }
  }

  // Título por defecto según estado HTTP
  if (!extractedTitle) {
    if (status) {
      extractedTitle = statusText && !isGenericHttpError(statusText)
        ? `${statusText} (${status})`
        : getHttpStatusDefaultMessage(status);
    } else {
      extractedTitle = fallbackMessage || 'Ocurrió un error inesperado al procesar la solicitud';
    }
  }

  // Formatear la descripción
  let description: string | undefined;
  if (details.length > 0) {
    const uniqueDetails = details.filter((d) => d.toLowerCase() !== extractedTitle?.toLowerCase());
    if (uniqueDetails.length > 0) {
      description = uniqueDetails.length === 1 ? uniqueDetails[0] : uniqueDetails.map((d) => `• ${d}`).join('\n');
    }
  }

  // Construir mensaje consolidado completo
  let fullMessage: string;
  if (fallbackMessage && fallbackMessage !== extractedTitle) {
    if (description) {
      fullMessage = `${fallbackMessage}: ${extractedTitle} (${details.join('; ')})`;
    } else {
      fullMessage = `${fallbackMessage}: ${extractedTitle}`;
    }
  } else {
    if (description) {
      fullMessage = `${extractedTitle}: ${details.join('; ')}`;
    } else {
      fullMessage = extractedTitle;
    }
  }

  return {
    title: extractedTitle,
    description,
    details,
    status,
    fullMessage,
  };
}

export function extractErrorMessage(error: unknown, fallbackMessage?: string): string {
  return extractBackendErrorInfo(error, fallbackMessage).fullMessage;
}

function isGenericHttpError(text: string): boolean {
  const genericPatterns = [
    /^bad request$/i,
    /^internal server error$/i,
    /^not found$/i,
    /^unauthorized$/i,
    /^forbidden$/i,
    /^conflict$/i,
    /^unprocessable entity$/i,
    /^error:\s*(bad request|internal server error|not found|unauthorized|forbidden)$/i,
    /^validation failed/i,
    /^validation error/i,
    /^error de validación/i,
  ];
  return genericPatterns.some((pattern) => pattern.test(text.trim()));
}

function getHttpStatusDefaultMessage(status: number): string {
  switch (status) {
    case 400:
      return 'Datos de solicitud inválidos (400)';
    case 401:
      return 'Sesión expirada o credenciales inválidas (401)';
    case 403:
      return 'No tienes permisos para realizar esta acción (403)';
    case 404:
      return 'Recurso no encontrado (404)';
    case 409:
      return 'El registro ya existe o genera un conflicto (409)';
    case 422:
      return 'Error de validación en los datos enviados (422)';
    case 500:
      return 'Error interno del servidor (500)';
    case 502:
    case 503:
    case 504:
      return 'El servidor no se encuentra disponible temporalmente';
    default:
      return `Error del servidor (${status})`;
  }
}
