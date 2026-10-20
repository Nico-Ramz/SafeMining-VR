export interface OpcionRendirDTO {
  idOpcionPregunta: number;
  textoOpcionPregunta: string;
  ordenOpcionPregunta?: number;
}

export interface PreguntaRendirDTO {
  idPregunta: number;
  enunciadoPregunta: string;
  categoria?: string;
  orden?: number;
  ponderacion?: number;
  opciones: OpcionRendirDTO[];
}

export interface ExamenRendirResponseDTO {
  idIntento: number;
  idExamen: number;
  nombreExamen: string;
  descripcionExamen?: string;
  tiempoLimiteExamen?: number;
  numeroIntento: number;
  maxIntentos: number;
  notaMinima: number;
  fechaInicio: string;
  preguntasSecuenciales?: boolean;
  preguntas: PreguntaRendirDTO[];
}

export interface RespuestaItemDTO {
  idPregunta: number;
  idOpcionSeleccionada: number;
}

export interface ExamenEntregaRequestDTO {
  idIntento?: number;
  respuestas: RespuestaItemDTO[];
}

export interface DesglosePreguntaResultadoDTO {
  idPregunta: number;
  enunciadoPregunta: string;
  idOpcionSeleccionada: number | null;
  textoOpcionSeleccionada: string;
  idOpcionCorrecta: number | null;
  textoOpcionCorrecta: string | null;
  esCorrecta: boolean;
  ponderacion: number;
  puntajeObtenido: number;
  opciones: OpcionRendirDTO[];
}

export interface ExamenResultadoResponseDTO {
  idIntento: number;
  idExamen: number;
  nombreExamen: string;
  numeroIntento: number;
  maxIntentos: number;
  intentosRestantes: number;
  puntajeObtenido: number;
  notaMinima: number;
  estado: string;
  aprobado: boolean;
  puedeReintentar: boolean;
  politicaRevision?: string;
  puedeVerRespuestasCorrectas?: boolean;
  revisionHabilitada?: boolean;
  preguntasTotales?: number;
  preguntasAcertadas?: number;
  fechaInicio: string;
  fechaFin: string;
  desglose: DesglosePreguntaResultadoDTO[];
}
