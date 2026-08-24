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
