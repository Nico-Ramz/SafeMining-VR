import { useState, useEffect } from "react";
import { useNavigate, useParams } from "react-router-dom";
import {
  Calendar,
  Users,
  ArrowLeft,
  CheckCircle2,
  RefreshCw,
  AlertCircle,
  Award,
  Layers,
  ShieldCheck,
  Bell,
} from "lucide-react";
import {
  Breadcrumb,
  PageHeader,
  StatusBadge,
  Card,
  PrimaryBtn,
  OutlinedBtn,
  colors,
} from "../shared";
import { useAuth } from "../../contexts/AuthContext";
import {
  ProgramaService,
  ProgramaResponseDTO,
} from "../../services/ProgramaService";

export function ProgramSummary() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { currentRole } = useAuth();
  const isCoordinator = currentRole === "ROLE_COORDINATOR";
  const basePath = isCoordinator ? "/coordinator/programs" : "/company/programs";

  const [program, setProgram] = useState<ProgramaResponseDTO | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!id) return;
    setLoading(true);
    setError(null);
    ProgramaService.getById(id)
      .then((data) => {
        setProgram(data);
      })
      .catch((err) => {
        console.error("Error al cargar resumen del programa:", err);
        setError(err?.message || "No se pudo cargar el detalle del programa.");
      })
      .finally(() => {
        setLoading(false);
      });
  }, [id]);

  if (loading) {
    return (
      <div className="flex flex-col items-center justify-center py-24 gap-3">
        <RefreshCw size={36} className="animate-spin" style={{ color: colors.primary }} />
        <p className="text-sm font-medium" style={{ color: colors.textSecondary }}>
          Cargando detalle del programa...
        </p>
      </div>
    );
  }

  if (error || !program) {
    return (
      <div className="max-w-2xl mx-auto my-12 p-6 rounded-xl border" style={{ borderColor: colors.error, backgroundColor: "rgba(239, 68, 68, 0.05)" }}>
        <div className="flex items-center gap-3 mb-4">
          <AlertCircle size={24} style={{ color: colors.error }} />
          <h3 className="font-semibold text-base" style={{ color: colors.error }}>
            Error al visualizar el programa
          </h3>
        </div>
        <p className="text-sm mb-6" style={{ color: colors.textSecondary }}>
          {error || "El programa solicitado no fue encontrado o no tienes permisos para consultarlo."}
        </p>
        <OutlinedBtn onClick={() => navigate(basePath)}>
          <ArrowLeft size={16} /> Volver a Programas
        </OutlinedBtn>
      </div>
    );
  }

  const items = program.itemsContenido || [];
  const totalWeight = items.reduce((sum, it) => sum + (Number(it.ponderacion) || 0), 0);
  const isDraft = (program.estado || "").toLowerCase() === "borrador";

  return (
    <div className="space-y-6">
      {/* Migas de Pan */}
      <Breadcrumb
        items={[
          {
            label: isCoordinator ? "Mis Programas" : "Programas",
            onClick: () => navigate(basePath),
          },
          { label: program.nombrePrograma },
          { label: "Detalle y Resumen" },
        ]}
      />

      {/* Encabezado */}
      <PageHeader
        title={program.nombrePrograma}
        subtitle="Vista de consulta y estructura formativa configurada"
        actions={
          <div className="flex items-center gap-2">
            <OutlinedBtn onClick={() => navigate(basePath)}>
              <ArrowLeft size={16} /> Volver
            </OutlinedBtn>

            {/* Acciones de contexto según canEdit */}
            {(program.canEdit ?? isDraft) && (
              <OutlinedBtn onClick={() => navigate(`${basePath}/${program.idPrograma}`)}>
                Editar Programa
              </OutlinedBtn>
            )}
            {!isDraft && (
              <>
                <OutlinedBtn onClick={() => navigate(`${basePath}/${program.idPrograma}/progress`)}>
                  <Users size={16} /> Ver Progreso
                </OutlinedBtn>
                <PrimaryBtn onClick={() => navigate(`${basePath}/${program.idPrograma}/assign`)}>
                  Asignar Empleados
                </PrimaryBtn>
              </>
            )}
          </div>
        }
      />

      {/* Banner de Estado y Metadatos Rápidos */}
      <div
        className="p-5 rounded-xl border bg-card shadow-xs grid grid-cols-1 md:grid-cols-4 gap-4"
        style={{ borderColor: colors.border }}
      >
        <div className="flex items-center gap-3">
          <div className="p-2.5 rounded-lg bg-primary/10 text-primary">
            <ShieldCheck size={20} style={{ color: colors.primary }} />
          </div>
          <div>
            <span className="text-xs block" style={{ color: colors.textSecondary }}>
              Estado Actual
            </span>
            <div className="mt-0.5">
              <StatusBadge status={program.estado} />
            </div>
          </div>
        </div>

        <div className="flex items-center gap-3">
          <div className="p-2.5 rounded-lg bg-primary/10 text-primary">
            <Calendar size={20} style={{ color: colors.primary }} />
          </div>
          <div>
            <span className="text-xs block" style={{ color: colors.textSecondary }}>
              Período de Vigencia
            </span>
            <span className="text-sm font-semibold" style={{ color: colors.textPrimary }}>
              {program.fechaInicioPrograma || "—"} → {program.fechaFinEstimadaPrograma || "Indefinida"}
            </span>
          </div>
        </div>

        <div className="flex items-center gap-3">
          <div className="p-2.5 rounded-lg bg-primary/10 text-primary">
            <Layers size={20} style={{ color: colors.primary }} />
          </div>
          <div>
            <span className="text-xs block" style={{ color: colors.textSecondary }}>
              Contenidos
            </span>
            <span className="text-sm font-semibold" style={{ color: colors.textPrimary }}>
              {items.length} {items.length === 1 ? "módulo formativo" : "módulos formativos"}
            </span>
          </div>
        </div>

        <div className="flex items-center gap-3">
          <div className="p-2.5 rounded-lg bg-primary/10 text-primary">
            <Award size={20} style={{ color: colors.primary }} />
          </div>
          <div>
            <span className="text-xs block" style={{ color: colors.textSecondary }}>
              Ponderación Total
            </span>
            <span className="text-sm font-semibold" style={{ color: colors.textPrimary }}>
              {totalWeight}% asignado
            </span>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Columna Izquierda: Información Básica y Coordinación */}
        <div className="space-y-6 lg:col-span-1">
          {/* Card: Información General */}
          <Card>
            <h3 className="font-semibold text-base mb-4 pb-2 border-b" style={{ color: colors.textPrimary, borderColor: colors.border }}>
              Información General
            </h3>
            <div className="space-y-4 text-sm">
              <div>
                <span className="text-xs block font-medium uppercase tracking-wider" style={{ color: colors.textSecondary }}>
                  Descripción
                </span>
                <p className="mt-1" style={{ color: colors.textPrimary }}>
                  {program.descripcionPrograma || "Sin descripción proporcionada."}
                </p>
              </div>

              <div>
                <span className="text-xs block font-medium uppercase tracking-wider" style={{ color: colors.textSecondary }}>
                  Creador del Programa
                </span>
                <p className="mt-0.5 font-medium" style={{ color: colors.textPrimary }}>
                  {program.creadoPorUsername || "Administración"}
                </p>
              </div>

              <div>
                <span className="text-xs block font-medium uppercase tracking-wider" style={{ color: colors.textSecondary }}>
                  Fecha de Registro
                </span>
                <p className="mt-0.5 font-medium" style={{ color: colors.textPrimary }}>
                  {program.fechaAltaPrograma || "—"}
                </p>
              </div>

              {program.fechaCierrePrograma && (
                <div>
                  <span className="text-xs block font-medium uppercase tracking-wider text-red-600">
                    Fecha de Cierre Formal
                  </span>
                  <p className="mt-0.5 font-medium text-red-700">
                    {program.fechaCierrePrograma}
                  </p>
                </div>
              )}
            </div>
          </Card>

          {/* Card: Coordinación y Asignación */}
          <Card>
            <h3 className="font-semibold text-base mb-4 pb-2 border-b" style={{ color: colors.textPrimary, borderColor: colors.border }}>
              Supervisión y Ajustes
            </h3>
            <div className="space-y-4 text-sm">
              <div>
                <span className="text-xs block font-medium uppercase tracking-wider mb-2" style={{ color: colors.textSecondary }}>
                  Coordinadores Responsables
                </span>
                {program.coordinadorNombres && program.coordinadorNombres.length > 0 ? (
                  <div className="space-y-1.5">
                    {program.coordinadorNombres.map((name, i) => (
                      <div key={i} className="flex items-center gap-2 p-2 rounded-lg bg-gray-50 border border-gray-100">
                        <Users size={14} className="text-blue-900" />
                        <span className="font-medium text-xs text-gray-800">{name}</span>
                      </div>
                    ))}
                  </div>
                ) : (
                  <p className="text-xs text-gray-500 italic">No hay coordinadores específicos asignados.</p>
                )}
              </div>

              <div className="pt-3 border-t border-gray-100 space-y-3">
                <div className="flex items-start gap-2.5">
                  <CheckCircle2 size={16} className={program.asignarTodos ? "text-green-600 mt-0.5" : "text-gray-300 mt-0.5"} />
                  <div>
                    <p className="text-xs font-medium" style={{ color: colors.textPrimary }}>
                      Asignación masiva a todos los empleados
                    </p>
                    <p className="text-[11px]" style={{ color: colors.textSecondary }}>
                      {program.asignarTodos ? "Habilitada al crear el programa" : "No seleccionada"}
                    </p>
                  </div>
                </div>

                <div className="flex items-start gap-2.5">
                  <Bell size={16} className={program.notificarAlAsignar ? "text-blue-600 mt-0.5" : "text-gray-300 mt-0.5"} />
                  <div>
                    <p className="text-xs font-medium" style={{ color: colors.textPrimary }}>
                      Notificaciones por correo
                    </p>
                    <p className="text-[11px]" style={{ color: colors.textSecondary }}>
                      {program.notificarAlAsignar ? "Envío activado al inscribir empleados" : "Desactivadas"}
                    </p>
                  </div>
                </div>
              </div>
            </div>
          </Card>
        </div>

        {/* Columna Derecha: Malla Curricular y Ponderaciones */}
        <div className="space-y-6 lg:col-span-2">
          <Card>
            <div className="flex items-center justify-between mb-4 pb-2 border-b" style={{ borderColor: colors.border }}>
              <div>
                <h3 className="font-semibold text-base" style={{ color: colors.textPrimary }}>
                  Estructura Curricular del Programa
                </h3>
                <p className="text-xs mt-0.5" style={{ color: colors.textSecondary }}>
                  Simulaciones VR y evaluaciones teóricas en orden de ejecución
                </p>
              </div>
              <div className="text-right">
                <span className="text-xs font-bold px-2.5 py-1 rounded-full bg-green-50 text-green-700 border border-green-200">
                  {totalWeight}% Ponderación
                </span>
              </div>
            </div>

            {items.length === 0 ? (
              <p className="text-sm text-center py-8 text-gray-400">
                Este programa no cuenta con módulos formativos asignados.
              </p>
            ) : (
              <div className="space-y-4">
                {items.map((it, idx) => {
                  const isSim = it.tipo === "simulation";
                  const objectives = it.objetivos || [];

                  return (
                    <div
                      key={`${it.tipo}-${it.id}-${idx}`}
                      className="p-4 rounded-xl border transition-all bg-card hover:shadow-xs"
                      style={{ borderColor: colors.border }}
                    >
                      <div className="flex items-start justify-between gap-3">
                        <div className="flex items-start gap-3">
                          <span
                            className="w-6 h-6 rounded-full text-xs font-bold flex items-center justify-center text-white flex-shrink-0 mt-0.5"
                            style={{
                              backgroundColor: isSim ? colors.primary : colors.secondary,
                            }}
                          >
                            {it.orden || idx + 1}
                          </span>
                          <div>
                            <div className="flex items-center gap-2">
                              <h4 className="font-semibold text-sm" style={{ color: colors.textPrimary }}>
                                {it.nombre}
                              </h4>
                              <span
                                className="text-[10px] font-bold uppercase tracking-wider px-2 py-0.5 rounded"
                                style={{
                                  backgroundColor: isSim ? "rgba(30, 58, 138, 0.08)" : "rgba(249, 115, 22, 0.08)",
                                  color: isSim ? colors.primary : colors.secondary,
                                }}
                              >
                                {isSim ? "Simulación VR" : "Examen Teórico"}
                              </span>
                              {it.esObligatorio ? (
                                <span className="text-[10px] font-bold uppercase tracking-wider px-1.5 py-0.5 rounded bg-red-50 text-red-600 border border-red-100">
                                  Obligatorio
                                </span>
                              ) : (
                                <span className="text-[10px] font-medium uppercase tracking-wider px-1.5 py-0.5 rounded bg-gray-100 text-gray-600 border border-gray-200">
                                  Opcional
                                </span>
                              )}
                            </div>

                            <div className="flex items-center gap-4 mt-2 text-xs text-gray-500">
                              <span className="flex items-center gap-1">
                                <Award size={13} style={{ color: colors.primary }} />
                                {it.esObligatorio ? (
                                  <><strong>{it.ponderacion}%</strong> de la nota final</>
                                ) : (
                                  <span className="text-gray-400 italic font-medium">No pondera (Optativo)</span>
                                )}
                              </span>
                              <span>·</span>
                              <span>
                                {it.notaMinima != null ? (
                                  <>Nota mín. aprobatoria: <strong>{it.notaMinima}%</strong></>
                                ) : (
                                  <span className="text-gray-400 italic">Sin nota mínima</span>
                                )}
                              </span>
                              <span>·</span>
                              <span>Máx. intentos: <strong>{it.maxIntentos}</strong></span>
                              {!isSim && (
                                <>
                                  <span>·</span>
                                  <span className="text-gray-600">
                                    Revisión:{" "}
                                    <strong className="font-semibold text-gray-800">
                                      {it.politicaRevision === "NUNCA"
                                        ? "Nunca mostrar"
                                        : it.politicaRevision === "INMEDIATAMENTE"
                                        ? "Inmediata"
                                        : "Solo al aprobar"}
                                    </strong>
                                  </span>
                                </>
                              )}
                            </div>
                          </div>
                        </div>
                      </div>

                      {/* Objetivos reconfigurados si es simulación */}
                      {isSim && objectives.length > 0 && (
                        <div className="mt-3.5 pt-3 border-t border-gray-100 pl-9">
                          <p className="text-xs font-semibold mb-2" style={{ color: colors.textPrimary }}>
                            Métricas y Objetivos Evaluados ({objectives.length}):
                          </p>
                          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                            {objectives.map((obj, oIdx) => {
                              const objName = (obj as any).nombre || `Métrica #${obj.objetivoId || (obj as any).idObjetivo || oIdx + 1}`;
                              const objWeight = obj.pesoObjetivoPrograma ?? (obj as any).peso ?? 0;
                              return (
                                <div
                                  key={oIdx}
                                  className="flex items-center justify-between p-2 rounded-lg bg-gray-50 text-xs border border-gray-100"
                                >
                                  <span className="font-medium truncate max-w-[200px] text-gray-700" title={objName}>
                                    {objName}
                                  </span>
                                  <span className="font-bold text-blue-900 ml-2">
                                    {objWeight}%
                                  </span>
                                </div>
                              );
                            })}
                          </div>
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>
            )}
          </Card>
        </div>
      </div>
    </div>
  );
}
