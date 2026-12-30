import { useState, useEffect, useCallback, useMemo } from "react";
import {
  Download,
  FileText,
  Filter,
  RotateCcw,
  RefreshCw,
  Building2,
  Users,
  BookOpen,
  PlayCircle,
  Award,
  CheckCircle,
  AlertCircle,
  TrendingUp,
} from "lucide-react";
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
} from "recharts";
import { notify } from "../../shared/utils/notification";
import { PageHeader, Card, colors, PrimaryBtn, OutlinedBtn, EmptyState, ProgressBar } from "../shared";
import { ReportesService } from "../../services/ReportesService";
import { CompanyService } from "../../services/CompanyService";
import {
  ReporteGlobalDTO,
  ReportesFilterParams,
} from "../../types/reportes.types";
import { IEmpresa } from "../../types/empresa.types";

import { getDefaultDateRange } from "../../shared/utils/dateFilters";

const CATEGORIAS_PREDEFINIDAS = [
  "Seguridad Minera",
  "Evacuación de Incendios",
  "Bloqueo de Energía (LOTO)",
  "Espacios Confinados",
  "Trabajo en Altura",
  "Primeros Auxilios",
  "Manejo de Sustancias Peligrosas",
];

export function GlobalReports() {
  const { startDate: defaultStart, endDate: defaultEnd } = getDefaultDateRange();
  const [reporte, setReporte] = useState<ReporteGlobalDTO | null>(null);
  const [empresas, setEmpresas] = useState<IEmpresa[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Filters state
  const [fechaInicio, setFechaInicio] = useState(defaultStart);
  const [fechaFin, setFechaFin] = useState(defaultEnd);
  const [empresaId, setEmpresaId] = useState<string>("");
  const [categoria, setCategoria] = useState<string>("");

  // Export states
  const [exportingCsv, setExportingCsv] = useState(false);
  const [exportingPdf, setExportingPdf] = useState(false);

  // Load companies for select dropdown
  useEffect(() => {
    CompanyService.getAll()
      .then((data) => setEmpresas(data || []))
      .catch((err) => console.error("Error al cargar empresas:", err));
  }, []);

  const isDateRangeInvalid = Boolean(fechaInicio && fechaFin && fechaInicio > fechaFin);

  const handleFechaInicioChange = (val: string) => {
    setFechaInicio(val);
    if (fechaFin && val && val > fechaFin) {
      notify.warning("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
    }
  };

  const handleFechaFinChange = (val: string) => {
    setFechaFin(val);
    if (fechaInicio && val && val < fechaInicio) {
      notify.warning("La fecha 'Hasta' no puede ser anterior a la fecha 'Desde'.");
    }
  };

  const activeFilters = useMemo<ReportesFilterParams>(() => {
    const filters: ReportesFilterParams = {};
    if (fechaInicio) filters.fechaInicio = fechaInicio;
    if (fechaFin) filters.fechaFin = fechaFin;
    if (empresaId) filters.empresaId = Number(empresaId);
    if (categoria) filters.categoria = categoria;
    return filters;
  }, [fechaInicio, fechaFin, empresaId, categoria]);

  const fetchGlobalData = useCallback(async (filtersToApply?: ReportesFilterParams) => {
    if (filtersToApply?.fechaInicio && filtersToApply?.fechaFin && filtersToApply.fechaInicio > filtersToApply.fechaFin) {
      setError("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const data = await ReportesService.getReporteGlobal(filtersToApply);
      setReporte(data);
    } catch (err: any) {
      console.error("Error cargando reporte global:", err);
      setError(err?.message || "No se pudo cargar el reporte global");
      notify.error(err, "Error al cargar el reporte global");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchGlobalData(activeFilters);
  }, [fetchGlobalData]);

  const handleApplyFilters = () => {
    if (isDateRangeInvalid) {
      notify.warning("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
      return;
    }
    fetchGlobalData(activeFilters);
  };

  const handleResetFilters = () => {
    setFechaInicio(defaultStart);
    setFechaFin(defaultEnd);
    setEmpresaId("");
    setCategoria("");
    fetchGlobalData({
      fechaInicio: defaultStart,
      fechaFin: defaultEnd,
    });
  };

  // Export handler
  const handleExport = async (format: "csv" | "pdf") => {
    if (isDateRangeInvalid) {
      notify.warning("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
      return;
    }
    const isCsv = format === "csv";
    if (isCsv) setExportingCsv(true);
    else setExportingPdf(true);

    const toastId = notify.loading(`Generando reporte ${format.toUpperCase()} global...`);

    try {
      const dateStr = new Date().toISOString().slice(0, 10);
      const blob = await ReportesService.exportarReporteGlobal(format, activeFilters);
      const filename = `reporte_global_${dateStr}.${format}`;
      ReportesService.descargarArchivo(blob, filename);
      notify.success(`Reporte ${format.toUpperCase()} descargado exitosamente`, { id: toastId });
    } catch (err: any) {
      console.error(`Error al exportar reporte ${format}:`, err);
      notify.error(err, `Error al exportar reporte ${format.toUpperCase()}`, { id: toastId });
    } finally {
      if (isCsv) setExportingCsv(false);
      else setExportingPdf(false);
    }
  };

  // Data for Chart
  const chartData = useMemo(() => {
    if (!reporte?.empresasDesglose) return [];
    return reporte.empresasDesglose.map((e) => ({
      name: e.razonSocial.length > 15 ? `${e.razonSocial.substring(0, 15)}...` : e.razonSocial,
      fullName: e.razonSocial,
      ejecuciones: e.ejecucionesVR,
      empleados: e.totalEmpleados,
    }));
  }, [reporte]);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Reportes Globales"
        subtitle="Métricas consolidadas de rendimiento, adopción y análisis de toda la plataforma"
        actions={
          <div className="flex items-center gap-2">
            <button
              onClick={() => handleExport("csv")}
              disabled={exportingCsv || loading}
              className="flex items-center gap-2 px-4 py-2 rounded-lg border text-sm font-medium transition-colors hover:bg-muted disabled:opacity-50 disabled:cursor-not-allowed"
              style={{ borderColor: colors.border, color: colors.textSecondary }}
            >
              {exportingCsv ? <RefreshCw className="animate-spin" size={16} /> : <Download size={16} />}
              Exportar CSV
            </button>
            <button
              onClick={() => handleExport("pdf")}
              disabled={exportingPdf || loading}
              className="flex items-center gap-2 px-4 py-2 rounded-lg border text-sm font-medium transition-colors hover:bg-muted disabled:opacity-50 disabled:cursor-not-allowed"
              style={{ borderColor: colors.border, color: colors.textSecondary }}
            >
              {exportingPdf ? <RefreshCw className="animate-spin" size={16} /> : <FileText size={16} />}
              Exportar PDF
            </button>
            <button
              onClick={() => fetchGlobalData(activeFilters)}
              disabled={loading}
              title="Actualizar datos"
              className="p-2 rounded-lg border transition-colors hover:bg-muted disabled:opacity-50"
              style={{ borderColor: colors.border, color: colors.textSecondary }}
            >
              <RefreshCw className={loading ? "animate-spin" : ""} size={16} />
            </button>
          </div>
        }
      />

      {/* Filter Bar */}
      <div
        className="bg-card rounded-xl border p-4 shadow-sm flex flex-wrap items-end gap-4"
        style={{ borderColor: colors.border }}
      >
        {/* Date From */}
        <div className="flex flex-col gap-1 min-w-[140px]">
          <label className="text-xs font-semibold uppercase tracking-wider" style={{ color: isDateRangeInvalid ? colors.error : colors.textSecondary }}>
            Desde
          </label>
          <input
            type="date"
            value={fechaInicio}
            max={fechaFin || undefined}
            onChange={(e) => handleFechaInicioChange(e.target.value)}
            className={`px-3 py-1.5 rounded-lg border text-sm outline-none bg-card ${isDateRangeInvalid ? "border-red-500 ring-1 ring-red-500" : ""}`}
            style={{ borderColor: isDateRangeInvalid ? colors.error : colors.border, color: colors.textPrimary }}
          />
        </div>

        {/* Date To */}
        <div className="flex flex-col gap-1 min-w-[140px]">
          <label className="text-xs font-semibold uppercase tracking-wider" style={{ color: isDateRangeInvalid ? colors.error : colors.textSecondary }}>
            Hasta
          </label>
          <input
            type="date"
            value={fechaFin}
            min={fechaInicio || undefined}
            onChange={(e) => handleFechaFinChange(e.target.value)}
            className={`px-3 py-1.5 rounded-lg border text-sm outline-none bg-card ${isDateRangeInvalid ? "border-red-500 ring-1 ring-red-500" : ""}`}
            style={{ borderColor: isDateRangeInvalid ? colors.error : colors.border, color: colors.textPrimary }}
          />
        </div>

        {/* Empresa */}
        <div className="flex flex-col gap-1 min-w-[180px]">
          <label className="text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>
            Empresa
          </label>
          <select
            value={empresaId}
            onChange={(e) => setEmpresaId(e.target.value)}
            className="px-3 py-2 rounded-lg border text-sm outline-none bg-card cursor-pointer"
            style={{ borderColor: colors.border, color: colors.textPrimary }}
          >
            <option value="">Todas las empresas</option>
            {empresas.map((emp) => (
              <option key={emp.idEmpresa} value={emp.idEmpresa}>
                {emp.razonSocialEmpresa || emp.nombreComercial || `Empresa #${emp.idEmpresa}`}
              </option>
            ))}
          </select>
        </div>

        {/* Categoría */}
        <div className="flex flex-col gap-1 min-w-[180px]">
          <label className="text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>
            Categoría
          </label>
          <select
            value={categoria}
            onChange={(e) => setCategoria(e.target.value)}
            className="px-3 py-2 rounded-lg border text-sm outline-none bg-card cursor-pointer"
            style={{ borderColor: colors.border, color: colors.textPrimary }}
          >
            <option value="">Todas las categorías</option>
            {CATEGORIAS_PREDEFINIDAS.map((cat) => (
              <option key={cat} value={cat}>
                {cat}
              </option>
            ))}
          </select>
        </div>

        {/* Buttons */}
        <div className="flex items-center gap-2">
          <PrimaryBtn onClick={handleApplyFilters} disabled={loading} className="py-2">
            <Filter size={14} /> Aplicar
          </PrimaryBtn>
          <button
            onClick={handleResetFilters}
            disabled={loading}
            className="flex items-center gap-1 px-3 py-2 rounded-lg border text-sm font-medium hover:bg-muted transition-colors"
            style={{ borderColor: colors.border, color: colors.textSecondary }}
          >
            <RotateCcw size={14} /> Limpiar
          </button>
        </div>
      </div>

      {/* Error state */}
      {error && (
        <div className="p-4 rounded-xl border border-red-500 bg-red-500/10 text-red-600 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <AlertCircle size={20} />
            <span className="text-sm font-medium">{error}</span>
          </div>
          <OutlinedBtn onClick={() => fetchGlobalData(activeFilters)}>Reintentar</OutlinedBtn>
        </div>
      )}

      {/* KPI Summary Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-5 gap-4">
        <div className="bg-card rounded-xl border p-5 shadow-sm" style={{ borderColor: colors.border }}>
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>
              Empresas Activas
            </span>
            <Building2 size={18} style={{ color: colors.primary }} />
          </div>
          <div className="text-2xl font-bold mt-2" style={{ color: colors.textPrimary }}>
            {reporte?.totalEmpresasActivas ?? 0}
          </div>
        </div>

        <div className="bg-card rounded-xl border p-5 shadow-sm" style={{ borderColor: colors.border }}>
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>
              Empleados
            </span>
            <Users size={18} style={{ color: colors.secondary }} />
          </div>
          <div className="text-2xl font-bold mt-2" style={{ color: colors.secondary }}>
            {reporte?.totalEmpleadosRegistrados ?? 0}
          </div>
        </div>

        <div className="bg-card rounded-xl border p-5 shadow-sm" style={{ borderColor: colors.border }}>
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>
              Programas Activos
            </span>
            <BookOpen size={18} style={{ color: "#8B5CF6" }} />
          </div>
          <div className="text-2xl font-bold mt-2" style={{ color: "#8B5CF6" }}>
            {reporte?.totalProgramasActivos ?? 0}
          </div>
        </div>

        <div className="bg-card rounded-xl border p-5 shadow-sm" style={{ borderColor: colors.border }}>
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>
              Sesiones VR
            </span>
            <PlayCircle size={18} style={{ color: colors.success }} />
          </div>
          <div className="text-2xl font-bold mt-2" style={{ color: colors.success }}>
            {reporte?.totalSimulacionesEjecutadas ?? 0}
          </div>
        </div>

        <div className="bg-card rounded-xl border p-5 shadow-sm" style={{ borderColor: colors.border }}>
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>
              Tasa Aprobación VR
            </span>
            <TrendingUp size={18} style={{ color: colors.success }} />
          </div>
          <div className="text-2xl font-bold mt-2" style={{ color: colors.success }}>
            {reporte?.tasaAprobacionVR != null ? `${reporte.tasaAprobacionVR.toFixed(1)}%` : "-"}
          </div>
        </div>
      </div>

      {/* Secondary Metrics Bar */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div className="bg-card rounded-xl border p-4 shadow-sm flex items-center justify-between" style={{ borderColor: colors.border }}>
          <div className="flex items-center gap-3">
            <div className="p-2 rounded-lg bg-blue-500/10 text-blue-600">
              <Award size={20} />
            </div>
            <div>
              <div className="text-xs" style={{ color: colors.textSecondary }}>Exámenes Rendidos</div>
              <div className="text-xl font-bold" style={{ color: colors.textPrimary }}>
                {reporte?.totalExamenesRendidos ?? 0}
              </div>
            </div>
          </div>
        </div>

        <div className="bg-card rounded-xl border p-4 shadow-sm flex items-center justify-between" style={{ borderColor: colors.border }}>
          <div className="flex items-center gap-3">
            <div className="p-2 rounded-lg bg-emerald-500/10 text-emerald-600">
              <CheckCircle size={20} />
            </div>
            <div>
              <div className="text-xs" style={{ color: colors.textSecondary }}>Tasa Aprobación Exámenes</div>
              <div className="text-xl font-bold" style={{ color: colors.success }}>
                {reporte?.tasaAprobacionExamenes != null ? `${reporte.tasaAprobacionExamenes.toFixed(1)}%` : "-"}
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Chart: VR Sessions by Company */}
      {chartData.length > 0 && (
        <Card className="p-5">
          <h3 className="font-semibold mb-4 text-base" style={{ color: colors.textPrimary }}>
            Ejecuciones VR por Empresa
          </h3>
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData} margin={{ top: 10, right: 30, left: 0, bottom: 25 }}>
                <CartesianGrid strokeDasharray="3 3" stroke={colors.border} />
                <XAxis
                  dataKey="name"
                  tick={{ fontSize: 11, fill: colors.textSecondary }}
                  angle={-15}
                  textAnchor="end"
                />
                <YAxis tick={{ fontSize: 11, fill: colors.textSecondary }} />
                <Tooltip
                  contentStyle={{
                    backgroundColor: colors.white,
                    color: colors.textPrimary,
                    border: `1px solid ${colors.border}`,
                    borderRadius: 8,
                  }}
                  formatter={(value: any, name: string) => [
                    value,
                    name === "ejecuciones" ? "Ejecuciones VR" : "Empleados",
                  ]}
                  labelFormatter={(label, items) => {
                    const item = items?.[0]?.payload;
                    return item?.fullName || label;
                  }}
                />
                <Bar dataKey="ejecuciones" fill={colors.primary} radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>
      )}

      {/* Table: Breakdown by Empresa */}
      <Card className="p-0 overflow-hidden">
        <div className="p-5 border-b flex items-center justify-between" style={{ borderColor: colors.border }}>
          <div>
            <h3 className="font-semibold text-base" style={{ color: colors.textPrimary }}>
              Desglose por Empresa
            </h3>
            <p className="text-xs mt-0.5" style={{ color: colors.textSecondary }}>
              Rendimiento y adopción de simulaciones por organización minera
            </p>
          </div>
        </div>

        {!reporte?.empresasDesglose || reporte.empresasDesglose.length === 0 ? (
          <div className="p-8">
            <EmptyState
              title="No hay empresas en el reporte"
              subtitle="No se registraron datos de empresas para los filtros seleccionados"
            />
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead style={{ backgroundColor: "var(--muted)", borderBottom: `1px solid ${colors.border}` }}>
                <tr>
                  <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>ID</th>
                  <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Empresa</th>
                  <th className="px-5 py-3 text-center text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Empleados</th>
                  <th className="px-5 py-3 text-center text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Programas</th>
                  <th className="px-5 py-3 text-center text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Ejecuciones VR</th>
                  <th className="px-5 py-3 text-center text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Promedio Nota</th>
                </tr>
              </thead>
              <tbody>
                {reporte.empresasDesglose.map((e) => (
                  <tr
                    key={e.empresaId}
                    className="transition-colors hover:bg-muted/40"
                    style={{ borderBottom: `1px solid ${colors.border}` }}
                  >
                    <td className="px-5 py-3.5 font-mono text-xs" style={{ color: colors.textSecondary }}>
                      #{e.empresaId}
                    </td>
                    <td className="px-5 py-3.5 font-medium" style={{ color: colors.textPrimary }}>
                      {e.razonSocial}
                    </td>
                    <td className="px-5 py-3.5 text-center font-semibold" style={{ color: colors.textPrimary }}>
                      {e.totalEmpleados}
                    </td>
                    <td className="px-5 py-3.5 text-center font-semibold" style={{ color: colors.secondary }}>
                      {e.totalProgramas}
                    </td>
                    <td className="px-5 py-3.5 text-center font-semibold" style={{ color: colors.primary }}>
                      {e.ejecucionesVR}
                    </td>
                    <td className="px-5 py-3.5 text-center font-bold" style={{ color: colors.success }}>
                      {e.promedioNota != null ? e.promedioNota.toFixed(1) : "-"}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      {/* Table: Breakdown by Simulation */}
      <Card className="p-0 overflow-hidden">
        <div className="p-5 border-b flex items-center justify-between" style={{ borderColor: colors.border }}>
          <div>
            <h3 className="font-semibold text-base" style={{ color: colors.textPrimary }}>
              Desglose por Simulación
            </h3>
            <p className="text-xs mt-0.5" style={{ color: colors.textSecondary }}>
              Uso, dificultad y tasas de aprobación por módulo de simulación VR
            </p>
          </div>
        </div>

        {!reporte?.simulacionesDesglose || reporte.simulacionesDesglose.length === 0 ? (
          <div className="p-8">
            <EmptyState
              title="No hay simulaciones en el reporte"
              subtitle="No se registraron datos de simulaciones para los filtros seleccionados"
            />
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead style={{ backgroundColor: "var(--muted)", borderBottom: `1px solid ${colors.border}` }}>
                <tr>
                  <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>ID</th>
                  <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Simulación</th>
                  <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Dificultad</th>
                  <th className="px-5 py-3 text-center text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Total Ejecuciones</th>
                  <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider w-48" style={{ color: colors.textSecondary }}>Tasa de Aprobación</th>
                </tr>
              </thead>
              <tbody>
                {reporte.simulacionesDesglose.map((s) => (
                  <tr
                    key={s.idCapacitacion}
                    className="transition-colors hover:bg-muted/40"
                    style={{ borderBottom: `1px solid ${colors.border}` }}
                  >
                    <td className="px-5 py-3.5 font-mono text-xs" style={{ color: colors.textSecondary }}>
                      #{s.idCapacitacion}
                    </td>
                    <td className="px-5 py-3.5 font-medium" style={{ color: colors.textPrimary }}>
                      {s.nombre}
                    </td>
                    <td className="px-5 py-3.5">
                      <span
                        className="inline-flex items-center px-2 py-0.5 rounded text-xs font-medium uppercase"
                        style={{
                          backgroundColor:
                            s.dificultad?.toUpperCase() === "ALTA"
                              ? "rgba(239, 68, 68, 0.15)"
                              : s.dificultad?.toUpperCase() === "MEDIA"
                              ? "rgba(234, 179, 8, 0.15)"
                              : "rgba(34, 197, 94, 0.15)",
                          color:
                            s.dificultad?.toUpperCase() === "ALTA"
                              ? "#EF4444"
                              : s.dificultad?.toUpperCase() === "MEDIA"
                              ? "#EAB308"
                              : "#22C55E",
                        }}
                      >
                        {s.dificultad || "N/A"}
                      </span>
                    </td>
                    <td className="px-5 py-3.5 text-center font-semibold" style={{ color: colors.textPrimary }}>
                      {s.totalEjecuciones}
                    </td>
                    <td className="px-5 py-3.5">
                      <div className="flex items-center gap-2">
                        <div className="flex-1">
                          <ProgressBar
                            value={s.tasaAprobacion || 0}
                            color={
                              (s.tasaAprobacion || 0) >= 80
                                ? colors.success
                                : (s.tasaAprobacion || 0) >= 60
                                ? colors.secondary
                                : colors.error
                            }
                          />
                        </div>
                        <span
                          className="text-xs font-semibold w-12 text-right"
                          style={{
                            color:
                              (s.tasaAprobacion || 0) >= 80
                                ? colors.success
                                : (s.tasaAprobacion || 0) >= 60
                                ? colors.secondary
                                : colors.error,
                          }}
                        >
                          {s.tasaAprobacion != null ? `${s.tasaAprobacion.toFixed(1)}%` : "-"}
                        </span>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>
    </div>
  );
}
