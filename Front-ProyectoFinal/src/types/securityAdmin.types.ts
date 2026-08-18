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
  fechaBajaPermiso?: string | null;
  endpoints?: IEndpoint[];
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
  fechaHoraBaja?: string | null;
  permisos?: IPermiso[];
  frontendPaths?: IFrontendPath[];
}

export interface IUser {
  id: number;
  username: string;
  email: string;
  roles: string[];
  fechaHoraBaja: string | null;
}

export interface ICreateUserRequest {
  username: string;
  email: string;
  password?: string;
  roles: string[]; // Ahora es un arreglo estricto
}
