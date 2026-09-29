import { useState, useEffect, useCallback } from "react";
import { useNavigate } from "react-router-dom";
import { Plus, Copy, Calendar, Users, Play, FileText, Search, RefreshCw, AlertCircle, Trash2, Archive, ArchiveRestore, CalendarClock } from "lucide-react";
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
  closed: "#6B7280",
  vencido: "#F59E0B",
  expired: "#F59E0B",
  archivado: "#64748B",
  archived: "#64748B"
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
  const [programToActivate, setProgramToActivate] = useState<ProgramaCardResponseDTO | null>(null);
  const [programToDelete, setProgramToDelete] = useState<ProgramaCardResponseDTO | null>(null);
  const [programToArchive, setProgramToArchive] = useState<ProgramaCardResponseDTO | null>(null);
  const [programToUnarchive, setProgramToUnarchive] = useState<ProgramaCardResponseDTO | null>(null);
  const [programToExtend, setProgramToExtend] = useState<ProgramaCardResponseDTO | null>(null);
  const [extendStartDate, setExtendStartDate] = useState<string>("");
  const [extendEndDate, setExtendEndDate] = useState<string>("");
  const [extendError, setExtendError] = useState<string | null>(null);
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

  const handleConfirmActivate = async () => {
    if (!programToActivate) return;
    try {
      setIsProcessing(true);
      await ProgramaService.activar(programToActivate.id);
      const msg = `Programa "${programToActivate.name}" activado exitosamente`;
      notify.success(msg);
      setToastMessage({ text: msg, type: "success" });
      setProgramToActivate(null);
      await fetchPrograms();
    } catch (err: any) {
      console.error("Error al activar programa:", err);
      notify.error(err, "Error al activar el programa");
      setToastMessage({ text: extractErrorMessage(err, "Error al activar el programa"), type: "error" });
    } finally {
      setIsProcessing(false);
    }
  };

  const handleConfirmDelete = async () => {
    if (!programToDelete) return;
    try {
      setIsProcessing(true);
      await ProgramaService.delete(programToDelete.id);
      const msg = `Programa "${programToDelete.name}" eliminado exitosamente`;
      notify.success(msg);
      setToastMessage({ text: msg, type: "success" });
      setProgramToDelete(null);
      await fetchPrograms();
    } catch (err: any) {
      console.error("Error al eliminar programa:", err);
      notify.error(err, "Error al eliminar el programa");
      setToastMessage({ text: extractErrorMessage(err, "Error al eliminar el programa"), type: "error" });
    } finally {
      setIsProcessing(false);
    }
  };

  const handleConfirmArchive = async () => {
    if (!programToArchive) return;
    try {
      setIsProcessing(true);
      await ProgramaService.archivar(programToArchive.id);
      const msg = `Programa "${programToArchive.name}" archivado exitosamente`;
      notify.success(msg);
      setToastMessage({ text: msg, type: "success" });
      setProgramToArchive(null);
      await fetchPrograms();
    } catch (err: any) {
      console.error("Error al archivar programa:", err);
      notify.error(err, "Error al archivar el programa");
      setToastMessage({ text: extractErrorMessage(err, "Error al archivar el programa"), type: "error" });
    } finally {
      setIsProcessing(false);
    }
  };

  const handleConfirmUnarchive = async () => {
    if (!programToUnarchive) return;
    try {
      setIsProcessing(true);
      await ProgramaService.desarchivar(programToUnarchive.id);
      const msg = `Programa "${programToUnarchive.name}" desarchivado exitosamente`;
      notify.success(msg);
      setToastMessage({ text: msg, type: "success" });
      setProgramToUnarchive(null);
      await fetchPrograms();
    } catch (err: any) {
      console.error("Error al desarchivar programa:", err);
      notify.error(err, "Error al desarchivar el programa");
      setToastMessage({ text: extractErrorMessage(err, "Error al desarchivar el programa"), type: "error" });
    } finally {
      setIsProcessing(false);
    }
  };

  const handleOpenExtendModal = (prog: ProgramaCardResponseDTO) => {
    setProgramToExtend(prog);
    setExtendStartDate(prog.rawStartDate || "");
    setExtendEndDate(prog.rawEndDate || "");
    setExtendError(null);
  };

  const handleConfirmExtend = async () => {
    if (!programToExtend) return;
    if (!extendEndDate) {
      const msg = "Debes especificar la nueva fecha de finalización estimada.";
      notify.error(msg);
      setExtendError(msg);
      return;
    }
    if (extendStartDate && extendEndDate < extendStartDate) {
      const msg = "La fecha de finalización no puede ser anterior a la fecha de inicio.";
      notify.error(msg);
      setExtendError(msg);
      return;
    }
    try {
      setIsProcessing(true);
      setExtendError(null);
      await ProgramaService.extenderPlazo(programToExtend.id, {
        fechaInicioPrograma: extendStartDate || undefined,
        fechaFinEstimadaPrograma: extendEndDate,
      });
      const msg = `Plazo extendido exitosamente para "${programToExtend.name}"`;
      notify.success(msg);
      setToastMessage({ text: msg, type: "success" });
      setProgramToExtend(null);
      await fetchPrograms();
    } catch (err: any) {
      console.error("Error al extender plazo:", err);
      notify.error(err, "Error al extender el plazo del programa.");
      setExtendError(extractErrorMessage(err, "Error al extender el plazo del programa."));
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

      {programToActivate && (
        <ConfirmModal
          title="¿Activar Programa de Capacitación?"
          description={`¿Estás seguro de que deseas activar el programa "${programToActivate.name}"? Pasará a estar publicado y disponible para ser asignado a los empleados.`}
          confirmLabel="Sí, Activar Programa"
          dangerous={false}
          onConfirm={handleConfirmActivate}
          onCancel={() => setProgramToActivate(null)}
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

      {programToDelete && (
        <ConfirmModal
          title="¿Eliminar Programa de Capacitación?"
          description={`¿Estás seguro de que deseas eliminar el borrador "${programToDelete.name}"? Esta acción removerá el programa del sistema.`}
          confirmLabel="Sí, Eliminar Borrador"
          dangerous={true}
          onConfirm={handleConfirmDelete}
          onCancel={() => setProgramToDelete(null)}
        />
      )}

      {programToArchive && (
        <ConfirmModal
          title="¿Archivar Programa de Capacitación?"
          description={`¿Estás seguro de que deseas archivar el programa "${programToArchive.name}"? El programa conservará intacto todo su historial de evaluaciones, notas y certificados para auditorías, pero dejará de mostrarse en la gestión activa.`}
          confirmLabel="Sí, Archivar Programa"
          dangerous={false}
          onConfirm={handleConfirmArchive}
          onCancel={() => setProgramToArchive(null)}
        />
      )}

      {programToUnarchive && (
        <ConfirmModal
          title="¿Desarchivar Programa de Capacitación?"
          description={`¿Deseas desarchivar el programa "${programToUnarchive.name}"? El programa volverá a figurar en estado Cerrado.`}
          confirmLabel="Sí, Desarchivar"
          dangerous={false}
          onConfirm={handleConfirmUnarchive}
          onCancel={() => setProgramToUnarchive(null)}
        />
      )}

      {/* Modal: Extender Plazo */}
      {programToExtend && (
        <div className="fixed inset-0 z-50 flex items-center justify-center">
          <div
            className="absolute inset-0 bg-black/50"
            onClick={() => !isProcessing && setProgramToExtend(null)}
          />
          <div
            className="relative bg-card rounded-xl shadow-xl p-6 w-full max-w-lg mx-4 border"
            style={{ borderColor: colors.border, backgroundColor: colors.white }}
          >
            <div className="flex items-center gap-3 mb-4">
              <div
                className="w-10 h-10 rounded-full flex items-center justify-center"
                style={{ backgroundColor: "#FEF3C7" }}
              >
                <CalendarClock size={20} className="text-amber-600" />
              </div>
              <div>
                <h3 className="text-lg font-semibold" style={{ color: colors.textPrimary }}>
                  Extender Plazo
                </h3>
                <p className="text-xs font-medium" style={{ color: colors.textSecondary }}>
                  {programToExtend.name}
                </p>
              </div>
            </div>

            <div
              className="mb-4 p-3 rounded-lg text-xs leading-relaxed"
              style={{ backgroundColor: "#FFFBEB", border: "1px solid #FDE68A", color: "#92400E" }}
            >
              💡 <strong>Nota:</strong> Modifica la fecha de finalización para extender la vigencia del programa. Si el programa se encontraba vencido, al establecer una fecha posterior a hoy volverá a estar <strong>Activo</strong> automáticamente para que los participantes continúen sus capacitaciones.
            </div>

            {extendError && (
              <div className="mb-4 p-3 rounded-lg bg-red-50 border border-red-200 text-xs text-red-700 flex items-center gap-2">
                <AlertCircle size={14} className="shrink-0" />
                <span>{extendError}</span>
              </div>
            )}

            <div className="space-y-4 mb-6">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">
                  Fecha de Inicio
                </label>
                <input
                  type="date"
                  value={extendStartDate}
                  onChange={(e) => setExtendStartDate(e.target.value)}
                  className="w-full px-3 py-2 rounded-lg border text-sm outline-none transition-colors"
                  style={{ borderColor: colors.border, backgroundColor: colors.white }}
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">
                  Fecha de Finalización Estimada <span className="text-red-500">*</span>
                </label>
                <input
                  type="date"
                  value={extendEndDate}
                  onChange={(e) => {
                    setExtendEndDate(e.target.value);
                    if (extendError) setExtendError(null);
                  }}
                  className="w-full px-3 py-2 rounded-lg border text-sm outline-none transition-colors"
                  style={{ borderColor: colors.border, backgroundColor: colors.white }}
                  required
                />
              </div>
            </div>

            <div className="flex justify-end gap-3">
              <OutlinedBtn disabled={isProcessing} onClick={() => setProgramToExtend(null)}>
                Cancelar
              </OutlinedBtn>
              <button
                disabled={isProcessing}
                onClick={handleConfirmExtend}
                className="px-4 py-2 rounded-lg text-sm font-medium text-white transition-opacity disabled:opacity-50 flex items-center gap-1.5"
                style={{ backgroundColor: colors.primary }}
              >
                {isProcessing ? "Guardando..." : "Guardar Plazo"}
              </button>
            </div>
          </div>
        </div>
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
          {["todos", "borrador", "activo", "completado", "vencido", "cerrado", "archivado"].map((s) => (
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
                        <div className="flex items-center gap-2 flex-wrap">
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
                    {/* 0. Activar: botón azul destacado para programas en borrador */}
                    {statusKey === "borrador" && (
                      <button
                        title="Activar programa inmediatamente"
                        disabled={isProcessing}
                        onClick={() => setProgramToActivate(prog)}
                        className="px-3 py-1.5 rounded-lg text-xs font-semibold text-white transition-all shadow-xs flex items-center gap-1.5 hover:brightness-110 active:brightness-95 disabled:opacity-50"
                        style={{ backgroundColor: colors.primary }}
                      >
                        <Play size={12} className="fill-white" /> Activar
                      </button>
                    )}

                    {/* 1. Asignar: primero */}
                    <button
                      disabled={statusKey === "borrador" || statusKey === "cerrado"}
                      onClick={() => navigate(`${basePath}/${prog.id}/assign`)}
                      className="px-3 py-1.5 rounded-lg text-xs font-medium text-white disabled:opacity-50 disabled:cursor-not-allowed transition-opacity"
                      style={{ backgroundColor: colors.secondary }}
                    >
                      Asignar
                    </button>

                    {/* 2. Ver Progreso: solo para programas publicados (no borradores) */}
                    {statusKey !== "borrador" && (
                      <button
                        onClick={() => navigate(`${basePath}/${prog.id}/progress`)}
                        className="px-3 py-1.5 rounded-lg border text-xs font-medium transition-colors hover:bg-muted/40"
                        style={{ borderColor: colors.border, color: colors.textSecondary }}
                      >
                        Ver Progreso
                      </button>
                    )}

                    {/* 3. Ver Detalle: disponible para todos los estados (incluyendo borradores) */}
                    <button
                      onClick={() => navigate(`${basePath}/${prog.id}/detail`)}
                      className="px-3 py-1.5 rounded-lg border text-xs font-medium transition-colors hover:bg-muted/40"
                      style={{ borderColor: colors.border, color: colors.textSecondary }}
                    >
                      Ver Detalle
                    </button>

                    {/* 4. Editar: permitido para borradores o activos sin intentos */}
                    {prog.canEdit && (
                      <button
                        onClick={() => navigate(`${basePath}/${prog.id}`)}
                        className="px-3 py-1.5 rounded-lg border text-xs font-medium transition-colors hover:bg-muted/40"
                        style={{ borderColor: colors.border, color: colors.textSecondary }}
                      >
                        Editar
                      </button>
                    )}

                    {/* 5. Extender Plazo: solo si NO se puede editar completo (para no superponer) */}
                    {(prog.canExtend && !prog.canEdit) && (
                      <button
                        onClick={() => handleOpenExtendModal(prog)}
                        className="px-3 py-1.5 rounded-lg border text-xs font-medium transition-colors hover:bg-amber-50 flex items-center gap-1.5"
                        style={{ borderColor: "#F59E0B", color: "#D97706" }}
                        title="Modificar fechas de vigencia"
                      >
                        <CalendarClock size={13} /> Extender Plazo
                      </button>
                    )}

                    {/* 6. Cerrar: si activo */}
                    {(prog.canClose ?? statusKey === "activo") && (
                      <button
                        onClick={() => setProgramToClose(prog)}
                        className="px-3 py-1.5 rounded-lg border text-xs font-medium transition-colors hover:bg-red-50"
                        style={{ borderColor: colors.error, color: colors.error }}
                      >
                        Cerrar
                      </button>
                    )}

                    {/* 7. Archivar: si el programa está cerrado */}
                    {prog.canArchive && (
                      <button
                        title="Archivar programa"
                        disabled={isProcessing}
                        onClick={() => setProgramToArchive(prog)}
                        className="px-2.5 py-1.5 rounded-lg border text-xs font-medium transition-colors hover:bg-slate-100 flex items-center gap-1.5"
                        style={{ borderColor: colors.border, color: colors.textSecondary }}
                      >
                        <Archive size={12} /> Archivar
                      </button>
                    )}

                    {/* 8. Desarchivar: si el programa está archivado */}
                    {prog.canUnarchive && (
                      <button
                        title="Desarchivar programa (volver a Cerrado)"
                        disabled={isProcessing}
                        onClick={() => setProgramToUnarchive(prog)}
                        className="px-2.5 py-1.5 rounded-lg border text-xs font-medium transition-colors hover:bg-slate-100 flex items-center gap-1.5"
                        style={{ borderColor: colors.border, color: colors.textSecondary }}
                      >
                        <ArchiveRestore size={12} /> Desarchivar
                      </button>
                    )}

                    {/* 9. Eliminar: exclusivamente para borradores */}
                    {prog.canDelete && (
                      <button
                        title="Eliminar borrador"
                        disabled={isProcessing}
                        onClick={() => setProgramToDelete(prog)}
                        className="p-1.5 rounded-lg border text-xs font-medium transition-colors hover:bg-red-50 text-red-600 disabled:opacity-50"
                        style={{ borderColor: "rgba(239, 68, 68, 0.3)" }}
                      >
                        <Trash2 size={13} />
                      </button>
                    )}

                    {/* 10. Duplicar: solo icono al final */}
                    {(prog.canClone ?? true) && (
                      <button
                        title="Duplicar programa"
                        disabled={isProcessing}
                        onClick={() => handleClone(prog.id)}
                        className="p-1.5 rounded-lg border text-xs font-medium transition-colors hover:bg-muted/40 disabled:opacity-50 flex items-center justify-center"
                        style={{ borderColor: colors.border, color: colors.textSecondary }}
                      >
                        <Copy size={13} />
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
