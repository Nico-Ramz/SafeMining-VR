import { useState, useEffect, useCallback } from "react";
import { useNavigate, useParams } from "react-router-dom";
import {
  Play,
  FileText,
  Lock,
  Award,
  CheckCircle,
  Clock,
  RefreshCw,
  AlertCircle,
  Download,
  Eye,
} from "lucide-react";
import {
  Breadcrumb,
  StatusBadge,
  ProgressBar,
  colors,
  Card,
  EmptyState,
  OutlinedBtn,
} from "../shared";
import {
  ProgramaService,
  EmpleadoProgramaDetalleDTO,
} from "../../services/ProgramaService";
import { notify } from "../../shared/utils/notification";

function ScoreCircle({
  score,
  size = 96,
}: {
  score: number;
  size?: number;
}) {
  const r = (size - 8) / 2;
  const circumference = 2 * Math.PI * r;
  const offset = circumference - (score / 100) * circumference;
  const color = score >= 75 ? colors.success : colors.error;

  return (
    <div
      className="relative inline-flex items-center justify-center"
      style={{ width: size, height: size }}
    >
      <svg
        width={size}
        height={size}
        style={{ transform: "rotate(-90deg)" }}
      >
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          stroke={colors.border}
          strokeWidth={6}
        />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          stroke={color}
          strokeWidth={6}
          strokeDasharray={circumference}
          strokeDashoffset={offset}
          strokeLinecap="round"
        />
      </svg>
      <span
        className="absolute font-bold text-xl"
        style={{ color }}
      >
        {score}%
      </span>
    </div>
  );
}

export function ProgramDetail() {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();

  const [programData, setProgramData] = useState<EmpleadoProgramaDetalleDTO | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [downloadingCert, setDownloadingCert] = useState<boolean>(false);

  const fetchDetail = useCallback(async () => {
    if (!id) return;
    setLoading(true);
    setError(null);
    try {
      const data = await ProgramaService.getMiProgramaDetalle(id);
      setProgramData(data);
    } catch (err: any) {
      console.error("Error al cargar detalle del programa:", err);
      setError(err?.message || "No se pudo cargar el detalle del programa o no tienes asignación activa.");
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    fetchDetail();
  }, [fetchDetail]);

  const handleDownloadCert = async () => {
    if (!id) return;
    setDownloadingCert(true);
    try {
      const blob = await ProgramaService.descargarCertificado(id);
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      const sanitizedName = (programData?.name || "Programa").replace(/[^a-zA-Z0-9_-]/g, "_");
      a.download = `Certificado_${sanitizedName}.pdf`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      window.URL.revokeObjectURL(url);
      notify.success("Certificado descargado exitosamente.");
    } catch (err: any) {
      console.error("Error al descargar certificado:", err);
      notify.error(err, "No se pudo descargar el certificado en este momento.");
    } finally {
      setDownloadingCert(false);
    }
  };

  const isClosed = Boolean(programData?.isClosed || programData?.programaCerrado || programData?.status?.toLowerCase() === "cerrado");
  const contentItems = (programData?.content && programData.content.length > 0) ? programData.content : (programData?.items || []);
  const overallProg = programData?.overallProgress ?? programData?.progress ?? 0;
  const completedCount = contentItems.filter((c) => c.status === "aprobado").length;
  const isCertAvailable = Boolean(programData?.certificateAvailable);

  return (
    <div>

      <Breadcrumb
        items={[
          {
            label: "Mi Entrenamiento",
            onClick: () => navigate("/employee"),
          },
          { label: programData?.name || "Detalle del Programa" },
        ]}
      />

      {/* Loading State */}
      {loading && (
        <div className="flex flex-col items-center justify-center py-24 gap-3">
          <RefreshCw size={32} className="animate-spin" style={{ color: colors.primary }} />
          <p className="text-sm font-medium" style={{ color: colors.textSecondary }}>
            Cargando contenido del programa...
          </p>
        </div>
      )}

      {/* Error State */}
      {!loading && error && (
        <div
          className="p-8 rounded-xl border flex flex-col items-center text-center gap-4 my-8 shadow-sm"
          style={{ borderColor: colors.error, backgroundColor: "rgba(239, 68, 68, 0.05)" }}
        >
          <AlertCircle size={36} style={{ color: colors.error }} />
          <div>
            <h2 className="text-lg font-bold" style={{ color: colors.error }}>
              Acceso no disponible
            </h2>
            <p className="text-sm mt-1" style={{ color: colors.textSecondary }}>
              {error}
            </p>
          </div>
          <div className="flex gap-3 mt-2">
            <OutlinedBtn onClick={() => navigate("/employee")}>Volver a Mi Entrenamiento</OutlinedBtn>
            <OutlinedBtn onClick={fetchDetail}>Reintentar</OutlinedBtn>
          </div>
        </div>
      )}

      {/* Content View */}
      {!loading && !error && programData && (
        <>
          {isClosed && (
            <div className="mb-6 p-4 rounded-xl border border-rose-300 bg-rose-50 text-rose-900 text-sm flex items-start gap-3 shadow-xs">
              <AlertCircle size={20} className="text-rose-600 shrink-0 mt-0.5" />
              <div>
                <p className="font-bold">Programa Cerrado</p>
                <p className="text-xs text-rose-800 mt-0.5 leading-relaxed">
                  Este programa de capacitación ha sido cerrado formalmente por la administración. No es posible realizar nuevos intentos ni continuar con las actividades evaluativas.
                </p>
              </div>
            </div>
          )}

          {!isClosed && programData.noIniciadoPorFecha && (
            <div className="mb-6 p-4 rounded-xl border border-amber-300 bg-amber-50 text-amber-900 text-sm flex items-start gap-3 shadow-xs">
              <Clock size={20} className="text-amber-600 shrink-0 mt-0.5" />
              <div>
                <p className="font-bold">Programa aún no disponible</p>
                <p className="text-xs text-amber-800 mt-0.5 leading-relaxed">
                  Este programa de capacitación iniciará el <strong>{programData.startDate}</strong>. Las actividades evaluativas y simulaciones VR se habilitarán a partir de esa fecha.
                </p>
              </div>
            </div>
          )}

          {!isClosed && programData.finalizadoPorFecha && !programData.certificateAvailable && (
            <div className="mb-6 p-4 rounded-xl border border-rose-300 bg-rose-50 text-rose-900 text-sm flex items-start gap-3 shadow-xs">
              <AlertCircle size={20} className="text-rose-600 shrink-0 mt-0.5" />
              <div>
                <p className="font-bold">Período de evaluación finalizado</p>
                <p className="text-xs text-rose-800 mt-0.5 leading-relaxed">
                  El plazo para realizar evaluaciones en este programa finalizó el <strong>{programData.endDate || programData.deadline}</strong>. Puedes consultar tus calificaciones y fichas técnicas históricas, pero ya no es posible rendir nuevos intentos.
                </p>
              </div>
            </div>
          )}

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 mb-6">
            <Card className="lg:col-span-2">
              <div className="flex items-start justify-between mb-4">
                <div>
                  <h1
                    className="text-xl font-bold mb-2"
                    style={{ color: colors.textPrimary }}
                  >
                    {programData.name}
                  </h1>
                  {programData.description && (
                    <p
                      className="text-sm mb-3 leading-relaxed"
                      style={{ color: colors.textSecondary }}
                    >
                      {programData.description}
                    </p>
                  )}
                  <div
                    className="flex flex-wrap items-center gap-4 text-xs mt-2"
                    style={{ color: colors.textSecondary }}
                  >
                    <div className="flex items-center gap-1">
                      <Clock size={12} /> {programData.startDate} → {programData.endDate}
                    </div>
                    <div>
                      Coordinador:{" "}
                      <span className="font-medium" style={{ color: colors.textPrimary }}>
                        {programData.coordinator}
                      </span>
                    </div>
                    <StatusBadge status={programData.status} />
                  </div>
                </div>
              </div>

              <div className="flex items-center gap-3 mt-6">
                <div className="flex-1">
                  <div className="flex justify-between text-xs mb-1">
                    <span style={{ color: colors.textSecondary }}>
                      Progreso General
                    </span>
                    <span
                      className="font-semibold"
                      style={{ color: colors.textPrimary }}
                    >
                      {overallProg}%
                    </span>
                  </div>
                  <ProgressBar
                    value={overallProg}
                    color={overallProg === 100 ? colors.success : colors.primary}
                  />
                </div>
              </div>
            </Card>

            <Card className="flex flex-col items-center justify-center p-6 text-center">
              <ScoreCircle
                score={overallProg}
                size={100}
              />
              <p
                className="text-sm font-semibold mt-3"
                style={{ color: colors.textPrimary }}
              >
                Finalización General
              </p>
              <p
                className="text-xs mt-1"
                style={{ color: colors.textSecondary }}
              >
                {completedCount} de {contentItems.length} elementos completados
              </p>
            </Card>
          </div>

          {/* Content List */}
          <Card className="mb-6">
            <h3
              className="font-semibold mb-4 text-base"
              style={{ color: colors.textPrimary }}
            >
              Contenido del Entrenamiento
            </h3>

            {contentItems.length === 0 ? (
              <EmptyState
                title="Sin contenidos asignados"
                subtitle="Este programa no cuenta con simulaciones ni exámenes cargados actualmente."
              />
            ) : (
              <div className="space-y-3">
                {contentItems.map((item, i) => {
                  const isApproved = item.status === "aprobado";
                  const isLocked = item.locked;
                  const isOutOfAttempts = item.attempts >= item.maxAttempts && !isApproved;

                  return (
                    <div
                      key={item.id || i}
                      className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 p-4 rounded-xl border transition-all"
                      style={{
                        borderColor: isLocked
                          ? colors.border
                          : isApproved
                            ? `color-mix(in srgb, ${colors.success} 25%, transparent)`
                            : colors.border,
                        opacity: isLocked ? 0.65 : 1,
                        backgroundColor: isApproved
                          ? `color-mix(in srgb, ${colors.success} 3%, transparent)`
                          : colors.white,
                      }}
                    >
                      <div className="flex items-center gap-3 flex-1">
                        {/* Order number / Check icon */}
                        <div
                          className="w-7 h-7 rounded-full flex items-center justify-center text-xs font-semibold shrink-0"
                          style={{
                            backgroundColor: isApproved
                              ? colors.success
                              : isLocked
                                ? colors.border
                                : `color-mix(in srgb, ${colors.primary} 12%, transparent)`,
                            color: isApproved
                              ? "white"
                              : isLocked
                                ? colors.textSecondary
                                : colors.primary,
                          }}
                        >
                          {isApproved ? <CheckCircle size={14} /> : i + 1}
                        </div>

                        {/* Icon */}
                        <div
                          className="p-2 rounded-lg shrink-0"
                          style={{
                            backgroundColor: item.type === "simulation"
                              ? `color-mix(in srgb, ${colors.primary} 8%, transparent)`
                              : `color-mix(in srgb, ${colors.secondary} 8%, transparent)`,
                          }}
                        >
                          {item.type === "simulation" ? (
                            <Play
                              size={16}
                              style={{
                                color: isLocked ? colors.textSecondary : colors.primary,
                              }}
                            />
                          ) : (
                            <FileText
                              size={16}
                              style={{
                                color: isLocked ? colors.textSecondary : colors.secondary,
                              }}
                            />
                          )}
                        </div>

                        {/* Info */}
                        <div className="flex-1">
                          <div className="flex items-center gap-2">
                            <p
                              className="font-medium text-sm"
                              style={{
                                color: isLocked ? colors.textSecondary : colors.textPrimary,
                              }}
                            >
                              {item.name}
                            </p>
                            <span
                              className="text-[10px] uppercase font-bold px-1.5 py-0.5 rounded"
                              style={{
                                backgroundColor: colors.bg,
                                color: colors.textSecondary,
                              }}
                            >
                              {item.type === "simulation" ? "simulación VR" : "examen"}
                            </span>
                            {item.isMandatory && (
                              <span
                                className="text-[10px] font-semibold px-1.5 py-0.5 rounded text-amber-700 bg-amber-50 border border-amber-200"
                              >
                                Obligatorio
                              </span>
                            )}
                          </div>

                          <div
                            className="flex flex-wrap items-center gap-3 mt-1 text-xs"
                            style={{ color: colors.textSecondary }}
                          >
                            {isLocked ? (
                              <span className="text-amber-600 font-medium">
                                {item.lockReason || "Completa los elementos anteriores primero"}
                              </span>
                            ) : (
                              <>
                                <span>
                                  {item.attempts}/{item.maxAttempts} intentos usados
                                </span>
                                {item.bestScore !== null && item.bestScore !== undefined && (
                                  <span
                                    className="font-semibold"
                                    style={{
                                      color: item.bestScore >= 70 ? colors.success : colors.error,
                                    }}
                                  >
                                    Mejor puntaje: {item.bestScore}/100
                                  </span>
                                )}
                              </>
                            )}
                          </div>
                        </div>
                      </div>

                      {/* Status + Action */}
                      <div className="flex items-center gap-3 shrink-0 self-end sm:self-center">
                        <StatusBadge status={item.status} />

                        {isLocked ? (
                          <div
                            className="p-2 rounded-lg flex items-center gap-1.5 text-xs text-gray-500 bg-gray-100"
                            title="Bloqueado por secuencia"
                          >
                            <Lock size={14} />
                            <span className="hidden sm:inline">Bloqueado</span>
                          </div>
                        ) : isOutOfAttempts ? (
                          <div className="flex items-center gap-2">
                            <span
                              className="text-xs px-3 py-1.5 rounded-lg font-medium"
                              style={{
                                backgroundColor: `color-mix(in srgb, ${colors.error} 10%, transparent)`,
                                color: colors.error,
                              }}
                            >
                              Sin intentos restantes
                            </span>
                            {item.type === "exam" && item.attempts > 0 && (
                              <button
                                className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold text-slate-700 bg-slate-100 hover:bg-slate-200 transition-transform active:scale-95 border border-slate-200"
                                onClick={() => navigate(`/employee/exam/${item.itemId}/results?programaExamenId=${item.id}&programaId=${programData.id}`)}
                              >
                                <Eye size={14} /> Ver Resultados
                              </button>
                            )}
                            {item.type === "simulation" && item.attempts > 0 && (
                              <button
                                className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold text-slate-700 bg-slate-100 hover:bg-slate-200 transition-transform active:scale-95 border border-slate-200"
                                onClick={() => navigate(`/employee/simulations/${item.itemId}/results?programaCapacitacionId=${item.id}&programaId=${programData.id}`)}
                              >
                                <Eye size={14} /> Ver Resultados
                              </button>
                            )}
                            {item.type === "simulation" && (
                              <button
                                className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold text-slate-700 bg-slate-100 hover:bg-slate-200 transition-transform active:scale-95 border border-slate-200"
                                onClick={() => navigate(`/employee/simulations/${item.itemId}/view`)}
                              >
                                <Eye size={14} /> Ver Ficha
                              </button>
                            )}
                          </div>
                        ) : item.type === "simulation" ? (
                          <div className="flex items-center gap-2">
                            {item.attempts > 0 && (
                              <button
                                className="flex items-center gap-1.5 px-3 py-2 rounded-lg text-xs font-semibold text-teal-700 bg-teal-50 border border-teal-200 hover:bg-teal-100 transition-transform active:scale-95"
                                onClick={() => navigate(`/employee/simulations/${item.itemId}/results?programaCapacitacionId=${item.id}&programaId=${programData.id}`)}
                              >
                                <Eye size={14} /> Ver Resultados
                              </button>
                            )}
                            {isApproved ? (
                              <div className="flex items-center gap-2">
                                <button
                                  className="flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-semibold text-emerald-700 bg-emerald-50 border border-emerald-200 hover:bg-emerald-100 transition-transform active:scale-95"
                                  onClick={() => navigate(`/employee/simulations/${item.itemId}/view`)}
                                >
                                  <Eye size={14} /> Ver Ficha
                                </button>
                                {programData.permitirReintentarAprobados !== false && item.attempts < item.maxAttempts && !isClosed && !programData.noIniciadoPorFecha && !programData.finalizadoPorFecha && (
                                  <span className="text-xs px-3 py-2 rounded-lg font-semibold text-amber-800 bg-amber-50 border border-amber-200">
                                    Rendir en Casco VR
                                  </span>
                                )}
                              </div>
                            ) : isClosed ? (
                              <div className="px-3 py-2 rounded-lg text-xs font-semibold text-slate-500 bg-slate-100 border border-slate-200">
                                Programa cerrado
                              </div>
                            ) : programData.noIniciadoPorFecha ? (
                              <div className="px-3 py-2 rounded-lg text-xs font-semibold text-slate-500 bg-slate-100 border border-slate-200">
                                Inicia el {programData.startDate}
                              </div>
                            ) : programData.finalizadoPorFecha ? (
                              <div className="px-3 py-2 rounded-lg text-xs font-semibold text-rose-700 bg-rose-50 border border-rose-200">
                                Período finalizado
                              </div>
                            ) : (
                              <div className="flex items-center gap-2">
                                <button
                                  className="flex items-center gap-1.5 px-3 py-2 rounded-lg text-xs font-semibold text-slate-700 bg-slate-100 hover:bg-slate-200 border border-slate-200 transition-transform active:scale-95"
                                  onClick={() => navigate(`/employee/simulations/${item.itemId}/view`)}
                                >
                                  <Eye size={14} /> Ver Ficha
                                </button>
                                <span className="text-xs px-3 py-2 rounded-lg font-semibold text-amber-800 bg-amber-50 border border-amber-200">
                                  Rendir en Casco VR
                                </span>
                              </div>
                            )}
                          </div>
                        ) : (
                          <div className="flex items-center gap-2">
                            {item.attempts > 0 && (
                              <button
                                className="flex items-center gap-1.5 px-3 py-2 rounded-lg text-xs font-semibold text-indigo-700 bg-indigo-50 border border-indigo-200 hover:bg-indigo-100 transition-transform active:scale-95"
                                onClick={() => navigate(`/employee/exam/${item.itemId}/results?programaExamenId=${item.id}&programaId=${programData.id}`)}
                              >
                                <Eye size={14} /> Ver Resultados
                              </button>
                            )}
                            {isApproved ? (
                              programData.permitirReintentarAprobados !== false && item.attempts < item.maxAttempts && !isClosed && !programData.noIniciadoPorFecha && !programData.finalizadoPorFecha && (
                                <button
                                  className="flex items-center gap-2 px-4 py-2 rounded-lg text-xs font-semibold text-white transition-transform active:scale-95"
                                  style={{ backgroundColor: colors.secondary }}
                                  onClick={() => navigate(`/employee/exam/${item.itemId}?programaExamenId=${item.id}&programaId=${programData.id}`)}
                                >
                                  <FileText size={14} /> Reintentar Examen
                                </button>
                              )
                            ) : isClosed ? (
                              <div className="px-3 py-2 rounded-lg text-xs font-semibold text-slate-500 bg-slate-100 border border-slate-200">
                                Programa cerrado
                              </div>
                            ) : programData.noIniciadoPorFecha ? (
                              <div className="px-3 py-2 rounded-lg text-xs font-semibold text-slate-500 bg-slate-100 border border-slate-200">
                                Inicia el {programData.startDate}
                              </div>
                            ) : programData.finalizadoPorFecha ? (
                              <div className="px-3 py-2 rounded-lg text-xs font-semibold text-rose-700 bg-rose-50 border border-rose-200">
                                Período finalizado
                              </div>
                            ) : (
                              <button
                                className="flex items-center gap-2 px-4 py-2 rounded-lg text-xs font-semibold text-white transition-transform active:scale-95"
                                style={{ backgroundColor: colors.secondary }}
                                onClick={() => navigate(`/employee/exam/${item.itemId}?programaExamenId=${item.id}&programaId=${programData.id}`)}
                              >
                                <FileText size={14} /> Hacer Examen
                              </button>
                            )}
                          </div>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </Card>

          {/* Certificate panel */}
          <Card>
            <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
              <div className="flex items-center gap-4">
                <div
                  className="w-14 h-14 rounded-xl flex items-center justify-center shrink-0"
                  style={{
                    backgroundColor: isCertAvailable
                      ? `color-mix(in srgb, ${colors.success} 12%, transparent)`
                      : colors.bg,
                  }}
                >
                  {isCertAvailable ? (
                    <Award size={28} style={{ color: colors.success }} />
                  ) : (
                    <Lock size={24} style={{ color: colors.textSecondary }} />
                  )}
                </div>
                <div>
                  <h3
                    className="font-semibold text-base"
                    style={{
                      color: isCertAvailable ? colors.success : colors.textPrimary,
                    }}
                  >
                    {isCertAvailable ? "¡Certificado Disponible!" : "Tu Certificado"}
                  </h3>
                  <p className="text-sm" style={{ color: colors.textSecondary }}>
                    {isCertAvailable
                      ? "¡Felicidades! Has completado satisfactoriamente los módulos del programa."
                      : "Completa todos los elementos obligatorios para desbloquear tu certificado oficial."}
                  </p>
                </div>
              </div>

              {isCertAvailable && (
                <button
                  disabled={downloadingCert}
                  onClick={handleDownloadCert}
                  className="flex items-center gap-2 px-5 py-2.5 rounded-lg font-semibold text-sm text-white shadow-xs transition-transform active:scale-95 disabled:opacity-50 shrink-0"
                  style={{ backgroundColor: colors.success }}
                >
                  <Download size={16} className={downloadingCert ? "animate-spin" : ""} />
                  {downloadingCert ? "Descargando..." : "Descargar Certificado"}
                </button>
              )}
            </div>
          </Card>
        </>
      )}
    </div>
  );
}