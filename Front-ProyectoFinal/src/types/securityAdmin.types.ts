export interface IRole {
  id: number;
  name: string;
  fechaHoraBaja: string | null;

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
