import { useState, useEffect } from "react";
import { useNavigate, useParams, useSearchParams } from "react-router-dom";
import { AlertCircle, ArrowLeft, Check, Clock, Send, ShieldAlert } from "lucide-react";
import { colors } from "../shared";
import { ExamenService } from "../../services/ExamenService";
import { ExamenRendirResponseDTO } from "../../types/examenRendicion.types";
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
  const [showWarning, setShowWarning] = useState<boolean>(false);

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

  const preguntas = examenData.preguntas;
  const total = preguntas.length;
  const question = preguntas[current];
  const progress = ((current + 1) / total) * 100;
  const isLast = current === total - 1;

  // Total de preguntas respondidas
  const answeredCount = preguntas.filter((p) => answers[p.idPregunta] !== undefined).length;
  const allAnswered = answeredCount === total;

  const selectAnswer = (idPregunta: number, idOpcion: number) => {
    setAnswers((prev) => ({
      ...prev,
      [idPregunta]: idOpcion,
    }));
  };

  const handleNext = () => {
    if (current < total - 1) {
      setCurrent((c) => c + 1);
    }
  };

  const handlePrev = () => {
    if (current > 0) {
      setCurrent((c) => c - 1);
    }
  };

  const handleSubmit = async () => {
    if (!allAnswered || !examenData || !id) {
      setShowWarning(true);
      setTimeout(() => setShowWarning(false), 4000);
      return;
    }

    setSubmitting(true);
    try {
      const payloadRespuestas = preguntas.map((p) => ({
        idPregunta: p.idPregunta,
        idOpcionSeleccionada: answers[p.idPregunta],
      }));

      const resultado = await ExamenService.finalizarIntento(
        id,
        { idIntento: examenData.idIntento, respuestas: payloadRespuestas }
      );

      navigate(`/employee/exam/${id}/results`, {
        state: { resultado, idIntento: examenData.idIntento },
        replace: true,
      });
    } catch (err: any) {
      console.error("Error al enviar el examen:", err);
      alert(err?.message || "Ocurrió un error al enviar el examen. Por favor, intenta de nuevo.");
      setSubmitting(false);
    }
  };

  const horaInicioFormateada = examenData.fechaInicio
    ? new Date(examenData.fechaInicio).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    : new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

  return (
    <div className="min-h-screen flex flex-col" style={{ backgroundColor: colors.bg }}>
      {/* Barra superior fija */}
      <header className="bg-white border-b sticky top-0 z-10 px-6 py-4 shadow-sm" style={{ borderColor: colors.border }}>
        <div className="max-w-4xl mx-auto">
          <div className="flex items-center justify-between mb-3">
            <div>
              <div className="flex items-center gap-2">
                <span className="text-xs px-2 py-0.5 rounded font-medium bg-blue-50 text-blue-700">
                  Intento {examenData.numeroIntento} de {examenData.maxIntentos}
                </span>
                <span className="text-xs text-gray-500 flex items-center gap-1">
                  <Clock size={12} /> Iniciado: {horaInicioFormateada}
                </span>
              </div>
              <h1 className="text-lg font-bold text-gray-900 mt-1">
                {examenData.nombreExamen}
              </h1>
            </div>

            <div className="text-sm font-semibold text-gray-600">
              Pregunta <span style={{ color: colors.primary, fontSize: 20, fontWeight: 700 }}>{current + 1}</span> de {total}
            </div>
          </div>

          {/* Barra de progreso */}
          <div className="h-2 rounded-full overflow-hidden" style={{ backgroundColor: colors.border }}>
            <div
              className="h-full transition-all duration-300 rounded-full"
              style={{ width: `${progress}%`, backgroundColor: colors.secondary }}
            />
          </div>

          {/* Indicadores circulares de navegación */}
          <div className="flex flex-wrap gap-2 mt-3">
            {preguntas.map((p, i) => {
              const isCurrent = i === current;
              const isAnswered = answers[p.idPregunta] !== undefined;

              return (
                <button
                  key={p.idPregunta}
                  type="button"
                  onClick={() => setCurrent(i)}
                  className="w-7 h-7 rounded-full flex items-center justify-center text-xs font-semibold transition-all focus:outline-none focus:ring-2 focus:ring-offset-1"
                  style={{
                    backgroundColor: isCurrent
                      ? colors.primary
                      : isAnswered
                      ? `color-mix(in srgb, ${colors.secondary} 25%, transparent)`
                      : colors.border,
                    color: isCurrent
                      ? "white"
                      : isAnswered
                      ? colors.secondary
                      : colors.textSecondary,
                    border: isCurrent ? `2px solid ${colors.primary}` : "none",
                  }}
                  title={`Pregunta ${i + 1}: ${isAnswered ? "Respondida" : "Sin responder"}`}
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
          <div className="bg-white rounded-2xl border p-6 md:p-8 mb-6 shadow-sm" style={{ borderColor: colors.border }}>
            <div className="flex items-center justify-between mb-4">
              <span
                className="text-xs font-bold px-3 py-1 rounded-full text-white"
                style={{ backgroundColor: colors.primary }}
              >
                Pregunta {current + 1} de {total}
              </span>
              {question.categoria && (
                <span className="text-xs px-2.5 py-0.5 rounded-full bg-gray-100 text-gray-600 font-medium">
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
                    backgroundColor: isSelected ? colors.primary : "white",
                    color: isSelected ? "white" : colors.textPrimary,
                    boxShadow: isSelected ? `0 4px 12px color-mix(in srgb, ${colors.primary} 25%, transparent)` : "none",
                  }}
                >
                  <span
                    className="w-7 h-7 rounded-full flex items-center justify-center text-xs font-bold flex-shrink-0 mt-0.5 transition-colors"
                    style={{
                      backgroundColor: isSelected ? "rgba(255,255,255,0.25)" : "#F1F5F9",
                      color: isSelected ? "white" : "#475569",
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

          {/* Advertencia de preguntas pendientes */}
          {showWarning && (
            <div
              className="mt-6 p-4 rounded-xl text-sm font-medium text-white flex items-center gap-3 shadow-md animate-shake"
              style={{ backgroundColor: colors.error }}
            >
              <AlertCircle size={20} className="flex-shrink-0" />
              <span>Por favor, responde todas las preguntas antes de enviar. Quedan {total - answeredCount} preguntas sin contestar.</span>
            </div>
          )}
        </div>
      </main>

      {/* Barra de navegación inferior fija */}
      <footer className="bg-white border-t sticky bottom-0 px-6 py-4 shadow-md" style={{ borderColor: colors.border }}>
        <div className="max-w-3xl mx-auto flex items-center justify-between">
          <button
            type="button"
            onClick={handlePrev}
            disabled={current === 0}
            className="flex items-center gap-2 px-5 py-2.5 rounded-xl border text-sm font-semibold transition-all disabled:opacity-40 disabled:cursor-not-allowed hover:bg-gray-50"
            style={{ borderColor: colors.border, color: colors.textSecondary }}
          >
            <ArrowLeft size={16} /> Anterior
          </button>

          <div className="text-xs font-medium text-center" style={{ color: colors.textSecondary }}>
            <span className="font-bold text-sm text-gray-800">{answeredCount}</span> de <span className="font-bold text-sm text-gray-800">{total}</span> respondidas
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
            <button
              type="button"
              onClick={handleNext}
              className="px-6 py-2.5 rounded-xl text-sm font-bold text-white transition-all shadow hover:brightness-105"
              style={{ backgroundColor: colors.primary }}
            >
              Siguiente →
            </button>
          )}
        </div>
      </footer>
    </div>
  );
}
