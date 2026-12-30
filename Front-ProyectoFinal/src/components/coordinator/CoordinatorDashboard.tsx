import { useState, useEffect, useCallback, useMemo } from "react";
import { useNavigate } from "react-router-dom";
import { Briefcase, Users, TrendingUp, Award, AlertTriangle, RefreshCw, AlertCircle } from "lucide-react";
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
import { PageHeader, StatCard, StatusBadge, ProgressBar, colors, Card, Avatar } from "../shared";
import { useAuth } from "../../contexts/AuthContext";
import { DashboardService } from "../../services/DashboardService";
import { CoordinatorDashboardDTO } from "../../types/dashboard.types";
import { notify } from "../../shared/utils/notification";
import { getDefaultDateRange } from "../../shared/utils/dateFilters";

const PIE_COLORS = ["#10B981", "#3B82F6", "#F59E0B", "#EF4444", "#8B5CF6"];

export function CoordinatorDashboard() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const { startDate: defaultStart, endDate: defaultEnd } = getDefaultDateRange();
  const [startDate, setStartDate] = useState<string>(defaultStart);
  const [endDate, setEndDate] = useState<string>(defaultEnd);
  const [data, setData] = useState<CoordinatorDashboardDTO | null>(null);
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
      const response = await DashboardService.getCoordinatorDashboard(filters);
      setData(response);
    } catch (err: any) {
      console.error("Error al cargar dashboard de Coordinador:", err);
      setError(err?.message || "No se pudo cargar la información del tablero del coordinador");
    } finally {
      setLoading(false);
    }
  }, [startDate, endDate]);

  useEffect(() => {
    fetchDashboardData();
  }, [fetchDashboardData]);

  // Derive distribution for PieChart if backend does not return distribucionEmpleados
  const distributionData = useMemo(() => {
    if (data?.distribucionEmpleados && data.distribucionEmpleados.length > 0) {
      return data.distribucionEmpleados;
    }
    if (!data?.misProgramas || data.misProgramas.length === 0) return [];

    let completedSum = 0;
    let enrolledSum = 0;

    data.misProgramas.forEach((prog) => {
      enrolledSum += prog.enrolled || 0;
      completedSum += prog.completed || Math.round(((prog.enrolled || 0) * (prog.completion || 0)) / 100);
    });

    const pendingSum = Math.max(0, enrolledSum - completedSum);

    const list = [
      { name: "Completados", value: completedSum, color: "#10B981" },
      { name: "En Progreso / Pendientes", value: pendingSum, color: "#3B82F6" },
    ];
    return list.filter((i) => i.value > 0);
  }, [data?.distribucionEmpleados, data?.misProgramas]);

  const welcomeName = data?.coordinadorNombre || user?.name || "Coordinador";

  return (
    <div className="space-y-6">
      <PageHeader
        title={`Bienvenido, ${welcomeName}`}
        subtitle="Seguimiento de cohortes de capacitación, programas asignados y estado de empleados"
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
            Cargando tablero del coordinador...
          </p>
        </div>
      )}

      {/* Main Content */}
      {data && (
        <>
          {/* StatCards */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            <StatCard
              label="Mis Programas Activos"
              value={data.misProgramasActivos?.toLocaleString() ?? 0}
              icon={<Briefcase size={22} />}
            />
            <StatCard
              label="Total Empleados"
              value={data.totalEmpleadosInscriptos?.toLocaleString() ?? 0}
              icon={<Users size={22} />}
              color={colors.secondary}
            />
            <StatCard
              label="Finalización Promedio"
              value={`${(data.finalizacionPromedio ?? 0).toFixed(1)}%`}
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
          </div>

          {/* Recharts Visualizations Row */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
            {/* Chart 1: BarChart - Progreso por Programa */}
            <Card className="lg:col-span-2">
              <h3 className="font-semibold mb-4" style={{ color: colors.textPrimary }}>
                Rendimiento y Completitud por Programa
              </h3>
              {data.misProgramas && data.misProgramas.length > 0 ? (
                <ResponsiveContainer width="100%" height={240}>
                  <BarChart data={data.misProgramas} layout="vertical" margin={{ left: 20, right: 30 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke={colors.border} horizontal={false} />
                    <XAxis type="number" domain={[0, 100]} tick={{ fontSize: 10, fill: colors.textSecondary }} unit="%" />
                    <YAxis type="category" dataKey="name" width={140} tick={{ fontSize: 11, fill: colors.textSecondary }} />
                    <Tooltip
                      formatter={(v: any) => [`${v}%`, "Avance"]}
                      contentStyle={{
                        backgroundColor: colors.white,
                        color: colors.textPrimary,
                        border: `1px solid ${colors.border}`,
                        borderRadius: 8,
                      }}
                    />
                    <Bar dataKey="completion" name="% Avance" fill={colors.primary} radius={[0, 4, 4, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              ) : (
                <div className="h-60 flex items-center justify-center text-sm" style={{ color: colors.textSecondary }}>
                  No hay programas asignados en este período
                </div>
              )}
            </Card>

            {/* Chart 2: PieChart - Distribución de Empleados */}
            <Card>
              <h3 className="font-semibold mb-4" style={{ color: colors.textPrimary }}>
                Distribución de Empleados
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
                        <Cell key={`coord-pie-${index}`} fill={entry.color || PIE_COLORS[index % PIE_COLORS.length]} />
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
                  Sin datos de distribución
                </div>
              )}
            </Card>
          </div>

          {/* Operational Program Cards and Attention Alert Row */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
            {/* My Programs list */}
            <Card className="lg:col-span-2">
              <div className="flex items-center justify-between mb-4">
                <h3 className="font-semibold" style={{ color: colors.textPrimary }}>
                  Mis Programas
                </h3>
                <button
                  onClick={() => navigate("/coordinator/programs")}
                  className="text-sm font-medium hover:underline"
                  style={{ color: colors.primary }}
                >
                  Ver todos →
                </button>
              </div>
              <div className="space-y-4">
                {data.misProgramas && data.misProgramas.length > 0 ? (
                  data.misProgramas.map((prog) => (
                    <div
                      key={prog.id}
                      onClick={() => navigate("/coordinator/programs")}
                      className="p-4 rounded-xl border cursor-pointer transition-all hover:border-blue-300 hover:shadow-sm"
                      style={{ borderColor: colors.border }}
                    >
                      <div className="flex items-center justify-between mb-2">
                        <div>
                          <p className="font-medium text-sm" style={{ color: colors.textPrimary }}>
                            {prog.name}
                          </p>
                          <p className="text-xs mt-0.5" style={{ color: colors.textSecondary }}>
                            {prog.enrolled} empleados inscritos
                            {prog.deadline ? ` • Límite: ${prog.deadline}` : ""}
                          </p>
                        </div>
                        <div className="flex items-center gap-3">
                          <StatusBadge status={prog.status || "activo"} />
                          <span className="font-semibold text-sm" style={{ color: colors.textPrimary }}>
                            {prog.completion}%
                          </span>
                        </div>
                      </div>
                      <ProgressBar value={prog.completion} />
                    </div>
                  ))
                ) : (
                  <p className="text-sm py-4 text-center" style={{ color: colors.textSecondary }}>
                    No tienes programas asignados actualmente
                  </p>
                )}
              </div>
            </Card>

            {/* Employees Requiring Attention */}
            <Card>
              <div className="flex items-center gap-2 mb-4">
                <AlertTriangle size={18} style={{ color: colors.secondary }} />
                <h3 className="font-semibold" style={{ color: colors.textPrimary }}>
                  Atención Requerida
                </h3>
              </div>
              <div className="space-y-3 max-h-96 overflow-y-auto pr-1">
                {data.atencionRequerida && data.atencionRequerida.length > 0 ? (
                  data.atencionRequerida.map((a, i) => (
                    <div
                      key={a.id || i}
                      className="p-3 rounded-lg border transition-colors"
                      style={{
                        borderColor:
                          a.urgency === "high"
                            ? "color-mix(in srgb, var(--destructive) 35%, transparent)"
                            : colors.border,
                        backgroundColor:
                          a.urgency === "high" ? "rgba(239, 68, 68, 0.05)" : colors.bg,
                      }}
                    >
                      <div className="flex items-center justify-between mb-1">
                        <div className="flex items-center gap-2">
                          <Avatar name={a.name} size={24} />
                          <span className="text-sm font-medium" style={{ color: colors.textPrimary }}>
                            {a.name}
                          </span>
                        </div>
                        <span
                          className="text-[10px] font-bold uppercase px-1.5 py-0.5 rounded"
                          style={{
                            backgroundColor:
                              a.urgency === "high"
                                ? "rgba(239, 68, 68, 0.15)"
                                : "rgba(234, 179, 8, 0.15)",
                            color: a.urgency === "high" ? colors.error : colors.warning,
                          }}
                        >
                          {a.urgency}
                        </span>
                      </div>
                      <p
                        className="text-xs font-semibold"
                        style={{ color: a.urgency === "high" ? colors.error : colors.textSecondary }}
                      >
                        {a.issue}
                      </p>
                      <p className="text-xs mt-0.5" style={{ color: colors.textSecondary }}>
                        {a.program}
                      </p>
                    </div>
                  ))
                ) : (
                  <p className="text-sm py-4 text-center" style={{ color: colors.textSecondary }}>
                    No hay casos urgentes de atención
                  </p>
                )}
              </div>
            </Card>
          </div>
        </>
      )}
    </div>
  );
}
