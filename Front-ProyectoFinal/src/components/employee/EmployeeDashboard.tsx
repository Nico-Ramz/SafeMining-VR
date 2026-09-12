import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { Award, Clock, CheckCircle, PlayCircle, RefreshCw, AlertCircle, Download } from "lucide-react";
import { TextField } from "@mui/material";
import { StatusBadge, ProgressBar, colors, Card, Avatar, EmptyState, OutlinedBtn, Toast } from "../shared";
import { useAuth } from "../../contexts/AuthContext";
import { ProgramaService, EmpleadoDashboardDTO } from "../../services/ProgramaService";

export function EmployeeDashboard() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [dashboardData, setDashboardData] = useState<EmpleadoDashboardDTO | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [startDate, setStartDate] = useState<string>("");
  const [endDate, setEndDate] = useState<string>("");
  const [downloadingId, setDownloadingId] = useState<number | string | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const loadData = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await ProgramaService.getMiDashboard();
      setDashboardData(data);
    } catch (err: any) {
      console.error("Error al cargar dashboard de empleado:", err);
      setError(err?.message || "No se pudo cargar tu panel de entrenamiento.");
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
      setToastMessage("Certificado descargado exitosamente.");
    } catch (err: any) {
      console.error("Error al descargar certificado:", err);
      setToastMessage("No se pudo descargar el certificado en este momento.");
    } finally {
      setDownloadingId(null);
    }
  };

  const programs = dashboardData?.programas || [];

  const filteredPrograms = programs.filter(p => {
    if (startDate && p.date && p.date < startDate) return false;
    if (endDate && p.date && p.date > endDate) return false;
    return true;
  });

  return (
    <div>
      {toastMessage && (
        <Toast
          message={toastMessage}
          type="success"
          onClose={() => setToastMessage(null)}
        />
      )}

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
            onChange={(e) => setStartDate(e.target.value)}
            InputLabelProps={{ shrink: true }}
            sx={{
              '& .MuiOutlinedInput-root': { borderRadius: '0.5rem', height: '34px', backgroundColor: colors.white, color: colors.textPrimary },
              '& .MuiOutlinedInput-notchedOutline': { borderColor: colors.border },
              '& .MuiInputLabel-root': { color: colors.textSecondary }
            }}
          />
          <TextField
            label="Fecha Hasta"
            type="date"
            size="small"
            value={endDate}
            onChange={(e) => setEndDate(e.target.value)}
            InputLabelProps={{ shrink: true }}
            sx={{
              '& .MuiOutlinedInput-root': { borderRadius: '0.5rem', height: '34px', backgroundColor: colors.white, color: colors.textPrimary },
              '& .MuiOutlinedInput-notchedOutline': { borderColor: colors.border },
              '& .MuiInputLabel-root': { color: colors.textSecondary }
            }}
          />
        </div>

        <OutlinedBtn onClick={loadData}>
          <RefreshCw size={14} className={loading ? "animate-spin" : ""} /> Actualizar
        </OutlinedBtn>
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
          {/* Quick Stats */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 mb-8">
            {[
              {
                label: "Programas Completados",
                value: dashboardData?.programasCompletados ?? 0,
                icon: <CheckCircle size={20} />,
                color: colors.success
              },
              {
                label: "Simulaciones Pendientes",
                value: dashboardData?.simulacionesPendientes ?? 0,
                icon: <PlayCircle size={20} />,
                color: colors.secondary
              },
              {
                label: "Certificados Obtenidos",
                value: dashboardData?.certificadosObtenidos ?? 0,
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

          {/* Programs List */}
          <h2 className="text-lg font-bold mb-4" style={{ color: colors.textPrimary }}>
            Tus Programas de Capacitación ({filteredPrograms.length})
          </h2>

          {filteredPrograms.length === 0 ? (
            <EmptyState
              title="No hay programas encontrados"
              subtitle={
                programs.length === 0
                  ? "Actualmente no tienes programas de entrenamiento asignados por tu empresa o coordinador."
                  : "No se encontraron programas en el rango de fechas seleccionado."
              }
            />
          ) : (
            <div className="grid grid-cols-1 gap-4">
              {filteredPrograms.map((prog) => {
                const isCompleted = prog.status === "completado" || prog.status === "Completado" || prog.progress === 100;
                const isClosed = Boolean(prog.isClosed || prog.status?.toLowerCase() === "cerrado");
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
                          <StatusBadge status={isClosed && !isCompleted ? "cerrado" : prog.status} />
                        </div>
                        
                        {isNotStartedByDate ? (
                          <div className="flex items-center gap-1.5 mt-1.5 text-xs text-amber-700 font-medium">
                            <Clock size={13} className="text-amber-600" />
                            <span>Aún no disponible · Inicia el {prog.startDate || prog.date}</span>
                          </div>
                        ) : isClosed && !isCompleted ? (
                          <div className="flex items-center gap-1.5 mt-1 text-xs text-slate-500 font-medium">
                            <AlertCircle size={13} className="text-slate-400" />
                            <span>Programa cerrado por la administración</span>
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
                      ) : isClosed && !isCompleted ? (
                        <button
                          onClick={() => navigate(`/employee/programs/${prog.id}`)}
                          className="px-4 py-2 rounded-lg text-sm font-semibold border border-slate-300 text-slate-600 hover:bg-slate-50 transition-transform active:scale-95 shrink-0"
                        >
                          Ver Detalle
                        </button>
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
