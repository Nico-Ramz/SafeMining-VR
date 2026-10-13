import { apiService } from "./ApiService";

export interface PlantillaCorreoDto {
  id?: number;
  tipoCorreo: string;
  nombreDescriptivo: string;
  descripcion: string;
  asunto: string;
  tituloEncabezado: string;
  cuerpoHtml: string;
  variablesDisponibles: string;
  esPersonalizada: boolean;
  nombreEmpresa?: string;
  fechaActualizacion?: string;
}

export const PlantillaCorreoService = {
  // --- ADMINISTRADOR DE SISTEMA (Plantillas Base) ---
  getBaseTemplates: async (): Promise<PlantillaCorreoDto[]> => {
    return await apiService.get<PlantillaCorreoDto[]>("/admin/plantillas-correo", true);
  },

  getBaseTemplate: async (tipoCorreo: string): Promise<PlantillaCorreoDto> => {
    return await apiService.get<PlantillaCorreoDto>(`/admin/plantillas-correo/${tipoCorreo}`, true);
  },

  updateBaseTemplate: async (tipoCorreo: string, data: Partial<PlantillaCorreoDto>): Promise<PlantillaCorreoDto> => {
    return await apiService.put<PlantillaCorreoDto>(`/admin/plantillas-correo/${tipoCorreo}`, data, true);
  },

  // --- ADMINISTRADOR DE EMPRESA (Personalizadas o Sugerencias Base) ---
  getCompanyTemplates: async (): Promise<PlantillaCorreoDto[]> => {
    return await apiService.get<PlantillaCorreoDto[]>("/empresa/plantillas-correo", true);
  },

  getCompanyTemplate: async (tipoCorreo: string): Promise<PlantillaCorreoDto> => {
    return await apiService.get<PlantillaCorreoDto>(`/empresa/plantillas-correo/${tipoCorreo}`, true);
  },

  updateCompanyTemplate: async (tipoCorreo: string, data: Partial<PlantillaCorreoDto>): Promise<PlantillaCorreoDto> => {
    return await apiService.put<PlantillaCorreoDto>(`/empresa/plantillas-correo/${tipoCorreo}`, data, true);
  },

  resetCompanyTemplate: async (tipoCorreo: string): Promise<PlantillaCorreoDto> => {
    return await apiService.post<PlantillaCorreoDto>(`/empresa/plantillas-correo/${tipoCorreo}/restaurar-base`, {}, true);
  }
};
