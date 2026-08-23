export interface IEmpresa {
  idEmpresa: number;
  razonSocialEmpresa: string;
  nombreComercial?: string;
  mailEmpresa: string;
  cuitEmpresa: string;
  fechaAltaEmpresa?: string;
  fechaBajaEmpresa?: string | null;
  activo?: boolean;
}

export interface IEmpresaRequest {
  razonSocialEmpresa: string;
  nombreComercial?: string;
  mailEmpresa: string;
  cuitEmpresa: string;
  activo?: boolean;
}
