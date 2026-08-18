import { apiService } from './ApiService';

export interface FrontendPath {
  label: string;
  url: string;
  iconName: string;
  orden: number;
}

export const PathService = {
  getMyPaths: async (role: string): Promise<FrontendPath[]> => {
    return apiService.get<FrontendPath[]>(`/paths/my-paths?role=${encodeURIComponent(role)}`);
  }
};
