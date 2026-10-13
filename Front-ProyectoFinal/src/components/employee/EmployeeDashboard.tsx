import { useState, useEffect, useMemo } from "react";
import { useNavigate } from "react-router-dom";
import {
  Award,
  Clock,
  CheckCircle,
  PlayCircle,
  RefreshCw,
  AlertCircle,
  Download,
  Archive,
  ArchiveRestore,
  Search,
  ArrowUpDown,
  Filter,
  X,
} from "lucide-react";
import { TextField } from "@mui/material";
import { StatusBadge, ProgressBar, colors, Card, Avatar, EmptyState, OutlinedBtn } from "../shared";
import { useAuth } from "../../contexts/AuthContext";
import { ProgramaService, EmpleadoDashboardDTO } from "../../services/ProgramaService";
import { notify, extractErrorMessage } from "../../shared/utils/notification";
import { getDefaultDateRange } from "../../shared/utils/dateFilters";

export function EmployeeDashboard() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const { startDate: defaultStart, endDate: defaultEnd } = getDefaultDateRange();
  const [dashboardData, setDashboardData] = useState<EmpleadoDashboardDTO | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [startDate, setStartDate] = useState<string>(defaultStart);
  const [endDate, setEndDate] = useState<string>(defaultEnd);
  const [downloadingId, setDownloadingId] = useState<number | string | null>(null);
  const [actionLoadingId, setActionLoadingId] = useState<number | string | null>(null);
  const [currentTab, setCurrentTab] = useState<"activos" | "archivados">("activos");
  const [statusFilter, setStatusFilter] = useState<string>("todos");
  const [searchQuery, setSearchQuery] = useState<string>("");
  const [sortBy, setSortBy] = useState<string>("priority");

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

  const loadData = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await ProgramaService.getMiDashboard();
      setDashboardData(data);
    } catch (err: any) {
      console.error("Error al cargar dashboard de empleado:", err);
      setError(extractErrorMessage(err, "No se pudo cargar tu panel de entrenamiento."));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleDownloadCert = async (progId: number | string, progName: string) => {
    setDownloadingId(progId);
    try {
      const blob = await ProgramaService.descargarCertificado(progId);
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      const sanitized = progName.replace(/[^a-zA-Z0-9_-]/g, "_");
      a.download = `Certificado_${sanitized}.pdf`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      window.URL.revokeObjectURL(url);
      notify.success("Certificado descargado exitosamente.");
    } catch (err: any) {
      console.error("Error al descargar certificado:", err);
      notify.error(err, "No se pudo descargar el certificado en este momento.");
    } finally {
      setDownloadingId(null);
    }
  };

  const handleArchive = async (progId: number | string) => {
    try {
      setActionLoadingId(progId);
      await ProgramaService.archivar(progId);
      notify.success("Programa movido a Archivados.");
      await loadData();
    } catch (err: any) {
      console.error("Error al archivar programa:", err);
      notify.error(err, "No se pudo archivar el programa.");
    } finally {
      setActionLoadingId(null);
    }
  };

  const handleUnarchive = async (progId: number | string) => {
    try {
      setActionLoadingId(progId);
      await ProgramaService.desarchivar(progId);
      notify.success("Programa restaurado de Archivados.");
      await loadData();
    } catch (err: any) {
      console.error("Error al desarchivar programa:", err);
      notify.error(err, "No se pudo desarchivar el programa.");
    } finally {
      setActionLoadingId(null);
    }
  };

  const programs = dashboardData?.programas || [];

  function getPriorityRank(p: any): number {
    const isCompleted = p.status === "completado" || p.status === "Completado" || p.progress === 100;
    const isNotStartedByDate = Boolean(p.noIniciadoPorFecha);
    const isExpiredByDate = Boolean(p.finalizadoPorFecha && !isCompleted);
    const inProgress = p.status?.toLowerCase().includes("progreso") || (p.progress > 0 && !isCompleted);

    // 1. En progreso urgente (vence pronto: <= 7 días)
    if (inProgress && p.daysLeft !== null && p.daysLeft !== undefined && p.daysLeft <= 7 && p.daysLeft >= 0) {
      return 1;
    }
    // 2. En progreso regular (sin vencer)
    if (inProgress && !isExpiredByDate) {
      return 2;
    }
    // 3. Sin comenzar (disponible para iniciar)
    if (!isCompleted && !isNotStartedByDate && !isExpiredByDate) {
      return 3;
    }
    // 4. Aún no disponible por fecha de inicio futura
    if (isNotStartedByDate) {
      return 4;
    }
    // 5. Período expirado por fecha (sin completar)
    if (isExpiredByDate) {
      return 5;
    }
    // 6. Completado
    if (isCompleted) {
      return 6;
    }
    return 7;
  }

  const periodPrograms = useMemo(() => {
    return programs.filter((p) => {
      if (isDateRangeInvalid) return true;
      if (startDate && p.date && p.date < startDate) return false;
      if (endDate && p.date && p.date > endDate) return false;
      return true;
    });
  }, [programs, startDate, endDate, isDateRangeInvalid]);

  const tabPrograms = periodPrograms.filter((p) =>
    currentTab === "activos" ? !p.isArchived : Boolean(p.isArchived)
  );

  const countAll = tabPrograms.length;
  const countInProgress = tabPrograms.filter((p) => {
    const isCompleted = p.status === "completado" || p.status === "Completado" || p.progress === 100;
    return p.status?.toLowerCase().includes("progreso") || (p.progress > 0 && !isCompleted);
  }).length;
  const countNotStarted = tabPrograms.filter((p) => {
    const isCompleted = p.status === "completado" || p.status === "Completado" || p.progress === 100;
    const inProgress = p.status?.toLowerCase().includes("progreso") || (p.progress > 0 && !isCompleted);
    return !inProgress && !isCompleted;
  }).length;
  const countCompleted = tabPrograms.filter(
    (p) => p.status === "completado" || p.status === "Completado" || p.progress === 100
  ).length;

  const filteredPrograms = tabPrograms.filter((p) => {
    if (searchQuery.trim() !== "") {
      const q = searchQuery.toLowerCase();
      const matchesName = p.name?.toLowerCase().includes(q);
      const matchesDesc = p.description?.toLowerCase().includes(q);
      if (!matchesName && !matchesDesc) return false;
    }

    if (currentTab === "archivados") {
      return true;
    }

    const isCompleted = p.status === "completado" || p.status === "Completado" || p.progress === 100;
    const inProgress = p.status?.toLowerCase().includes("progreso") || (p.progress > 0 && !isCompleted);
    const notStarted = !inProgress && !isCompleted;

    if (statusFilter === "en_progreso") {
      return inProgress;
    }
    if (statusFilter === "sin_comenzar") {
      return notStarted;
    }
    if (statusFilter === "completado") {
      return isCompleted;
    }

    return true;
  });

  const sortedPrograms = [...filteredPrograms].sort((a, b) => {
    if (sortBy === "priority") {
      const rankA = getPriorityRank(a);
      const rankB = getPriorityRank(b);
      if (rankA !== rankB) return rankA - rankB;
      if (a.daysLeft !== null && a.daysLeft !== undefined && b.daysLeft !== null && b.daysLeft !== undefined) {
        return a.daysLeft - b.daysLeft;
      }
      return (a.name || "").localeCompare(b.name || "");
    }
    if (sortBy === "deadline") {
      if (a.daysLeft == null && b.daysLeft == null) return 0;
      if (a.daysLeft == null) return 1;
      if (b.daysLeft == null) return -1;
      return a.daysLeft - b.daysLeft;
    }
    if (sortBy === "progress_desc") {
      return (b.progress || 0) - (a.progress || 0);
    }
    if (sortBy === "progress_asc") {
      return (a.progress || 0) - (b.progress || 0);
    }
    if (sortBy === "name_asc") {
      return (a.name || "").localeCompare(b.name || "");
    }
    if (sortBy === "date_desc") {
      return (b.date || "").localeCompare(a.date || "");
    }
    return 0;
  });

  return (
    <div>

      <div className="flex items-center gap-4 mb-8">
        <Avatar name={user?.name ?? "Usuario"} size={52} />
        <div>
          <h1 className="text-2xl font-bold" style={{ color: colors.textPrimary }}>
            ¡Bienvenido/a de nuevo, {user?.name?.split(" ")[0]}!
          </h1>
          <p className="text-sm" style={{ color: colors.textSecondary }}>
            {user?.company} · Continúa tu entrenamiento de seguridad
          </p>
        </div>
      </div>

      <div className="flex flex-wrap items-center justify-between gap-4 mb-6">
        <div className="flex gap-4">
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
              '& .MuiOutlinedInput-root': { borderRadius: '0.5rem', height: isDateRangeInvalid ? 'auto' : '34px', backgroundColor: colors.white, color: colors.textPrimary },
              '& .MuiOutlinedInput-notchedOutline': { borderColor: isDateRangeInvalid ? colors.error : colors.border },
              '& .MuiInputLabel-root': { color: isDateRangeInvalid ? colors.error : colors.textSecondary }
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
              '& .MuiOutlinedInput-root': { borderRadius: '0.5rem', height: isDateRangeInvalid ? 'auto' : '34px', backgroundColor: colors.white, color: colors.textPrimary },
              '& .MuiOutlinedInput-notchedOutline': { borderColor: isDateRangeInvalid ? colors.error : colors.border },
              '& .MuiInputLabel-root': { color: isDateRangeInvalid ? colors.error : colors.textSecondary }
            }}
          />
        </div>

        <div className="flex items-center gap-2">
          {(startDate !== defaultStart || endDate !== defaultEnd) && (
            <OutlinedBtn
              onClick={() => {
                setStartDate(defaultStart);
                setEndDate(defaultEnd);
              }}
            >
              Restablecer período
            </OutlinedBtn>
          )}
          <OutlinedBtn onClick={loadData}>
            <RefreshCw size={14} className={loading ? "animate-spin" : ""} /> Actualizar
          </OutlinedBtn>
        </div>
      </div>

      {/* Loading State */}
      {loading && (
        <div className="flex flex-col items-center justify-center py-16 gap-3">
          <RefreshCw size={32} className="animate-spin" style={{ color: colors.primary }} />
          <p className="text-sm font-medium" style={{ color: colors.textSecondary }}>
            Cargando tus programas asignados...
          </p>
        </div>
      )}

      {/* Error State */}
      {error && !loading && (
        <div
          className="p-6 rounded-xl border flex flex-col items-center text-center gap-3 my-4 shadow-sm"
          style={{ borderColor: colors.error, backgroundColor: "rgba(239, 68, 68, 0.05)" }}
        >
          <AlertCircle size={32} style={{ color: colors.error }} />
          <p className="text-sm font-semibold" style={{ color: colors.error }}>
            {error}
          </p>
          <OutlinedBtn onClick={loadData}>Reintentar</OutlinedBtn>
        </div>
      )}

      {/* Content */}
      {!loading && !error && (
        <div>
          {/* Quick Stats (calculados para el período seleccionado) */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 mb-8">
            {[
              {
                label: "Programas Completados",
                value: periodPrograms.filter(p => p.status === "completado" || p.status === "Completado" || p.progress === 100).length,
                icon: <CheckCircle size={20} />,
                color: colors.success
              },
              {
                label: "Simulaciones Pendientes",
                value: periodPrograms.filter(p => !(p.status === "completado" || p.status === "Completado" || p.progress === 100)).length,
                icon: <PlayCircle size={20} />,
                color: colors.secondary
              },
              {
                label: "Certificados Obtenidos",
                value: periodPrograms.filter(p => p.status === "completado" || p.status === "Completado" || p.progress === 100).length,
                icon: <Award size={20} />,
                color: "#8B5CF6"
              },
            ].map(s => (
              <div
                key={s.label}
                className="bg-card rounded-xl border p-5 shadow-sm flex items-center gap-4"
                style={{ borderColor: colors.border }}
              >
                <div className="p-2.5 rounded-lg" style={{ backgroundColor: `${s.color}15` }}>
                  <div style={{ color: s.color }}>{s.icon}</div>
                </div>
                <div>
                  <div className="text-2xl font-bold" style={{ color: colors.textPrimary }}>{s.value}</div>
                  <div className="text-xs" style={{ color: colors.textSecondary }}>{s.label}</div>
                </div>
              </div>
            ))}
          </div>

          {/* Tabs: Mis Entrenamientos vs Archivados */}
          <div className="flex items-center gap-2 mb-6 border-b pb-3" style={{ borderColor: colors.border }}>
            <button
              type="button"
              onClick={() => {
                setCurrentTab("activos");
                setStatusFilter("todos");
              }}
              className={`px-4 py-2 rounded-xl text-sm font-semibold transition-all flex items-center gap-2 border ${
                currentTab === "activos"
                  ? "shadow-xs"
                  : "text-slate-600 hover:bg-slate-50 border-transparent"
              }`}
              style={
                currentTab === "activos"
                  ? {
                      backgroundColor: "rgba(24, 54, 95, 0.08)",
                      borderColor: "rgba(24, 54, 95, 0.25)",
                      color: colors.primary,
                    }
                  : undefined
              }
            >
              <span>Mis Entrenamientos</span>
              <span className="px-2 py-0.5 rounded-full text-xs font-bold bg-white border border-slate-200 text-slate-700">
                {programs.filter((p) => !p.isArchived).length}
              </span>
            </button>
            <button
              type="button"
              onClick={() => {
                setCurrentTab("archivados");
                setStatusFilter("todos");
              }}
              className={`px-4 py-2 rounded-xl text-sm font-semibold transition-all flex items-center gap-2 border ${
                currentTab === "archivados"
                  ? "shadow-xs"
                  : "text-slate-600 hover:bg-slate-50 border-transparent"
              }`}
              style={
                currentTab === "archivados"
                  ? {
                      backgroundColor: "rgba(24, 54, 95, 0.08)",
                      borderColor: "rgba(24, 54, 95, 0.25)",
                      color: colors.primary,
                    }
                  : undefined
              }
            >
              <Archive size={15} />
              <span>Archivados</span>
              <span className="px-2 py-0.5 rounded-full text-xs font-bold bg-white border border-slate-200 text-slate-700">
                {programs.filter((p) => p.isArchived).length}
              </span>
            </button>
          </div>

          {/* Controls: Buscador y Selector de Orden */}
          <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3 mb-4">
            <div className={`relative flex-1 ${currentTab === "archivados" ? "max-w-lg" : "max-w-md"}`}>
              <Search size={15} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400 pointer-events-none" />
              <input
                type="text"
                placeholder="Buscar programa por nombre..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                className="w-full pl-9 pr-8 py-2 text-xs rounded-xl border border-gray-200 bg-white placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-[#18365F]/20 focus:border-[#18365F] transition-all"
              />
              {searchQuery && (
                <button
                  type="button"
                  onClick={() => setSearchQuery("")}
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600 p-0.5"
                >
                  <X size={13} />
                </button>
              )}
            </div>

            {currentTab === "activos" && (
              <div className="flex items-center gap-2 shrink-0">
                <div className="flex items-center gap-1.5 px-3 py-1.5 rounded-xl border border-gray-200 bg-white text-xs text-gray-700 shadow-2xs">
                  <ArrowUpDown size={13} className="text-gray-400" />
                  <span className="text-gray-500 font-medium">Ordenar:</span>
                  <select
                    value={sortBy}
                    onChange={(e) => setSortBy(e.target.value)}
                    className="bg-transparent font-semibold text-gray-800 focus:outline-none cursor-pointer pr-1"
                  >
                    <option value="priority">Prioridad / En curso primero</option>
                    <option value="deadline">Próximos a vencer (Fecha límite)</option>
                    <option value="progress_desc">Mayor avance (% progreso)</option>
                    <option value="progress_asc">Menor avance (% progreso)</option>
                    <option value="name_asc">Nombre (A - Z)</option>
                    <option value="date_desc">Más recientes</option>
                  </select>
                </div>
              </div>
            )}
          </div>

          {/* Filtros por Estado (Pills) - Solo visibles en Mis Entrenamientos */}
          {currentTab === "activos" && (
            <div className="flex flex-wrap items-center gap-2 mb-6">
              <div className="flex items-center gap-1.5 mr-1 text-xs text-gray-400 font-medium">
                <Filter size={13} />
                <span>Estado:</span>
              </div>
              {[
                { id: "todos", label: "Todos", count: countAll },
                { id: "en_progreso", label: "En progreso", count: countInProgress },
                { id: "sin_comenzar", label: "Sin comenzar", count: countNotStarted },
                { id: "completado", label: "Completados", count: countCompleted },
              ].map((pill) => {
                const active = statusFilter === pill.id;
                return (
                  <button
                    key={pill.id}
                    type="button"
                    onClick={() => setStatusFilter(pill.id)}
                    className={`px-3 py-1.5 rounded-xl text-xs font-semibold transition-all flex items-center gap-1.5 ${
                      active
                        ? "text-white shadow-xs"
                        : "bg-white text-gray-600 border border-gray-200 hover:bg-gray-50 hover:text-gray-900"
                    }`}
                    style={active ? { backgroundColor: colors.primary } : undefined}
                  >
                    <span>{pill.label}</span>
                    <span
                      className={`px-1.5 py-0.2 rounded-full text-[10px] font-bold ${
                        active ? "bg-white/20 text-white" : "bg-gray-100 text-gray-600"
                      }`}
                    >
                      {pill.count}
                    </span>
                  </button>
                );
              })}
              {(statusFilter !== "todos" || searchQuery || startDate || endDate) && (
                <button
                  type="button"
                  onClick={() => {
                    setStatusFilter("todos");
                    setSearchQuery("");
                    setStartDate("");
                    setEndDate("");
                  }}
                  className="ml-auto text-xs font-medium hover:underline flex items-center gap-1"
                  style={{ color: colors.primary }}
                >
                  Limpiar filtros
                </button>
              )}
            </div>
          )}

          {/* Programs List */}
          <h2 className="text-lg font-bold mb-4" style={{ color: colors.textPrimary }}>
            {currentTab === "archivados" ? "Programas Archivados" : "Tus Programas de Capacitación"} ({sortedPrograms.length})
          </h2>

          {sortedPrograms.length === 0 ? (
            <EmptyState
              title={currentTab === "archivados" ? "No tienes programas archivados" : "No hay programas encontrados"}
              subtitle={
                currentTab === "archivados"
                  ? "Los programas completados que decidas archivar se mostrarán en esta pestaña para mantener tu vista principal despejada."
                  : statusFilter !== "todos" || searchQuery
                  ? "No se encontraron programas que coincidan con los filtros aplicados."
                  : programs.length === 0
                  ? "Actualmente no tienes programas de entrenamiento asignados por tu empresa o coordinador."
                  : "No se encontraron programas en el rango de fechas seleccionado."
              }
            />
          ) : (
            <div className="grid grid-cols-1 gap-4">
              {sortedPrograms.map((prog) => {
                const isCompleted = prog.status === "completado" || prog.status === "Completado" || prog.progress === 100;
                const inProgress = prog.status === "en_progreso" || prog.status === "En Progreso";
                const isDownloading = downloadingId === prog.id;
                const isNotStartedByDate = Boolean(prog.noIniciadoPorFecha);
                const isExpiredByDate = Boolean(prog.finalizadoPorFecha && !isCompleted);

                return (
                  <Card
                    key={prog.id}
                    className={`transition-all ${isNotStartedByDate ? "opacity-65 bg-slate-50/70 border-dashed" : "hover:shadow-md"}`}
                  >
                    <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 mb-4">
                      <div className="flex-1">
                        <div className="flex items-center gap-3 mb-1">
                          <h3
                            className={`font-semibold text-base ${isNotStartedByDate ? "cursor-not-allowed text-slate-700" : "cursor-pointer hover:underline"}`}
                            style={{ color: colors.textPrimary }}
                            onClick={() => {
                              if (!isNotStartedByDate) navigate(`/employee/programs/${prog.id}`);
                            }}
                          >
                            {prog.name}
                          </h3>
                          <StatusBadge status={prog.status} />
                        </div>
                        
                        {isNotStartedByDate ? (
                          <div className="flex items-center gap-1.5 mt-1.5 text-xs text-amber-700 font-medium">
                            <Clock size={13} className="text-amber-600" />
                            <span>Aún no disponible · Inicia el {prog.startDate || prog.date}</span>
                          </div>
                        ) : (
                          <div className="flex flex-wrap items-center gap-2 mt-1">
                            {prog.deadline && (
                              <div className="flex items-center gap-1.5">
                                <Clock size={12} style={{ color: colors.textSecondary }} />
                                <span className="text-xs" style={{ color: colors.textSecondary }}>
                                  Fecha límite: {prog.deadline}
                                </span>
                              </div>
                            )}
                            {isExpiredByDate && (
                              <span className="text-xs px-2 py-0.5 rounded-full font-semibold bg-rose-100 text-rose-700">
                                Período finalizado ({prog.endDate || prog.deadline})
                              </span>
                            )}
                            {prog.daysLeft !== null && prog.daysLeft !== undefined && prog.daysLeft <= 7 && !isCompleted && !isExpiredByDate && (
                              <span
                                className="text-xs px-2 py-0.5 rounded-full font-semibold text-white ml-2"
                                style={{
                                  backgroundColor: prog.daysLeft <= 3 ? colors.error : colors.secondary
                                }}
                              >
                                {prog.daysLeft === 0 ? "¡Vence hoy!" : `¡${prog.daysLeft}d restantes!`}
                              </span>
                            )}
                          </div>
                        )}
                      </div>

                      {isNotStartedByDate ? (
                        <div className="px-3.5 py-2 rounded-lg text-xs font-semibold text-slate-500 bg-slate-200/70 border border-slate-300 cursor-not-allowed shrink-0">
                          Inicia el {prog.startDate || prog.date}
                        </div>
                      ) : !isCompleted ? (
                        <button
                          onClick={() => navigate(`/employee/programs/${prog.id}`)}
                          className="px-4 py-2 rounded-lg text-sm font-semibold text-white transition-transform active:scale-95 shrink-0"
                          style={{
                            backgroundColor: isExpiredByDate ? colors.textSecondary : (inProgress ? colors.primary : colors.secondary)
                          }}
                        >
                          {isExpiredByDate ? "Ver Progreso →" : (inProgress ? "Continuar →" : "Empezar →")}
                        </button>
                      ) : (
                        <div className="flex items-center gap-2 shrink-0">
                          <button
                            type="button"
                            disabled={isDownloading}
                            onClick={() => handleDownloadCert(prog.id, prog.name)}
                            className="flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-sm font-semibold text-white transition-transform active:scale-95 disabled:opacity-75"
                            style={{
                              backgroundColor: colors.success
                            }}
                          >
                            <Download size={15} className={isDownloading ? "animate-bounce" : ""} />
                            {isDownloading ? "Descargando..." : "Descargar Certificado"}
                          </button>
                          <button
                            type="button"
                            onClick={() => navigate(`/employee/programs/${prog.id}`)}
                            className="flex items-center gap-1.5 px-3 py-2 rounded-lg text-sm font-medium border hover:bg-gray-50 transition-colors"
                            style={{
                              borderColor: colors.border,
                              color: colors.textSecondary
                            }}
                          >
                            <Award size={15} /> Ver Detalle
                          </button>
                          {!prog.isArchived ? (
                            <button
                              type="button"
                              disabled={actionLoadingId === prog.id}
                              onClick={() => handleArchive(prog.id)}
                              className="flex items-center gap-1.5 px-2.5 py-2 rounded-lg text-sm font-medium border border-slate-300 text-slate-600 hover:bg-slate-100 hover:text-slate-900 transition-all active:scale-95 disabled:opacity-50"
                              title="Archivar de mi vista"
                            >
                              <Archive size={14} className={actionLoadingId === prog.id ? "animate-spin" : ""} />
                              <span>Archivar</span>
                            </button>
                          ) : (
                            <button
                              type="button"
                              disabled={actionLoadingId === prog.id}
                              onClick={() => handleUnarchive(prog.id)}
                              className="flex items-center gap-1.5 px-2.5 py-2 rounded-lg text-sm font-medium border hover:bg-slate-50 transition-all active:scale-95 disabled:opacity-50"
                              style={{ color: colors.primary, borderColor: "rgba(24, 54, 95, 0.3)" }}
                              title="Restaurar a Mis Entrenamientos"
                            >
                              <ArchiveRestore size={14} className={actionLoadingId === prog.id ? "animate-spin" : ""} />
                              <span>Desarchivar</span>
                            </button>
                          )}
                        </div>
                      )}
                    </div>

                    <div className="flex items-center gap-3">
                      <div className="flex-1">
                        <ProgressBar
                          value={prog.progress}
                          color={isCompleted ? colors.success : colors.primary}
                        />
                      </div>
                      <span className="text-sm font-semibold w-10 text-right" style={{ color: colors.textPrimary }}>
                        {prog.progress}%
                      </span>
                    </div>
                  </Card>
                );
              })}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
