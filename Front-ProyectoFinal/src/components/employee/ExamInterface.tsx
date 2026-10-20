import { useState, useEffect } from "react";
import { useNavigate, useParams, useSearchParams } from "react-router-dom";
import { AlertCircle, ArrowLeft, Check, Clock, Send, ShieldAlert, X } from "lucide-react";
import { colors } from "../shared";
import { ExamenService } from "../../services/ExamenService";
import { ExamenRendirResponseDTO } from "../../types/examenRendicion.types";
import { notify } from "../../shared/utils/notification";
import Loader from "../Loader/Loader";

export function ExamInterface() {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const [searchParams] = useSearchParams();
  const idProgramaExamen = searchParams.get("programaExamenId") || undefined;

  const [loading, setLoading] = useState<boolean>(true);
  const [submitting, setSubmitting] = useState<boolean>(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [examenData, setExamenData] = useState<ExamenRendirResponseDTO | null>(null);

  const [current, setCurrent] = useState<number>(0);
  // Map of question id -> selected option id
  const [answers, setAnswers] = useState<Record<number, number>>({});
  const [elapsedSeconds, setElapsedSeconds] = useState<number>(0);
  const [isTimeUpModalOpen, setIsTimeUpModalOpen] = useState<boolean>(false);
  const [isConfirmFinishModalOpen, setIsConfirmFinishModalOpen] = useState<boolean>(false);

  const preguntas = examenData?.preguntas ?? [];
  const isSequential = Boolean(examenData?.preguntasSecuenciales);
  const total = preguntas.length;
  const question = preguntas[current];
  const answeredCount = preguntas.filter((p) => answers[p.idPregunta] !== undefined).length;
  const allAnswered = total > 0 && answeredCount === total;

  const limitMinutes = examenData?.tiempoLimiteExamen && examenData.tiempoLimiteExamen > 0
    ? examenData.tiempoLimiteExamen
    : 20;
  const totalLimitSeconds = limitMinutes * 60;
  const remainingSeconds = Math.max(0, totalLimitSeconds - elapsedSeconds);
  const isTimeOver = remainingSeconds === 0;
  const isTimeCritical = remainingSeconds > 0 && remainingSeconds <= 60;
  const isTimeWarning = remainingSeconds > 60 && remainingSeconds <= 180;

  useEffect(() => {
    if (!id) {
      setErrorMessage("Identificador de examen no especificado.");
      setLoading(false);
      return;
    }

    let isMounted = true;
    setLoading(true);
    setErrorMessage(null);

    ExamenService.iniciarIntento(id, idProgramaExamen)
      .then((data) => {
        if (isMounted) {
          setExamenData(data);
          if (data.fechaInicio) {
            const startMs = new Date(data.fechaInicio).getTime();
            const nowMs = Date.now();
            if (!isNaN(startMs) && nowMs > startMs) {
              const diffSecs = Math.floor((nowMs - startMs) / 1000);
              const limitMins = data.tiempoLimiteExamen && data.tiempoLimiteExamen > 0 ? data.tiempoLimiteExamen : 20;
              setElapsedSeconds(Math.min(diffSecs, limitMins * 60));
            }
          }
          setLoading(false);
        }
      })
      .catch((err: any) => {
        if (isMounted) {
          console.error("Error al iniciar intento de examen:", err);
          const msg = err?.message || "No se pudo cargar el examen. Verifica tus permisos o intentos disponibles.";
          setErrorMessage(msg);
          setLoading(false);
        }
      });

    return () => {
      isMounted = false;
    };
  }, [id, idProgramaExamen]);

  // Exam timer loop
  useEffect(() => {
    if (loading || errorMessage || !examenData || isTimeOver || submitting) return;
    const interval = setInterval(() => {
      setElapsedSeconds((prev) => {
        const next = prev + 1;
        if (next >= totalLimitSeconds) {
          clearInterval(interval);
          return totalLimitSeconds;
        }
        return next;
      });
    }, 1000);
    return () => clearInterval(interval);
  }, [loading, errorMessage, examenData, isTimeOver, submitting, totalLimitSeconds]);

  // Auto-finish exam when time runs out
  useEffect(() => {
    if (!examenData || loading || errorMessage || submitting) return;
    if (elapsedSeconds >= totalLimitSeconds && totalLimitSeconds > 0) {
      setIsTimeUpModalOpen(true);
      submitExam(true);
    }
  }, [elapsedSeconds, totalLimitSeconds, examenData, loading, errorMessage]);

  const formatTimer = (secs: number) => {
    const mins = Math.floor(secs / 60);
    const remainderSecs = secs % 60;
    return `${mins.toString().padStart(2, "0")}:${remainderSecs.toString().padStart(2, "0")}`;
  };

  const selectAnswer = (idPregunta: number, idOpcion: number) => {
    if (isTimeOver || submitting) return;
    setAnswers((prev) => {
      // Si el usuario hace clic en la opción ya seleccionada, la desmarca
      if (prev[idPregunta] === idOpcion) {
        const copy = { ...prev };
        delete copy[idPregunta];
        return copy;
      }
      return {
        ...prev,
        [idPregunta]: idOpcion,
      };
    });
  };

  const clearAnswer = (idPregunta: number) => {
    if (isTimeOver || submitting) return;
    setAnswers((prev) => {
      const copy = { ...prev };
      delete copy[idPregunta];
      return copy;
    });
  };

  const handleNext = () => {
    if (current < total - 1) {
      setCurrent((c) => c + 1);
    }
  };

  const handlePrev = () => {
    if (isSequential) return;
    if (current > 0) {
      setCurrent((c) => c - 1);
    }
  };

  const submitExam = async (isTimeout: boolean = false, force: boolean = false) => {
    if (!examenData || !id || submitting) return;
    if (!isTimeout && !force && !allAnswered) {
      setIsConfirmFinishModalOpen(true);
      return;
    }

    setSubmitting(true);
    try {
      const payloadRespuestas = preguntas.map((p) => ({
        idPregunta: p.idPregunta,
        idOpcionSeleccionada: answers[p.idPregunta] !== undefined ? answers[p.idPregunta] : null,
      }));

      const resultado = await ExamenService.finalizarIntento(
        id,
        { idIntento: examenData.idIntento, respuestas: payloadRespuestas as any }
      );

      const programaId = searchParams.get("programaId") || undefined;
      navigate(`/employee/exam/${id}/results`, {
        state: { resultado, idIntento: examenData.idIntento, programaId, idProgramaExamen, isTimeout },
        replace: true,
      });
    } catch (err: any) {
      console.error("Error al enviar el examen:", err);
      notify.error(err, "Ocurrió un error al enviar el examen. Por favor, intenta de nuevo.");
      setSubmitting(false);
    }
  };

  const handleSubmit = () => {
    if (!allAnswered) {
      setIsConfirmFinishModalOpen(true);
      return;
    }
    submitExam(false, false);
  };

  if (loading) {
    return (
      <div className="min-h-screen flex flex-col items-center justify-center bg-gray-50 p-6">
        <Loader variant="container" />
        <p className="mt-4 text-sm font-medium text-gray-500">Preparando examen...</p>
      </div>
    );
  }

  if (errorMessage || !examenData || !examenData.preguntas || examenData.preguntas.length === 0) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50 p-4">
        <div className="max-w-md w-full bg-white rounded-2xl border border-gray-200 shadow-sm p-6 text-center">
          <div className="w-12 h-12 rounded-full bg-red-50 text-red-500 flex items-center justify-center mx-auto mb-4">
            <ShieldAlert size={24} />
          </div>
          <h2 className="text-lg font-bold text-gray-800 mb-2">No es posible rendir el examen</h2>
          <p className="text-sm text-gray-600 mb-6">
            {errorMessage || "Este examen no tiene preguntas disponibles activas."}
          </p>
          <button
            onClick={() => navigate("/employee")}
            className="w-full py-2.5 px-4 rounded-xl text-sm font-semibold text-white transition-all"
            style={{ backgroundColor: colors.primary }}
          >
            Volver a Mi Entrenamiento
          </button>
        </div>
      </div>
    );
  }

  const progress = total > 0 ? ((current + 1) / total) * 100 : 0;
  const isLast = current === total - 1;

  const horaInicioFormateada = examenData.fechaInicio
    ? new Date(examenData.fechaInicio).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    : new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

  return (
    <div className="min-h-screen flex flex-col" style={{ backgroundColor: colors.bg }}>
      {/* Time expired modal overlay */}
      {isTimeUpModalOpen && (
        <div className="fixed inset-0 bg-black/60 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl p-6 max-w-md w-full shadow-2xl text-center space-y-4 border border-amber-200 animate-in fade-in zoom-in-95 duration-200">
            <div className="w-14 h-14 rounded-full bg-amber-50 text-amber-500 flex items-center justify-center mx-auto border border-amber-200 animate-pulse">
              <Clock size={28} />
            </div>
            <h3 className="text-xl font-bold text-gray-900">¡Tiempo Límite Cumplido!</h3>
            <p className="text-sm text-gray-600">
              Se ha agotado el tiempo estipulado para este examen (<strong>{limitMinutes} min</strong>).
            </p>
            <p className="text-xs text-gray-500">
              El examen se ha cerrado automáticamente y se han enviado las respuestas registradas hasta este momento.
            </p>
            <div className="flex items-center justify-center gap-2 text-xs text-teal-600 pt-2 font-semibold">
              <Loader variant="inline" />
              <span>Calificando y procesando resultados...</span>
            </div>
          </div>
        </div>
      )}

      {/* Modal de confirmación por preguntas sin responder */}
      {isConfirmFinishModalOpen && (
        <div className="fixed inset-0 bg-black/60 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl p-6 max-w-md w-full shadow-2xl space-y-4 border border-amber-200 animate-in fade-in zoom-in-95 duration-200">
            <div className="w-14 h-14 rounded-full bg-amber-50 text-amber-600 flex items-center justify-center mx-auto border border-amber-200">
              <AlertCircle size={30} />
            </div>

            <div className="text-center space-y-2">
              <h3 className="text-xl font-bold text-gray-900">¿Deseas finalizar el examen?</h3>
              <p className="text-sm text-gray-600">
                Tienes <strong className="text-amber-700">{total - answeredCount} {total - answeredCount === 1 ? "pregunta" : "preguntas"} sin responder</strong> de un total de {total}.
              </p>
              <div className="p-3 bg-amber-50 rounded-xl border border-amber-200 text-xs text-amber-900 text-left space-y-1">
                <p className="font-semibold flex items-center gap-1.5">
                  <AlertCircle size={14} className="shrink-0 text-amber-700" />
                  Importante:
                </p>
                <p>
                  Las preguntas que dejes en blanco se calificarán como incorrectas con 0 puntos.
                </p>
              </div>
            </div>

            <div className="flex flex-col-reverse sm:flex-row items-center gap-3 pt-2">
              <button
                type="button"
                onClick={() => {
                  setIsConfirmFinishModalOpen(false);
                  if (!isSequential) {
                    const firstUnansweredIndex = preguntas.findIndex((p) => answers[p.idPregunta] === undefined);
                    if (firstUnansweredIndex !== -1) {
                      setCurrent(firstUnansweredIndex);
                    }
                  }
                }}
                className="w-full sm:flex-1 py-2.5 px-4 rounded-xl border border-gray-300 text-sm font-semibold text-gray-700 hover:bg-gray-50 transition-colors"
              >
                Volver a responder
              </button>

              <button
                type="button"
                disabled={submitting}
                onClick={() => {
                  setIsConfirmFinishModalOpen(false);
                  submitExam(false, true);
                }}
                className="w-full sm:flex-1 py-2.5 px-4 rounded-xl text-sm font-bold text-white transition-all shadow-md hover:brightness-105 disabled:opacity-50"
                style={{ backgroundColor: colors.secondary }}
              >
                {submitting ? "Enviando..." : "Finalizar de todos modos"}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Barra superior fija */}
      <header className="bg-card border-b sticky top-0 z-10 px-6 py-4 shadow-sm" style={{ borderColor: colors.border }}>
        <div className="max-w-4xl mx-auto">
          <div className="flex items-center justify-between mb-3">
            <div>
              <h1 className="text-base md:text-lg font-bold" style={{ color: colors.textPrimary }}>
                {examenData.nombreExamen}
              </h1>
              <div className="flex items-center gap-3 text-xs mt-0.5" style={{ color: colors.textSecondary }}>
                <span className="flex items-center gap-1">
                  <Clock size={12} /> Iniciado a las {horaInicioFormateada}
                </span>
                <span>·</span>
                <span>Intento {examenData.numeroIntento} de {examenData.maxIntentos}</span>
              </div>
            </div>

            <div className="flex items-center gap-3">
              {isSequential && (
                <div className="flex items-center gap-1.5 px-3 py-1.5 rounded-xl border text-xs font-semibold bg-amber-50 text-amber-800 border-amber-200">
                  <ShieldAlert size={14} className="text-amber-600" />
                  <span className="hidden sm:inline">Sin retroceso</span>
                </div>
              )}
              {/* Timer badge */}
              <div
                className={`flex items-center gap-2 px-3 py-1.5 rounded-xl border text-xs font-mono font-bold transition-all ${
                  isTimeOver
                    ? "bg-red-50 text-red-600 border-red-200"
                    : isTimeCritical
                    ? "bg-red-50 text-red-600 border-red-200 animate-pulse"
                    : isTimeWarning
                    ? "bg-amber-50 text-amber-700 border-amber-200"
                    : "bg-gray-100 text-gray-700 border-gray-200"
                }`}
                title={`Tiempo límite: ${limitMinutes} min`}
              >
                <Clock size={14} className={isTimeCritical ? "text-red-500 animate-spin" : "text-gray-500"} />
                <span>{isTimeOver ? "00:00" : formatTimer(remainingSeconds)}</span>
              </div>

              <button
                type="button"
                onClick={() => navigate("/employee")}
                className="flex items-center gap-1.5 text-xs font-semibold px-3 py-1.5 rounded-lg border hover:bg-muted transition-colors"
                style={{ borderColor: colors.border, color: colors.textSecondary }}
              >
                <ArrowLeft size={14} /> Salir
              </button>
            </div>
          </div>

          {/* Barra de Progreso */}
          <div className="w-full h-1.5 rounded-full overflow-hidden mb-3" style={{ backgroundColor: "var(--muted)" }}>
            <div
              className="h-full transition-all duration-300 rounded-full"
              style={{ width: `${progress}%`, backgroundColor: colors.secondary }}
            />
          </div>

          {/* Indicadores circulares de navegación */}
          <div className="flex flex-wrap gap-2 mt-3 items-center">
            {preguntas.map((p, i) => {
              const isCurrent = i === current;
              const isAnswered = answers[p.idPregunta] !== undefined;
              const canClick = !isSequential;

              return (
                <button
                  key={p.idPregunta}
                  type="button"
                  disabled={!canClick}
                  onClick={() => canClick && setCurrent(i)}
                  className={`w-7 h-7 rounded-full flex items-center justify-center text-xs font-semibold transition-all focus:outline-none ${
                    !canClick ? "cursor-default" : "cursor-pointer focus:ring-2 focus:ring-offset-1"
                  }`}
                  style={{
                    backgroundColor: isCurrent
                      ? colors.primary
                      : isAnswered
                      ? `color-mix(in srgb, ${colors.secondary} 25%, transparent)`
                      : "var(--muted)",
                    color: isCurrent
                      ? "white"
                      : isAnswered
                      ? colors.secondary
                      : colors.textSecondary,
                    border: isCurrent ? `2px solid ${colors.primary}` : "none",
                    opacity: isSequential && !isCurrent && !isAnswered ? 0.6 : 1,
                  }}
                  title={
                    isSequential
                      ? `Pregunta ${i + 1} (Secuencial: no se puede saltar)`
                      : `Pregunta ${i + 1}: ${isAnswered ? "Respondida" : "Sin responder"}`
                  }
                >
                  {i + 1}
                </button>
              );
            })}
          </div>
        </div>
      </header>

      {/* Área central con la pregunta y opciones */}
      <main className="flex-1 flex items-start justify-center px-4 py-8">
        <div className="w-full max-w-3xl">
          {/* Card de Enunciado */}
          <div className="bg-card rounded-2xl border p-6 md:p-8 mb-6 shadow-sm" style={{ borderColor: colors.border }}>
            <div className="flex items-center justify-between mb-4">
              <span
                className="text-xs font-bold px-3 py-1 rounded-full text-white"
                style={{ backgroundColor: colors.primary }}
              >
                Pregunta {current + 1} de {total}
              </span>
              {question.categoria && (
                <span className="text-xs px-2.5 py-0.5 rounded-full bg-muted text-muted-foreground font-medium">
                  {question.categoria}
                </span>
              )}
            </div>

            <p className="text-lg md:text-xl font-medium leading-relaxed" style={{ color: colors.textPrimary }}>
              {question.enunciadoPregunta}
            </p>
          </div>

          {/* Opciones de respuesta */}
          <div className="space-y-3">
            {question.opciones.map((opcion, idx) => {
              const isSelected = answers[question.idPregunta] === opcion.idOpcionPregunta;
              const letter = String.fromCharCode(65 + idx);

              return (
                <button
                  key={opcion.idOpcionPregunta}
                  type="button"
                  onClick={() => selectAnswer(question.idPregunta, opcion.idOpcionPregunta)}
                  className="w-full text-left p-4 rounded-xl border-2 transition-all font-medium text-sm md:text-base flex items-start gap-3.5 focus:outline-none"
                  style={{
                    borderColor: isSelected ? colors.primary : colors.border,
                    backgroundColor: isSelected ? colors.primary : colors.white,
                    color: isSelected ? "white" : colors.textPrimary,
                    boxShadow: isSelected ? `0 4px 12px color-mix(in srgb, ${colors.primary} 25%, transparent)` : "none",
                  }}
                >
                  <span
                    className="w-7 h-7 rounded-full flex items-center justify-center text-xs font-bold flex-shrink-0 mt-0.5 transition-colors"
                    style={{
                      backgroundColor: isSelected ? "rgba(255,255,255,0.25)" : "var(--muted)",
                      color: isSelected ? "white" : colors.textSecondary,
                    }}
                  >
                    {letter}
                  </span>
                  <span className="flex-1 mt-0.5 leading-snug">
                    {opcion.textoOpcionPregunta}
                  </span>
                  {isSelected && (
                    <Check size={18} className="text-white flex-shrink-0 mt-1" />
                  )}
                </button>
              );
            })}
          </div>

          {/* Opción para quitar elección si ya tiene una respuesta seleccionada */}
          {answers[question.idPregunta] !== undefined && (
            <div className="flex justify-end mt-3">
              <button
                type="button"
                onClick={() => clearAnswer(question.idPregunta)}
                disabled={isTimeOver || submitting}
                className="inline-flex items-center gap-1.5 text-xs font-semibold px-3 py-1.5 rounded-xl text-gray-500 hover:text-red-600 hover:bg-red-50/80 border border-transparent hover:border-red-200 transition-all cursor-pointer"
                title="Desmarcar la opción seleccionada y dejar la pregunta sin responder"
              >
                <X size={14} /> Quitar elección
              </button>
            </div>
          )}
        </div>
      </main>

      {/* Barra de navegación inferior fija */}
      <footer className="bg-card border-t sticky bottom-0 px-6 py-4 shadow-md" style={{ borderColor: colors.border }}>
        <div className="max-w-3xl mx-auto flex items-center justify-between">
          {!isSequential ? (
            <button
              type="button"
              onClick={handlePrev}
              disabled={current === 0}
              className="flex items-center gap-2 px-5 py-2.5 rounded-xl border text-sm font-semibold transition-all disabled:opacity-40 disabled:cursor-not-allowed hover:bg-muted"
              style={{ borderColor: colors.border, color: colors.textPrimary }}
            >
              <ArrowLeft size={16} /> Anterior
            </button>
          ) : (
            <div className="w-24" />
          )}

          <div className="text-xs font-medium text-center" style={{ color: colors.textSecondary }}>
            <span className="font-bold text-sm" style={{ color: colors.textPrimary }}>{answeredCount}</span> de <span className="font-bold text-sm" style={{ color: colors.textPrimary }}>{total}</span> respondidas
          </div>

          {isLast ? (
            <button
              type="button"
              onClick={handleSubmit}
              disabled={submitting}
              className="flex items-center gap-2 px-6 py-2.5 rounded-xl text-sm font-bold text-white transition-all shadow-md hover:brightness-105 disabled:opacity-50"
              style={{ backgroundColor: colors.secondary }}
            >
              {submitting ? (
                <span>Enviando...</span>
              ) : (
                <>
                  <Send size={16} /> Enviar Examen
                </>
              )}
            </button>
          ) : (
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={handleSubmit}
                disabled={submitting}
                className="text-xs text-gray-500 hover:text-red-600 font-semibold px-3 py-2 rounded-lg transition-colors"
                title="Finalizar y entregar el examen ahora"
              >
                Finalizar Examen
              </button>
              <button
                type="button"
                onClick={handleNext}
                className="px-6 py-2.5 rounded-xl text-sm font-bold text-white transition-all shadow hover:brightness-105"
                style={{ backgroundColor: colors.primary }}
              >
                Siguiente →
              </button>
            </div>
          )}
        </div>
      </footer>
    </div>
  );
}
