export interface IEmpresa {
  idEmpresa: number;
  razonSocialEmpresa: string;
  mailEmpresa: string;
  cuitEmpresa: string;
  fechaAltaEmpresa?: string;
  fechaBajaEmpresa?: string | null;
  activo?: boolean;
}

export interface IEmpresaRequest {
  razonSocialEmpresa: string;
  mailEmpresa: string;
  cuitEmpresa: string;
}
