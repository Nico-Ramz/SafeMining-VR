import { useState, useEffect, useCallback, useRef } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Download, ChevronDown, ChevronUp, RefreshCw, AlertCircle, Search, MoreVertical, UserX, RotateCcw, Eye, EyeOff } from "lucide-react";
import { Breadcrumb, PageHeader, StatusBadge, ProgressBar, Avatar, colors, EmptyState, OutlinedBtn, ConfirmModal } from "../shared";
import { useAuth } from "../../contexts/AuthContext";
import { ProgramaService, EmpleadoProgresoDTO, EmpleadoProgresoItemDTO, ProgramaResponseDTO, ProgramaCardResponseDTO } from "../../services/ProgramaService";
import { notify, extractErrorMessage } from "../../shared/utils/notification";
import { AttemptReviewModal } from "./AttemptReviewModal";

export function EmployeeProgress() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { currentRole } = useAuth();
  const isCoordinator = currentRole === "ROLE_COORDINATOR";
  const basePath = isCoordinator ? "/coordinator/programs" : "/company/programs";

  const [availablePrograms, setAvailablePrograms] = useState<ProgramaCardResponseDTO[]>([]);
  const [selectedProgramId, setSelectedProgramId] = useState<string | null>(null);
  const [loadingPrograms, setLoadingPrograms] = useState<boolean>(!id);

  const effectiveId = id || selectedProgramId;

  const [program, setProgram] = useState<ProgramaResponseDTO | null>(null);
  const [employees, setEmployees] = useState<EmpleadoProgresoDTO[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [searchTerm, setSearchTerm] = useState<string>("");
  const [statusFilter, setStatusFilter] = useState<string>("todos");
  const [expandedId, setExpandedId] = useState<number | null>(null);
  const [activeMenuId, setActiveMenuId] = useState<number | null>(null);
  const [revokingEmp, setRevokingEmp] = useState<EmpleadoProgresoDTO | null>(null);
  const [isRevoking, setIsRevoking] = useState<boolean>(false);
  const [bulkReviewModalOpen, setBulkReviewModalOpen] = useState<boolean>(false);
  const [bulkActionType, setBulkActionType] = useState<"enable" | "disable">("enable");
  const [isUpdatingReview, setIsUpdatingReview] = useState<boolean>(false);
  const [reviewTarget, setReviewTarget] = useState<{
    emp: EmpleadoProgresoDTO;
    item: EmpleadoProgresoItemDTO;
  } | null>(null);

  const menuRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (menuRef.current && !menuRef.current.contains(event.target as Node)) {
        setActiveMenuId(null);
      }
    };
    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, []);

  // Cargar programas si se accede sin :id (ej: /coordinator/employees)
  useEffect(() => {
    if (!id) {
      let isMounted = true;
      setLoadingPrograms(true);
      ProgramaService.getAll()
        .then((progs) => {
          if (!isMounted) return;
          setAvailablePrograms(progs);
          if (progs.length > 0) {
            setSelectedProgramId(String(progs[0].id));
          } else {
            setLoading(false);
          }
        })
        .catch((err) => {
          if (!isMounted) return;
          console.error("Error al cargar lista de programas:", err);
          setError("No se pudieron cargar los programas disponibles.");
          setLoading(false);
        })
        .finally(() => {
          if (isMounted) setLoadingPrograms(false);
        });
      return () => {
        isMounted = false;
      };
    }
  }, [id]);

  const fetchData = useCallback(async () => {
    if (!effectiveId) {
      if (!id && !loadingPrograms) {
        setLoading(false);
      }
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const [progData, progProgress] = await Promise.all([
        ProgramaService.getById(effectiveId),
        ProgramaService.getProgreso(effectiveId),
      ]);
      setProgram(progData);
      const sortedEmployees = (progProgress || []).slice().sort((a, b) => a.idEmpleado - b.idEmpleado);
      setEmployees(sortedEmployees);
    } catch (err: any) {
      console.error("Error al cargar progreso del programa:", err);
      setError(extractErrorMessage(err, "No se pudo cargar el progreso de los empleados."));
    } finally {
      setLoading(false);
    }
  }, [effectiveId, id, loadingPrograms]);

  useEffect(() => {
    if (effectiveId) {
      fetchData();
    }
  }, [effectiveId, fetchData]);

  const [downloadingCertId, setDownloadingCertId] = useState<number | null>(null);

  // HU-103 CA3 y CA4: Descarga del certificado oficial de aprobación en PDF
  const handleDownloadCertificate = async (emp: EmpleadoProgresoDTO) => {
    if (!effectiveId) return;
    try {
      setDownloadingCertId(emp.idEmpleado);
      const blob = await ProgramaService.descargarCertificado(effectiveId, emp.idEmpleado);
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      const sanitizedName = emp.nombreCompleto.replace(/[^a-zA-Z0-9_-]/g, "_");
      a.download = `Certificado_${sanitizedName}.pdf`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      window.URL.revokeObjectURL(url);
      notify.success(`Certificado de ${emp.nombreCompleto} descargado exitosamente.`);
    } catch (err: any) {
      console.error("Error al descargar certificado:", err);
      notify.error(err, "No se pudo descargar el certificado.");
    } finally {
      setDownloadingCertId(null);
    }
  };

  // HU-123 CA2 y CA3: Confirmar y ejecutar revocación
  const handleConfirmRevoke = async () => {
    if (!effectiveId || !revokingEmp) return;
    setIsRevoking(true);
    try {
      await ProgramaService.revocarAsignacion(effectiveId, revokingEmp.idEmpleado);
      notify.success("Asignación revocada exitosamente.");
      setRevokingEmp(null);
      setActiveMenuId(null);
      await fetchData();
    } catch (err: any) {
      console.error("Error al revocar asignación:", err);
      notify.error(err, "No se pudo revocar la asignación.");
      setRevokingEmp(null);
    } finally {
      setIsRevoking(false);
    }
  };

  const [enablingItemKey, setEnablingItemKey] = useState<string | null>(null);

  const handleHabilitarIntentosItem = async (emp: EmpleadoProgresoDTO, item: EmpleadoProgresoItemDTO) => {
    if (!effectiveId || !emp.idEmpleado) return;
    const itemKey = `${emp.idEmpleado}-${item.itemId || item.programaExamenId || item.nombreItem}`;
    try {
      setEnablingItemKey(itemKey);
      const isExamen = item.tipo?.toLowerCase().includes("exam");
      const isSim = item.tipo?.toLowerCase().includes("sim") || item.tipo?.toLowerCase().includes("vr");

      const res = await ProgramaService.habilitarIntentosAdicionales(effectiveId, emp.idEmpleado, {
        idExamen: isExamen ? item.itemId : undefined,
        programaExamenId: isExamen ? item.programaExamenId : undefined,
        idCapacitacion: isSim ? item.itemId : undefined,
        programaCapacitacionId: isSim ? item.programaCapacitacionId : undefined
      });

      notify.success(res.mensaje || `Intentos adicionales habilitados para ${item.nombreItem}.`);
      await fetchData();
    } catch (err: any) {
      console.error("Error al habilitar intentos:", err);
      notify.error(err, `No se pudieron habilitar intentos para ${item.nombreItem}.`);
    } finally {
      setEnablingItemKey(null);
    }
  };

  const handleToggleRevisionEmpleado = async (emp: EmpleadoProgresoDTO, habilitar: boolean, idExamen?: number) => {
    if (!effectiveId || !emp.idEmpleado) return;
    try {
      await ProgramaService.habilitarRevisionEmpleado(effectiveId, emp.idEmpleado, habilitar, idExamen);
      notify.success(
        habilitar
          ? `Revisión de examen habilitada para ${emp.nombreCompleto}.`
          : `Revisión de examen deshabilitada para ${emp.nombreCompleto}.`
      );
      setActiveMenuId(null);
      await fetchData();
    } catch (err: any) {
      console.error("Error al modificar revisión:", err);
      notify.error(err, "No se pudo cambiar el estado de la revisión.");
    }
  };

  const handleConfirmBulkRevision = async () => {
    if (!effectiveId) return;
    setIsUpdatingReview(true);
    try {
      const habilitar = bulkActionType === "enable";
      await ProgramaService.habilitarRevisionTodos(effectiveId, habilitar);
      notify.success(
        habilitar
          ? "Revisión de exámenes habilitada para todos los participantes."
          : "Revisión de exámenes deshabilitada para todos los participantes."
      );
      setBulkReviewModalOpen(false);
      await fetchData();
    } catch (err: any) {
      console.error("Error al actualizar revisión masiva:", err);
      notify.error(err, "No se pudo actualizar la revisión para todos los empleados.");
    } finally {
      setIsUpdatingReview(false);
    }
  };

  const filteredEmployees = employees.filter((emp) => {
    const matchesSearch =
      searchTerm.trim() === "" ||
      emp.nombreCompleto.toLowerCase().includes(searchTerm.toLowerCase()) ||
      emp.email.toLowerCase().includes(searchTerm.toLowerCase());

    const empStatusLower = (emp.estado || "").toLowerCase();
    const matchesFilter =
      statusFilter === "todos" ||
      (statusFilter === "completado" && (empStatusLower.includes("completado") || emp.porcentajeProgreso === 100)) ||
      (statusFilter === "en progreso" && empStatusLower.includes("progreso")) ||
      (statusFilter === "sin comenzar" && empStatusLower.includes("sin comenzar"));

    return matchesSearch && matchesFilter;
  });

  const programTitle = program?.nombrePrograma || "Programa de Capacitación";

  const programPolicy =
    program?.politicaRevision ||
    employees[0]?.items?.find((it) => it.tipo?.toLowerCase() === "exam")?.politicaRevision ||
    "AL_FINALIZAR_INTENTOS";

  const isEmployeeReviewActive = (emp: EmpleadoProgresoDTO): boolean => {
    const examItems = emp.items?.filter((it) => it.tipo?.toLowerCase() === "exam") || [];
    if (examItems.length === 0) {
      return programPolicy === "INMEDIATAMENTE";
    }
    return examItems.some((it) => {
      if (it.revisionHabilitada !== undefined && it.revisionHabilitada !== null) {
        return it.revisionHabilitada;
      }
      const pol = it.politicaRevision || programPolicy;
      return pol === "INMEDIATAMENTE";
    });
  };

  const isGlobalReviewActive =
    employees.length > 0
      ? employees.some((e) => isEmployeeReviewActive(e))
      : programPolicy === "INMEDIATAMENTE";

  return (
    <div>
      {/* HU-123 CA2: Modal de Confirmación de Revocación */}
      {revokingEmp && (
        <ConfirmModal
          title="Revocar Asignación"
          description="El empleado perderá el acceso al programa y no podrá realizar simulaciones ni exámenes. Su progreso actual se conservará en el historial."
          confirmLabel={isRevoking ? "Revocando..." : "Confirmar Revocación"}
          dangerous={true}
          onCancel={() => {
            if (!isRevoking) setRevokingEmp(null);
          }}
          onConfirm={handleConfirmRevoke}
        />
      )}

      {/* Modal de Confirmación de Revisión Masiva */}
      {bulkReviewModalOpen && (
        <ConfirmModal
          title={bulkActionType === "enable" ? "Habilitar Revisión de Exámenes a Todos" : "Deshabilitar Revisión de Exámenes a Todos"}
          description={
            bulkActionType === "enable"
              ? "Todos los empleados inscriptos en este programa podrán acceder a la revisión pedagógica con el desglose de preguntas y respuestas correctas en sus intentos de examen."
              : "Se desactivará el acceso al desglose pedagógico para todos los empleados que no cumplan la política de revisión estándar del examen."
          }
          confirmLabel={
            isUpdatingReview
              ? "Actualizando..."
              : bulkActionType === "enable"
              ? "Habilitar a Todos"
              : "Deshabilitar a Todos"
          }
          dangerous={bulkActionType === "disable"}
          onCancel={() => {
            if (!isUpdatingReview) setBulkReviewModalOpen(false);
          }}
          onConfirm={handleConfirmBulkRevision}
        />
      )}

      {/* Breadcrumb */}
      <Breadcrumb
        items={
          id
            ? [
                { label: isCoordinator ? "Mis Programas" : "Programas", onClick: () => navigate(basePath) },
                {
                  label: programTitle,
                  onClick: () =>
                    navigate(
                      (program?.estado || "").toLowerCase() === "borrador"
                        ? `${basePath}/${effectiveId}`
                        : `${basePath}/${effectiveId}/detail`
                    ),
                },
                { label: "Progreso de Empleados" },
              ]
            : [
                { label: isCoordinator ? "Mis Programas" : "Programas", onClick: () => navigate(basePath) },
                { label: "Progreso de Empleados" },
              ]
        }
      />

      <PageHeader
        title="Progreso de Empleados"
        subtitle={id ? programTitle : (program ? `Programa: ${programTitle}` : "Monitoreo y avance de empleados en programas")}
        actions={
          <div className="flex items-center gap-2">
            {isGlobalReviewActive ? (
              <OutlinedBtn
                onClick={() => {
                  setBulkActionType("disable");
                  setBulkReviewModalOpen(true);
                }}
              >
                <EyeOff size={14} className="text-amber-600" /> Deshabilitar revisión a todos
              </OutlinedBtn>
            ) : (
              <OutlinedBtn
                onClick={() => {
                  setBulkActionType("enable");
                  setBulkReviewModalOpen(true);
                }}
              >
                <Eye size={14} className="text-emerald-600" /> Habilitar revisión a todos
              </OutlinedBtn>
            )}
            <OutlinedBtn onClick={fetchData}>
              <RefreshCw size={14} className={loading || loadingPrograms ? "animate-spin" : ""} /> Actualizar
            </OutlinedBtn>
          </div>
        }
      />

      {/* Selector de Programa (cuando se accede desde /coordinator/employees sin :id en la URL) */}
      {!id && (
        <div
          className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 p-4 rounded-xl border bg-card"
          style={{ borderColor: colors.border }}
        >
          <div className="flex items-center gap-3 flex-wrap">
            <span className="text-sm font-semibold" style={{ color: colors.textPrimary }}>
              Programa a consultar:
            </span>
            {loadingPrograms ? (
              <span className="text-xs text-muted-foreground animate-pulse">Cargando programas...</span>
            ) : availablePrograms.length === 0 ? (
              <span className="text-xs text-muted-foreground">No tienes programas asignados actualmente</span>
            ) : (
              <select
                value={selectedProgramId || ""}
                onChange={(e) => setSelectedProgramId(e.target.value)}
                className="px-3 py-1.5 rounded-lg border text-sm font-medium outline-none bg-background cursor-pointer"
                style={{ borderColor: colors.border, color: colors.textPrimary }}
              >
                {availablePrograms.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.name} ({p.status}) - {p.enrolled} {p.enrolled === 1 ? "empleado" : "empleados"}
                  </option>
                ))}
              </select>
            )}
          </div>
          {!loadingPrograms && availablePrograms.length > 0 && (
            <div className="text-xs text-muted-foreground">
              {availablePrograms.length} {availablePrograms.length === 1 ? "programa disponible" : "programas disponibles"}
            </div>
          )}
        </div>
      )}

      {/* Estado si el coordinador no tiene programas asignados */}
      {!id && !loadingPrograms && availablePrograms.length === 0 ? (
        <div className="py-12">
          <EmptyState
            title="Sin programas asignados"
            subtitle="No tienes programas de capacitación asignados actualmente para coordinar o visualizar el progreso de empleados."
          />
        </div>
      ) : (
        <>
          {/* Filtros y Búsqueda */}
          <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-4 mb-6">
            <div className="flex flex-wrap gap-2">
              {["todos", "en progreso", "completado", "sin comenzar"].map((s) => (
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
                  {s}
                </button>
              ))}
            </div>

            <div className="relative min-w-[260px]">
              <Search
                size={16}
                className="absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
                style={{ color: colors.textSecondary }}
              />
              <input
                type="text"
                placeholder="Buscar por empleado..."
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
          {(loading || loadingPrograms) && (
            <div className="flex flex-col items-center justify-center py-24 gap-3">
              <RefreshCw size={32} className="animate-spin" style={{ color: colors.primary }} />
              <p className="text-sm font-medium" style={{ color: colors.textSecondary }}>
                Cargando progreso de empleados...
              </p>
            </div>
          )}

          {/* Error State */}
          {!(loading || loadingPrograms) && error && (
            <div
              className="p-6 rounded-xl border flex items-center justify-between mb-6 shadow-sm"
              style={{ borderColor: colors.error, backgroundColor: "rgba(239, 68, 68, 0.05)" }}
            >
              <div className="flex items-center gap-3">
                <AlertCircle size={24} style={{ color: colors.error }} />
                <div>
                  <p className="font-semibold text-sm" style={{ color: colors.error }}>
                    Error al cargar el progreso
                  </p>
                  <p className="text-xs" style={{ color: colors.textSecondary }}>
                    {error}
                  </p>
                </div>
              </div>
              <OutlinedBtn onClick={fetchData}>Reintentar</OutlinedBtn>
            </div>
          )}

          {/* Empty State */}
          {!(loading || loadingPrograms) && !error && filteredEmployees.length === 0 && (
            <EmptyState
              title="Sin empleados registrados"
              subtitle={
                searchTerm || statusFilter !== "todos"
                  ? "No se encontraron empleados que coincidan con la búsqueda o filtro."
                  : "Este programa no tiene empleados inscriptos actualmente."
              }
              action={
                effectiveId && program?.codigoEstadoPrograma !== "BORRADOR" && program?.codigoEstadoPrograma !== "CERRADO" ? (
                  <OutlinedBtn onClick={() => navigate(`${basePath}/${effectiveId}/assign`)}>
                    Asignar Empleados
                  </OutlinedBtn>
                ) : undefined
              }
            />
          )}

      {/* Table Data */}
      {!loading && !error && filteredEmployees.length > 0 && (
        <div
          className="bg-card rounded-xl border shadow-sm"
          style={{ borderColor: colors.border }}
        >
          <div className="overflow-x-auto pb-16 min-h-[260px]">
            <table className="w-full text-sm">
              <thead
                style={{
                  backgroundColor: colors.bg,
                  borderBottom: `1px solid ${colors.border}`,
                }}
              >
                <tr>
                  {[
                    "Empleado",
                    "Estado",
                    "Progreso",
                    "Sesiones VR",
                    "Exámenes",
                    "Última Actividad",
                    "Certificado",
                    "Detalles",
                    "Acciones",
                  ].map((h) => (
                    <th
                      key={h}
                      className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider"
                      style={{ color: colors.textSecondary }}
                    >
                      {h}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {filteredEmployees.map((emp) => {
                  const isExpanded = expandedId === emp.idEmpleado;
                  const isMenuOpen = activeMenuId === emp.idEmpleado;
                  const isAssignmentActive = emp.asignacionActiva !== false;

                  return (
                    <tr key={`emp-group-${emp.idEmpleado}`} className="contents">
                      <tr
                        className={`cursor-pointer transition-colors hover:bg-muted/40 ${
                          isExpanded ? "bg-primary/5" : ""
                        }`}
                        style={{ borderBottom: `1px solid ${colors.border}` }}
                        onClick={() =>
                          setExpandedId(isExpanded ? null : emp.idEmpleado)
                        }
                      >
                        <td className="px-5 py-3.5">
                          <div className="flex items-center gap-3">
                            <Avatar name={emp.nombreCompleto} size={32} />
                            <div>
                              <span
                                className="font-medium block leading-tight"
                                style={{ color: colors.textPrimary }}
                              >
                                {emp.nombreCompleto}
                              </span>
                              <span
                                className="text-xs"
                                style={{ color: colors.textSecondary }}
                              >
                                {emp.email}
                              </span>
                            </div>
                          </div>
                        </td>
                        <td className="px-5 py-3.5">
                          <div className="flex flex-col gap-1 items-start">
                            <StatusBadge status={emp.estado} />
                            {(() => {
                              const blockedItems = emp.items?.filter(
                                (it) =>
                                  it.resultado === "Bloqueado" ||
                                  ((it.intentosUtilizados || 0) >= (it.intentosMaximos || 1) && it.resultado !== "Aprobado")
                              ) || [];
                              if (blockedItems.length > 0) {
                                return (
                                  <span
                                    className="inline-flex items-center gap-1 text-[10px] font-semibold text-amber-700 bg-amber-50 dark:bg-amber-950/40 dark:text-amber-300 px-1.5 py-0.5 rounded border border-amber-300 dark:border-amber-800"
                                    title={`${blockedItems.length} actividad(es) sin intentos restantes`}
                                  >
                                    ⚠️ {blockedItems.length} sin intentos
                                  </span>
                                );
                              }
                              return null;
                            })()}
                          </div>
                        </td>
                        <td className="px-5 py-3.5 w-44">
                          <div className="flex items-center gap-2">
                            <div className="flex-1">
                              <ProgressBar value={emp.porcentajeProgreso} />
                            </div>
                            <span
                              className="text-xs font-semibold w-10 text-right"
                              style={{ color: colors.textSecondary }}
                            >
                              {emp.porcentajeProgreso}%
                            </span>
                          </div>
                        </td>
                        <td
                          className="px-5 py-3.5 font-semibold"
                          style={{ color: colors.textPrimary }}
                        >
                          {emp.sesionesVREjecutadas}
                        </td>
                        <td
                          className="px-5 py-3.5 font-semibold"
                          style={{ color: colors.textPrimary }}
                        >
                          {emp.examenesRespondidos}
                        </td>
                        <td
                          className="px-5 py-3.5 text-xs"
                          style={{ color: colors.textSecondary }}
                        >
                          {emp.ultimaActividad}
                        </td>
                        <td className="px-5 py-3.5">
                          {emp.certificadoDisponible ? (
                            <button
                              type="button"
                              disabled={downloadingCertId === emp.idEmpleado}
                              onClick={(e) => {
                                e.stopPropagation();
                                handleDownloadCertificate(emp);
                              }}
                              className="flex items-center gap-1.5 px-2.5 py-1 rounded-lg text-xs font-medium text-white shadow-xs transition-transform active:scale-95 disabled:opacity-50"
                              style={{ backgroundColor: colors.success }}
                              title="Descargar Certificado de Aprobación"
                            >
                              <Download size={12} className={downloadingCertId === emp.idEmpleado ? "animate-spin" : ""} /> PDF
                            </button>
                          ) : (
                            <span
                              className="text-xs font-semibold px-2"
                              style={{ color: colors.textSecondary }}
                              title="Certificado pendiente de aprobación"
                            >
                              —
                            </span>
                          )}
                        </td>
                        <td className="px-5 py-3.5">
                          <button
                            type="button"
                            className="p-1 rounded text-gray-500 hover:text-gray-700 transition-colors"
                            onClick={(e) => {
                              e.stopPropagation();
                              setExpandedId(isExpanded ? null : emp.idEmpleado);
                            }}
                          >
                            {isExpanded ? (
                              <ChevronUp size={16} />
                            ) : (
                              <ChevronDown size={16} />
                            )}
                          </button>
                        </td>
                        {/* HU-123 CA1: Menú de Acciones / Revocar Asignación */}
                        <td className="px-5 py-3.5 relative" onClick={(e) => e.stopPropagation()}>
                          {isAssignmentActive ? (
                            <div className="relative inline-block text-left" ref={isMenuOpen ? menuRef : null}>
                              <button
                                type="button"
                                aria-label="Menú de acciones"
                                className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors text-gray-600 hover:text-gray-900"
                                onClick={() => setActiveMenuId(isMenuOpen ? null : emp.idEmpleado)}
                              >
                                <MoreVertical size={16} />
                              </button>

                              {isMenuOpen && (
                                <div
                                  className="absolute right-0 mt-1 w-56 rounded-xl shadow-2xl bg-white border z-50 py-1 text-sm animate-fade-in"
                                  style={{
                                    borderColor: colors.border,
                                    boxShadow: "0 10px 30px rgba(0,0,0,0.15), 0 4px 6px rgba(0,0,0,0.05)",
                                    minWidth: "220px"
                                  }}
                                >

                                  {(() => {
                                    const isReviewActive = isEmployeeReviewActive(emp);
                                    return (
                                      <button
                                        type="button"
                                        className={`w-full text-left px-4 py-2.5 flex items-center gap-2 font-medium text-xs border-b transition-colors ${
                                          isReviewActive
                                            ? "hover:bg-amber-50 text-amber-700"
                                            : "hover:bg-emerald-50 text-emerald-700"
                                        }`}
                                        style={{ borderColor: colors.border }}
                                        onClick={() => {
                                          handleToggleRevisionEmpleado(emp, !isReviewActive);
                                        }}
                                      >
                                        {isReviewActive ? (
                                          <>
                                            <EyeOff size={14} />
                                            Deshabilitar revisión de examen
                                          </>
                                        ) : (
                                          <>
                                            <Eye size={14} />
                                            Habilitar revisión de examen
                                          </>
                                        )}
                                      </button>
                                    );
                                  })()}

                                  <button
                                    type="button"
                                    className="w-full text-left px-4 py-2.5 flex items-center gap-2 hover:bg-red-50 text-red-600 transition-colors font-medium text-xs"
                                    onClick={() => {
                                      setActiveMenuId(null);
                                      setRevokingEmp(emp);
                                    }}
                                  >
                                    <UserX size={14} />
                                    Revocar asignación
                                  </button>
                                </div>
                              )}
                            </div>
                          ) : (
                            <span className="text-xs text-gray-400 italic">
                              Revocada
                            </span>
                          )}
                        </td>
                      </tr>

                      {/* Fila expandida con desglose de ítems */}
                      {isExpanded && (
                        <tr
                          className="bg-muted/20"
                          style={{ borderBottom: `1px solid ${colors.border}` }}
                        >
                          <td colSpan={9} className="px-8 py-4">
                            <p
                              className="text-xs font-semibold uppercase tracking-wide mb-3"
                              style={{ color: colors.textSecondary }}
                            >
                              Detalle por Contenido Formativo
                            </p>
                            {(!emp.items || emp.items.length === 0) ? (
                              <p className="text-xs text-gray-500 py-2">
                                Sin registros de intentos individuales aún.
                              </p>
                            ) : (
                              <div className="space-y-2">
                                {emp.items.map((item, idx) => (
                                  <div
                                    key={idx}
                                    className="flex items-center justify-between gap-4 bg-card p-3 rounded-lg border shadow-2xs"
                                    style={{ borderColor: colors.border }}
                                  >
                                    <div className="flex-1">
                                      <div className="flex items-center gap-2">
                                        <span
                                          className="text-sm font-medium"
                                          style={{ color: colors.textPrimary }}
                                        >
                                          {item.nombreItem}
                                        </span>
                                        <span
                                          className="text-[10px] uppercase font-bold px-1.5 py-0.5 rounded"
                                          style={{
                                            backgroundColor: colors.bg,
                                            color: colors.textSecondary,
                                          }}
                                        >
                                          {item.tipo}
                                        </span>
                                      </div>
                                    </div>
                                    <StatusBadge status={item.resultado} />
                                    <span
                                      className="text-xs"
                                      style={{ color: colors.textSecondary }}
                                    >
                                      Intentos: {item.intentosUtilizados} /{" "}
                                      {item.intentosMaximos}
                                    </span>
                                    {item.mejorNota !== undefined && item.mejorNota !== null ? (
                                      <span
                                        className="font-semibold text-xs px-2 py-0.5 rounded"
                                        style={{
                                          color:
                                            item.mejorNota >= 70
                                              ? colors.success
                                              : colors.error,
                                          backgroundColor:
                                            item.mejorNota >= 70
                                              ? "rgba(34, 197, 94, 0.1)"
                                              : "rgba(239, 68, 68, 0.1)",
                                        }}
                                      >
                                        Nota: {item.mejorNota}
                                      </span>
                                    ) : (
                                      <span
                                        className="text-xs"
                                        style={{ color: colors.textSecondary }}
                                      >
                                        Sin calificar
                                      </span>
                                    )}
                                    <span
                                      className="text-xs"
                                      style={{ color: colors.textSecondary }}
                                    >
                                      {item.fechaCompletado || "En curso"}
                                    </span>

                                    <div className="flex items-center gap-2 ml-2 pl-2 border-l" style={{ borderColor: colors.border }}>
                                      {/* Botón para habilitar más intentos específicamente en este examen o simulación */}
                                      {item.resultado !== "Aprobado" && (
                                        <button
                                          type="button"
                                          disabled={enablingItemKey === `${emp.idEmpleado}-${item.itemId || item.programaExamenId || item.nombreItem}`}
                                          onClick={(e) => {
                                            e.stopPropagation();
                                            handleHabilitarIntentosItem(emp, item);
                                          }}
                                          className={`inline-flex items-center gap-1.5 text-xs px-2.5 py-1 rounded-lg font-medium transition-all border shadow-2xs cursor-pointer ${
                                            item.resultado === "Bloqueado" || (item.intentosUtilizados || 0) >= (item.intentosMaximos || 1)
                                              ? "border-amber-400 bg-amber-50 dark:bg-amber-950/40 text-amber-900 dark:text-amber-200 hover:bg-amber-100 font-semibold"
                                              : "border-gray-200 dark:border-gray-700 bg-gray-50 dark:bg-gray-800 text-gray-700 dark:text-gray-300 hover:bg-gray-100"
                                          }`}
                                          title={`Habilitar intentos adicionales solo para ${item.nombreItem}`}
                                        >
                                          <RotateCcw
                                            size={12}
                                            className={
                                              enablingItemKey === `${emp.idEmpleado}-${item.itemId || item.programaExamenId || item.nombreItem}`
                                                ? "animate-spin text-amber-600"
                                                : item.resultado === "Bloqueado"
                                                ? "text-amber-700"
                                                : "text-gray-500"
                                            }
                                          />
                                          {enablingItemKey === `${emp.idEmpleado}-${item.itemId || item.programaExamenId || item.nombreItem}`
                                            ? "Habilitando..."
                                            : item.resultado === "Bloqueado" || (item.intentosUtilizados || 0) >= (item.intentosMaximos || 1)
                                            ? "Habilitar más intentos"
                                            : "Rehabilitar intentos"}
                                        </button>
                                      )}

                                      {((item.intentosUtilizados || 0) > 0 || item.mejorNota != null || (item.resultado && item.resultado !== "Pendiente")) ? (
                                        <button
                                          type="button"
                                          onClick={(e) => {
                                            e.stopPropagation();
                                            setReviewTarget({ emp, item });
                                          }}
                                          className="inline-flex items-center gap-1.5 text-xs px-2.5 py-1 rounded-lg font-medium transition-all border border-blue-200 bg-blue-50 text-blue-800 hover:bg-blue-100 hover:border-blue-300 shadow-2xs cursor-pointer"
                                          title="Revisar el historial de intentos del participante"
                                        >
                                          <Eye size={12} className="text-blue-700" />
                                          Revisar intentos
                                        </button>
                                      ) : (
                                        item.resultado === "Aprobado" && (
                                          <span className="text-[11px] text-gray-400 italic">Completado</span>
                                        )
                                      )}
                                    </div>
                                  </div>
                                ))}
                              </div>
                            )}
                          </td>
                        </tr>
                      )}
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}
        </>
      )}

      {reviewTarget && effectiveId && (
        <AttemptReviewModal
          isOpen={Boolean(reviewTarget)}
          onClose={() => setReviewTarget(null)}
          idPrograma={effectiveId}
          programTitle={programTitle}
          idEmpleado={reviewTarget.emp.idEmpleado}
          nombreEmpleado={reviewTarget.emp.nombreCompleto}
          item={reviewTarget.item}
        />
      )}
    </div>
  );
}

