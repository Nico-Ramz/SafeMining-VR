import { useState, useEffect, useMemo, useCallback } from "react";
import {
  Download,
  FileText,
  Search,
  RefreshCw,
  Users,
  BookOpen,
  Award,
  TrendingUp,
  ChevronLeft,
  ChevronRight,
  Filter,
  AlertCircle,
} from "lucide-react";
import { notify } from "../../shared/utils/notification";
import { PageHeader, StatusBadge, ProgressBar, colors, Card, Avatar, EmptyState, OutlinedBtn } from "../shared";
import { ReportesService } from "../../services/ReportesService";
import { ReporteEmpleadoDTO, ReporteProgramaDTO, ReporteItemFilterParams } from "../../types/reportes.types";
import { getDefaultDateRange } from "../../shared/utils/dateFilters";

export function CompanyReports() {
  const { startDate: defaultStart, endDate: defaultEnd } = getDefaultDateRange();
  const [activeTab, setActiveTab] = useState<"employee" | "program">("employee");
  const [empleados, setEmpleados] = useState<ReporteEmpleadoDTO[]>([]);
  const [programas, setProgramas] = useState<ReporteProgramaDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Filters & Search
  const [searchTerm, setSearchTerm] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [startDate, setStartDate] = useState(defaultStart);
  const [endDate, setEndDate] = useState(defaultEnd);

  const isDateRangeInvalid = Boolean(startDate && endDate && startDate > endDate);

  const handleStartDateChange = (val: string) => {
    setStartDate(val);
    setCurrentPage(1);
    if (endDate && val && val > endDate) {
      notify.warning("La fecha 'Desde' no puede ser posterior a la fecha 'Hasta'.");
    }
  };

  const handleEndDateChange = (val: string) => {
    setEndDate(val);
    setCurrentPage(1);
    if (startDate && val && val < startDate) {
      notify.warning("La fecha 'Hasta' no puede ser anterior a la fecha 'Desde'.");
    }
  };

  // Export states
  const [exportingCsv, setExportingCsv] = useState(false);
  const [exportingPdf, setExportingPdf] = useState(false);

  // Pagination
  const [currentPage, setCurrentPage] = useState(1);
  const pageSize = 8;

  const fetchData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [empData, progData] = await Promise.all([
        ReportesService.getReporteEmpleados().catch((err) => {
          console.error("Error cargando reporte de empleados:", err);
          return [] as ReporteEmpleadoDTO[];
        }),
        ReportesService.getReporteProgramas().catch((err) => {
          console.error("Error cargando reporte de programas:", err);
          return [] as ReporteProgramaDTO[];
        }),
      ]);
      setEmpleados(empData);
      setProgramas(progData);
    } catch (err: any) {
      console.error("Error al cargar reportes:", err);
      setError(err?.message || "No se pudieron cargar los datos de reportes");
      notify.error(err, "Error al cargar datos de reportes");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchData();
  }, [fetchData]);

  // Reset pagination & filters on tab change
  const handleTabChange = (tab: "employee" | "program") => {
    setActiveTab(tab);
    setSearchTerm("");
    setStatusFilter("ALL");
    setCurrentPage(1);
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

    const reportName = activeTab === "employee" ? "Desempeño por Empleado" : "Consolidado por Programa";
    const toastId = notify.loading(`Generando reporte ${format.toUpperCase()} de ${reportName}...`);

    const activeFilters: ReporteItemFilterParams = {};
    if (searchTerm.trim()) activeFilters.search = searchTerm.trim();
    if (statusFilter !== "ALL") activeFilters.estado = statusFilter;
    if (startDate) activeFilters.fechaInicio = startDate;
    if (endDate) activeFilters.fechaFin = endDate;

    try {
      let blob: Blob;
      let filename: string;
      const dateStr = new Date().toISOString().slice(0, 10);

      if (activeTab === "employee") {
        blob = await ReportesService.exportarReporteEmpleados(format, activeFilters);
        filename = `reporte_empleados_${dateStr}.${format}`;
      } else {
        blob = await ReportesService.exportarReporteProgramas(format, activeFilters);
        filename = `reporte_programas_${dateStr}.${format}`;
      }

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

  // Filtered lists
  const filteredEmpleados = useMemo(() => {
    return empleados.filter((e) => {
      const term = searchTerm.toLowerCase().trim();
      const matchSearch =
        term === "" ||
        e.nombreCompleto?.toLowerCase().includes(term) ||
        e.email?.toLowerCase().includes(term) ||
        e.nombrePrograma?.toLowerCase().includes(term);

      const matchStatus =
        statusFilter === "ALL" ||
        e.estadoPrograma?.toUpperCase() === statusFilter.toUpperCase();

      let matchDate = true;
      if (!isDateRangeInvalid) {
        const actDate = e.ultimaActividad ? e.ultimaActividad.slice(0, 10) : "";
        if (startDate && (!actDate || actDate < startDate)) matchDate = false;
        if (endDate && (!actDate || actDate > endDate)) matchDate = false;
      }

      return matchSearch && matchStatus && matchDate;
    });
  }, [empleados, searchTerm, statusFilter, startDate, endDate, isDateRangeInvalid]);

  const filteredProgramas = useMemo(() => {
    return programas.filter((p) => {
      const term = searchTerm.toLowerCase().trim();
      const matchSearch =
        term === "" ||
        p.nombrePrograma?.toLowerCase().includes(term) ||
        p.coordinadores?.toLowerCase().includes(term);

      const matchStatus =
        statusFilter === "ALL" ||
        p.estado?.toUpperCase() === statusFilter.toUpperCase();

      let matchDate = true;
      if (!isDateRangeInvalid) {
        if (startDate && p.fechaFinEstimada && p.fechaFinEstimada < startDate) matchDate = false;
        if (endDate && p.fechaInicio && p.fechaInicio > endDate) matchDate = false;
      }

      return matchSearch && matchStatus && matchDate;
    });
  }, [programas, searchTerm, statusFilter, startDate, endDate, isDateRangeInvalid]);

  // Pagination calculation
  const totalItems = activeTab === "employee" ? filteredEmpleados.length : filteredProgramas.length;
  const totalPages = Math.max(1, Math.ceil(totalItems / pageSize));

  const paginatedEmpleados = useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return filteredEmpleados.slice(start, start + pageSize);
  }, [filteredEmpleados, currentPage, pageSize]);

  const paginatedProgramas = useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return filteredProgramas.slice(start, start + pageSize);
  }, [filteredProgramas, currentPage, pageSize]);

  // Dynamic KPI calculations from loaded data (calculadas sobre el período y filtros activos)
  const employeeStats = useMemo(() => {
    const total = filteredEmpleados.length;
    const avgProg = total > 0
      ? Math.round(filteredEmpleados.reduce((acc, e) => acc + (e.progresoPorcentaje || 0), 0) / total)
      : 0;
    const totalSim = filteredEmpleados.reduce((acc, e) => acc + (e.simulacionesAprobadas || 0), 0);
    const rated = filteredEmpleados.filter((e) => e.notaFinal != null);
    const avgScore = rated.length > 0
      ? (rated.reduce((acc, e) => acc + (e.notaFinal || 0), 0) / rated.length).toFixed(1)
      : "-";

    return { total, avgProg, totalSim, avgScore };
  }, [filteredEmpleados]);

  const programStats = useMemo(() => {
    const total = filteredProgramas.length;
    const inscriptos = filteredProgramas.reduce((acc, p) => acc + (p.totalInscriptos || 0), 0);
    const completados = filteredProgramas.reduce((acc, p) => acc + (p.totalCompletados || 0), 0);
    const avgCompRate = total > 0
      ? (filteredProgramas.reduce((acc, p) => acc + (p.tasaCompletitud || 0), 0) / total).toFixed(1)
      : "0";

    return { total, inscriptos, completados, avgCompRate };
  }, [filteredProgramas]);

  const formatDate = (dateStr?: string) => {
    if (!dateStr) return "-";
    try {
      const d = new Date(dateStr);
      return isNaN(d.getTime())
        ? dateStr
        : d.toLocaleDateString("es-ES", {
            day: "2-digit",
            month: "short",
            year: "numeric",
          });
    } catch {
      return dateStr;
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Reportes de Empresa"
        subtitle="Monitoreo de desempeño por empleado y progreso consolidado por programa"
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
              onClick={fetchData}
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

      {/* KPI Cards */}
      {activeTab === "employee" ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <div className="bg-card rounded-xl border p-5 shadow-sm" style={{ borderColor: colors.border }}>
            <div className="flex items-center justify-between">
              <span className="text-sm" style={{ color: colors.textSecondary }}>Empleados Monitoreados</span>
              <Users size={20} style={{ color: colors.primary }} />
            </div>
            <div className="text-3xl font-bold mt-2" style={{ color: colors.textPrimary }}>{employeeStats.total}</div>
          </div>
          <div className="bg-card rounded-xl border p-5 shadow-sm" style={{ borderColor: colors.border }}>
            <div className="flex items-center justify-between">
              <span className="text-sm" style={{ color: colors.textSecondary }}>Progreso Promedio</span>
              <TrendingUp size={20} style={{ color: colors.success }} />
            </div>
            <div className="text-3xl font-bold mt-2" style={{ color: colors.success }}>{employeeStats.avgProg}%</div>
          </div>
          <div className="bg-card rounded-xl border p-5 shadow-sm" style={{ borderColor: colors.border }}>
            <div className="flex items-center justify-between">
              <span className="text-sm" style={{ color: colors.textSecondary }}>Simulaciones Aprobadas</span>
              <Award size={20} style={{ color: colors.secondary }} />
            </div>
            <div className="text-3xl font-bold mt-2" style={{ color: colors.secondary }}>{employeeStats.totalSim}</div>
          </div>
          <div className="bg-card rounded-xl border p-5 shadow-sm" style={{ borderColor: colors.border }}>
            <div className="flex items-center justify-between">
              <span className="text-sm" style={{ color: colors.textSecondary }}>Promedio Nota Final</span>
              <Award size={20} style={{ color: "#8B5CF6" }} />
            </div>
            <div className="text-3xl font-bold mt-2" style={{ color: "#8B5CF6" }}>{employeeStats.avgScore}</div>
          </div>
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <div className="bg-card rounded-xl border p-5 shadow-sm" style={{ borderColor: colors.border }}>
            <div className="flex items-center justify-between">
              <span className="text-sm" style={{ color: colors.textSecondary }}>Programas Registrados</span>
              <BookOpen size={20} style={{ color: colors.primary }} />
            </div>
            <div className="text-3xl font-bold mt-2" style={{ color: colors.textPrimary }}>{programStats.total}</div>
          </div>
          <div className="bg-card rounded-xl border p-5 shadow-sm" style={{ borderColor: colors.border }}>
            <div className="flex items-center justify-between">
              <span className="text-sm" style={{ color: colors.textSecondary }}>Inscripciones Totales</span>
              <Users size={20} style={{ color: colors.secondary }} />
            </div>
            <div className="text-3xl font-bold mt-2" style={{ color: colors.secondary }}>{programStats.inscriptos}</div>
          </div>
          <div className="bg-card rounded-xl border p-5 shadow-sm" style={{ borderColor: colors.border }}>
            <div className="flex items-center justify-between">
              <span className="text-sm" style={{ color: colors.textSecondary }}>Finalizaciones</span>
              <Award size={20} style={{ color: colors.success }} />
            </div>
            <div className="text-3xl font-bold mt-2" style={{ color: colors.success }}>{programStats.completados}</div>
          </div>
          <div className="bg-card rounded-xl border p-5 shadow-sm" style={{ borderColor: colors.border }}>
            <div className="flex items-center justify-between">
              <span className="text-sm" style={{ color: colors.textSecondary }}>Tasa Completitud Prom.</span>
              <TrendingUp size={20} style={{ color: "#8B5CF6" }} />
            </div>
            <div className="text-3xl font-bold mt-2" style={{ color: "#8B5CF6" }}>{programStats.avgCompRate}%</div>
          </div>
        </div>
      )}

      {/* Sub-tabs Navigation */}
      <div className="flex items-center justify-between flex-wrap gap-4 border-b pb-3" style={{ borderColor: colors.border }}>
        <div className="flex gap-2 p-1 bg-card rounded-xl border" style={{ borderColor: colors.border }}>
          <button
            onClick={() => handleTabChange("employee")}
            className="px-4 py-2 rounded-lg text-sm font-medium transition-all"
            style={{
              backgroundColor: activeTab === "employee" ? colors.primary : "transparent",
              color: activeTab === "employee" ? "white" : colors.textSecondary,
            }}
          >
            Desempeño por Empleado (RF01)
          </button>
          <button
            onClick={() => handleTabChange("program")}
            className="px-4 py-2 rounded-lg text-sm font-medium transition-all"
            style={{
              backgroundColor: activeTab === "program" ? colors.primary : "transparent",
              color: activeTab === "program" ? "white" : colors.textSecondary,
            }}
          >
            Consolidado por Programa (RF02)
          </button>
        </div>

        {/* Search & Status Filter */}
        <div className="flex items-center gap-3 flex-wrap">
          <div className="relative">
            <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2" style={{ color: colors.textSecondary }} />
            <input
              type="text"
              placeholder={activeTab === "employee" ? "Buscar por empleado o programa..." : "Buscar programa o coordinador..."}
              value={searchTerm}
              onChange={(e) => {
                setSearchTerm(e.target.value);
                setCurrentPage(1);
              }}
              className="pl-9 pr-4 py-1.5 rounded-lg border text-sm outline-none w-64 bg-card"
              style={{ borderColor: colors.border, color: colors.textPrimary }}
            />
          </div>

          <div className="flex items-center gap-2">
            <Filter size={14} style={{ color: colors.textSecondary }} />
            <select
              value={statusFilter}
              onChange={(e) => {
                setStatusFilter(e.target.value);
                setCurrentPage(1);
              }}
              className="px-3 py-1.5 rounded-lg border text-sm outline-none bg-card cursor-pointer"
              style={{ borderColor: colors.border, color: colors.textPrimary }}
            >
              <option value="ALL">Todos los estados</option>
              {activeTab === "employee" ? (
                <>
                  <option value="EN_PROGRESO">En Progreso</option>
                  <option value="COMPLETADO">Completado</option>
                  <option value="NO_INICIADO">No Iniciado</option>
                  <option value="REPROBADO">Reprobado</option>
                </>
              ) : (
                <>
                  <option value="ACTIVO">Activo</option>
                  <option value="FINALIZADO">Finalizado</option>
                  <option value="BORRADOR">Borrador</option>
                </>
              )}
            </select>
          </div>

          {/* Date Range Filters */}
          <div className="flex items-center gap-2">
            <span className="text-xs font-semibold uppercase tracking-wider" style={{ color: isDateRangeInvalid ? colors.error : colors.textSecondary }}>Desde</span>
            <input
              type="date"
              value={startDate}
              max={endDate || undefined}
              onChange={(e) => handleStartDateChange(e.target.value)}
              className={`px-3 py-1.5 rounded-lg border text-sm outline-none bg-card ${isDateRangeInvalid ? "border-red-500 ring-1 ring-red-500" : ""}`}
              style={{ borderColor: isDateRangeInvalid ? colors.error : colors.border, color: colors.textPrimary }}
            />
          </div>

          <div className="flex items-center gap-2">
            <span className="text-xs font-semibold uppercase tracking-wider" style={{ color: isDateRangeInvalid ? colors.error : colors.textSecondary }}>Hasta</span>
            <input
              type="date"
              value={endDate}
              min={startDate || undefined}
              onChange={(e) => handleEndDateChange(e.target.value)}
              className={`px-3 py-1.5 rounded-lg border text-sm outline-none bg-card ${isDateRangeInvalid ? "border-red-500 ring-1 ring-red-500" : ""}`}
              style={{ borderColor: isDateRangeInvalid ? colors.error : colors.border, color: colors.textPrimary }}
            />
          </div>

          {(startDate !== defaultStart || endDate !== defaultEnd) && (
            <button
              onClick={() => {
                setStartDate(defaultStart);
                setEndDate(defaultEnd);
                setCurrentPage(1);
              }}
              className="text-xs underline transition-colors hover:text-primary cursor-pointer"
              style={{ color: colors.textSecondary }}
            >
              Restablecer período por defecto
            </button>
          )}
        </div>
      </div>

      {/* Error state */}
      {error && (
        <div className="p-4 rounded-xl border border-red-500 bg-red-500/10 text-red-600 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <AlertCircle size={20} />
            <span className="text-sm font-medium">{error}</span>
          </div>
          <OutlinedBtn onClick={fetchData}>Reintentar</OutlinedBtn>
        </div>
      )}

      {/* Loading state */}
      {loading ? (
        <div className="flex flex-col items-center justify-center py-20 text-gray-400 gap-3">
          <RefreshCw className="animate-spin" size={32} style={{ color: colors.primary }} />
          <p className="text-sm font-medium">Cargando reporte de datos...</p>
        </div>
      ) : activeTab === "employee" ? (
        /* Employee Table */
        <Card className="p-0 overflow-hidden">
          {paginatedEmpleados.length === 0 ? (
            <div className="p-8">
              <EmptyState
                title="No se encontraron registros de empleados"
                subtitle={searchTerm || statusFilter !== "ALL" ? "Prueba ajustando los filtros de búsqueda" : "No hay datos de desempeño registrados en este momento"}
              />
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead style={{ backgroundColor: "var(--muted)", borderBottom: `1px solid ${colors.border}` }}>
                  <tr>
                    <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Empleado</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Programa</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Estado</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider w-44" style={{ color: colors.textSecondary }}>Progreso</th>
                    <th className="px-5 py-3 text-center text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Nota Final</th>
                    <th className="px-5 py-3 text-center text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Simulaciones</th>
                    <th className="px-5 py-3 text-center text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Exámenes</th>
                    <th className="px-5 py-3 text-center text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Intentos</th>
                    <th className="px-5 py-3 text-right text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Última Actividad</th>
                  </tr>
                </thead>
                <tbody>
                  {paginatedEmpleados.map((e, idx) => (
                    <tr
                      key={`${e.idEmpleado}-${e.idPrograma}-${idx}`}
                      className="transition-colors hover:bg-muted/40"
                      style={{ borderBottom: `1px solid ${colors.border}` }}
                    >
                      <td className="px-5 py-3.5">
                        <div className="flex items-center gap-3">
                          <Avatar name={e.nombreCompleto || "Empleado"} size={32} />
                          <div>
                            <div className="font-medium" style={{ color: colors.textPrimary }}>{e.nombreCompleto}</div>
                            <div className="text-xs" style={{ color: colors.textSecondary }}>{e.email}</div>
                          </div>
                        </div>
                      </td>
                      <td className="px-5 py-3.5 font-medium" style={{ color: colors.textPrimary }}>
                        {e.nombrePrograma}
                      </td>
                      <td className="px-5 py-3.5">
                        <StatusBadge status={e.estadoPrograma?.replace(/_/g, " ") || "desconocido"} />
                      </td>
                      <td className="px-5 py-3.5">
                        <div className="flex items-center gap-2">
                          <div className="flex-1">
                            <ProgressBar
                              value={e.progresoPorcentaje || 0}
                              color={e.progresoPorcentaje >= 80 ? colors.success : e.progresoPorcentaje >= 50 ? colors.secondary : colors.error}
                            />
                          </div>
                          <span
                            className="text-xs font-semibold w-10 text-right"
                            style={{
                              color: e.progresoPorcentaje >= 80 ? colors.success : e.progresoPorcentaje >= 50 ? colors.secondary : colors.error,
                            }}
                          >
                            {Math.round(e.progresoPorcentaje || 0)}%
                          </span>
                        </div>
                      </td>
                      <td className="px-5 py-3.5 text-center font-semibold" style={{ color: colors.textPrimary }}>
                        {e.notaFinal != null ? e.notaFinal.toFixed(1) : "-"}
                      </td>
                      <td className="px-5 py-3.5 text-center" style={{ color: colors.textPrimary }}>
                        <span className="font-medium" style={{ color: colors.success }}>{e.simulacionesAprobadas ?? 0}</span>
                        <span style={{ color: colors.textSecondary }}> / {e.totalSimulaciones ?? 0}</span>
                      </td>
                      <td className="px-5 py-3.5 text-center" style={{ color: colors.textPrimary }}>
                        <span className="font-medium" style={{ color: colors.success }}>{e.examenesAprobados ?? 0}</span>
                        <span style={{ color: colors.textSecondary }}> / {e.totalExamenes ?? 0}</span>
                      </td>
                      <td className="px-5 py-3.5 text-center font-medium" style={{ color: colors.textSecondary }}>
                        {e.totalIntentos ?? 0}
                      </td>
                      <td className="px-5 py-3.5 text-right text-xs" style={{ color: colors.textSecondary }}>
                        {formatDate(e.ultimaActividad)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      ) : (
        /* Program Table */
        <Card className="p-0 overflow-hidden">
          {paginatedProgramas.length === 0 ? (
            <div className="p-8">
              <EmptyState
                title="No se encontraron programas"
                subtitle={searchTerm || statusFilter !== "ALL" ? "Prueba ajustando los filtros de búsqueda" : "No hay programas registrados actualmente"}
              />
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead style={{ backgroundColor: "var(--muted)", borderBottom: `1px solid ${colors.border}` }}>
                  <tr>
                    <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Programa</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Estado</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Fechas</th>
                    <th className="px-5 py-3 text-center text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Inscriptos</th>
                    <th className="px-5 py-3 text-center text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Completados</th>
                    <th className="px-5 py-3 text-center text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>En Progreso</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider w-40" style={{ color: colors.textSecondary }}>Tasa Completitud</th>
                    <th className="px-5 py-3 text-center text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Prom. Final</th>
                    <th className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>Coordinador</th>
                  </tr>
                </thead>
                <tbody>
                  {paginatedProgramas.map((p) => (
                    <tr
                      key={p.idPrograma}
                      className="transition-colors hover:bg-muted/40"
                      style={{ borderBottom: `1px solid ${colors.border}` }}
                    >
                      <td className="px-5 py-3.5 font-medium" style={{ color: colors.textPrimary }}>
                        {p.nombrePrograma}
                      </td>
                      <td className="px-5 py-3.5">
                        <StatusBadge status={p.estado?.toLowerCase() || "activo"} />
                      </td>
                      <td className="px-5 py-3.5 text-xs" style={{ color: colors.textSecondary }}>
                        <div>{formatDate(p.fechaInicio)}</div>
                        <div className="opacity-70">a {formatDate(p.fechaFinEstimada)}</div>
                      </td>
                      <td className="px-5 py-3.5 text-center font-semibold" style={{ color: colors.textPrimary }}>
                        {p.totalInscriptos}
                      </td>
                      <td className="px-5 py-3.5 text-center font-semibold" style={{ color: colors.success }}>
                        {p.totalCompletados}
                      </td>
                      <td className="px-5 py-3.5 text-center font-medium" style={{ color: colors.secondary }}>
                        {p.totalEnProgreso}
                      </td>
                      <td className="px-5 py-3.5">
                        <div className="flex items-center gap-2">
                          <div className="flex-1">
                            <ProgressBar
                              value={p.tasaCompletitud || 0}
                              color={p.tasaCompletitud >= 80 ? colors.success : p.tasaCompletitud >= 50 ? colors.secondary : colors.error}
                            />
                          </div>
                          <span className="text-xs font-semibold w-12 text-right" style={{ color: colors.textPrimary }}>
                            {(p.tasaCompletitud || 0).toFixed(1)}%
                          </span>
                        </div>
                      </td>
                      <td className="px-5 py-3.5 text-center font-semibold" style={{ color: colors.textPrimary }}>
                        {p.promedioNotaFinal != null ? p.promedioNotaFinal.toFixed(1) : "-"}
                      </td>
                      <td className="px-5 py-3.5 text-xs font-medium" style={{ color: colors.textSecondary }}>
                        {p.coordinadores || "-"}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      )}

      {/* Pagination Controls */}
      {totalPages > 1 && (
        <div className="flex items-center justify-between px-2">
          <span className="text-xs font-medium" style={{ color: colors.textSecondary }}>
            Mostrando {Math.min(totalItems, (currentPage - 1) * pageSize + 1)} - {Math.min(totalItems, currentPage * pageSize)} de {totalItems} registros
          </span>
          <div className="flex items-center gap-2">
            <button
              onClick={() => setCurrentPage((p) => Math.max(1, p - 1))}
              disabled={currentPage === 1}
              className="p-1.5 rounded-lg border transition-colors hover:bg-muted disabled:opacity-40 disabled:cursor-not-allowed"
              style={{ borderColor: colors.border, color: colors.textPrimary }}
            >
              <ChevronLeft size={16} />
            </button>
            <span className="text-xs font-medium px-2" style={{ color: colors.textPrimary }}>
              Página {currentPage} de {totalPages}
            </span>
            <button
              onClick={() => setCurrentPage((p) => Math.min(totalPages, p + 1))}
              disabled={currentPage === totalPages}
              className="p-1.5 rounded-lg border transition-colors hover:bg-muted disabled:opacity-40 disabled:cursor-not-allowed"
              style={{ borderColor: colors.border, color: colors.textPrimary }}
            >
              <ChevronRight size={16} />
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
