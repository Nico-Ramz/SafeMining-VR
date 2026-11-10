export interface IOpcionPregunta {
  idOpcionPregunta?: number;
  textoOpcionPregunta: string;
  esCorrecta: boolean;
  ordenOpcionPregunta?: number;
}

export interface IPreguntaListItem {
  idPregunta: number;
  enunciadoPregunta: string;
  categoria?: string;
  opcionesCount: number;
  usedIn: number;
  hasAttempts: boolean;
  esFija?: boolean;
  opciones: IOpcionPregunta[];
}

export interface IPreguntaRequest {
  enunciadoPregunta: string;
  categoria?: string;
  opciones: {
    textoOpcionPregunta: string;
    esCorrecta: boolean;
    ordenOpcionPregunta?: number;
  }[];
}

export const ETIQUETAS_PREGUNTAS_PREDEFINIDAS = [
  "Inducción y Seguridad General",
  "Seguridad Minera",
  "Evacuación de Incendios",
  "Bloqueo de Energía (LOTO)",
  "Espacios Confinados",
  "Trabajo en Altura",
  "Primeros Auxilios",
  "Manejo de Sustancias Peligrosas",
  "Equipos de Protección Personal (EPP)",
  "Riesgo Eléctrico",
  "Normativa y Protocolos",
  "Evaluación Multidisciplinaria",
] as const;

export const CATEGORIAS_PREGUNTAS_PREDEFINIDAS = ETIQUETAS_PREGUNTAS_PREDEFINIDAS;
export const CATEGORIAS_PREDEFINIDAS = ETIQUETAS_PREGUNTAS_PREDEFINIDAS;
export const ETIQUETAS_PREDEFINIDAS = ETIQUETAS_PREGUNTAS_PREDEFINIDAS;

