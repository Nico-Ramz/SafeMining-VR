import { useState, useEffect, useMemo } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Check, Users, Search, AlertCircle, RefreshCw, X, UserCheck } from "lucide-react";
import { Breadcrumb, PageHeader, PrimaryBtn, OutlinedBtn, Avatar, colors, Card, Toast } from "../shared";
import { useAuth } from "../../contexts/AuthContext";
import {
  ProgramaService,
  ProgramaResponseDTO,
  EmpleadoAsignacionDTO,
  CoordinadorDisponibleDTO
} from "../../services/ProgramaService";
import { notify, extractErrorMessage } from "../../shared/utils/notification";

export function AssignProgram() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { currentRole } = useAuth();
  const isCoordinator = currentRole === "ROLE_COORDINATOR";
  const basePath = isCoordinator ? "/coordinator/programs" : "/company/programs";

  const [program, setProgram] = useState<ProgramaResponseDTO | null>(null);
  const [employees, setEmployees] = useState<EmpleadoAsignacionDTO[]>([]);
  const [coordinadores, setCoordinadores] = useState<CoordinadorDisponibleDTO[]>([]);
  const [selectedCoordIds, setSelectedCoordIds] = useState<number[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [selected, setSelected] = useState<number[]>([]);
  const [searchQuery, setSearchQuery] = useState("");
  const [showConfirm, setShowConfirm] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [toast, setToast] = useState<{ message: string; type: "success" | "error" } | null>(null);

  const loadData = async () => {
    if (!id) return;
    setLoading(true);
    setError(null);
    try {
      const promises: [
        Promise<ProgramaResponseDTO>,
        Promise<EmpleadoAsignacionDTO[]>,
        Promise<CoordinadorDisponibleDTO[]>
      ] = [
        ProgramaService.getById(id),
        ProgramaService.getEmpleadosParaAsignacion(id),
        !isCoordinator && ProgramaService.getCoordinadoresDisponibles
          ? ProgramaService.getCoordinadoresDisponibles().catch(() => [])
          : Promise.resolve([])
      ];
      const [progData, empData, coordsData] = await Promise.all(promises);
      setProgram(progData);
      setEmployees(empData || []);
      const activeCoords = coordsData || [];
      setCoordinadores(activeCoords);

      if (progData?.coordinadorIds && progData.coordinadorIds.length > 0) {
        setSelectedCoordIds(progData.coordinadorIds);
      } else if (activeCoords.length > 0) {
        setSelectedCoordIds([activeCoords[0].id]);
      }
    } catch (err: any) {
      console.error("Error al cargar datos para asignación:", err);
      setError(extractErrorMessage(err, "Ocurrió un error al cargar la información del programa o los empleados."));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [id]);

  // Lista de empleados elegibles (no asignados previamente)
  const unassignedEmployees = useMemo(() => {
    return employees.filter(e => !e.yaAsignado);
  }, [employees]);

  // Empleados filtrados por búsqueda
  const filteredEmployees = useMemo(() => {
    if (!searchQuery.trim()) return employees;
    const q = searchQuery.toLowerCase().trim();
    return employees.filter(
      e =>
        (e.nombreCompleto && e.nombreCompleto.toLowerCase().includes(q)) ||
        (e.email && e.email.toLowerCase().includes(q)) ||
        (e.rol && e.rol.toLowerCase().includes(q))
    );
  }, [employees, searchQuery]);

  const toggleSelect = (empId: number) => {
    setSelected(prev =>
      prev.includes(empId) ? prev.filter(x => x !== empId) : [...prev, empId]
    );
  };

  const handleToggleCoord = (coordId: number) => {
    setSelectedCoordIds(prev =>
      prev.includes(coordId) ? prev.filter(x => x !== coordId) : [...prev, coordId]
    );
  };

  const hasCoordChanges = useMemo(() => {
    const current = program?.coordinadorIds || [];
    if (current.length !== selectedCoordIds.length) return true;
    return selectedCoordIds.some(cid => !current.includes(cid));
  }, [program?.coordinadorIds, selectedCoordIds]);

  const canSubmit = useMemo(() => {
    if (!isCoordinator && selectedCoordIds.length === 0) return false;
    return selected.length > 0 || hasCoordChanges;
  }, [isCoordinator, selectedCoordIds.length, selected.length, hasCoordChanges]);

  const handleAssign = async () => {
    if (!id || !canSubmit) return;
    setShowConfirm(false);
    setSubmitting(true);

    try {
      // 1. Guardar cambios de coordinadores si hubo modificaciones (ROLE_COMPANY)
      if (!isCoordinator && hasCoordChanges) {
        await ProgramaService.cambiarCoordinador(id, selectedCoordIds);
      }

      // 2. Asignar empleados seleccionados si hay alguno
      let empMsg = "";
      if (selected.length > 0) {
        const res = await ProgramaService.asignarEmpleados(id, selected);
        empMsg = res.mensaje || `${res.asignadosCount} empleado(s) asignado(s) exitosamente`;
      }

      const successMsg = empMsg || "Coordinadores actualizados exitosamente";
      notify.success(successMsg);
      setToast({
        message: successMsg,
        type: "success"
      });
      setTimeout(() => {
        navigate(basePath);
      }, 1200);
    } catch (err: any) {
      console.error("Error al procesar asignaciones:", err);
      notify.error(err, "Ocurrió un error al procesar las asignaciones.");
      setToast({
        message: extractErrorMessage(err, "Ocurrió un error al procesar las asignaciones."),
        type: "error"
      });
      setSubmitting(false);
    }
  };

  const programName = program?.nombrePrograma || "Programa de Capacitación";
  const isDraft = (program?.estado || "").toLowerCase() === "borrador";
  const programLink = isDraft ? `${basePath}/${id}` : `${basePath}/${id}/detail`;

  if (loading) {
    return (
      <div className="flex flex-col items-center justify-center py-20">
        <div className="w-10 h-10 border-4 border-t-transparent rounded-full animate-spin mb-4" style={{ borderColor: `${colors.primary} transparent ${colors.primary} ${colors.primary}` }} />
        <p className="text-sm font-medium" style={{ color: colors.textSecondary }}>Cargando empleados y programa...</p>
      </div>
    );
  }

  if (error) {
    return (
      <div className="p-6">
        <Breadcrumb items={[
          { label: isCoordinator ? "Mis Programas" : "Programas", onClick: () => navigate(basePath) },
          { label: "Asignar Empleados" }
        ]} />
        <Card className="mt-4 border-red-200 bg-red-50 text-red-800">
          <div className="flex items-center gap-3">
            <AlertCircle className="w-6 h-6 text-red-600 flex-shrink-0" />
            <div className="flex-1">
              <h3 className="font-semibold text-red-900">Error al cargar datos</h3>
              <p className="text-sm text-red-700">{error}</p>
            </div>
            <button
              onClick={loadData}
              className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-red-600 text-white text-xs font-semibold hover:bg-red-700 transition"
            >
              <RefreshCw className="w-3.5 h-3.5" /> Reintentar
            </button>
          </div>
        </Card>
      </div>
    );
  }

  return (
    <div>
      <Breadcrumb items={[
        { label: isCoordinator ? "Mis Programas" : "Programas", onClick: () => navigate(basePath) },
        { label: programName, onClick: () => navigate(programLink) },
        { label: "Asignar Empleados" }
      ]} />

      <PageHeader
        title="Asignar Programa"
        subtitle={programName}
        actions={
          <div className="flex items-center gap-3">
            <OutlinedBtn
              onClick={() => navigate(basePath)}
              disabled={submitting}
            >
              Cancelar
            </OutlinedBtn>
            <PrimaryBtn
              onClick={() => canSubmit && setShowConfirm(true)}
              disabled={!canSubmit || submitting}
              className="shadow-sm"
            >
              {submitting
                ? "Guardando..."
                : `Asignar ${selected.length > 0 ? `(${selected.length})` : ""}`}
            </PrimaryBtn>
          </div>
        }
      />

      <div className={`grid grid-cols-1 ${!isCoordinator ? "lg:grid-cols-2" : "max-w-4xl"} gap-6 items-start`}>
        {/* Columna Izquierda: Selección de Empleados */}
        <div>
          <Card>
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-4">
              <div>
                <h3 className="font-semibold text-base" style={{ color: colors.textPrimary }}>
                  Seleccionar Empleados
                </h3>
                <p className="text-xs mt-0.5" style={{ color: colors.textSecondary }}>
                  {selected.length > 0 && (
                    <span className="font-semibold" style={{ color: colors.primary }}>
                      {selected.length} seleccionado{selected.length !== 1 ? "s" : ""} ·{" "}
                    </span>
                  )}
                  {unassignedEmployees.length} empleados disponibles para asignar · {employees.length - unassignedEmployees.length} ya asignados
                </p>
              </div>

              {/* Buscador en tiempo real */}
              <div className="relative w-full sm:w-64">
                <Search className="absolute left-3 top-2.5 h-4 w-4" style={{ color: colors.textSecondary }} />
                <input
                  type="text"
                  placeholder="Buscar por nombre, email o rol..."
                  value={searchQuery}
                  onChange={e => setSearchQuery(e.target.value)}
                  className="w-full pl-9 pr-3 py-1.5 text-xs rounded-lg border focus:outline-none focus:ring-2"
                  style={{
                    borderColor: colors.border,
                    backgroundColor: colors.bg,
                    color: colors.textPrimary
                  }}
                />
                {searchQuery && (
                  <button
                    onClick={() => setSearchQuery("")}
                    className="absolute right-2.5 top-2.5 text-gray-400 hover:text-gray-600"
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                )}
              </div>
            </div>

            {/* Fila para Seleccionar Todo con checkbox */}
            <div
              className="flex items-center justify-between p-2.5 mb-3 rounded-xl border text-xs"
              style={{ borderColor: colors.border, backgroundColor: colors.bg }}
            >
              <label className="flex items-center gap-2.5 cursor-pointer select-none">
                <input
                  type="checkbox"
                  checked={unassignedEmployees.length > 0 && unassignedEmployees.every(emp => selected.includes(emp.idEmpleado))}
                  disabled={unassignedEmployees.length === 0}
                  onChange={e => {
                    if (e.target.checked) {
                      setSelected(unassignedEmployees.map(emp => emp.idEmpleado));
                    } else {
                      setSelected([]);
                    }
                  }}
                  aria-label="Seleccionar todos los empleados disponibles"
                  className="w-4 h-4 rounded cursor-pointer"
                  style={{ accentColor: colors.primary }}
                />
                <span className="font-semibold" style={{ color: colors.textPrimary }}>
                  Seleccionar todos los empleados disponibles ({unassignedEmployees.length})
                </span>
              </label>

              {selected.length > 0 && (
                <button
                  type="button"
                  onClick={() => setSelected([])}
                  className="text-[11px] font-medium text-gray-500 hover:text-red-600 transition"
                >
                  Desmarcar todos
                </button>
              )}
            </div>

            {filteredEmployees.length === 0 ? (
              <div className="py-12 text-center rounded-xl border border-dashed" style={{ borderColor: colors.border }}>
                <Users className="w-8 h-8 mx-auto mb-2 opacity-40" style={{ color: colors.textSecondary }} />
                <p className="text-sm font-medium" style={{ color: colors.textPrimary }}>
                  {searchQuery ? "No se encontraron empleados coincidentes" : "No hay empleados registrados"}
                </p>
                <p className="text-xs mt-1" style={{ color: colors.textSecondary }}>
                  {searchQuery ? "Intenta con otro término de búsqueda" : "No se registraron empleados activos en la empresa."}
                </p>
              </div>
            ) : (
              <div className="space-y-2 max-h-[500px] overflow-y-auto pr-1">
                {filteredEmployees.map(emp => {
                  const isSelected = selected.includes(emp.idEmpleado);
                  const isAlreadyAssigned = emp.yaAsignado;

                  return (
                    <div
                      key={emp.idEmpleado}
                      onClick={() => !isAlreadyAssigned && toggleSelect(emp.idEmpleado)}
                      className={`flex items-center gap-3 p-3 rounded-xl border transition-all ${
                        isAlreadyAssigned ? "cursor-not-allowed opacity-75" : "cursor-pointer hover:border-primary/50"
                      }`}
                      style={{
                        borderColor: isSelected ? colors.primary : colors.border,
                        backgroundColor: isAlreadyAssigned
                          ? colors.bg
                          : isSelected
                          ? `color-mix(in srgb, ${colors.primary} 5%, transparent)`
                          : colors.white,
                      }}
                    >
                      <div className="flex-shrink-0" onClick={e => e.stopPropagation()}>
                        {isAlreadyAssigned ? (
                          <div
                            className="w-5 h-5 rounded flex items-center justify-center"
                            style={{ backgroundColor: `color-mix(in srgb, ${colors.success} 15%, transparent)` }}
                            title="Ya asignado activamente a este programa"
                          >
                            <Check size={12} style={{ color: colors.success }} />
                          </div>
                        ) : (
                          <input
                            type="checkbox"
                            checked={isSelected}
                            onChange={() => toggleSelect(emp.idEmpleado)}
                            aria-label={`Seleccionar empleado ${emp.nombreCompleto || emp.email}`}
                            className="w-4 h-4 rounded cursor-pointer"
                            style={{ accentColor: colors.primary }}
                          />
                        )}
                      </div>

                      <Avatar name={emp.nombreCompleto || emp.email} size={36} />

                      <div className="flex-1 min-w-0">
                        <p className="text-sm font-medium truncate" style={{ color: colors.textPrimary }}>
                          {emp.nombreCompleto || "Sin nombre"}
                        </p>
                        <p className="text-xs truncate" style={{ color: colors.textSecondary }}>
                          {emp.email} · <span className="capitalize">{emp.rol}</span>
                        </p>
                      </div>

                      {isAlreadyAssigned && (
                        <span
                          className="text-xs px-2.5 py-1 rounded-full font-medium whitespace-nowrap flex items-center gap-1"
                          style={{
                            backgroundColor: `color-mix(in srgb, ${colors.success} 10%, transparent)`,
                            color: colors.success
                          }}
                        >
                          <Check size={12} /> Ya asignado
                        </span>
                      )}
                    </div>
                  );
                })}
              </div>
            )}
          </Card>
        </div>

        {/* Columna Derecha: Coordinadores del Programa (Solo Administrador de Empresa) */}
        {!isCoordinator && (
          <div>
            <Card>
              <div className="flex items-center justify-between mb-4 pb-3 border-b" style={{ borderColor: colors.border }}>
                <div className="flex items-center gap-2.5">
                  <div
                    className="p-2 rounded-xl flex items-center justify-center"
                    style={{
                      backgroundColor: `color-mix(in srgb, ${colors.primary} 12%, transparent)`,
                      color: colors.primary
                    }}
                  >
                    <UserCheck size={18} />
                  </div>
                  <div>
                    <h3 className="font-semibold text-base" style={{ color: colors.textPrimary }}>
                      Coordinadores del Programa
                    </h3>
                    <p className="text-xs mt-0.5" style={{ color: colors.textSecondary }}>
                      {selectedCoordIds.length} seleccionado{selectedCoordIds.length !== 1 ? "s" : ""} · {program?.coordinadorIds?.length || 0} asignado{program?.coordinadorIds?.length !== 1 ? "s" : ""} actualmente
                    </p>
                  </div>
                </div>
                {hasCoordChanges && (
                  <span className="text-[11px] font-semibold text-amber-700 bg-amber-50 border border-amber-200 px-2.5 py-1 rounded-full">
                    Cambios sin guardar
                  </span>
                )}
              </div>

              {/* Lista de coordinadores de la empresa con altura y scroll alineados a empleados */}
              <div className="space-y-2 max-h-[500px] overflow-y-auto pr-1">
                {coordinadores.length === 0 ? (
                  <div className="p-8 rounded-xl border border-dashed text-center" style={{ borderColor: colors.border }}>
                    <p className="text-xs text-amber-600 font-medium">No se encontraron coordinadores activos en la empresa</p>
                  </div>
                ) : (
                  coordinadores.map(c => {
                    const isSelected = selectedCoordIds.includes(c.id);
                    const isCurrentlyAssigned = program?.coordinadorIds?.includes(c.id);
                    const fullName = `${c.nombre || ""} ${c.apellido || ""}`.trim() || c.username;

                    return (
                      <div
                        key={c.id}
                        onClick={() => handleToggleCoord(c.id)}
                        className="flex items-center gap-3 p-3 rounded-xl border cursor-pointer transition-all hover:border-primary/50"
                        style={{
                          borderColor: isSelected ? colors.primary : colors.border,
                          backgroundColor: isSelected
                            ? `color-mix(in srgb, ${colors.primary} 6%, transparent)`
                            : colors.white,
                        }}
                      >
                        <div className="flex-shrink-0" onClick={e => e.stopPropagation()}>
                          <input
                            type="checkbox"
                            checked={isSelected}
                            onChange={() => handleToggleCoord(c.id)}
                            aria-label={`Seleccionar coordinador ${fullName}`}
                            className="w-4 h-4 rounded cursor-pointer"
                            style={{ accentColor: colors.primary }}
                          />
                        </div>

                        <Avatar name={fullName} size={36} />

                        <div className="flex-1 min-w-0">
                          <p className="text-sm font-medium truncate" style={{ color: colors.textPrimary }}>
                            {fullName}
                          </p>
                          <p className="text-xs truncate" style={{ color: colors.textSecondary }}>
                            {c.email || c.username} · Coordinador
                          </p>
                        </div>

                        {isCurrentlyAssigned ? (
                          <span
                            className="text-xs px-2.5 py-1 rounded-full font-medium whitespace-nowrap"
                            style={{
                              backgroundColor: `color-mix(in srgb, ${colors.success} 12%, transparent)`,
                              color: colors.success
                            }}
                          >
                            Asignado
                          </span>
                        ) : isSelected ? (
                          <span
                            className="text-xs px-2.5 py-1 rounded-full font-medium whitespace-nowrap"
                            style={{
                              backgroundColor: `color-mix(in srgb, ${colors.primary} 12%, transparent)`,
                              color: colors.primary
                            }}
                          >
                            Por asignar
                          </span>
                        ) : null}
                      </div>
                    );
                  })
                )}
              </div>

              {selectedCoordIds.length === 0 && (
                <p className="text-xs text-red-600 font-medium mt-3">
                  ⚠️ El programa debe tener al menos un coordinador asignado.
                </p>
              )}
            </Card>
          </div>
        )}
      </div>

      {/* Modal de Confirmación "¿Seguro que desea guardar?" con Resumen de Asignaciones */}
      {showConfirm && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
          <div
            className="absolute inset-0 bg-black/50"
            onClick={() => !submitting && setShowConfirm(false)}
          />
          <div
            className="relative bg-card rounded-2xl shadow-2xl border p-6 w-full max-w-2xl max-h-[90vh] flex flex-col"
            style={{ borderColor: colors.border }}
          >
            {/* Header del Modal */}
            <div className="flex items-start justify-between pb-4 border-b" style={{ borderColor: colors.border }}>
              <div className="flex items-center gap-3">
                <div
                  className="w-10 h-10 rounded-xl flex items-center justify-center flex-shrink-0"
                  style={{
                    backgroundColor: `color-mix(in srgb, ${colors.primary} 12%, transparent)`,
                    color: colors.primary
                  }}
                >
                  <Check size={20} />
                </div>
                <div>
                  <h3 className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                    ¿Seguro que desea guardar?
                  </h3>
                  <p className="text-xs mt-0.5" style={{ color: colors.textSecondary }}>
                    Resumen de asignaciones para el programa{" "}
                    <span className="font-semibold" style={{ color: colors.textPrimary }}>
                      {programName}
                    </span>
                  </p>
                </div>
              </div>
              <button
                onClick={() => !submitting && setShowConfirm(false)}
                className="text-gray-400 hover:text-gray-600 p-1 rounded-lg"
              >
                <X size={18} />
              </button>
            </div>

            {/* Contenido con Scroll */}
            <div className="py-4 space-y-5 overflow-y-auto flex-1 pr-1">
              {/* Sección Coordinadores (ROLE_COMPANY) */}
              {!isCoordinator && (
                <div>
                  <div className="flex items-center justify-between mb-2.5">
                    <div className="flex items-center gap-2">
                      <UserCheck size={16} style={{ color: colors.primary }} />
                      <span className="text-xs font-bold uppercase tracking-wider" style={{ color: colors.textPrimary }}>
                        Coordinadores del Programa
                      </span>
                    </div>
                    <span
                      className="text-xs px-2.5 py-0.5 rounded-full font-semibold"
                      style={{
                        backgroundColor: hasCoordChanges
                          ? "color-mix(in srgb, #f59e0b 15%, transparent)"
                          : "color-mix(in srgb, var(--primary) 12%, transparent)",
                        color: hasCoordChanges ? "#b45309" : colors.primary,
                      }}
                    >
                      {selectedCoordIds.length} coordinador{selectedCoordIds.length !== 1 ? "es" : ""}
                      {hasCoordChanges ? " · Modificado" : ""}
                    </span>
                  </div>

                  {selectedCoordIds.length === 0 ? (
                    <div className="p-3 rounded-xl border border-red-200 bg-red-50 text-xs text-red-700">
                      ⚠️ Debe asignar al menos un coordinador.
                    </div>
                  ) : (
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                      {selectedCoordIds.map(coordId => {
                        const coord = coordinadores.find(c => c.id === coordId);
                        const fullName = coord
                          ? `${coord.nombre || ""} ${coord.apellido || ""}`.trim() || coord.username
                          : `ID: ${coordId}`;
                        const isNewlyAdded = !program?.coordinadorIds?.includes(coordId);

                        return (
                          <div
                            key={coordId}
                            className="flex items-center gap-2.5 p-2 rounded-xl border"
                            style={{ borderColor: colors.border, backgroundColor: colors.bg }}
                          >
                            <Avatar name={fullName} size={30} />
                            <div className="flex-1 min-w-0">
                              <p className="text-xs font-semibold truncate" style={{ color: colors.textPrimary }}>
                                {fullName}
                              </p>
                              <p className="text-[11px] truncate" style={{ color: colors.textSecondary }}>
                                {coord?.email || "Coordinador"}
                              </p>
                            </div>
                            {isNewlyAdded ? (
                              <span className="text-[10px] font-semibold px-2 py-0.5 rounded-full bg-blue-100 text-blue-700 whitespace-nowrap">
                                Nuevo
                              </span>
                            ) : (
                              <span className="text-[10px] font-semibold px-2 py-0.5 rounded-full bg-gray-100 text-gray-700 whitespace-nowrap">
                                Asignado
                              </span>
                            )}
                          </div>
                        );
                      })}
                    </div>
                  )}
                </div>
              )}

              {/* Sección Empleados a Inscribir */}
              <div>
                <div className="flex items-center justify-between mb-2.5">
                  <div className="flex items-center gap-2">
                    <Users size={16} style={{ color: colors.primary }} />
                    <span className="text-xs font-bold uppercase tracking-wider" style={{ color: colors.textPrimary }}>
                      Empleados a Inscribir
                    </span>
                  </div>
                  <span
                    className="text-xs px-2.5 py-0.5 rounded-full font-semibold"
                    style={{
                      backgroundColor: selected.length > 0
                        ? "color-mix(in srgb, #10b981 15%, transparent)"
                        : "color-mix(in srgb, var(--primary) 10%, transparent)",
                      color: selected.length > 0 ? "#047857" : colors.textSecondary,
                    }}
                  >
                    {selected.length} empleado{selected.length !== 1 ? "s" : ""}
                  </span>
                </div>

                {selected.length === 0 ? (
                  <div className="p-3 rounded-xl border border-dashed text-center" style={{ borderColor: colors.border }}>
                    <p className="text-xs" style={{ color: colors.textSecondary }}>
                      No se seleccionaron nuevos empleados para inscribir.
                    </p>
                  </div>
                ) : (
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 max-h-52 overflow-y-auto pr-1">
                    {selected.map(empId => {
                      const emp = employees.find(e => e.idEmpleado === empId);
                      const fullName = emp?.nombreCompleto || emp?.email || `ID: ${empId}`;

                      return (
                        <div
                          key={empId}
                          className="flex items-center gap-2.5 p-2 rounded-xl border"
                          style={{ borderColor: colors.border, backgroundColor: colors.bg }}
                        >
                          <Avatar name={fullName} size={30} />
                          <div className="flex-1 min-w-0">
                            <p className="text-xs font-semibold truncate" style={{ color: colors.textPrimary }}>
                              {fullName}
                            </p>
                            <p className="text-[11px] truncate capitalize" style={{ color: colors.textSecondary }}>
                              {emp?.rol || emp?.email || "Empleado"}
                            </p>
                          </div>
                          <span className="text-[10px] font-semibold px-2 py-0.5 rounded-full bg-emerald-100 text-emerald-700 whitespace-nowrap">
                            A inscribir
                          </span>
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>

              {/* Mensaje informativo de notificación */}
              <div
                className="p-3 rounded-xl border flex items-center gap-2.5 text-xs"
                style={{
                  backgroundColor: `color-mix(in srgb, ${colors.primary} 8%, transparent)`,
                  borderColor: `color-mix(in srgb, ${colors.primary} 20%, transparent)`
                }}
              >
                <span className="text-base">📧</span>
                <span style={{ color: colors.textPrimary }}>
                  Los usuarios asignados recibirán una notificación por correo electrónico con los detalles del programa.
                </span>
              </div>
            </div>

            {/* Footer con Botones */}
            <div className="flex items-center justify-end gap-3 pt-4 border-t" style={{ borderColor: colors.border }}>
              <OutlinedBtn
                onClick={() => setShowConfirm(false)}
                disabled={submitting}
              >
                Cancelar
              </OutlinedBtn>
              <PrimaryBtn
                onClick={handleAssign}
                disabled={submitting || (!isCoordinator && selectedCoordIds.length === 0)}
              >
                {submitting ? "Guardando..." : "Guardar cambios"}
              </PrimaryBtn>
            </div>
          </div>
        </div>
      )}

      {toast && (
        <Toast
          message={toast.message}
          type={toast.type}
          onClose={() => setToast(null)}
        />
      )}
    </div>
  );
}
