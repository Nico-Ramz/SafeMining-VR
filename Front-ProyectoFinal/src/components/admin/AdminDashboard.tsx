import { useState, useEffect, useCallback } from "react";
import { useNavigate } from "react-router-dom";
import { Building2, Play, Users, ClipboardList, Award, RefreshCw, AlertCircle } from "lucide-react";
import { TextField, CircularProgress, Alert, Button } from "@mui/material";
import {
  LineChart,
  Line,
  BarChart,
  Bar,
  PieChart,
  Pie,
  Cell,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  Legend,
} from "recharts";
import { PageHeader, StatCard, StatusBadge, colors, Card } from "../shared";
import { DashboardService } from "../../services/DashboardService";
import { SysAdminDashboardDTO } from "../../types/dashboard.types";
import { notify } from "../../shared/utils/notification";

import { getDefaultDateRange } from "../../shared/utils/dateFilters";

const PIE_COLORS = ["#3B82F6", "#10B981", "#F59E0B", "#EF4444", "#8B5CF6", "#06B6D4"];

export function AdminDashboard() {
  const navigate = useNavigate();
  const { startDate: defaultStart, endDate: defaultEnd } = getDefaultDateRange();
  const [startDate, setStartDate] = useState<string>(defaultStart);
  const [endDate, setEndDate] = useState<string>(defaultEnd);
  const [data, setData] = useState<SysAdminDashboardDTO | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  const isDateRangeInvalid = Boolean(startDate && endDate && startDate > endDate);

  const handleStartDateChange = (val: string) => {
    setStartDate(val);
    if (endDate && val && val > endDate) {
      notify.warning("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
    }
  };

  const handleEndDateChange = (val: string) => {
    setEndDate(val);
    if (startDate && val && val < startDate) {
      notify.warning("La fecha 'Hasta' no puede ser anterior a la fecha 'Desde'.");
    }
  };

  const fetchDashboardData = useCallback(async () => {
    if (startDate && endDate && startDate > endDate) {
      setError("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
      return;
    }
    try {
      setLoading(true);
      setError(null);
      const filters = {
        startDate: startDate || undefined,
        endDate: endDate || undefined,
      };
      const response = await DashboardService.getSysAdminDashboard(filters);
      setData(response);
    } catch (err: any) {
      console.error("Error al cargar dashboard de SysAdmin:", err);
      setError(err?.message || "No se pudo cargar la información del tablero del sistema");
    } finally {
      setLoading(false);
    }
  }, [startDate, endDate]);

  useEffect(() => {
    fetchDashboardData();
  }, [fetchDashboardData]);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Panel del Sistema"
        subtitle="Resumen global de adopción, rendimiento y estadísticas de SafeMining VR"
        actions={
          <Button
            variant="outlined"
            size="small"
            startIcon={<RefreshCw size={16} />}
            onClick={fetchDashboardData}
            disabled={loading}
            sx={{
              textTransform: "none",
              borderRadius: "0.5rem",
              borderColor: colors.border,
              color: colors.textPrimary,
              "&:hover": { borderColor: colors.primary, backgroundColor: "rgba(59, 130, 246, 0.05)" },
            }}
          >
            Actualizar
          </Button>
        }
      />

      {/* Date Filters */}
      <div className="flex flex-wrap items-center gap-4 p-4 rounded-xl border bg-card" style={{ borderColor: colors.border }}>
        <TextField
          label="Fecha Desde"
          type="date"
          size="small"
          value={startDate}
          onChange={(e) => handleStartDateChange(e.target.value)}
          inputProps={{ max: endDate || undefined }}
          error={isDateRangeInvalid}
          helperText={isDateRangeInvalid ? "No puede ser posterior a Hasta" : undefined}
          InputLabelProps={{ shrink: true }}
          sx={{
            minWidth: 180,
            "& .MuiOutlinedInput-root": { borderRadius: "0.5rem", backgroundColor: colors.white, color: colors.textPrimary },
            "& .MuiOutlinedInput-notchedOutline": { borderColor: isDateRangeInvalid ? colors.error : colors.border },
            "& .MuiInputLabel-root": { color: isDateRangeInvalid ? colors.error : colors.textSecondary },
          }}
        />
        <TextField
          label="Fecha Hasta"
          type="date"
          size="small"
          value={endDate}
          onChange={(e) => handleEndDateChange(e.target.value)}
          inputProps={{ min: startDate || undefined }}
          error={isDateRangeInvalid}
          helperText={isDateRangeInvalid ? "No puede ser anterior a Desde" : undefined}
          InputLabelProps={{ shrink: true }}
          sx={{
            minWidth: 180,
            "& .MuiOutlinedInput-root": { borderRadius: "0.5rem", backgroundColor: colors.white, color: colors.textPrimary },
            "& .MuiOutlinedInput-notchedOutline": { borderColor: isDateRangeInvalid ? colors.error : colors.border },
            "& .MuiInputLabel-root": { color: isDateRangeInvalid ? colors.error : colors.textSecondary },
          }}
        />
        {(startDate !== defaultStart || endDate !== defaultEnd) && (
          <Button
            size="small"
            variant="text"
            onClick={() => {
              setStartDate(defaultStart);
              setEndDate(defaultEnd);
            }}
            sx={{ textTransform: "none", color: colors.textSecondary }}
          >
            Restablecer período por defecto
          </Button>
        )}
      </div>

      {/* Error Alert */}
      {error && (
        <Alert severity="error" icon={<AlertCircle size={20} />} onClose={() => setError(null)}>
          {error}
        </Alert>
      )}

      {/* Loading Indicator */}
      {loading && !data && (
        <div className="flex flex-col items-center justify-center py-24">
          <CircularProgress size={48} sx={{ color: colors.primary }} />
          <p className="mt-4 text-sm font-medium" style={{ color: colors.textSecondary }}>
            Cargando métricas del sistema...
          </p>
        </div>
      )}

      {/* Main Content */}
      {data && (
        <>
          {/* KPI Cards */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
            <StatCard
              label="Empresas Activas"
              value={data.empresasActivas?.toLocaleString() ?? 0}
              icon={<Building2 size={22} />}
              trend={data.tendenciaEmpresas}
            />
            <StatCard
              label="Sesiones VR Totales"
              value={data.sesionesVRTotales?.toLocaleString() ?? 0}
              icon={<Play size={22} />}
              color={colors.secondary}
              trend={data.tendenciaSesiones}
            />
            <StatCard
              label="Usuarios Activos"
              value={data.usuariosActivos?.toLocaleString() ?? 0}
              icon={<Users size={22} />}
              trend={data.tendenciaUsuarios}
            />
            <StatCard
              label="Programas en Progreso"
              value={data.programasEnProgreso?.toLocaleString() ?? 0}
              icon={<ClipboardList size={22} />}
              trend={data.tendenciaProgramas}
            />
            <StatCard
              label="Tasa Aprobación Global"
              value={`${(data.tasaAprobacionGlobal ?? 0).toFixed(1)}%`}
              icon={<Award size={22} />}
              color={colors.success}
            />
          </div>

          {/* Charts Row */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
            {/* Chart 1: LineChart - VR Executions Timeline */}
            <Card className="lg:col-span-2">
              <div className="flex items-center justify-between mb-4">
                <h3 className="font-semibold" style={{ color: colors.textPrimary }}>
                  Ejecuciones de Sesiones VR – Últimos 30 Días
                </h3>
                <span className="text-xs font-medium px-2 py-0.5 rounded" style={{ backgroundColor: "rgba(59, 130, 246, 0.1)", color: colors.primary }}>
                  Tendencia Diaria
                </span>
              </div>
              {data.ejecucionesPorFecha && data.ejecucionesPorFecha.length > 0 ? (
                <ResponsiveContainer width="100%" height={240}>
                  <LineChart data={data.ejecucionesPorFecha} margin={{ top: 10, right: 20, left: 0, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke={colors.border} />
                    <XAxis dataKey="label" tick={{ fontSize: 11, fill: colors.textSecondary }} />
                    <YAxis tick={{ fontSize: 11, fill: colors.textSecondary }} allowDecimals={false} />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: colors.white,
                        color: colors.textPrimary,
                        border: `1px solid ${colors.border}`,
                        borderRadius: 8,
                        boxShadow: "0 4px 12px rgba(0,0,0,0.1)",
                      }}
                      labelStyle={{ color: colors.textPrimary, fontWeight: 600 }}
                    />
                    <Legend verticalAlign="top" height={36} />
                    <Line
                      type="monotone"
                      dataKey="sessions"
                      name="Sesiones VR"
                      stroke={colors.primary}
                      strokeWidth={2.5}
                      dot={{ r: 3, fill: colors.primary }}
                      activeDot={{ r: 5 }}
                    />
                  </LineChart>
                </ResponsiveContainer>
              ) : (
                <div className="h-60 flex items-center justify-center text-sm" style={{ color: colors.textSecondary }}>
                  No hay datos de sesiones para el período seleccionado
                </div>
              )}
            </Card>

            {/* Chart 2: PieChart - Status Distribution */}
            <Card>
              <h3 className="font-semibold mb-4" style={{ color: colors.textPrimary }}>
                Distribución de Programas
              </h3>
              {data.distribucionProgramas && data.distribucionProgramas.length > 0 ? (
                <ResponsiveContainer width="100%" height={240}>
                  <PieChart>
                    <Pie
                      data={data.distribucionProgramas}
                      cx="50%"
                      cy="45%"
                      innerRadius={50}
                      outerRadius={75}
                      paddingAngle={4}
                      dataKey="value"
                      nameKey="name"
                    >
                      {data.distribucionProgramas.map((entry, index) => (
                        <Cell key={`cell-${index}`} fill={entry.color || PIE_COLORS[index % PIE_COLORS.length]} />
                      ))}
                    </Pie>
                    <Tooltip
                      contentStyle={{
                        backgroundColor: colors.white,
                        color: colors.textPrimary,
                        border: `1px solid ${colors.border}`,
                        borderRadius: 8,
                      }}
                    />
                    <Legend verticalAlign="bottom" height={40} iconType="circle" wrapperStyle={{ fontSize: "11px" }} />
                  </PieChart>
                </ResponsiveContainer>
              ) : (
                <div className="h-60 flex items-center justify-center text-sm" style={{ color: colors.textSecondary }}>
                  No hay datos de distribución disponibles
                </div>
              )}
            </Card>
          </div>

          {/* Chart 3 & Tables Row */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
            {/* Chart 3: BarChart - Sessions by Company */}
            <Card className="lg:col-span-1">
              <h3 className="font-semibold mb-4" style={{ color: colors.textPrimary }}>
                Sesiones por Empresa
              </h3>
              {data.sesionesPorEmpresa && data.sesionesPorEmpresa.length > 0 ? (
                <ResponsiveContainer width="100%" height={280}>
                  <BarChart data={data.sesionesPorEmpresa} layout="vertical" margin={{ left: 10, right: 20 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke={colors.border} horizontal={false} />
                    <XAxis type="number" tick={{ fontSize: 10, fill: colors.textSecondary }} allowDecimals={false} />
                    <YAxis type="category" dataKey="company" width={100} tick={{ fontSize: 10, fill: colors.textSecondary }} />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: colors.white,
                        color: colors.textPrimary,
                        border: `1px solid ${colors.border}`,
                        borderRadius: 8,
                      }}
                    />
                    <Bar dataKey="sessions" name="Sesiones" fill={colors.secondary} radius={[0, 4, 4, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              ) : (
                <div className="h-64 flex items-center justify-center text-sm" style={{ color: colors.textSecondary }}>
                  No hay datos de empresas registrados
                </div>
              )}
            </Card>

            {/* Top Simulations Table */}
            <Card className="lg:col-span-2">
              <div className="flex items-center justify-between mb-4">
                <h3 className="font-semibold" style={{ color: colors.textPrimary }}>
                  Simulaciones Más Ejecutadas
                </h3>
              </div>
              <div className="overflow-x-auto">
                <table className="w-full text-sm">
                  <thead>
                    <tr style={{ borderBottom: `1px solid ${colors.border}` }}>
                      {["#", "Simulación", "Categoría", "Ejecuciones", "Tasa de Aprobación", "Estado", "Acción"].map((h) => (
                        <th key={h} className="pb-2 text-left text-xs font-semibold uppercase" style={{ color: colors.textSecondary }}>
                          {h}
                        </th>
                      ))}
                    </tr>
                  </thead>
                  <tbody>
                    {data.topSimulaciones && data.topSimulaciones.length > 0 ? (
                      data.topSimulaciones.map((sim) => (
                        <tr
                          key={sim.id || sim.rank}
                          className="transition-colors hover:bg-muted/40"
                          style={{ borderBottom: `1px solid ${colors.border}` }}
                        >
                          <td className="py-2.5 pr-3">
                            <span
                              className="w-6 h-6 rounded-full flex items-center justify-center text-xs font-bold"
                              style={{
                                backgroundColor: `color-mix(in srgb, ${colors.primary} 12%, transparent)`,
                                color: colors.primary,
                              }}
                            >
                              {sim.rank}
                            </span>
                          </td>
                          <td className="py-2.5 font-medium pr-4" style={{ color: colors.textPrimary }}>
                            {sim.name}
                          </td>
                          <td className="py-2.5 pr-4 text-xs" style={{ color: colors.textSecondary }}>
                            {sim.category}
                          </td>
                          <td className="py-2.5 pr-4 font-semibold" style={{ color: colors.textPrimary }}>
                            {sim.executions?.toLocaleString() ?? 0}
                          </td>
                          <td className="py-2.5 pr-4">
                            <span
                              className="font-semibold"
                              style={{
                                color:
                                  sim.approvalRate >= 85
                                    ? colors.success
                                    : sim.approvalRate >= 70
                                    ? colors.warning
                                    : colors.error,
                              }}
                            >
                              {(sim.approvalRate ?? 0).toFixed(1)}%
                            </span>
                          </td>
                          <td className="py-2.5 pr-4">
                            <StatusBadge status={sim.status || "active"} />
                          </td>
                          <td className="py-2.5">
                            <button
                              onClick={() => navigate(`/admin/simulations/${sim.id || sim.rank}/view`)}
                              className="text-xs font-semibold hover:underline"
                              style={{ color: colors.primary }}
                            >
                              Ver detalle
                            </button>
                          </td>
                        </tr>
                      ))
                    ) : (
                      <tr>
                        <td colSpan={7} className="py-6 text-center text-sm" style={{ color: colors.textSecondary }}>
                          No hay simulaciones registradas
                        </td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            </Card>
          </div>

          {/* Recent Activity */}
          <Card>
            <h3 className="font-semibold mb-4" style={{ color: colors.textPrimary }}>
              Actividad Reciente del Sistema
            </h3>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {data.actividadReciente && data.actividadReciente.length > 0 ? (
                data.actividadReciente.map((item, i) => (
                  <div
                    key={i}
                    className="flex items-start gap-3 p-3 rounded-lg border transition-colors hover:bg-muted/30"
                    style={{ borderColor: colors.border }}
                  >
                    <div
                      className="w-2 h-2 rounded-full mt-1.5 flex-shrink-0"
                      style={{ backgroundColor: i < 2 ? colors.secondary : colors.primary }}
                    />
                    <div>
                      <p className="text-sm font-medium" style={{ color: colors.textPrimary }}>
                        {item.text}
                      </p>
                      <p className="text-xs mt-0.5" style={{ color: colors.textSecondary }}>
                        {item.time}
                      </p>
                    </div>
                  </div>
                ))
              ) : (
                <p className="text-sm" style={{ color: colors.textSecondary }}>
                  No hay actividad registrada recientemente
                </p>
              )}
            </div>
          </Card>
        </>
      )}
    </div>
  );
}
