export interface IEndpoint {
  id?: number;
  metodo: string;
  path: string;
  adminOnly: boolean;
  descripcion: string;
}

export interface IPermiso {
  id?: number;
  modulo: string;
  adminOnly?: boolean;
  fechaBajaPermiso?: string | null;
  endpoints?: IEndpoint[];
  frontendPaths?: IFrontendPath[];
}

export interface IFrontendPath {
  id: number;
  label: string;
  url: string;
  iconName: string;
  orden: number;
}

export interface IRole {
  id?: number;
  name: string;
  descripcion?: string;
  adminOnly?: boolean;
  fechaHoraBaja?: string | null;
  permisos?: IPermiso[];
}

export interface IUser {
  id: number;
  username: string;
  email: string;
  roles: string[];
  fechaHoraBaja: string | null;
  idEmpresa?: number | null;
  nombreEmpresa?: string | null;
}

export interface ICreateUserRequest {
  username: string;
  email: string;
  password?: string;
  roles: string[]; // Ahora es un arreglo estricto
  idEmpresa?: number | null;
}
