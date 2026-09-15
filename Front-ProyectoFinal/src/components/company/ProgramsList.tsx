import { useState, useEffect, useCallback } from "react";
import { useNavigate } from "react-router-dom";
import { Plus, Copy, Calendar, Users, Play, FileText, Search, RefreshCw, AlertCircle } from "lucide-react";
import { PageHeader, PrimaryBtn, OutlinedBtn, StatusBadge, ProgressBar, ConfirmModal, Toast, EmptyState, colors } from "../shared";
import { useAuth } from "../../contexts/AuthContext";
import { ProgramaService, ProgramaCardResponseDTO } from "../../services/ProgramaService";
import { notify, extractErrorMessage } from "../../shared/utils/notification";

const STATUS_COLORS: Record<string, string> = {
  activo: colors.primary,
  active: colors.primary,
  completado: colors.success,
  completed: colors.success,
  borrador: "#94A3B8",
  draft: "#94A3B8",
  cerrado: "#6B7280",
  closed: "#6B7280"
};

export function ProgramsList() {
  const navigate = useNavigate();
  const { currentRole } = useAuth();
  const isCoordinator = currentRole === "ROLE_COORDINATOR";
  const basePath = isCoordinator ? "/coordinator/programs" : "/company/programs";

  const [programs, setPrograms] = useState<ProgramaCardResponseDTO[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState<string>("todos");
  const [searchTerm, setSearchTerm] = useState<string>("");

  // Modals and Toasts
  const [toastMessage, setToastMessage] = useState<{ text: string; type: "success" | "error" } | null>(null);
  const [programToClose, setProgramToClose] = useState<ProgramaCardResponseDTO | null>(null);
  const [isProcessing, setIsProcessing] = useState<boolean>(false);

  const fetchPrograms = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await ProgramaService.getAll(statusFilter, searchTerm);
      setPrograms(data || []);
    } catch (err: any) {
      console.error("Error al cargar programas:", err);
      setError(extractErrorMessage(err, "No se pudieron cargar los programas de capacitación."));
    } finally {
      setLoading(false);
    }
  }, [statusFilter, searchTerm]);

  useEffect(() => {
    const timer = setTimeout(() => {
      fetchPrograms();
    }, 250);
    return () => clearTimeout(timer);
  }, [fetchPrograms]);

  const handleClone = async (id: number) => {
    try {
      setIsProcessing(true);
      await ProgramaService.clonar(id);
      notify.success("Programa clonado exitosamente");
      setToastMessage({ text: "Programa clonado exitosamente", type: "success" });
      await fetchPrograms();
    } catch (err: any) {
      console.error("Error al clonar programa:", err);
      notify.error(err, "Error al clonar el programa");
      setToastMessage({ text: extractErrorMessage(err, "Error al clonar el programa"), type: "error" });
    } finally {
      setIsProcessing(false);
    }
  };

  const handleConfirmClose = async () => {
    if (!programToClose) return;
    try {
      setIsProcessing(true);
      await ProgramaService.cerrar(programToClose.id);
      const msg = `Programa "${programToClose.name}" cerrado exitosamente`;
      notify.success(msg);
      setToastMessage({ text: msg, type: "success" });
      setProgramToClose(null);
      await fetchPrograms();
    } catch (err: any) {
      console.error("Error al cerrar programa:", err);
      notify.error(err, "Error al cerrar el programa");
      setToastMessage({ text: extractErrorMessage(err, "Error al cerrar el programa"), type: "error" });
    } finally {
      setIsProcessing(false);
    }
  };

  return (
    <div>
      {toastMessage && (
        <Toast
          message={toastMessage.text}
          type={toastMessage.type}
          onClose={() => setToastMessage(null)}
        />
      )}

      {programToClose && (
        <ConfirmModal
          title="¿Cerrar Programa de Capacitación?"
          description={`¿Estás seguro de que deseas cerrar el programa "${programToClose.name}"? Los empleados ya no podrán rendir nuevos intentos ni avanzar en el contenido.`}
          confirmLabel="Sí, Cerrar Programa"
          dangerous={true}
          onConfirm={handleConfirmClose}
          onCancel={() => setProgramToClose(null)}
        />
      )}

      <PageHeader
        title="Programas de Entrenamiento"
        subtitle={
          isCoordinator
            ? `${programs.length} programas asignados o creados`
            : `${programs.length} programas de la empresa`
        }
        actions={
          <div className="flex gap-2">
            <PrimaryBtn onClick={() => navigate(`${basePath}/new`)}>
              <Plus size={16} /> Nuevo Programa
            </PrimaryBtn>
          </div>
        }
      />

      {/* Filters & Search */}
      <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-4 mb-6">
        <div className="flex flex-wrap gap-2">
          {["todos", "borrador", "activo", "completado", "cerrado"].map((s) => (
            <button
              key={s}
              onClick={() => setStatusFilter(s)}
              className="px-3 py-1.5 rounded-lg text-sm font-medium capitalize transition-all"
              style={{
                backgroundColor: statusFilter === s ? colors.primary : colors.white,
                color: statusFilter === s ? "white" : colors.textSecondary,
                border: `1px solid ${statusFilter === s ? colors.primary : colors.border}`,
              }}
            >
              {s === "todos" ? "Todos los Programas" : s}
            </button>
          ))}
        </div>

        {/* Search Bar */}
        <div className="relative min-w-[260px]">
          <Search
            size={16}
            className="absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
            style={{ color: colors.textSecondary }}
          />
          <input
            type="text"
            placeholder="Buscar por nombre..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="w-full pl-9 pr-3 py-1.5 rounded-lg border text-sm outline-none transition-all"
            style={{
              borderColor: colors.border,
              backgroundColor: colors.white,
              color: colors.textPrimary,
            }}
          />
        </div>
      </div>

      {/* Loading State */}
      {loading && (
        <div className="flex flex-col items-center justify-center py-20 gap-3">
          <RefreshCw size={32} className="animate-spin" style={{ color: colors.primary }} />
          <p className="text-sm font-medium" style={{ color: colors.textSecondary }}>
            Cargando programas de capacitación...
          </p>
        </div>
      )}

      {/* Error State */}
      {!loading && error && (
        <div
          className="p-6 rounded-xl border flex items-center justify-between mb-6 shadow-sm"
          style={{ borderColor: colors.error, backgroundColor: "rgba(239, 68, 68, 0.05)" }}
        >
          <div className="flex items-center gap-3">
            <AlertCircle size={24} style={{ color: colors.error }} />
            <div>
              <p className="font-semibold text-sm" style={{ color: colors.error }}>
                Error al cargar los programas
              </p>
              <p className="text-xs" style={{ color: colors.textSecondary }}>
                {error}
              </p>
            </div>
          </div>
          <OutlinedBtn onClick={fetchPrograms}>Reintentar</OutlinedBtn>
        </div>
      )}

      {/* Empty State */}
      {!loading && !error && programs.length === 0 && (
        <EmptyState
          title="No se encontraron programas"
          subtitle={
            searchTerm || statusFilter !== "todos"
              ? "No hay programas que coincidan con los filtros aplicados."
              : isCoordinator
                ? "No tienes programas asignados o creados actualmente."
                : "No hay programas registrados en la empresa aún."
          }
          action={
            <PrimaryBtn onClick={() => navigate(`${basePath}/new`)}>
              <Plus size={16} /> Crear Primer Programa
            </PrimaryBtn>
          }
        />
      )}

      {/* Cards Grid */}
      {!loading && !error && programs.length > 0 && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          {programs.map((prog) => {
            const statusKey = prog.status ? prog.status.toLowerCase() : "borrador";
            const barColor = STATUS_COLORS[statusKey] || colors.primary;

            return (
              <div
                key={prog.id}
                className="bg-card rounded-xl border shadow-sm overflow-hidden flex flex-col justify-between transition-shadow hover:shadow-md"
                style={{ borderColor: colors.border }}
              >
                <div>
                  <div className="h-1.5" style={{ backgroundColor: barColor }} />
                  <div className="p-5">
                    <div className="flex items-start justify-between mb-3">
                      <div className="flex-1">
                        <h4
                          className="font-semibold text-base leading-tight mb-1"
                          style={{ color: colors.textPrimary }}
                        >
                          {prog.name}
                        </h4>
                        <div className="flex items-center gap-2">
                          <StatusBadge status={prog.status} />
                          {prog.created && (
                            <span className="text-xs" style={{ color: colors.textSecondary }}>
                              Creado {prog.created}
                            </span>
                          )}
                        </div>
                      </div>
                    </div>

                    <div className="grid grid-cols-2 gap-3 mb-4 text-xs">
                      <div className="flex items-center gap-1.5" style={{ color: colors.textSecondary }}>
                        <Users size={12} />
                        <span className="truncate">{prog.coordinator || "Sin coordinador"}</span>
                      </div>
                      <div className="flex items-center gap-1.5" style={{ color: colors.textSecondary }}>
                        <Calendar size={12} />
                        <span>
                          {prog.startDate || "—"} → {prog.endDate || "—"}
                        </span>
                      </div>
                      <div className="flex items-center gap-1.5" style={{ color: colors.textSecondary }}>
                        <Play size={12} />
                        <span>{prog.simulations} simulaciones</span>
                      </div>
                      <div className="flex items-center gap-1.5" style={{ color: colors.textSecondary }}>
                        <FileText size={12} />
                        <span>{prog.exams} exámenes</span>
                      </div>
                    </div>

                    {/* Enrollment + Progress */}
                    <div className="flex items-center justify-between mb-1.5 text-xs">
                      <span style={{ color: colors.textSecondary }}>
                        {prog.enrolled} {prog.enrolled === 1 ? "empleado inscrito" : "empleados inscritos"}
                      </span>
                      <span className="font-semibold" style={{ color: colors.textPrimary }}>
                        {prog.completion || 0}% completado
                      </span>
                    </div>
                    <ProgressBar value={prog.completion || 0} color={barColor} />
                  </div>
                </div>

                {/* Actions */}
                <div className="p-5 pt-0">
                  <div className="flex gap-2 mt-4 flex-wrap items-center">
                    {/* Editar: permitido si no está cerrado ni tiene intentos rendidos */}
                    {(prog.canEdit ?? (statusKey === "borrador")) && (
                      <button
                        onClick={() => navigate(`${basePath}/${prog.id}`)}
                        className="px-3 py-1.5 rounded-lg border text-xs font-medium transition-colors hover:bg-muted/40"
                        style={{ borderColor: colors.border, color: colors.textSecondary }}
                      >
                        Editar
                      </button>
                    )}

                    {/* Ver Detalle: para programas que NO estén en borrador */}
                    {statusKey !== "borrador" && (
                      <button
                        onClick={() => navigate(`${basePath}/${prog.id}/detail`)}
                        className="px-3 py-1.5 rounded-lg border text-xs font-medium transition-colors hover:bg-muted/40"
                        style={{ borderColor: colors.border, color: colors.textSecondary }}
                      >
                        Ver Detalle
                      </button>
                    )}

                    {/* Asignar: solo si no es borrador ni cerrado */}
                    <button
                      disabled={statusKey === "borrador" || statusKey === "cerrado"}
                      onClick={() => navigate(`${basePath}/${prog.id}/assign`)}
                      className="px-3 py-1.5 rounded-lg text-xs font-medium text-white disabled:opacity-50 disabled:cursor-not-allowed transition-opacity"
                      style={{ backgroundColor: colors.secondary }}
                    >
                      Asignar
                    </button>

                    {/* Ver Progreso */}
                    <button
                      onClick={() => navigate(`${basePath}/${prog.id}/progress`)}
                      className="px-3 py-1.5 rounded-lg border text-xs font-medium transition-colors hover:bg-muted/40"
                      style={{ borderColor: colors.border, color: colors.textSecondary }}
                    >
                      Ver Progreso
                    </button>

                    {/* Cerrar: si activo */}
                    {(prog.canClose ?? statusKey === "activo") && (
                      <button
                        onClick={() => setProgramToClose(prog)}
                        className="px-3 py-1.5 rounded-lg border text-xs font-medium transition-colors hover:bg-red-50"
                        style={{ borderColor: colors.error, color: colors.error }}
                      >
                        Cerrar
                      </button>
                    )}

                    {/* Clonar */}
                    {(prog.canClone ?? true) && (
                      <button
                        title="Clonar este programa"
                        disabled={isProcessing}
                        onClick={() => handleClone(prog.id)}
                        className="px-2.5 py-1.5 rounded-lg border text-xs font-medium transition-colors hover:bg-muted/40 disabled:opacity-50"
                        style={{ borderColor: colors.border, color: colors.textSecondary }}
                      >
                        <Copy size={12} />
                      </button>
                    )}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
