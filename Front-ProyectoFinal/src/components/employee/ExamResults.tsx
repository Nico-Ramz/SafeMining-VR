import { useState, useEffect } from "react";
import { useNavigate, useParams, useLocation, useSearchParams } from "react-router-dom";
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
  const [searchParams] = useSearchParams();
  const { id } = useParams<{ id: string }>();

  // Puede venir pasado por state desde ExamInterface o query params
  const stateResult = location.state?.resultado as ExamenResultadoResponseDTO | undefined;
  const stateIntentoId = location.state?.idIntento as number | undefined;
  const programaId = location.state?.programaId || searchParams.get("programaId") || undefined;
  const idProgramaExamen = location.state?.idProgramaExamen || searchParams.get("programaExamenId") || undefined;

  const [resultado, setResultado] = useState<ExamenResultadoResponseDTO | null>(stateResult || null);
  const [loading, setLoading] = useState<boolean>(!stateResult);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    if (resultado) {
      setLoading(false);
      return;
    }

    if (!id) {
      setErrorMessage("Identificador de examen no válido.");
      setLoading(false);
      return;
    }

    let isMounted = true;
    setLoading(true);
    setErrorMessage(null);

    const promise = stateIntentoId
      ? ExamenService.obtenerResultado(id, stateIntentoId)
      : ExamenService.obtenerUltimoResultado(id, idProgramaExamen);

    promise
      .then((data) => {
        if (isMounted) {
          setResultado(data);
          setLoading(false);
        }
      })
      .catch((err: any) => {
        if (isMounted) {
          console.error("Error al obtener resultado del examen:", err);
          setErrorMessage(err?.message || "No se encontraron los resultados del examen especificado.");
          setLoading(false);
        }
      });

    return () => {
      isMounted = false;
    };
  }, [id, stateIntentoId, idProgramaExamen]);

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
  const puedeVerDesglose = Boolean(resultado.puedeVerRespuestasCorrectas || resultado.revisionHabilitada);

  const totalPreguntas = resultado.preguntasTotales || (desglose.length > 0 ? desglose.length : null);
  const acertadas = resultado.preguntasAcertadas != null
    ? resultado.preguntasAcertadas
    : (desglose.length > 0 ? desglose.filter((q) => q.esCorrecta).length : null);

  return (
    <div className="min-h-screen flex items-center justify-center py-12 px-4" style={{ backgroundColor: colors.bg }}>
      <div className="w-full max-w-2xl">
        {/* Card principal de resultados */}
        <div className="bg-card rounded-2xl border shadow-sm overflow-hidden mb-6" style={{ borderColor: colors.border }}>
          {/* Banda de estado superior */}
          <div className="h-2" style={{ backgroundColor: passed ? colors.success : colors.error }} />

          <div className="p-8 text-center">
            <h1 className="text-xl font-bold mb-1" style={{ color: colors.textPrimary }}>{resultado.nombreExamen}</h1>
            <p className="text-xs mb-6" style={{ color: colors.textSecondary }}>
              Intento {resultado.numeroIntento} de {resultado.maxIntentos} · Nota mínima requerida: {resultado.notaMinima}%
            </p>

            <ScoreCircle score={score} passed={passed} />

            <div className="mt-5 mb-2">
              {passed ? (
                <div className="inline-flex items-center justify-center gap-2 px-4 py-1.5 rounded-full" style={{ backgroundColor: `color-mix(in srgb, ${colors.success} 15%, transparent)` }}>
                  <CheckCircle size={22} style={{ color: colors.success }} />
                  <span className="text-lg font-bold" style={{ color: colors.success }}>
                    APROBADO
                  </span>
                </div>
              ) : (
                <div className="inline-flex items-center justify-center gap-2 px-4 py-1.5 rounded-full" style={{ backgroundColor: `color-mix(in srgb, ${colors.error} 15%, transparent)` }}>
                  <XCircle size={22} style={{ color: colors.error }} />
                  <span className="text-lg font-bold" style={{ color: colors.error }}>
                    NO APROBADO
                  </span>
                </div>
              )}
            </div>

            {/* Grid de métricas clave */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5 max-w-md mx-auto my-5 text-center">
              <div className="p-2.5 rounded-xl border bg-muted/20" style={{ borderColor: colors.border }}>
                <span className="text-[10px] block uppercase font-medium" style={{ color: colors.textSecondary }}>
                  Calificación
                </span>
                <span className="text-base font-bold" style={{ color: passed ? colors.success : colors.error }}>
                  {score}%
                </span>
              </div>

              <div className="p-2.5 rounded-xl border bg-muted/20" style={{ borderColor: colors.border }}>
                <span className="text-[10px] block uppercase font-medium" style={{ color: colors.textSecondary }}>
                  Nota Mínima
                </span>
                <span className="text-base font-bold" style={{ color: colors.textPrimary }}>
                  {resultado.notaMinima}%
                </span>
              </div>

              <div className="p-2.5 rounded-xl border bg-muted/20" style={{ borderColor: colors.border }}>
                <span className="text-[10px] block uppercase font-medium" style={{ color: colors.textSecondary }}>
                  Aciertos
                </span>
                <span className="text-base font-bold" style={{ color: passed ? colors.success : colors.textPrimary }}>
                  {totalPreguntas != null ? `${acertadas ?? 0} de ${totalPreguntas}` : `${score}%`}
                </span>
              </div>

              <div className="p-2.5 rounded-xl border bg-muted/20" style={{ borderColor: colors.border }}>
                <span className="text-[10px] block uppercase font-medium" style={{ color: colors.textSecondary }}>
                  Intentos
                </span>
                <span className="text-base font-bold" style={{ color: colors.textPrimary }}>
                  {resultado.numeroIntento} / {resultado.maxIntentos}
                </span>
              </div>
            </div>

            <p className="text-sm max-w-md mx-auto mt-2" style={{ color: colors.textSecondary }}>
              {passed
                ? "¡Felicitaciones! Has superado el examen exitosamente."
                : resultado.intentosRestantes > 0
                ? `Necesitas un ${resultado.notaMinima}% o más para aprobar. Repasa los contenidos formativos antes de utilizar tu siguiente intento.`
                : "Has utilizado todos los intentos disponibles para esta evaluación."}
            </p>

            {!passed && resultado.intentosRestantes > 0 && (
              <div className="mt-3 inline-block">
                <span className="text-xs font-semibold px-3 py-1 rounded-full bg-amber-500/10 text-amber-600 border border-amber-500/20">
                  Intentos disponibles restantes: {resultado.intentosRestantes}
                </span>
              </div>
            )}

            {/* Aviso informativo cuando el desglose no está habilitado */}
            {!puedeVerDesglose && !passed && (
              <div className="mt-4 p-3 rounded-xl bg-gray-50 border border-gray-200 text-xs text-gray-600 max-w-md mx-auto text-center">
                {resultado.politicaRevision === "NUNCA" ? (
                  <span>🔒 En esta evaluación formal de certificación no se muestra el desglose de preguntas.</span>
                ) : resultado.intentosRestantes > 0 ? (
                  <span>🛡️ Las preguntas y respuestas correctas se mostrarán una vez que apruebes la evaluación.</span>
                ) : (
                  <span>💡 Has completado tus intentos. Si necesitas repasar en qué te equivocaste con fines pedagógicos, puedes solicitar a tu coordinador o tutor que habilite la revisión.</span>
                )}
              </div>
            )}
          </div>
        </div>

        {/* Desglose de preguntas: solo visible si puedeVerDesglose es true */}
        {puedeVerDesglose && desglose.length > 0 && (
          <div className="bg-card rounded-2xl border shadow-sm p-6 mb-6" style={{ borderColor: colors.border }}>
            {resultado.revisionHabilitada && (
              <div className="mb-4 p-3 rounded-xl bg-blue-50 border border-blue-200 flex items-center gap-2 text-xs text-blue-900 font-medium">
                <span className="text-base">🎓</span>
                <span><strong>Revisión pedagógica habilitada por el coordinador:</strong> Puedes consultar a continuación el detalle de preguntas y respuestas correctas para analizar tus errores.</span>
              </div>
            )}

            <h2 className="text-base font-bold mb-4 flex items-center justify-between" style={{ color: colors.textPrimary }}>
              <span>Desglose de Preguntas y Respuestas</span>
              <span className="text-xs font-normal" style={{ color: colors.textSecondary }}>
                {acertadas ?? desglose.filter((q) => q.esCorrecta).length} de {desglose.length} acertadas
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
                      ? `color-mix(in srgb, ${colors.success} 8%, transparent)`
                      : `color-mix(in srgb, ${colors.error} 8%, transparent)`,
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
                      <p className="text-sm font-semibold mb-2" style={{ color: colors.textPrimary }}>
                        {i + 1}. {q.enunciadoPregunta}
                      </p>
                      <p className="text-xs mb-1" style={{ color: q.esCorrecta ? colors.success : colors.error }}>
                        Tu respuesta: <strong className="font-semibold">{q.textoOpcionSeleccionada}</strong>
                      </p>
                      {!q.esCorrecta && q.textoOpcionCorrecta && (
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
            onClick={() => {
              if (programaId) {
                navigate(`/employee/programs/${programaId}`);
              } else {
                navigate("/employee");
              }
            }}
            className="flex items-center gap-2 px-6 py-2.5 rounded-xl border text-sm font-semibold transition-all hover:bg-muted"
            style={{ borderColor: colors.border, color: colors.textPrimary }}
          >
            <ArrowLeft size={16} /> {programaId ? "Volver al Programa" : "Volver a Mi Entrenamiento"}
          </button>

          {resultado.puedeReintentar && (
            <button
              type="button"
              onClick={() => {
                const params = new URLSearchParams();
                if (idProgramaExamen) params.set("programaExamenId", String(idProgramaExamen));
                if (programaId) params.set("programaId", String(programaId));
                const qs = params.toString() ? `?${params.toString()}` : "";
                navigate(`/employee/exam/${resultado.idExamen}${qs}`);
              }}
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
