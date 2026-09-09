import { useState, useEffect } from "react";
import { useLocation, useNavigate, useParams, useSearchParams } from "react-router-dom";
import {
  Award,
  CheckCircle2,
  XCircle,
  RotateCcw,
  ShieldAlert,
  ChevronDown,
  ChevronUp,
  AlertTriangle
} from "lucide-react";
import { colors } from "../shared";
import {
  SimulacionEjecucionService,
  SimulacionResultadoResponseDTO
} from "../../services/SimulacionEjecucionService";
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

export function SimulationResults() {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const location = useLocation();
  const [searchParams] = useSearchParams();

  const idProgramaCapacitacion = searchParams.get("programaCapacitacionId") || undefined;
  const programaId =
    (location.state as any)?.programaId ||
    searchParams.get("programaId") ||
    (location.state as any)?.resultado?.idPrograma;

  const [resultado, setResultado] = useState<SimulacionResultadoResponseDTO | null>(
    (location.state as any)?.resultado || null
  );

  const [loading, setLoading] = useState<boolean>(!resultado);
  const [error, setError] = useState<string | null>(null);
  const [showBreakdown, setShowBreakdown] = useState<boolean>(true);

  useEffect(() => {
    if (resultado) {
      setLoading(false);
      return;
    }

    if (!id) {
      setError("Identificador de simulación no especificado.");
      setLoading(false);
      return;
    }

    let isMounted = true;
    setLoading(true);
    setError(null);

    // Intentar primero obtener último resultado (si id es idCapacitacion o viene programaCapacitacionId)
    // O consultar por idIntento si se pasó directamente el intento
    const fetchResult = async () => {
      try {
        if (idProgramaCapacitacion) {
          return await SimulacionEjecucionService.obtenerUltimoResultado(id, idProgramaCapacitacion);
        } else {
          try {
            return await SimulacionEjecucionService.obtenerResultadoIntento(id);
          } catch {
            return await SimulacionEjecucionService.obtenerUltimoResultado(id);
          }
        }
      } catch (err: any) {
        throw err;
      }
    };

    fetchResult()
      .then((data) => {
        if (isMounted) {
          setResultado(data);
          setLoading(false);
        }
      })
      .catch((err: any) => {
        if (isMounted) {
          console.error("Error al cargar resultado de simulación:", err);
          setError(err?.message || "No se pudo recuperar el resultado de la simulación.");
          setLoading(false);
        }
      });

    return () => {
      isMounted = false;
    };
  }, [id, idProgramaCapacitacion, resultado]);

  if (loading) {
    return (
      <div className="min-h-screen flex flex-col items-center justify-center bg-gray-50 p-6">
        <Loader variant="container" />
        <p className="mt-4 text-sm font-medium text-gray-500">Cargando resultados de la simulación VR...</p>
      </div>
    );
  }

  if (error || !resultado) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50 p-4">
        <div className="max-w-md w-full bg-white rounded-2xl border border-gray-200 shadow-sm p-6 text-center">
          <div className="w-12 h-12 rounded-full bg-red-50 text-red-500 flex items-center justify-center mx-auto mb-4">
            <ShieldAlert size={24} />
          </div>
          <h2 className="text-lg font-bold text-gray-800 mb-2">Resultado no disponible</h2>
          <p className="text-sm text-gray-600 mb-6">{error || "No se encontraron datos para este intento de simulación."}</p>
          <button
            onClick={() => navigate(programaId ? `/employee/programs/${programaId}` : "/employee")}
            className="w-full py-2.5 px-4 rounded-xl text-sm font-semibold text-white transition-all"
            style={{ backgroundColor: colors.primary }}
          >
            Volver al Programa
          </button>
        </div>
      </div>
    );
  }

  const aprobado = resultado.aprobado;
  const puntaje = Math.round(resultado.puntajeObtenido);
  const desglose = resultado.desgloseObjetivos || [];
  const objetivosReprobados = desglose.filter((obj) => !obj.aprobado);
  const falloPorUmbralObjetivo = !aprobado && puntaje >= resultado.umbralAprobacion && objetivosReprobados.length > 0;

  return (
    <div className="min-h-screen bg-gray-50 py-10 px-4 sm:px-6">
      <div className="max-w-2xl mx-auto space-y-6">
        {/* Certificate banner if program finished */}
        {resultado.programaCompletado && (
          <div
            className="p-4 rounded-2xl border flex items-center gap-3 shadow-xs animate-bounce"
            style={{
              backgroundColor: `color-mix(in srgb, ${colors.success} 10%, white)`,
              borderColor: colors.success
            }}
          >
            <div
              className="w-10 h-10 rounded-xl flex items-center justify-center text-white shrink-0"
              style={{ backgroundColor: colors.success }}
            >
              <Award size={22} />
            </div>
            <div className="flex-1">
              <h4 className="font-bold text-sm" style={{ color: colors.success }}>
                ¡Felicitaciones! Has completado el programa de capacitación
              </h4>
              <p className="text-xs text-gray-600">
                Tu certificado oficial de SafeMining VR ha sido desbloqueado y ya está disponible para descargar.
              </p>
            </div>
          </div>
        )}

        {/* Main Result Card */}
        <div className="bg-white rounded-3xl border border-gray-200 shadow-sm p-8 text-center space-y-6">
          <div className="space-y-1">
            <span className="text-xs font-bold uppercase tracking-wider text-gray-400">
              Resultado de Simulación VR
            </span>
            <h1 className="text-xl font-bold text-gray-900">{resultado.nombreCapacitacion}</h1>
            <div className="flex items-center justify-center gap-2 mt-1">
              {resultado.versionCapacitacion && (
                <span className="inline-flex items-center px-2 py-0.5 rounded text-[11px] font-semibold bg-gray-100 text-gray-700 border border-gray-200">
                  Versión evaluada: v{resultado.versionCapacitacion}
                </span>
              )}
              {resultado.nombrePrograma && (
                <p className="text-xs text-gray-500">• {resultado.nombrePrograma}</p>
              )}
            </div>
          </div>

          {/* Score Circle & Badge */}
          <div className="flex flex-col items-center justify-center gap-4 py-2">
            <ScoreCircle score={puntaje} passed={aprobado} />

            <div
              className="inline-flex items-center gap-2 px-5 py-2 rounded-full font-bold text-sm shadow-xs"
              style={{
                backgroundColor: aprobado
                  ? `color-mix(in srgb, ${colors.success} 12%, transparent)`
                  : `color-mix(in srgb, ${colors.error} 12%, transparent)`,
                color: aprobado ? colors.success : colors.error
              }}
            >
              {aprobado ? <CheckCircle2 size={18} /> : <XCircle size={18} />}
              <span>{aprobado ? "SIMULACIÓN APROBADA" : "NO APROBADO"}</span>
            </div>

            {/* Explanation of pass / fail */}
            <div className="max-w-md mx-auto">
              {aprobado ? (
                <p className="text-xs text-gray-500">
                  ¡Excelente trabajo! Has superado el umbral requerido y demostrado las competencias operativas y de seguridad en el entorno virtual.
                </p>
              ) : falloPorUmbralObjetivo ? (
                <div className="p-3 bg-red-50 border border-red-200 rounded-xl text-left text-xs text-red-700 flex items-start gap-2.5">
                  <AlertTriangle size={18} className="shrink-0 text-red-600 mt-0.5" />
                  <div>
                    <strong className="font-bold block text-red-800">Desaprobado por Umbral Mínimo</strong>
                    Aunque tu nota global ({puntaje} pts) superó el umbral del programa ({resultado.umbralAprobacion} pts), la simulación fue desaprobada porque {objetivosReprobados.length === 1 ? "un objetivo estuvo" : `${objetivosReprobados.length} objetivos estuvieron`} por debajo del umbral mínimo exigido.
                  </div>
                </div>
              ) : (
                <p className="text-xs text-gray-500">
                  No has alcanzado el umbral mínimo de aprobación ({resultado.umbralAprobacion} pts). Revisa el desglose de objetivos a continuación y vuelve a intentarlo.
                </p>
              )}
            </div>
          </div>

          {/* Metadata Grid */}
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 p-4 bg-gray-50 rounded-2xl border border-gray-100 text-xs">
            <div>
              <span className="text-gray-400 block mb-0.5">Umbral Global</span>
              <strong className="text-gray-800 text-sm font-semibold">{resultado.umbralAprobacion} pts</strong>
            </div>
            <div>
              <span className="text-gray-400 block mb-0.5">Intento</span>
              <strong className="text-gray-800 text-sm font-semibold">{resultado.nroDeIntento} de {resultado.maxIntentos}</strong>
            </div>
            <div>
              <span className="text-gray-400 block mb-0.5">Intentos Restantes</span>
              <strong className={`text-sm font-semibold ${resultado.intentosRestantes > 0 ? "text-gray-800" : "text-red-500"}`}>
                {resultado.intentosRestantes}
              </strong>
            </div>
            <div>
              <span className="text-gray-400 block mb-0.5">Duración</span>
              <strong className="text-gray-800 text-sm font-semibold">
                {Math.floor(resultado.duracionSegundos / 60)}m {resultado.duracionSegundos % 60}s
              </strong>
            </div>
          </div>

          {/* Objective Breakdown Toggle */}
          <div className="text-left border-t border-gray-100 pt-5">
            <button
              type="button"
              onClick={() => setShowBreakdown(!showBreakdown)}
              className="w-full flex items-center justify-between text-sm font-semibold text-gray-700 hover:text-gray-900 transition-colors"
            >
              <span>Desglose por Objetivos de Evaluación ({desglose.length})</span>
              {showBreakdown ? <ChevronUp size={16} /> : <ChevronDown size={16} />}
            </button>

            {showBreakdown && (
              <div className="space-y-3 mt-4">
                {desglose.map((obj, i) => (
                  <div
                    key={obj.idObjetivoCapacitacion || i}
                    className={`p-3.5 rounded-xl border flex items-start justify-between gap-3 text-xs transition-colors ${
                      obj.aprobado
                        ? "border-emerald-100 bg-emerald-50/30"
                        : "border-red-200 bg-red-50/50"
                    }`}
                  >
                    <div className="flex-1">
                      <div className="flex items-center gap-2 mb-1">
                        <span className={`font-bold font-mono px-1.5 py-0.5 rounded text-[11px] ${obj.aprobado ? "bg-slate-100 text-slate-700" : "bg-red-100 text-red-700 font-bold"}`}>
                          {obj.codObjCapacitacion}
                        </span>
                        <span className="text-gray-400">• Peso: {obj.peso}% • Umbral Mín.: {obj.umbralObjetivo}%</span>
                      </div>
                      <p className="font-semibold text-gray-800">{obj.enunciadoOC}</p>
                      {obj.observaciones && (
                        <p className={`mt-1.5 text-[11px] font-medium ${obj.aprobado ? "text-emerald-700" : "text-red-600"}`}>
                          {obj.observaciones}
                        </p>
                      )}
                    </div>
                    <div className="text-right shrink-0">
                      <div className={`font-bold font-mono text-sm ${obj.aprobado ? "text-emerald-600" : "text-red-600"}`}>
                        {obj.puntaje} pts
                      </div>
                      <span className={`text-[10px] font-bold uppercase px-2 py-0.5 rounded-full inline-block mt-0.5 ${
                        obj.aprobado
                          ? "bg-emerald-100 text-emerald-700"
                          : "bg-red-100 text-red-700 border border-red-300"
                      }`}>
                        {obj.aprobado ? "Aprobado" : "Bajo Umbral"}
                      </span>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* Action Buttons */}
          <div className="flex flex-col sm:flex-row gap-3 pt-2">
            <button
              type="button"
              onClick={() => navigate(programaId ? `/employee/programs/${programaId}` : "/employee")}
              className="flex-1 py-3 px-4 rounded-xl text-sm font-semibold text-white transition-all active:scale-95 shadow-xs"
              style={{ backgroundColor: colors.primary }}
            >
              Volver al Programa
            </button>

            {resultado.puedeReintentar && (
              <button
                type="button"
                onClick={() => {
                  const targetPcId = resultado.idProgramaCapacitacion || idProgramaCapacitacion || "";
                  const targetProgId = programaId || resultado.idPrograma || "";
                  navigate(
                    `/employee/simulations/${resultado.idCapacitacion}/run?programaCapacitacionId=${targetPcId}&programaId=${targetProgId}`
                  );
                }}
                className="flex items-center justify-center gap-2 py-3 px-4 rounded-xl text-sm font-semibold border border-gray-200 text-gray-700 hover:bg-gray-50 transition-all active:scale-95"
              >
                <RotateCcw size={15} /> Reintentar Simulación
              </button>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
