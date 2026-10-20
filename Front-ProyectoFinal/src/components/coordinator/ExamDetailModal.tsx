// @ts-nocheck
import { useState, useEffect } from "react";
import { X, FileText, CheckCircle2, HelpCircle, Shuffle, ArrowRight, Loader2, Pin } from "lucide-react";
import { StatusBadge, PrimaryBtn, colors } from "../shared";
import { ExamenService } from "../../services/ExamenService";
import type { IExamenListItem } from "../../types";

interface ExamDetailModalProps {
  examId: number | null;
  onClose: () => void;
  onEdit?: (examId: number) => void;
}

export function ExamDetailModal({ examId, onClose, onEdit }: ExamDetailModalProps) {
  const [exam, setExam] = useState<IExamenListItem | null>(null);
  const [loading, setLoading] = useState<boolean>(true);

  useEffect(() => {
    if (examId) {
      setLoading(true);
      ExamenService.getById(examId)
        .then(data => {
          setExam(data);
        })
        .catch(err => {
          console.error("Error al cargar detalle del examen:", err);
        })
        .finally(() => {
          setLoading(false);
        });
    }
  }, [examId]);

  if (!examId) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div className="absolute inset-0 bg-black/40" onClick={onClose} />
      <div className="relative bg-card rounded-2xl shadow-2xl border w-full max-w-3xl max-h-[90vh] flex flex-col z-10 overflow-hidden" style={{ borderColor: colors.border }}>
        
        {/* Header */}
        <div className="flex items-center justify-between px-6 py-4 border-b" style={{ borderColor: colors.border }}>
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl flex items-center justify-center" style={{ backgroundColor: `color-mix(in srgb, ${colors.primary} 10%, transparent)` }}>
              <FileText size={20} style={{ color: colors.primary }} />
            </div>
            <div>
              <h3 className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                {loading ? "Cargando Examen..." : exam?.nombreExamen}
              </h3>
              {!loading && exam && (
                <div className="flex items-center gap-2 mt-0.5">
                  <StatusBadge status={exam.estado} />
                  {(exam.categoriaExamen || exam.categoria) && (
                    <>
                      <span className="text-xs text-gray-400">•</span>
                      <span
                        className="text-xs px-2.5 py-0.5 rounded-full font-medium"
                        style={{
                          backgroundColor: `color-mix(in srgb, ${colors.primary} 10%, transparent)`,
                          color: colors.primary,
                          border: `1px solid color-mix(in srgb, ${colors.primary} 25%, transparent)`
                        }}
                      >
                        {exam.categoriaExamen || exam.categoria}
                      </span>
                    </>
                  )}
                  <span className="text-xs text-gray-400">•</span>
                  <span className="text-xs text-gray-500">Versión {exam.versionExamen || 1}</span>
                </div>
              )}
            </div>
          </div>
          <button onClick={onClose} className="p-1.5 rounded-lg hover:bg-muted transition-colors" style={{ color: colors.textSecondary }}>
            <X size={18} />
          </button>
        </div>

        {/* Content */}
        <div className="flex-1 overflow-y-auto p-6 space-y-6">
          {loading ? (
            <div className="flex flex-col items-center justify-center py-16 text-gray-500">
              <Loader2 className="animate-spin mb-3" size={32} style={{ color: colors.primary }} />
              <p className="text-sm" style={{ color: colors.textSecondary }}>Cargando detalles del examen...</p>
            </div>
          ) : !exam ? (
            <div className="text-center py-12 text-sm" style={{ color: colors.textSecondary }}>No se pudo cargar la información del examen.</div>
          ) : (
            <>
              {/* Info grid */}
              <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
                <div className="bg-muted/40 p-3.5 rounded-xl border" style={{ borderColor: colors.border }}>
                  <p className="text-xs font-medium uppercase tracking-wider mb-1" style={{ color: colors.textSecondary }}>Categoría</p>
                  <p className="text-sm font-semibold truncate" style={{ color: colors.textPrimary }} title={exam.categoria || "Sin categoría"}>
                    {exam.categoria || "Sin categoría"}
                  </p>
                </div>
                <div className="bg-muted/40 p-3.5 rounded-xl border" style={{ borderColor: colors.border }}>
                  <p className="text-xs font-medium uppercase tracking-wider mb-1" style={{ color: colors.textSecondary }}>
                    {exam.cantidadPreguntas && exam.cantidadPreguntas < (exam.preguntas || 0) ? "Por Intento" : "Preguntas"}
                  </p>
                  <p className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                    {exam.cantidadPreguntas && exam.cantidadPreguntas < (exam.preguntas || 0) ? (
                      <span>{exam.cantidadPreguntas} <span className="text-xs font-normal text-gray-400">/ {exam.preguntas}</span></span>
                    ) : (
                      exam.preguntas || 0
                    )}
                  </p>
                </div>
                <div className="bg-muted/40 p-3.5 rounded-xl border" style={{ borderColor: colors.border }}>
                  <p className="text-xs font-medium uppercase tracking-wider mb-1" style={{ color: colors.textSecondary }}>Tiempo Límite</p>
                  <p className="text-lg font-bold font-mono" style={{ color: colors.textPrimary }}>{exam.tiempoLimiteExamen || 20} min</p>
                </div>
                <div className="bg-muted/40 p-3.5 rounded-xl border" style={{ borderColor: colors.border }}>
                  <p className="text-xs font-medium uppercase tracking-wider mb-1" style={{ color: colors.textSecondary }}>Orden</p>
                  <div className="flex items-center gap-1 font-semibold text-sm" style={{ color: colors.textPrimary }}>
                    {exam.ordenAleatorio ? <Shuffle size={14} className="text-blue-500" /> : <ArrowRight size={14} style={{ color: colors.textSecondary }} />}
                    <span>{exam.ordenAleatorio ? "Aleatorio" : "Fijo"}</span>
                  </div>
                </div>
                <div className="bg-muted/40 p-3.5 rounded-xl border" style={{ borderColor: colors.border }}>
                  <p className="text-xs font-medium uppercase tracking-wider mb-1" style={{ color: colors.textSecondary }}>Programas</p>
                  <p className="text-lg font-bold" style={{ color: colors.textPrimary }}>{exam.usedIn || 0} prog.</p>
                </div>
              </div>

              {/* Description */}
              {exam.descripcionExamen && (
                <div>
                  <h4 className="text-sm font-semibold mb-1" style={{ color: colors.textPrimary }}>Descripción</h4>
                  <p className="text-sm bg-muted/40 p-3.5 rounded-xl border" style={{ borderColor: colors.border, color: colors.textPrimary }}>
                    {exam.descripcionExamen}
                  </p>
                </div>
              )}

              {/* Questions List */}
              <div>
                <h4 className="text-sm font-semibold mb-3 flex items-center justify-between" style={{ color: colors.textPrimary }}>
                  <span>Preguntas del Examen</span>
                  <div className="flex items-center gap-2">
                    {exam.cantidadPreguntas && exam.cantidadPreguntas < (exam.preguntas || 0) && (
                      <span className="text-xs font-medium px-2 py-0.5 rounded-md bg-blue-50 text-blue-700 border border-blue-200">
                        Muestreo: {exam.cantidadPreguntas} preguntas por intento
                      </span>
                    )}
                    <span className="text-xs font-normal" style={{ color: colors.textSecondary }}>Total en banco: {exam.preguntasDetalle?.length || exam.preguntas || 0}</span>
                  </div>
                </h4>

                {(!exam.preguntasDetalle || exam.preguntasDetalle.length === 0) ? (
                  <div className="text-center py-8 text-sm bg-muted/30 rounded-xl border" style={{ borderColor: colors.border, color: colors.textSecondary }}>
                    Este examen no tiene preguntas vinculadas actualmente.
                  </div>
                ) : (
                  <div className="space-y-3">
                    {exam.preguntasDetalle.map((q, qIndex) => {
                      const isFija = Boolean(q.esFija || (exam.preguntasFijasIds && exam.preguntasFijasIds.includes(q.idPregunta)));
                      const weight = q.ponderacion ?? (exam.ponderaciones ? exam.ponderaciones[q.idPregunta] : undefined);
                      return (
                        <div key={q.idPregunta || qIndex} className={`p-4 bg-muted/20 border rounded-xl ${isFija ? 'border-amber-300 ring-1 ring-amber-200/50 bg-amber-50/15' : ''}`} style={{ borderColor: isFija ? '#fcd34d' : colors.border }}>
                          <div className="flex items-start gap-3">
                            <span className="w-6 h-6 rounded-full text-xs font-bold flex items-center justify-center shrink-0 mt-0.5" style={{ backgroundColor: `color-mix(in srgb, ${colors.primary} 15%, transparent)`, color: colors.primary }}>
                              {qIndex + 1}
                            </span>
                            <div className="flex-1">
                              <p className="text-sm font-medium" style={{ color: colors.textPrimary }}>{q.enunciadoPregunta}</p>
                              <div className="flex flex-wrap items-center gap-1.5 mt-1.5">
                                {weight !== undefined && weight !== null && (
                                  <span className="inline-flex items-center gap-1 text-[11px] px-2 py-0.5 rounded-md font-semibold bg-blue-50 text-blue-700 border border-blue-200">
                                    {weight} pts
                                  </span>
                                )}
                                {isFija && (
                                  <span className="inline-flex items-center gap-1 text-[11px] px-2 py-0.5 rounded-md font-semibold bg-amber-100 text-amber-800 border border-amber-300">
                                    <Pin size={11} className="rotate-45" /> Pregunta Fija (Obligatoria)
                                  </span>
                                )}
                                {q.categoria && (
                                  <span className="inline-block text-[11px] px-2 py-0.5 rounded font-medium bg-muted" style={{ color: colors.textSecondary }}>
                                    {q.categoria}
                                  </span>
                                )}
                              </div>

                            {/* Options */}
                            {q.opciones && q.opciones.length > 0 && (
                              <div className="mt-3 grid grid-cols-1 md:grid-cols-2 gap-2">
                                {q.opciones.map((opt, optIndex) => (
                                  <div
                                    key={opt.idOpcionPregunta || optIndex}
                                    className={`px-3 py-2 rounded-lg text-xs flex items-center gap-2 border ${
                                      opt.esCorrecta
                                        ? "bg-emerald-500/10 border-emerald-500/30 text-emerald-600 dark:text-emerald-400 font-medium"
                                        : "bg-card border-border text-foreground"
                                    }`}
                                    style={{ borderColor: opt.esCorrecta ? undefined : colors.border }}
                                  >
                                    {opt.esCorrecta ? (
                                      <CheckCircle2 size={14} className="text-emerald-500 shrink-0" />
                                    ) : (
                                      <div className="w-3.5 h-3.5 rounded-full border shrink-0" style={{ borderColor: colors.border }} />
                                    )}
                                    <span className="truncate">{opt.textoOpcionPregunta}</span>
                                  </div>
                                ))}
                              </div>
                            )}
                          </div>
                        </div>
                      </div>
                    );
                  })}
                  </div>
                )}
              </div>
            </>
          )}
        </div>

        {/* Footer */}
        <div className="px-6 py-4 border-t flex justify-end gap-3" style={{ borderColor: colors.border }}>
          <button onClick={onClose} className="px-4 py-2 rounded-lg border text-sm font-medium hover:bg-muted transition-colors" style={{ borderColor: colors.border, color: colors.textSecondary }}>
            Cerrar
          </button>
          {onEdit && exam && (!exam.hasAttempts && exam.canEdit !== false) && (
            <PrimaryBtn onClick={() => onEdit(exam.idExamen)}>
              Editar Examen
            </PrimaryBtn>
          )}
        </div>
      </div>
    </div>
  );
}
