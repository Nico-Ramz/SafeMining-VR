import { useState, useEffect, useCallback } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Download, ChevronDown, ChevronUp, RefreshCw, AlertCircle, Search } from "lucide-react";
import { Breadcrumb, PageHeader, StatusBadge, ProgressBar, Avatar, colors, EmptyState, Toast, OutlinedBtn } from "../shared";
import { useAuth } from "../../contexts/AuthContext";
import { ProgramaService, EmpleadoProgresoDTO, ProgramaResponseDTO } from "../../services/ProgramaService";

export function EmployeeProgress() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { currentRole } = useAuth();
  const isCoordinator = currentRole === "ROLE_COORDINATOR";
  const basePath = isCoordinator ? "/coordinator/programs" : "/company/programs";

  const [program, setProgram] = useState<ProgramaResponseDTO | null>(null);
  const [employees, setEmployees] = useState<EmpleadoProgresoDTO[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [searchTerm, setSearchTerm] = useState<string>("");
  const [statusFilter, setStatusFilter] = useState<string>("todos");
  const [expandedId, setExpandedId] = useState<number | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const fetchData = useCallback(async () => {
    if (!id) return;
    setLoading(true);
    setError(null);
    try {
      const [progData, progProgress] = await Promise.all([
        ProgramaService.getById(id),
        ProgramaService.getProgreso(id),
      ]);
      setProgram(progData);
      setEmployees(progProgress || []);
    } catch (err: any) {
      console.error("Error al cargar progreso del programa:", err);
      setError(err?.message || "No se pudo cargar el progreso de los empleados.");
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    fetchData();
  }, [fetchData]);

  // Hook para descarga de certificado (Módulo I1)
  const handleDownloadCertificate = (emp: EmpleadoProgresoDTO) => {
    setToastMessage(
      `Generando certificado oficial de ${emp.nombreCompleto}... [Hook preparado para Módulo I1: Reportes y Certificaciones]`
    );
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

  return (
    <div>
      {toastMessage && (
        <Toast
          message={toastMessage}
          type="success"
          onClose={() => setToastMessage(null)}
        />
      )}

      <Breadcrumb
        items={[
          { label: isCoordinator ? "Mis Programas" : "Programas", onClick: () => navigate(basePath) },
          {
            label: programTitle,
            onClick: () =>
              navigate(
                (program?.estado || "").toLowerCase() === "borrador"
                  ? `${basePath}/${id}`
                  : `${basePath}/${id}/detail`
              ),
          },
          { label: "Progreso de Empleados" },
        ]}
      />

      <PageHeader
        title="Progreso de Empleados"
        subtitle={programTitle}
        actions={
          <OutlinedBtn onClick={fetchData}>
            <RefreshCw size={14} className={loading ? "animate-spin" : ""} /> Actualizar
          </OutlinedBtn>
        }
      />

      {/* Filtros y Búsqueda */}
      <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-4 mb-6">
        <div className="flex flex-wrap gap-2">
          {["todos", "en progreso", "completado", "sin comenzar"].map((s) => (
            <button
              key={s}
              onClick={() => setStatusFilter(s)}
              className="px-3 py-1.5 rounded-lg text-sm font-medium capitalize transition-all"
              style={{
                backgroundColor: statusFilter === s ? colors.primary : "white",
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
              backgroundColor: "white",
              color: colors.textPrimary,
            }}
          />
        </div>
      </div>

      {/* Loading State */}
      {loading && (
        <div className="flex flex-col items-center justify-center py-24 gap-3">
          <RefreshCw size={32} className="animate-spin" style={{ color: colors.primary }} />
          <p className="text-sm font-medium" style={{ color: colors.textSecondary }}>
            Cargando progreso de empleados...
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
      {!loading && !error && filteredEmployees.length === 0 && (
        <EmptyState
          title="Sin empleados registrados"
          subtitle={
            searchTerm || statusFilter !== "todos"
              ? "No se encontraron empleados que coincidan con la búsqueda o filtro."
              : "Este programa no tiene empleados inscriptos actualmente."
          }
          action={
            program?.codigoEstadoPrograma !== "BORRADOR" && program?.codigoEstadoPrograma !== "CERRADO" ? (
              <OutlinedBtn onClick={() => navigate(`${basePath}/${id}/assign`)}>
                Asignar Empleados
              </OutlinedBtn>
            ) : undefined
          }
        />
      )}

      {/* Table Data */}
      {!loading && !error && filteredEmployees.length > 0 && (
        <div
          className="bg-card rounded-xl border overflow-hidden shadow-sm"
          style={{ borderColor: colors.border }}
        >
          <div className="overflow-x-auto">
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
                          <StatusBadge status={emp.estado} />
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
                              onClick={(e) => {
                                e.stopPropagation();
                                handleDownloadCertificate(emp);
                              }}
                              className="flex items-center gap-1.5 px-2.5 py-1 rounded-lg text-xs font-medium text-white shadow-xs transition-transform active:scale-95"
                              style={{ backgroundColor: colors.success }}
                              title="Descargar Certificado de Aprobación"
                            >
                              <Download size={12} /> PDF
                            </button>
                          ) : (
                            <span
                              className="text-xs"
                              style={{ color: colors.textSecondary }}
                            >
                              Pendiente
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
                      </tr>

                      {/* Fila expandida con desglose de ítems */}
                      {isExpanded && (
                        <tr
                          className="bg-muted/20"
                          style={{ borderBottom: `1px solid ${colors.border}` }}
                        >
                          <td colSpan={8} className="px-8 py-4">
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
    </div>
  );
}
