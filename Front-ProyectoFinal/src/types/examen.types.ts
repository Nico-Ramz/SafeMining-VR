import type { IPreguntaListItem } from './pregunta.types';

export interface IExamenListItem {
  idExamen: number;
  nombreExamen: string;
  descripcionExamen?: string;
  preguntas: number;
  intentosMax: number;
  usedIn: number;
  estado: 'activo' | 'borrador' | 'inactivo';
  ordenAleatorio?: boolean;
  versionExamen?: number;
  idEmpresa?: number;
  nombreEmpresa?: string;
  preguntasDetalle?: IPreguntaListItem[];
}

export interface IExamenCreateRequest {
  nombreExamen: string;
  descripcionExamen: string;
  ordenAleatorio: boolean;
  preguntasIds: number[];
}
