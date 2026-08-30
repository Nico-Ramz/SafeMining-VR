import { useState, useEffect } from "react";
import { useNavigate, useParams, useLocation } from "react-router-dom";
import { CheckCircle, XCircle, RotateCcw, ArrowLeft, ShieldAlert } from "lucide-react";
import { colors } from "../shared";
import { ExamenService } from "../../services/ExamenService";
import { ExamenResultadoResponseDTO } from "../../types/examenRendicion.types";
import Loader from "../Loader/Loader";

function ScoreCircle({ score, passed }: { score: number; passed: boolean }) {
  const r = 52;
  const circumference = 2 * Math.PI * r;
  const offset = circumference - (score / 100) * circumference;
  const color = passed ? colors.success : colors.error;

  return (
    <div className="relative inline-flex items-center justify-center" style={{ width: 130, height: 130 }}>
      <svg width={130} height={130} style={{ transform: "rotate(-90deg)" }}>
        <circle cx={65} cy={65} r={r} fill="none" stroke={`${color}20`} strokeWidth={10} />
        <circle
          cx={65}
          cy={65}
          r={r}
          fill="none"
          stroke={color}
          strokeWidth={10}
          strokeDasharray={circumference}
          strokeDashoffset={offset}
          strokeLinecap="round"
          className="transition-all duration-1000 ease-out"
        />
      </svg>
      <div className="absolute text-center">
        <div className="text-3xl font-bold tracking-tight" style={{ color }}>
          {score}
        </div>
        <div className="text-xs font-semibold uppercase text-gray-500">/ 100</div>
      </div>
    </div>
  );
}

export function ExamResults() {
  const navigate = useNavigate();
  const location = useLocation();
  const { id } = useParams<{ id: string }>();

  // Puede venir pasado por state desde ExamInterface
  const stateResult = location.state?.resultado as ExamenResultadoResponseDTO | undefined;
  const stateIntentoId = location.state?.idIntento as number | undefined;

  const [resultado, setResultado] = useState<ExamenResultadoResponseDTO | null>(stateResult || null);
  const [loading, setLoading] = useState<boolean>(!stateResult);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    if (resultado) {
      setLoading(false);
      return;
    }

    const intentoIdToFetch = stateIntentoId;
    if (!intentoIdToFetch) {
      // Si no tenemos el idIntento en el state, intentamos verificar si id es el idIntento o redirigimos
      if (id && !isNaN(Number(id))) {
        ExamenService.obtenerResultado(id, id)
          .then((data) => {
            setResultado(data);
            setLoading(false);
          })
          .catch((err: any) => {
            console.error("Error al obtener resultado del examen:", err);
            setErrorMessage(err?.message || "No se encontraron los resultados del examen especificado.");
            setLoading(false);
          });
      } else {
        setErrorMessage("No se especificó un intento de examen válido.");
        setLoading(false);
      }
      return;
    }

    ExamenService.obtenerResultado(id || intentoIdToFetch, intentoIdToFetch)
      .then((data) => {
        setResultado(data);
        setLoading(false);
      })
      .catch((err: any) => {
        console.error("Error al obtener resultado:", err);
        setErrorMessage(err?.message || "No se pudo cargar el resultado del examen.");
        setLoading(false);
      });
  }, [id, stateIntentoId, resultado]);

  if (loading) {
    return (
      <div className="min-h-screen flex flex-col items-center justify-center bg-gray-50 p-6">
        <Loader variant="container" />
        <p className="mt-4 text-sm font-medium text-gray-500">Cargando resultados...</p>
      </div>
    );
  }

  if (errorMessage || !resultado) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50 p-4">
        <div className="max-w-md w-full bg-white rounded-2xl border border-gray-200 shadow-sm p-6 text-center">
          <div className="w-12 h-12 rounded-full bg-red-50 text-red-500 flex items-center justify-center mx-auto mb-4">
            <ShieldAlert size={24} />
          </div>
          <h2 className="text-lg font-bold text-gray-800 mb-2">Error al consultar resultado</h2>
          <p className="text-sm text-gray-600 mb-6">{errorMessage || "No se encontró la información del intento."}</p>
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

  const passed = resultado.aprobado;
  const score = resultado.puntajeObtenido;
  const desglose = resultado.desglose || [];

  return (
    <div className="min-h-screen flex items-center justify-center py-12 px-4" style={{ backgroundColor: colors.bg }}>
      <div className="w-full max-w-2xl">
        {/* Card principal de resultados */}
        <div className="bg-white rounded-2xl border shadow-sm overflow-hidden mb-6" style={{ borderColor: colors.border }}>
          {/* Banda de estado superior */}
          <div className="h-2" style={{ backgroundColor: passed ? colors.success : colors.error }} />

          <div className="p-8 text-center">
            <h1 className="text-xl font-bold text-gray-900 mb-1">{resultado.nombreExamen}</h1>
            <p className="text-xs text-gray-500 mb-6">
              Intento {resultado.numeroIntento} de {resultado.maxIntentos} · Nota mínima requerida: {resultado.notaMinima}%
            </p>

            <ScoreCircle score={score} passed={passed} />

            <div className="mt-5 mb-2">
              {passed ? (
                <div className="inline-flex items-center justify-center gap-2 px-4 py-1.5 rounded-full bg-green-50">
                  <CheckCircle size={22} style={{ color: colors.success }} />
                  <span className="text-lg font-bold" style={{ color: colors.success }}>
                    APROBADO
                  </span>
                </div>
              ) : (
                <div className="inline-flex items-center justify-center gap-2 px-4 py-1.5 rounded-full bg-red-50">
                  <XCircle size={22} style={{ color: colors.error }} />
                  <span className="text-lg font-bold" style={{ color: colors.error }}>
                    NO APROBADO
                  </span>
                </div>
              )}
            </div>

            <p className="text-sm text-gray-600 max-w-md mx-auto mt-3">
              {passed
                ? "¡Felicitaciones! Has superado el examen exitosamente."
                : `Necesitas un ${resultado.notaMinima}% o más para aprobar. Revisa el desglose de preguntas a continuación e inténtalo nuevamente.`}
            </p>

            {!passed && (
              <div className="mt-3 inline-block">
                <span className="text-xs font-semibold px-3 py-1 rounded-full bg-amber-50 text-amber-800 border border-amber-200">
                  Intentos restantes: {resultado.intentosRestantes}
                </span>
              </div>
            )}
          </div>
        </div>

        {/* Desglose de preguntas */}
        {desglose.length > 0 && (
          <div className="bg-white rounded-2xl border shadow-sm p-6 mb-6" style={{ borderColor: colors.border }}>
            <h2 className="text-base font-bold text-gray-900 mb-4 flex items-center justify-between">
              <span>Desglose de Preguntas</span>
              <span className="text-xs font-normal text-gray-500">
                {desglose.filter((q) => q.esCorrecta).length} de {desglose.length} acertadas
              </span>
            </h2>

            <div className="space-y-4">
              {desglose.map((q, i) => (
                <div
                  key={q.idPregunta}
                  className="p-4 rounded-xl border transition-all"
                  style={{
                    borderColor: q.esCorrecta
                      ? `color-mix(in srgb, ${colors.success} 30%, transparent)`
                      : `color-mix(in srgb, ${colors.error} 30%, transparent)`,
                    backgroundColor: q.esCorrecta
                      ? `color-mix(in srgb, ${colors.success} 4%, transparent)`
                      : `color-mix(in srgb, ${colors.error} 4%, transparent)`,
                  }}
                >
                  <div className="flex items-start gap-3">
                    <div className="flex-shrink-0 mt-0.5">
                      {q.esCorrecta ? (
                        <CheckCircle size={20} style={{ color: colors.success }} />
                      ) : (
                        <XCircle size={20} style={{ color: colors.error }} />
                      )}
                    </div>
                    <div className="flex-1">
                      <p className="text-sm font-semibold text-gray-900 mb-2">
                        {i + 1}. {q.enunciadoPregunta}
                      </p>
                      <p className="text-xs mb-1" style={{ color: q.esCorrecta ? colors.success : colors.error }}>
                        Tu respuesta: <strong className="font-semibold">{q.textoOpcionSeleccionada}</strong>
                      </p>
                      {!q.esCorrecta && (
                        <p className="text-xs mt-1 font-medium" style={{ color: colors.success }}>
                          Respuesta correcta: <strong>{q.textoOpcionCorrecta}</strong>
                        </p>
                      )}
                    </div>
                    <span className="text-xs font-bold text-gray-400">
                      +{q.puntajeObtenido}%
                    </span>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* Botones de acción */}
        <div className="flex flex-wrap gap-3 justify-center">
          <button
            type="button"
            onClick={() => navigate("/employee")}
            className="flex items-center gap-2 px-6 py-2.5 rounded-xl border text-sm font-semibold transition-all hover:bg-gray-50"
            style={{ borderColor: colors.border, color: colors.textSecondary }}
          >
            <ArrowLeft size={16} /> Volver a Mi Entrenamiento
          </button>

          {resultado.puedeReintentar && (
            <button
              type="button"
              onClick={() => navigate(`/employee/exam/${resultado.idExamen}`)}
              className="flex items-center gap-2 px-6 py-2.5 rounded-xl text-sm font-bold text-white transition-all shadow hover:brightness-105"
              style={{ backgroundColor: colors.secondary }}
            >
              <RotateCcw size={16} /> Reintentar Examen
            </button>
          )}
        </div>
      </div>
    </div>
  );
}
