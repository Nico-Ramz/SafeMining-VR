import type { IPreguntaListItem } from './pregunta.types';

export interface IExamenListItem {
  idExamen: number;
  nombreExamen: string;
  descripcionExamen?: string;
  categoria?: string;
  categoriaExamen?: string;
  activoExamen?: boolean;
  tiempoLimiteExamen?: number;
  preguntas: number;
  intentosMax: number;
  usedIn: number;
  estado: 'activo' | 'borrador' | 'inactivo';
  ordenAleatorio?: boolean;
  cantidadPreguntas?: number | null;
  preguntasFijasIds?: number[];
  versionExamen?: number;
  idEmpresa?: number;
  nombreEmpresa?: string;
  hasAttempts?: boolean;
  canEdit?: boolean;
  ponderaciones?: Record<number, number>;
  preguntasDetalle?: IPreguntaListItem[];
}

export interface IExamenCreateRequest {
  nombreExamen: string;
  descripcionExamen: string;
  categoria?: string;
  categoriaExamen?: string;
  tiempoLimiteExamen: number;
  ordenAleatorio: boolean;
  cantidadPreguntas?: number | null;
  preguntasFijasIds?: number[];
  ponderaciones?: Record<number, number>;
  preguntasIds: number[];
}
