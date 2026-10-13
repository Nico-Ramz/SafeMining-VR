import { describe, it, expect, vi, beforeEach } from 'vitest';
import { DashboardService } from '../services/DashboardService';
import { ReportesService } from '../services/ReportesService';
import { AuditoriaService } from '../services/AuditoriaService';
import { apiService } from '../services/ApiService';

vi.mock('../services/ApiService', () => ({
  apiService: {
    get: vi.fn().mockResolvedValue({}),
    getBlob: vi.fn().mockResolvedValue(new Blob()),
  },
}));

describe('Frontend Date Range Validation in Services', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  describe('DashboardService', () => {
    it('debe rechazar cuando startDate es posterior a endDate en SysAdmin', async () => {
      await expect(
        DashboardService.getSysAdminDashboard({
          startDate: '2026-04-10',
          endDate: '2026-04-05',
        })
      ).rejects.toThrow("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
      expect(apiService.get).not.toHaveBeenCalled();
    });

    it('debe rechazar cuando startDate es posterior a endDate en Company', async () => {
      await expect(
        DashboardService.getCompanyDashboard({
          startDate: '2026-04-10',
          endDate: '2026-04-05',
        })
      ).rejects.toThrow("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
      expect(apiService.get).not.toHaveBeenCalled();
    });

    it('debe rechazar cuando startDate es posterior a endDate en Coordinator', async () => {
      await expect(
        DashboardService.getCoordinatorDashboard({
          startDate: '2026-04-10',
          endDate: '2026-04-05',
        })
      ).rejects.toThrow("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
      expect(apiService.get).not.toHaveBeenCalled();
    });

    it('debe permitir cuando startDate <= endDate', async () => {
      await DashboardService.getSysAdminDashboard({
        startDate: '2026-04-01',
        endDate: '2026-04-01',
      });
      expect(apiService.get).toHaveBeenCalledWith('/dashboard/sistema?startDate=2026-04-01&endDate=2026-04-01');
    });
  });

  describe('ReportesService', () => {
    it('debe rechazar en getReporteGlobal cuando fechaInicio > fechaFin', async () => {
      await expect(
        ReportesService.getReporteGlobal({
          fechaInicio: '2026-05-15',
          fechaFin: '2026-05-01',
        })
      ).rejects.toThrow("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
      expect(apiService.get).not.toHaveBeenCalled();
    });

    it('debe rechazar en exportarReporteGlobal cuando fechaInicio > fechaFin', async () => {
      await expect(
        ReportesService.exportarReporteGlobal('csv', {
          fechaInicio: '2026-05-15',
          fechaFin: '2026-05-01',
        })
      ).rejects.toThrow("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
      expect(apiService.getBlob).not.toHaveBeenCalled();
    });

    it('debe permitir fechaInicio <= fechaFin en ReporteGlobal', async () => {
      await ReportesService.getReporteGlobal({
        fechaInicio: '2026-05-01',
        fechaFin: '2026-05-15',
      });
      expect(apiService.get).toHaveBeenCalledWith('/reportes/global?fechaInicio=2026-05-01&fechaFin=2026-05-15');
    });
  });

  describe('AuditoriaService', () => {
    it('debe rechazar en getHistorial cuando from > to', async () => {
      await expect(
        AuditoriaService.getHistorial('2026-06-20', '2026-06-10')
      ).rejects.toThrow("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
      expect(apiService.get).not.toHaveBeenCalled();
    });

    it('debe permitir cuando from <= to', async () => {
      await AuditoriaService.getHistorial('2026-06-10', '2026-06-20');
      expect(apiService.get).toHaveBeenCalledWith('/auditoria?from=2026-06-10&to=2026-06-20');
    });

    it('debe permitir cuando solo se pasa una fecha o ninguna', async () => {
      await AuditoriaService.getHistorial('2026-06-10');
      expect(apiService.get).toHaveBeenCalledWith('/auditoria?from=2026-06-10');
    });
  });
});
