import { useState, useEffect, useCallback, useMemo } from "react";
import {
  Users,
  Briefcase,
  Award,
  TrendingUp,
  Play,
  RefreshCw,
  AlertCircle,
  Clock,
} from "lucide-react";
import { TextField, CircularProgress, Alert, Button } from "@mui/material";
import {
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
import {
  PageHeader,
  StatCard,
  colors,
  Card,
  Avatar,
} from "../shared";
import { useAuth } from "../../contexts/AuthContext";
import { DashboardService } from "../../services/DashboardService";
import { CompanyDashboardDTO } from "../../types/dashboard.types";
import { notify } from "../../shared/utils/notification";
import { getDefaultDateRange } from "../../shared/utils/dateFilters";

const PIE_COLORS = ["#10B981", "#3B82F6", "#F59E0B", "#EF4444", "#8B5CF6"];

export function CompanyDashboard() {
  const { user } = useAuth();
  const { startDate: defaultStart, endDate: defaultEnd } = getDefaultDateRange();
  const [startDate, setStartDate] = useState<string>(defaultStart);
  const [endDate, setEndDate] = useState<string>(defaultEnd);
  const [data, setData] = useState<CompanyDashboardDTO | null>(null);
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
      const response = await DashboardService.getCompanyDashboard(filters);
      setData(response);
    } catch (err: any) {
      console.error("Error al cargar dashboard de Empresa:", err);
      setError(
        err?.message ||
          "No se pudo cargar la información del tablero de la empresa",
      );
    } finally {
      setLoading(false);
    }
  }, [startDate, endDate]);

  useEffect(() => {
    fetchDashboardData();
  }, [fetchDashboardData]);

  // Derive distribution of program completions for PieChart
  const distributionData = useMemo(() => {
    if (!data?.progresoPorPrograma || data.progresoPorPrograma.length === 0)
      return [];
    let completedCount = 0;
    let inProgressCount = 0;
    let notStartedCount = 0;

    data.progresoPorPrograma.forEach((prog) => {
      if (prog.completion >= 100) {
        completedCount++;
      } else if (prog.completion > 0) {
        inProgressCount++;
      } else {
        notStartedCount++;
      }
    });

    const list = [
      { name: "Completados", value: completedCount, color: "#10B981" },
      { name: "En Progreso", value: inProgressCount, color: "#3B82F6" },
      { name: "Sin Iniciar", value: notStartedCount, color: "#F59E0B" },
    ];
    return list.filter((item) => item.value > 0);
  }, [data?.progresoPorPrograma]);

  const companyTitle =
    data?.empresaNombre || user?.company || "Panel de Empresa";

  return (
    <div className="space-y-6">
      <PageHeader
        title={companyTitle}
        subtitle="Métricas de capacitación, cumplimiento normativo y progreso de empleados"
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
              "&:hover": {
                borderColor: colors.primary,
                backgroundColor: "rgba(59, 130, 246, 0.05)",
              },
            }}
          >
            Actualizar
          </Button>
        }
      />

      {/* Date Filters */}
      <div
        className="flex flex-wrap items-center gap-4 p-4 rounded-xl border bg-card"
        style={{ borderColor: colors.border }}
      >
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
            "& .MuiOutlinedInput-root": {
              borderRadius: "0.5rem",
              backgroundColor: colors.white,
              color: colors.textPrimary,
            },
            "& .MuiOutlinedInput-notchedOutline": {
              borderColor: isDateRangeInvalid ? colors.error : colors.border,
            },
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
            "& .MuiOutlinedInput-root": {
              borderRadius: "0.5rem",
              backgroundColor: colors.white,
              color: colors.textPrimary,
            },
            "& .MuiOutlinedInput-notchedOutline": {
              borderColor: isDateRangeInvalid ? colors.error : colors.border,
            },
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
        <Alert
          severity="error"
          icon={<AlertCircle size={20} />}
          onClose={() => setError(null)}
        >
          {error}
        </Alert>
      )}

      {/* Loading Indicator */}
      {loading && !data && (
        <div className="flex flex-col items-center justify-center py-24">
          <CircularProgress size={48} sx={{ color: colors.primary }} />
          <p
            className="mt-4 text-sm font-medium"
            style={{ color: colors.textSecondary }}
          >
            Cargando estadísticas de la empresa...
          </p>
        </div>
      )}

      {/* Main Content */}
      {data && (
        <>
          {/* StatCards */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
            <StatCard
              label="Usuarios Activos"
              value={data.usuariosActivos?.toLocaleString() ?? 0}
              icon={<Users size={22} />}
              trend={data.tendenciaUsuarios}
            />
            <StatCard
              label="Programas Activos"
              value={data.programasActivos?.toLocaleString() ?? 0}
              icon={<Briefcase size={22} />}
              color={colors.secondary}
            />
            <StatCard
              label="Tasa de Finalización de Programas"
              value={`${(data.tasaFinalizacion ?? 0).toFixed(1)}%`}
              icon={<TrendingUp size={22} />}
              trend={data.tendenciaFinalizacion}
              color={colors.success}
            />
            <StatCard
              label="Certificados Emitidos"
              value={data.certificadosEmitidos?.toLocaleString() ?? 0}
              icon={<Award size={22} />}
              trend={data.tendenciaCertificados}
            />
            <StatCard
              label="Sesiones VR Empresa"
              value={data.sesionesVREmpresa?.toLocaleString() ?? 0}
              icon={<Play size={22} />}
              color={colors.secondary}
            />
          </div>

          {/* Charts Row */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
            {/* Chart 1: BarChart - Progreso por Programa */}
            <Card className="lg:col-span-2">
              <h3
                className="font-semibold mb-4"
                style={{ color: colors.textPrimary }}
              >
                Progreso por Programa de Capacitación
              </h3>
              {data.progresoPorPrograma &&
              data.progresoPorPrograma.length > 0 ? (
                <ResponsiveContainer width="100%" height={240}>
                  <BarChart
                    data={data.progresoPorPrograma}
                    layout="vertical"
                    margin={{ left: 20, right: 30 }}
                  >
                    <CartesianGrid
                      strokeDasharray="3 3"
                      stroke={colors.border}
                      horizontal={false}
                    />
                    <XAxis
                      type="number"
                      domain={[0, 100]}
                      tick={{ fontSize: 10, fill: colors.textSecondary }}
                      unit="%"
                    />
                    <YAxis
                      type="category"
                      dataKey="name"
                      width={140}
                      tick={{ fontSize: 11, fill: colors.textSecondary }}
                    />
                    <Tooltip
                      formatter={(v: any) => [`${v}%`, "Completado"]}
                      contentStyle={{
                        backgroundColor: colors.white,
                        color: colors.textPrimary,
                        border: `1px solid ${colors.border}`,
                        borderRadius: 8,
                      }}
                    />
                    <Bar
                      dataKey="completion"
                      name="% Finalización"
                      fill={colors.primary}
                      radius={[0, 4, 4, 0]}
                    />
                  </BarChart>
                </ResponsiveContainer>
              ) : (
                <div
                  className="h-60 flex items-center justify-center text-sm"
                  style={{ color: colors.textSecondary }}
                >
                  No hay programas asignados en este período
                </div>
              )}
            </Card>

            {/* Chart 2: PieChart - Distribución de Estados */}
            <Card>
              <h3
                className="font-semibold mb-4"
                style={{ color: colors.textPrimary }}
              >
                Distribución de Programas
              </h3>
              {distributionData.length > 0 ? (
                <ResponsiveContainer width="100%" height={240}>
                  <PieChart>
                    <Pie
                      data={distributionData}
                      cx="50%"
                      cy="45%"
                      innerRadius={45}
                      outerRadius={75}
                      paddingAngle={4}
                      dataKey="value"
                      nameKey="name"
                    >
                      {distributionData.map((entry, index) => (
                        <Cell
                          key={`dist-${index}`}
                          fill={
                            entry.color || PIE_COLORS[index % PIE_COLORS.length]
                          }
                        />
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
                    <Legend
                      verticalAlign="bottom"
                      height={40}
                      iconType="circle"
                      wrapperStyle={{ fontSize: "11px" }}
                    />
                  </PieChart>
                </ResponsiveContainer>
              ) : (
                <div
                  className="h-60 flex items-center justify-center text-sm"
                  style={{ color: colors.textSecondary }}
                >
                  Sin datos de distribución
                </div>
              )}
            </Card>
          </div>

          {/* Secondary Charts & Actions Row */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
            {/* Chart 3: BarChart - Tasas de Fallo */}
            <Card>
              <div className="flex items-center justify-between mb-4">
                <h3
                  className="font-semibold"
                  style={{ color: colors.textPrimary }}
                >
                  Tasas de Fallo Más Altas
                </h3>
                <span
                  className="text-xs font-medium px-2 py-0.5 rounded text-destructive"
                  style={{ backgroundColor: "rgba(239, 68, 68, 0.1)" }}
                >
                  Atención
                </span>
              </div>
              {data.tasasDeFallo && data.tasasDeFallo.length > 0 ? (
                <ResponsiveContainer width="100%" height={250}>
                  <BarChart
                    data={data.tasasDeFallo}
                    layout="vertical"
                    margin={{ left: 10, right: 20 }}
                  >
                    <CartesianGrid
                      strokeDasharray="3 3"
                      stroke={colors.border}
                      horizontal={false}
                    />
                    <XAxis
                      type="number"
                      domain={[0, 100]}
                      tick={{ fontSize: 10, fill: colors.textSecondary }}
                      unit="%"
                    />
                    <YAxis
                      type="category"
                      dataKey="name"
                      width={110}
                      tick={{ fontSize: 10, fill: colors.textSecondary }}
                    />
                    <Tooltip
                      formatter={(v: any) => [`${v}%`, "Tasa de Fallo"]}
                      contentStyle={{
                        backgroundColor: colors.white,
                        color: colors.textPrimary,
                        border: `1px solid ${colors.border}`,
                        borderRadius: 8,
                      }}
                    />
                    <Bar
                      dataKey="rate"
                      name="% Fallo"
                      fill={colors.secondary}
                      radius={[0, 4, 4, 0]}
                    />
                  </BarChart>
                </ResponsiveContainer>
              ) : (
                <div
                  className="h-60 flex items-center justify-center text-sm"
                  style={{ color: colors.textSecondary }}
                >
                  No se registran fallos críticos
                </div>
              )}
            </Card>

            {/* Pending Actions */}
            <Card>
              <div className="flex items-center gap-2 mb-2">
                <Clock size={18} style={{ color: colors.secondary }} />
                <h3
                  className="font-semibold"
                  style={{ color: colors.textPrimary }}
                >
                  Acciones Pendientes
                </h3>
              </div>
              <p
                className="text-xs mb-3"
                style={{ color: colors.textSecondary }}
              >
                Empleados con fechas límite próximas o acciones requeridas
              </p>
              <div className="space-y-3 max-h-72 overflow-y-auto pr-1">
                {data.accionesPendientes &&
                data.accionesPendientes.length > 0 ? (
                  data.accionesPendientes.map((p, i) => (
                    <div
                      key={p.id || i}
                      className="flex items-center justify-between p-2.5 rounded-lg border transition-colors hover:bg-muted/30"
                      style={{ borderColor: colors.border }}
                    >
                      <div className="flex items-center gap-2 min-w-0">
                        <Avatar name={p.name} size={28} />
                        <div className="min-w-0">
                          <div
                            className="text-xs font-medium truncate"
                            style={{ color: colors.textPrimary }}
                          >
                            {p.name}
                          </div>
                          <div
                            className="text-xs truncate"
                            style={{ color: colors.textSecondary }}
                          >
                            {p.program}
                          </div>
                        </div>
                      </div>
                      <span
                        className="text-xs font-semibold px-2 py-0.5 rounded-full text-white flex-shrink-0 ml-2"
                        style={{
                          backgroundColor:
                            p.daysLeft <= 3 ? colors.error : colors.secondary,
                        }}
                      >
                        {p.daysLeft}d restantes
                      </span>
                    </div>
                  ))
                ) : (
                  <p
                    className="text-sm py-4 text-center"
                    style={{ color: colors.textSecondary }}
                  >
                    No hay acciones pendientes en este momento
                  </p>
                )}
              </div>
            </Card>

            {/* Recent Assignments Table */}
          </div>
        </>
      )}
    </div>
  );
}
