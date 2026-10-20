import { apiService } from './ApiService';

export interface PlantillaCertificadoDto {
  id?: number | null;
  titulo: string;
  subtitulo?: string;
  textoAcreditacion?: string;
  piePagina?: string;
  logoUrl?: string;
  firma1Nombre?: string;
  firma1Cargo?: string;
  firma1Imagen?: string;
  firma2Nombre?: string;
  firma2Cargo?: string;
  firma2Imagen?: string;
  selloTexto?: string;
  mostrarNota?: boolean;
  mostrarFecha?: boolean;
  mostrarCodigoValidacion?: boolean;
  esPersonalizada?: boolean;
  empresaId?: number | null;
  nombreEmpresa?: string;
  fechaActualizacion?: string;
}

export const PlantillaCertificadoService = {
  /**
   * Obtiene la plantilla base / modelo global de certificados (Admin del Sistema)
   */
  getBaseTemplate: async (): Promise<PlantillaCertificadoDto> => {
    return apiService.get<PlantillaCertificadoDto>('/admin/plantilla-certificado');
  },

  /**
   * Actualiza la plantilla base / modelo global de certificados (Admin del Sistema)
   */
  updateBaseTemplate: async (data: PlantillaCertificadoDto): Promise<PlantillaCertificadoDto> => {
    return apiService.put<PlantillaCertificadoDto>('/admin/plantilla-certificado', data);
  },

  /**
   * Obtiene la plantilla de certificado de la empresa en sesión.
   * Si la empresa aún no la ha modificado, devuelve la plantilla base sugerida (esPersonalizada: false).
   */
  getCompanyTemplate: async (): Promise<PlantillaCertificadoDto> => {
    return apiService.get<PlantillaCertificadoDto>('/empresa/plantilla-certificado');
  },

  /**
   * Guarda o actualiza la plantilla de certificado personalizada de la empresa en sesión.
   */
  updateCompanyTemplate: async (data: PlantillaCertificadoDto): Promise<PlantillaCertificadoDto> => {
    return apiService.put<PlantillaCertificadoDto>('/empresa/plantilla-certificado', data);
  },

  /**
   * Restaura la plantilla de la empresa a la plantilla modelo base del sistema.
   */
  resetToDefaultCompanyTemplate: async (): Promise<PlantillaCertificadoDto> => {
    return apiService.post<PlantillaCertificadoDto>('/empresa/plantilla-certificado/restaurar-base', {});
  },

  /**
   * Obtiene la lista de coordinadores de la empresa y sus firmas digitales asociadas.
   */
  getCompanyCoordinators: async (): Promise<CoordinadorFirmaDto[]> => {
    return apiService.get<CoordinadorFirmaDto[]>('/empresa/coordinadores-firmas');
  },

  /**
   * Actualiza la firma digital y cargo del coordinador por parte del admin de empresa.
   */
  updateCoordinatorSignature: async (idCoordinador: number, data: Partial<CoordinadorFirmaDto>): Promise<CoordinadorFirmaDto> => {
    return apiService.put<CoordinadorFirmaDto>(`/empresa/coordinadores-firmas/${idCoordinador}`, data);
  },

  /**
   * Elimina la firma digital de un coordinador.
   */
  deleteCoordinatorSignature: async (idCoordinador: number): Promise<{ message: string }> => {
    return apiService.delete<{ message: string }>(`/empresa/coordinadores-firmas/${idCoordinador}/firma`);
  },

  /**
   * Permite que el usuario autenticado (si es coordinador) actualice su propia firma desde su perfil.
   */
  updateMySignature: async (data: { firmaDigital?: string; cargoFirmante?: string }): Promise<{ message: string }> => {
    return apiService.put<{ message: string }>('/profile/firma', data);
  },
};

export interface CoordinadorFirmaDto {
  idCoordinador: number;
  nombre: string;
  apellido: string;
  email?: string;
  username?: string;
  cargoFirmante?: string;
  tieneFirma: boolean;
  firmaDigital?: string;
}

