import { useState, useEffect, useMemo } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Check, Users, Search, AlertCircle, RefreshCw, X, UserCheck } from "lucide-react";
import { Breadcrumb, PageHeader, PrimaryBtn, OutlinedBtn, Toggle, Avatar, colors, Card, ConfirmModal, Toast } from "../shared";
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
  const [savingCoordinator, setSavingCoordinator] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [selected, setSelected] = useState<number[]>([]);
  const [activeTab, setActiveTab] = useState<"individual" | "bulk">("individual");
  const [selectAll, setSelectAll] = useState(false);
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

  const handleSelectAll = (v: boolean) => {
    setSelectAll(v);
    setSelected(v ? unassignedEmployees.map(e => e.idEmpleado) : []);
  };

  const handleAssign = async () => {
    if (!id || selected.length === 0) return;
    setShowConfirm(false);
    setSubmitting(true);

    try {
      const res = await ProgramaService.asignarEmpleados(id, selected);
      const successMsg = res.mensaje || `${res.asignadosCount} empleado(s) asignado(s) exitosamente`;
      notify.success(successMsg);
      setToast({
        message: successMsg,
        type: "success"
      });
      setTimeout(() => {
        navigate(basePath);
      }, 1500);
    } catch (err: any) {
      console.error("Error al asignar empleados:", err);
      notify.error(err, "Ocurrió un error al procesar la asignación de empleados.");
      setToast({
        message: extractErrorMessage(err, "Ocurrió un error al procesar la asignación de empleados."),
        type: "error"
      });
      setSubmitting(false);
    }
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

  const handleGuardarCoordinadores = async () => {
    if (!id || selectedCoordIds.length === 0) return;
    setSavingCoordinator(true);
    try {
      const updatedProgram = await ProgramaService.cambiarCoordinador(id, selectedCoordIds);
      setProgram(updatedProgram);
      setSelectedCoordIds(updatedProgram.coordinadorIds || []);
      const msg = `Coordinadores actualizados exitosamente (${selectedCoordIds.length} asignado${
        selectedCoordIds.length !== 1 ? "s" : ""
      })`;
      notify.success(msg);
      setToast({
        message: msg,
        type: "success"
      });
    } catch (err: any) {
      console.error("Error al actualizar coordinadores:", err);
      notify.error(err, "Ocurrió un error al actualizar los coordinadores del programa.");
      setToast({
        message: extractErrorMessage(err, "Ocurrió un error al actualizar los coordinadores del programa."),
        type: "error"
      });
    } finally {
      setSavingCoordinator(false);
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
      />

      {/* Tabs */}
      <div className="flex gap-1 mb-6 p-1 bg-card rounded-xl border w-fit" style={{ borderColor: colors.border }}>
        {[
          { key: "individual", label: "Asignación Individual" },
          { key: "bulk", label: "Asignación Masiva" }
        ].map(tab => (
          <button
            key={tab.key}
            onClick={() => setActiveTab(tab.key as "individual" | "bulk")}
            className="px-4 py-2 rounded-lg text-sm font-medium transition-colors"
            style={{
              backgroundColor: activeTab === tab.key ? colors.primary : "transparent",
              color: activeTab === tab.key ? "white" : colors.textSecondary
            }}
          >
            {tab.label}
          </button>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Columna Izquierda: Listado de empleados / Asignación */}
        <div className="lg:col-span-2">
          {activeTab === "individual" ? (
            <Card>
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-4">
                <div>
                  <h3 className="font-semibold text-base" style={{ color: colors.textPrimary }}>
                    Seleccionar Empleados
                  </h3>
                  <p className="text-xs mt-0.5" style={{ color: colors.textSecondary }}>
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
          ) : (
            <Card>
              <h3 className="font-semibold mb-4 text-base" style={{ color: colors.textPrimary }}>
                Asignación Masiva
              </h3>
              <div className="space-y-4">
                <div className={unassignedEmployees.length === 0 ? "opacity-50 cursor-not-allowed pointer-events-none" : ""}>
                  <Toggle
                    label="Seleccionar todos los empleados activos aún no asignados"
                    checked={selectAll}
                    onChange={unassignedEmployees.length > 0 ? handleSelectAll : () => {}}
                  />
                </div>

                <div className="p-4 rounded-xl" style={{ backgroundColor: colors.bg }}>
                  <p className="text-sm" style={{ color: colors.textSecondary }}>
                    <span className="font-semibold" style={{ color: colors.textPrimary }}>
                      {unassignedEmployees.length}
                    </span>{" "}
                    empleados disponibles para asignar
                  </p>
                  <p className="text-xs mt-1" style={{ color: colors.textSecondary }}>
                    ({employees.filter(e => e.yaAsignado).length} ya asignados a este programa)
                  </p>
                  {unassignedEmployees.length === 0 && (
                    <p className="text-xs mt-2 text-amber-600 font-medium">
                      Todos los empleados activos de la empresa ya se encuentran inscritos en este programa.
                    </p>
                  )}
                </div>
              </div>
            </Card>
          )}
        </div>

        {/* Columna Derecha: Coordinador y Resumen lateral de asignación */}
        <div className="space-y-6">
          {/* Tarjeta de Coordinadores del Programa (Solo Administrador de Empresa) */}
          {!isCoordinator && (
            <Card>
              <div className="flex items-center justify-between mb-3 pb-3 border-b" style={{ borderColor: colors.border }}>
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
                    <p className="text-xs" style={{ color: colors.textSecondary }}>
                      {selectedCoordIds.length} seleccionado{selectedCoordIds.length !== 1 ? "s" : ""} · {program?.coordinadorIds?.length || 0} asignado{program?.coordinadorIds?.length !== 1 ? "s" : ""}
                    </p>
                  </div>
                </div>
              </div>

              {/* Lista de coordinadores de la empresa con asignación múltiple */}
              <div className="space-y-2 max-h-64 overflow-y-auto pr-1 mb-4">
                {coordinadores.length === 0 ? (
                  <div className="p-4 rounded-xl border border-dashed text-center" style={{ borderColor: colors.border }}>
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
                        className="flex items-center gap-2.5 p-2.5 rounded-xl border cursor-pointer transition-all hover:border-primary/50"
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

                        <Avatar name={fullName} size={32} />

                        <div className="flex-1 min-w-0">
                          <p className="text-xs font-semibold truncate" style={{ color: colors.textPrimary }}>
                            {fullName}
                          </p>
                          <p className="text-[11px] truncate" style={{ color: colors.textSecondary }}>
                            {c.email || c.username}
                          </p>
                        </div>

                        {isCurrentlyAssigned ? (
                          <span
                            className="text-[10px] px-2 py-0.5 rounded-full font-medium whitespace-nowrap"
                            style={{
                              backgroundColor: `color-mix(in srgb, ${colors.success} 12%, transparent)`,
                              color: colors.success
                            }}
                          >
                            Asignado
                          </span>
                        ) : isSelected ? (
                          <span
                            className="text-[10px] px-2 py-0.5 rounded-full font-medium whitespace-nowrap"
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
                <p className="text-xs text-amber-600 font-medium mb-3">
                  ⚠️ El programa debe tener al menos un coordinador asignado.
                </p>
              )}

              <PrimaryBtn
                onClick={handleGuardarCoordinadores}
                disabled={savingCoordinator || !hasCoordChanges || selectedCoordIds.length === 0}
                className="w-full justify-center py-2 text-xs font-semibold shadow-sm"
              >
                {savingCoordinator ? (
                  <span className="flex items-center gap-1.5">
                    <RefreshCw size={13} className="animate-spin" /> Guardando...
                  </span>
                ) : (
                  `Guardar Coordinadores (${selectedCoordIds.length})`
                )}
              </PrimaryBtn>
            </Card>
          )}

          {/* Resumen lateral de asignación */}
          <Card className="sticky top-6">
            <div className="flex items-center gap-2 mb-4">
              <Users size={20} style={{ color: colors.primary }} />
              <h3 className="font-semibold text-base" style={{ color: colors.textPrimary }}>
                Resumen de Asignación
              </h3>
            </div>

            <div className="p-4 rounded-xl mb-4 text-center sm:text-left" style={{ backgroundColor: colors.bg }}>
              <div className="text-3xl font-bold mb-1" style={{ color: colors.primary }}>
                {selected.length}
              </div>
              <p className="text-xs" style={{ color: colors.textSecondary }}>
                empleado{selected.length !== 1 ? "s" : ""} seleccionado{selected.length !== 1 ? "s" : ""} para
              </p>
              <p className="text-sm font-semibold mt-1 truncate" style={{ color: colors.textPrimary }}>
                {programName}
              </p>
            </div>

            {selected.length > 0 && (
              <div className="mb-4">
                <p className="text-xs font-semibold mb-2" style={{ color: colors.textSecondary }}>
                  Empleados a inscribir ({selected.length}):
                </p>
                <div className="space-y-1.5 max-h-48 overflow-y-auto pr-1">
                  {selected.map(idEmp => {
                    const emp = employees.find(e => e.idEmpleado === idEmp);
                    if (!emp) return null;
                    return (
                      <div
                        key={idEmp}
                        className="flex items-center justify-between gap-2 p-1.5 rounded-lg bg-white border text-xs"
                        style={{ borderColor: colors.border }}
                      >
                        <div className="flex items-center gap-2 min-w-0">
                          <Avatar name={emp.nombreCompleto} size={22} />
                          <span className="truncate font-medium" style={{ color: colors.textPrimary }}>
                            {emp.nombreCompleto}
                          </span>
                        </div>
                        <button
                          onClick={() => toggleSelect(idEmp)}
                          className="text-gray-400 hover:text-red-500 transition p-0.5"
                          title="Quitar de la selección"
                        >
                          <X size={14} />
                        </button>
                      </div>
                    );
                  })}
                </div>
              </div>
            )}

            <PrimaryBtn
              onClick={() => selected.length > 0 && setShowConfirm(true)}
              disabled={selected.length === 0 || submitting}
              className="w-full justify-center py-2.5 text-sm font-semibold shadow-sm"
            >
              {submitting ? "Asignando..." : `Asignar ${selected.length > 0 ? `(${selected.length})` : ""}`}
            </PrimaryBtn>

            <OutlinedBtn
              onClick={() => navigate(basePath)}
              disabled={submitting}
              className="w-full justify-center mt-2 text-sm"
            >
              Cancelar
            </OutlinedBtn>
          </Card>
        </div>
      </div>

      {/* Modal de Confirmación (HU-100 / HU-101 CA3) */}
      {showConfirm && (
        <ConfirmModal
          title="Confirmar Asignación"
          description={
            activeTab === "bulk"
              ? `¿Estás seguro de que deseas asignar masivamente a todos los ${selected.length} empleados disponibles a este programa? Recibirán una notificación por correo electrónico.`
              : `¿Estás seguro de que deseas asignar ${selected.length} empleado${
                  selected.length !== 1 ? "s" : ""
                } a este programa de capacitación? Recibirán una notificación por correo electrónico con los detalles.`
          }
          onConfirm={handleAssign}
          onCancel={() => setShowConfirm(false)}
          confirmLabel="Asignar Empleados"
        />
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
