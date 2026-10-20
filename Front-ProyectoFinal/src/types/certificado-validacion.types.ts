export interface IFirmanteValidacion {
  nombre: string;
  cargo: string;
  tipo: string;
  firmaRegistrada: boolean;
  estadoFirma: string;
}

export interface ICertificadoValidacionResponse {
  valido: boolean;
  mensaje: string;
  codigoValidacion?: string;
  nombreEmpleado?: string;
  dniEmpleado?: string;
  nombrePrograma?: string;
  nombreEmpresa?: string;
  notaFinal?: number;
  fechaEmision?: string;
  hashSha256?: string;
  estado: "VÁLIDO Y VIGENTE" | "NO_ENCONTRADO" | "ALTERADO_O_NO_REGISTRADO" | "INVÁLIDO" | "ERROR_ARCHIVO";
  firmantes?: IFirmanteValidacion[];
  metodoSeguridad?: string;
}
