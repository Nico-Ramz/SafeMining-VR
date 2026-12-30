// @ts-nocheck
import { useState, useEffect } from "react";
import { X, HelpCircle, CheckCircle2, Loader2, ShieldAlert } from "lucide-react";
import { PrimaryBtn, colors } from "../shared";
import { PreguntaService } from "../../services/PreguntaService";
import type { IPreguntaListItem } from "../../types";

interface QuestionDetailModalProps {
  questionId: number | null;
  onClose: () => void;
  onEdit?: (question: IPreguntaListItem) => void;
}

export function QuestionDetailModal({ questionId, onClose, onEdit }: QuestionDetailModalProps) {
  const [question, setQuestion] = useState<IPreguntaListItem | null>(null);
  const [loading, setLoading] = useState<boolean>(true);

  useEffect(() => {
    if (questionId) {
      setLoading(true);
      PreguntaService.getById(questionId)
        .then(data => {
          setQuestion(data);
        })
        .catch(err => {
          console.error("Error al cargar detalle de la pregunta:", err);
        })
        .finally(() => {
          setLoading(false);
        });
    }
  }, [questionId]);

  if (!questionId) return null;

  const canEdit = question && question.usedIn === 0 && !question.hasAttempts;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div className="absolute inset-0 bg-black/40" onClick={onClose} />
      <div 
        className="relative bg-card rounded-2xl shadow-2xl border w-full max-w-2xl max-h-[90vh] flex flex-col z-10 overflow-hidden" 
        style={{ borderColor: colors.border }}
      >
        {/* Header */}
        <div className="flex items-center justify-between px-6 py-4 border-b" style={{ borderColor: colors.border }}>
          <div className="flex items-center gap-3">
            <div 
              className="w-10 h-10 rounded-xl flex items-center justify-center shrink-0" 
              style={{ backgroundColor: `color-mix(in srgb, ${colors.primary} 10%, transparent)` }}
            >
              <HelpCircle size={20} style={{ color: colors.primary }} />
            </div>
            <div>
              <h3 className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                {loading ? "Cargando Pregunta..." : "Detalle de la Pregunta"}
              </h3>
              {!loading && question && (
                <div className="flex items-center gap-2 mt-0.5">
                  <span 
                    className="text-xs px-2 py-0.5 rounded-full font-medium" 
                    style={{ backgroundColor: `color-mix(in srgb, ${colors.primary} 10%, transparent)`, color: colors.primary }}
                  >
                    {question.categoria || "General"}
                  </span>
                  <span className="text-xs text-gray-400">•</span>
                  <span className="text-xs text-gray-500">
                    {question.usedIn > 0 
                      ? `En uso en ${question.usedIn} examen${question.usedIn !== 1 ? "es" : ""}` 
                      : "Sin asignación a exámenes"}
                  </span>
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
              <p className="text-sm" style={{ color: colors.textSecondary }}>Cargando detalles de la pregunta...</p>
            </div>
          ) : !question ? (
            <div className="text-center py-12 text-sm" style={{ color: colors.textSecondary }}>
              No se pudo cargar la información de la pregunta.
            </div>
          ) : (
            <>
              {/* Info Grid */}
              <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
                <div className="bg-muted/40 p-3.5 rounded-xl border" style={{ borderColor: colors.border }}>
                  <p className="text-xs font-medium uppercase tracking-wider mb-1" style={{ color: colors.textSecondary }}>Etiqueta</p>
                  <p className="text-sm font-bold truncate" style={{ color: colors.textPrimary }}>{question.categoria || "Sin etiqueta"}</p>
                </div>
                <div className="bg-muted/40 p-3.5 rounded-xl border" style={{ borderColor: colors.border }}>
                  <p className="text-xs font-medium uppercase tracking-wider mb-1" style={{ color: colors.textSecondary }}>Opciones</p>
                  <p className="text-sm font-bold" style={{ color: colors.textPrimary }}>{question.opciones?.length || question.opcionesCount || 0}</p>
                </div>
                <div className="bg-muted/40 p-3.5 rounded-xl border" style={{ borderColor: colors.border }}>
                  <p className="text-xs font-medium uppercase tracking-wider mb-1" style={{ color: colors.textSecondary }}>Exámenes</p>
                  <p className="text-sm font-bold" style={{ color: colors.textPrimary }}>{question.usedIn || 0} exam.</p>
                </div>
                <div className="bg-muted/40 p-3.5 rounded-xl border" style={{ borderColor: colors.border }}>
                  <p className="text-xs font-medium uppercase tracking-wider mb-1" style={{ color: colors.textSecondary }}>Modificable</p>
                  <p className={`text-sm font-bold ${canEdit ? "text-emerald-600 dark:text-emerald-400" : "text-amber-600 dark:text-amber-400"}`}>
                    {canEdit ? "Sí (Editable)" : "No (Bloqueada)"}
                  </p>
                </div>
              </div>

              {/* Status Note if blocked */}
              {!canEdit && (
                <div className="bg-amber-500/10 border border-amber-500/30 p-3.5 rounded-xl flex gap-3 text-xs text-amber-700 dark:text-amber-400">
                  <ShieldAlert size={18} className="shrink-0 mt-0.5" />
                  <p className="leading-relaxed">
                    Esta pregunta no puede modificarse porque {question.usedIn > 0 ? `está siendo utilizada en ${question.usedIn} examen(es)` : "cuenta con intentos de examen registrados"}.
                  </p>
                </div>
              )}

              {/* Enunciado */}
              <div>
                <h4 className="text-sm font-semibold mb-2" style={{ color: colors.textPrimary }}>
                  Texto de la Pregunta
                </h4>
                <div 
                  className="p-4 bg-muted/20 rounded-xl border text-sm font-medium leading-relaxed" 
                  style={{ borderColor: colors.border, color: colors.textPrimary }}
                >
                  {question.enunciadoPregunta}
                </div>
              </div>

              {/* Opciones de respuesta */}
              <div>
                <h4 className="text-sm font-semibold mb-3 flex items-center justify-between" style={{ color: colors.textPrimary }}>
                  <span>Opciones de Respuesta</span>
                  <span className="text-xs font-normal" style={{ color: colors.textSecondary }}>
                    Total: {question.opciones?.length || 0}
                  </span>
                </h4>

                {(!question.opciones || question.opciones.length === 0) ? (
                  <div className="text-center py-6 text-sm bg-muted/20 rounded-xl border" style={{ borderColor: colors.border, color: colors.textSecondary }}>
                    No hay opciones disponibles para esta pregunta.
                  </div>
                ) : (
                  <div className="space-y-2.5">
                    {question.opciones.map((opt, idx) => {
                      const isCorrect = Boolean(opt.esCorrecta);
                      return (
                        <div
                          key={opt.idOpcionPregunta || idx}
                          className={`p-3 rounded-xl border text-sm flex items-center justify-between transition-colors ${
                            isCorrect
                              ? "bg-emerald-500/10 border-emerald-500/40 text-emerald-800 dark:text-emerald-300 font-medium"
                              : "bg-muted/15 border-border text-foreground"
                          }`}
                          style={{ borderColor: isCorrect ? undefined : colors.border }}
                        >
                          <div className="flex items-center gap-3">
                            <span 
                              className={`w-6 h-6 rounded-full text-xs font-bold flex items-center justify-center shrink-0 ${
                                isCorrect 
                                  ? "bg-emerald-500 text-white" 
                                  : "bg-muted text-gray-500"
                              }`}
                            >
                              {String.fromCharCode(65 + idx)}
                            </span>
                            <span className="text-sm">{opt.textoOpcionPregunta}</span>
                          </div>

                          {isCorrect && (
                            <span className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-600 dark:text-emerald-400 bg-emerald-500/10 px-2.5 py-1 rounded-full border border-emerald-500/20">
                              <CheckCircle2 size={13} /> Correcta
                            </span>
                          )}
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
          <button 
            onClick={onClose} 
            className="px-4 py-2 rounded-lg border text-sm font-medium hover:bg-muted transition-colors" 
            style={{ borderColor: colors.border, color: colors.textSecondary }}
          >
            Cerrar
          </button>
          {onEdit && canEdit && (
            <PrimaryBtn onClick={() => onEdit(question)}>
              Editar Pregunta
            </PrimaryBtn>
          )}
        </div>
      </div>
    </div>
  );
}
