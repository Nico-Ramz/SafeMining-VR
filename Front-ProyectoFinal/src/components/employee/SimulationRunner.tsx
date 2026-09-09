import { useState, useEffect } from "react";
import { useNavigate, useParams, useSearchParams } from "react-router-dom";
import {
  ShieldCheck,
  Clock,
  Send,
  AlertTriangle,
  Play,
  Wifi,
  WifiOff,
  XCircle,
  Sparkles,
  Radio,
  Sliders
} from "lucide-react";
import { colors, Toast } from "../shared";
import {
  SimulacionEjecucionService,
  SimulacionRendirResponseDTO
} from "../../services/SimulacionEjecucionService";
import Loader from "../Loader/Loader";

export function SimulationRunner() {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const [searchParams] = useSearchParams();
  const idProgramaCapacitacion = searchParams.get("programaCapacitacionId") || undefined;
  const idPrograma = searchParams.get("programaId") || undefined;

  const [loading, setLoading] = useState<boolean>(true);
  const [submitting, setSubmitting] = useState<boolean>(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const [simData, setSimData] = useState<SimulacionRendirResponseDTO | null>(null);

  // Simulation execution state
  const [elapsedSeconds, setElapsedSeconds] = useState<number>(0);
  const [isOfflineMode, setIsOfflineMode] = useState<boolean>(false);
  const [criticalErrors, setCriticalErrors] = useState<number>(0);
  // Map of objectiveId -> score (0 - 100)
  const [objectiveScores, setObjectiveScores] = useState<Record<number, number>>({});
  // Map of objectiveId -> completed (boolean)
  const [objectiveCompleted, setObjectiveCompleted] = useState<Record<number, boolean>>({});
  const [isTimeUpModalOpen, setIsTimeUpModalOpen] = useState<boolean>(false);

  // Time calculations
  const limitMinutes = simData?.tiempoLimiteCapacitacion && simData.tiempoLimiteCapacitacion > 0
    ? simData.tiempoLimiteCapacitacion
    : 15;
  const totalLimitSeconds = limitMinutes * 60;
  const remainingSeconds = Math.max(0, totalLimitSeconds - elapsedSeconds);
  const isTimeOver = remainingSeconds === 0;
  const isTimeCritical = remainingSeconds > 0 && remainingSeconds <= 60;
  const isTimeWarning = remainingSeconds > 60 && remainingSeconds <= 180;

  useEffect(() => {
    if (!id) {
      setErrorMessage("Identificador de simulación no especificado.");
      setLoading(false);
      return;
    }

    let isMounted = true;
    setLoading(true);
    setErrorMessage(null);

    SimulacionEjecucionService.iniciarIntento(id, idProgramaCapacitacion)
      .then((data) => {
        if (isMounted) {
          setSimData(data);
          // Initialize objective scores to 100% by default for seamless mock testing
          const initialScores: Record<number, number> = {};
          const initialCompleted: Record<number, boolean> = {};
          (data.objetivos || []).forEach((obj) => {
            initialScores[obj.idObjetivoCapacitacion] = 100;
            initialCompleted[obj.idObjetivoCapacitacion] = true;
          });
          setObjectiveScores(initialScores);
          setObjectiveCompleted(initialCompleted);
          setLoading(false);
        }
      })
      .catch((err: any) => {
        if (isMounted) {
          console.error("Error al iniciar intento de simulación:", err);
          const msg = err?.message || "No se pudo iniciar la sesión de simulación. Verifica tus intentos o asignación.";
          setErrorMessage(msg);
          setLoading(false);
        }
      });

    return () => {
      isMounted = false;
    };
  }, [id, idProgramaCapacitacion]);

  // Timer loop simulating real-time VR session (stops when time runs out)
  useEffect(() => {
    if (loading || errorMessage || !simData || isTimeOver || submitting) return;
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
  }, [loading, errorMessage, simData, isTimeOver, submitting, totalLimitSeconds]);

  // Auto-finish simulation when time runs out
  useEffect(() => {
    if (!simData || loading || errorMessage || submitting) return;
    if (elapsedSeconds >= totalLimitSeconds && totalLimitSeconds > 0) {
      setIsTimeUpModalOpen(true);
      handleFinishSimulation("COMPLETADA", true);
    }
  }, [elapsedSeconds, totalLimitSeconds, simData, loading, errorMessage]);

  const formatTimer = (secs: number) => {
    const mins = Math.floor(secs / 60);
    const remainderSecs = secs % 60;
    return `${mins.toString().padStart(2, "0")}:${remainderSecs.toString().padStart(2, "0")}`;
  };

  // Quick Presets for Evaluator / Testing
  const applyPreset = (type: "perfect" | "good" | "fail" | "critical") => {
    if (!simData || !simData.objetivos || isTimeOver || submitting) return;
    const newScores: Record<number, number> = {};
    const newCompleted: Record<number, boolean> = {};

    simData.objetivos.forEach((obj) => {
      const threshold = obj.umbralObjetivo ?? 75;
      if (type === "perfect") {
        newScores[obj.idObjetivoCapacitacion] = 100;
        newCompleted[obj.idObjetivoCapacitacion] = true;
      } else if (type === "good") {
        newScores[obj.idObjetivoCapacitacion] = Math.min(100, Math.max(threshold, 85));
        newCompleted[obj.idObjetivoCapacitacion] = true;
      } else if (type === "fail") {
        newScores[obj.idObjetivoCapacitacion] = Math.max(0, threshold - 20);
        newCompleted[obj.idObjetivoCapacitacion] = false;
      } else if (type === "critical") {
        newScores[obj.idObjetivoCapacitacion] = 20;
        newCompleted[obj.idObjetivoCapacitacion] = false;
      }
    });

    setObjectiveScores(newScores);
    setObjectiveCompleted(newCompleted);
    setCriticalErrors(type === "critical" ? 3 : type === "fail" ? 1 : 0);
    setToastMessage(`Preset aplicado: ${type.toUpperCase()}`);
  };

  const handleFinishSimulation = async (
    status: "COMPLETADA" | "ABANDONADA" = "COMPLETADA",
    isTimeout: boolean = false
  ) => {
    if (!simData || submitting) return;
    setSubmitting(true);
    try {
      const metricas = (simData.objetivos || []).map((obj) => ({
        idObjetivoCapacitacion: obj.idObjetivoCapacitacion,
        puntajeObtenido: objectiveScores[obj.idObjetivoCapacitacion] ?? 100,
        completado: objectiveCompleted[obj.idObjetivoCapacitacion] ?? true,
        observaciones: isTimeout
          ? `Finalizada automáticamente por límite de tiempo cumplido (${limitMinutes} min)`
          : `Evaluado mediante simulador VR (${status})`
      }));

      const submitDTO = {
        idIntentoCapacitacion: simData.idIntentoCapacitacion,
        idCapacitacion: simData.idCapacitacion,
        idProgramaCapacitacion: simData.idProgramaCapacitacion,
        duracionSegundos: Math.min(elapsedSeconds, totalLimitSeconds),
        erroresCriticos: criticalErrors,
        fechaFin: new Date().toISOString().replace(/\.\d{3}Z$/, ""),
        estadoFinalizacion: status,
        metricas: metricas
      };

      let result;
      if (isOfflineMode) {
        // Test CA6: Offline batch sync
        const results = await SimulacionEjecucionService.sincronizarOffline([submitDTO]);
        result = results[0];
      } else {
        result = await SimulacionEjecucionService.finalizarIntento(submitDTO);
      }

      // Navigate to results view
      const targetPcId = simData.idProgramaCapacitacion || idProgramaCapacitacion || "";
      const targetProgId = idPrograma || simData.idPrograma || "";
      navigate(`/employee/simulations/results/${simData.idIntentoCapacitacion}?programaCapacitacionId=${targetPcId}&programaId=${targetProgId}`, {
        state: { resultado: result, programaId: targetProgId, isTimeout }
      });
    } catch (err: any) {
      console.error("Error al finalizar simulación:", err);
      setToastMessage(err?.message || "Ocurrió un error al enviar los resultados de la simulación.");
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div className="min-h-screen flex flex-col items-center justify-center bg-slate-950 text-white p-6">
        <Loader variant="container" />
        <p className="mt-4 text-sm font-medium text-slate-400">Iniciando entorno VR SafeMining...</p>
      </div>
    );
  }

  if (errorMessage || !simData) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-slate-950 p-4">
        <div className="max-w-md w-full bg-slate-900 border border-slate-800 rounded-2xl shadow-xl p-6 text-center text-white">
          <div className="w-12 h-12 rounded-full bg-red-500/10 text-red-400 flex items-center justify-center mx-auto mb-4 border border-red-500/20">
            <AlertTriangle size={24} />
          </div>
          <h2 className="text-lg font-bold text-white mb-2">No es posible iniciar la simulación</h2>
          <p className="text-sm text-slate-400 mb-6">
            {errorMessage || "Esta simulación no se encuentra disponible actualmente."}
          </p>
          <button
            onClick={() => navigate(idPrograma ? `/employee/programs/${idPrograma}` : "/employee")}
            className="w-full py-2.5 px-4 rounded-xl text-sm font-semibold text-white transition-all shadow-md active:scale-95"
            style={{ backgroundColor: colors.primary }}
          >
            Volver al Programa
          </button>
        </div>
      </div>
    );
  }

  const objetivos = simData.objetivos || [];

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col font-sans">
      {toastMessage && (
        <Toast
          message={toastMessage}
          type="success"
          onClose={() => setToastMessage(null)}
        />
      )}

      {/* Top Bar / VR HUD */}
      <header className="bg-slate-900/90 backdrop-blur-md border-b border-slate-800 px-6 py-3.5 flex flex-wrap items-center justify-between gap-4 sticky top-0 z-40">
        <div className="flex items-center gap-3">
          <div className="w-9 h-9 rounded-xl bg-teal-500/20 border border-teal-500/30 flex items-center justify-center text-teal-400">
            <Play size={18} fill="currentColor" />
          </div>
          <div>
            <div className="flex items-center gap-2">
              <span className="text-xs font-bold uppercase tracking-wider px-2 py-0.5 rounded-full bg-teal-500/10 text-teal-400 border border-teal-500/20">
                Simulador VR • HU-070
              </span>
              <span className="text-xs text-slate-400">
                Intento {simData.nroDeIntento} de {simData.maxIntentos}
              </span>
            </div>
            <h1 className="text-base font-bold text-white leading-tight">
              {simData.nombreCapacitacion}
            </h1>
          </div>
        </div>

        {/* Live Metrics & Timer HUD */}
        <div className="flex items-center gap-4">
          <div
            className={`flex items-center gap-2.5 px-4 py-1.5 rounded-xl border transition-all ${
              isTimeOver
                ? "bg-red-500/20 border-red-500/50 text-red-300 font-bold"
                : isTimeCritical
                ? "bg-red-500/20 border-red-500/40 text-red-300 animate-pulse font-bold"
                : isTimeWarning
                ? "bg-amber-500/20 border-amber-500/40 text-amber-300 font-semibold"
                : "bg-slate-950/70 border-slate-800 text-teal-300"
            }`}
            title={`Límite de tiempo: ${limitMinutes} minutos`}
          >
            <Clock size={16} className={isTimeCritical || isTimeOver ? "text-red-400 animate-spin" : "text-teal-400"} />
            <div className="flex flex-col text-right">
              <span className="text-[10px] uppercase font-bold tracking-wider text-slate-400 leading-none">
                {isTimeOver ? "Tiempo Agotado" : "Tiempo Restante"}
              </span>
              <span className="text-sm font-mono font-bold leading-tight">
                {formatTimer(remainingSeconds)}
              </span>
            </div>
          </div>

          <button
            type="button"
            disabled={submitting || isTimeOver}
            onClick={() => setIsOfflineMode(!isOfflineMode)}
            className={`flex items-center gap-2 px-3 py-1.5 rounded-xl text-xs font-semibold border transition-all ${
              isOfflineMode
                ? "bg-amber-500/20 border-amber-500/40 text-amber-300"
                : "bg-slate-800/60 border-slate-700 text-slate-300 hover:bg-slate-800"
            } disabled:opacity-50`}
            title="Simular pérdida de conexión para probar sincronización offline (CA6)"
          >
            {isOfflineMode ? <WifiOff size={14} /> : <Wifi size={14} className="text-emerald-400" />}
            {isOfflineMode ? "Modo Offline (CA6 Activo)" : "En Línea (Unity Sync)"}
          </button>
        </div>
      </header>

      {/* Time expired modal overlay */}
      {isTimeUpModalOpen && (
        <div className="fixed inset-0 bg-slate-950/85 backdrop-blur-md z-50 flex items-center justify-center p-4">
          <div className="bg-slate-900 border border-amber-500/40 rounded-2xl p-6 max-w-md w-full shadow-2xl text-center space-y-4 animate-in fade-in zoom-in-95 duration-200">
            <div className="w-14 h-14 rounded-full bg-amber-500/20 text-amber-400 flex items-center justify-center mx-auto border border-amber-500/30 animate-pulse">
              <Clock size={28} />
            </div>
            <h3 className="text-xl font-bold text-white">¡Tiempo Límite Cumplido!</h3>
            <p className="text-sm text-slate-300">
              Se ha agotado el tiempo estipulado para esta simulación (<strong>{limitMinutes} min</strong>).
            </p>
            <p className="text-xs text-slate-400">
              La sesión se ha cerrado automáticamente para evitar modificaciones. Se están procesando y guardando los datos registrados hasta el momento.
            </p>
            <div className="flex items-center justify-center gap-2 text-xs text-teal-400 pt-2 font-semibold">
              <Loader variant="inline" />
              <span>Calculando y guardando resultados...</span>
            </div>
          </div>
        </div>
      )}

      {/* Main Workspace */}
      <main className="flex-1 max-w-7xl w-full mx-auto p-6 grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left 2 Cols: Interactive VR Viewport & Objectives */}
        <div className="lg:col-span-2 space-y-6">
          {/* Virtual Scenario Canvas */}
          <div className="bg-slate-900 border border-slate-800 rounded-2xl overflow-hidden shadow-2xl relative">
            <div className="relative h-64 bg-gradient-to-br from-slate-950 via-slate-900 to-teal-950/40 flex flex-col justify-between p-6 border-b border-slate-800/80">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2 text-xs font-semibold text-teal-400">
                  <Radio size={14} className="animate-ping" /> Transmisión Meta XR / Unity Activa
                </div>
                <div className="flex items-center gap-2 text-xs bg-slate-950/80 px-3 py-1 rounded-full border border-slate-800 text-slate-300">
                  Umbral Mínimo: <strong className="text-teal-400">{simData.umbralAprobacion} pts</strong>
                </div>
              </div>

              <div>
                <span className="text-xs uppercase font-bold tracking-widest text-teal-400/80">Escenario Activo</span>
                <h2 className="text-2xl font-black text-white mt-1">
                  {simData.nombreCapacitacion}
                </h2>
                <p className="text-xs text-slate-400 mt-1 line-clamp-2 max-w-xl">
                  {simData.descripcionCapacitacion || "Módulo práctico de evaluación operativa en entorno de realidad virtual inmersivo."}
                </p>
              </div>

              <div className="flex flex-wrap gap-2 pt-2">
                <span className="text-xs bg-slate-800/80 border border-slate-700 px-2.5 py-1 rounded-lg text-slate-300">
                  Dificultad: {simData.dificultadCapacitacion || "Intermedio"}
                </span>
                <span className={`text-xs border px-2.5 py-1 rounded-lg font-semibold ${
                  isTimeCritical ? "bg-red-500/20 border-red-500/40 text-red-300" : "bg-slate-800/80 border-slate-700 text-slate-300"
                }`}>
                  Límite: {limitMinutes} min
                </span>
                <span className="text-xs bg-slate-800/80 border border-slate-700 px-2.5 py-1 rounded-lg text-slate-300">
                  Versión: v{simData.versionActualCapacitacion || 1}.0
                </span>
              </div>
            </div>

            {/* Quick Presets Bar for Testing */}
            <div className="p-4 bg-slate-900/80 border-b border-slate-800 flex flex-wrap items-center justify-between gap-3">
              <div className="flex items-center gap-2 text-xs font-semibold text-slate-300">
                <Sparkles size={15} className="text-amber-400" />
                <span>Presets de Evaluación Mock (HU-070):</span>
              </div>
              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  disabled={submitting || isTimeOver}
                  onClick={() => applyPreset("perfect")}
                  className="px-2.5 py-1 bg-emerald-500/10 hover:bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 rounded-lg text-xs font-semibold transition-all active:scale-95 disabled:opacity-40"
                >
                  🌟 100% Perfecto
                </button>
                <button
                  type="button"
                  disabled={submitting || isTimeOver}
                  onClick={() => applyPreset("good")}
                  className="px-2.5 py-1 bg-teal-500/10 hover:bg-teal-500/20 text-teal-400 border border-teal-500/30 rounded-lg text-xs font-semibold transition-all active:scale-95 disabled:opacity-40"
                >
                  ⚡ 85% Aprobado
                </button>
                <button
                  type="button"
                  disabled={submitting || isTimeOver}
                  onClick={() => applyPreset("fail")}
                  className="px-2.5 py-1 bg-amber-500/10 hover:bg-amber-500/20 text-amber-400 border border-amber-500/30 rounded-lg text-xs font-semibold transition-all active:scale-95 disabled:opacity-40"
                >
                  ⚠️ 65% Reprobado
                </button>
                <button
                  type="button"
                  disabled={submitting || isTimeOver}
                  onClick={() => applyPreset("critical")}
                  className="px-2.5 py-1 bg-red-500/10 hover:bg-red-500/20 text-red-400 border border-red-500/30 rounded-lg text-xs font-semibold transition-all active:scale-95 disabled:opacity-40"
                >
                  ❌ Fallo Crítico
                </button>
              </div>
            </div>
          </div>

          {/* Objectives Breakdown & Interactive Scoring */}
          <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl space-y-5">
            <div className="flex items-center justify-between border-b border-slate-800 pb-3">
              <div className="flex items-center gap-2">
                <Sliders size={18} className="text-teal-400" />
                <h3 className="font-bold text-white text-base">
                  Objetivos de Evaluación de la Simulación ({objetivos.length})
                </h3>
              </div>
              <span className="text-xs text-slate-400">
                Ponderación Total: 100%
              </span>
            </div>

            <div className={`space-y-4 ${isTimeOver ? "opacity-60 pointer-events-none" : ""}`}>
              {objetivos.map((obj, i) => {
                const threshold = obj.umbralObjetivo ?? 75;
                const currentScore = objectiveScores[obj.idObjetivoCapacitacion] ?? 100;
                const isPassed = currentScore >= threshold;

                return (
                  <div
                    key={obj.idObjetivoCapacitacion || i}
                    className="p-4 rounded-xl border border-slate-800 bg-slate-950/60 space-y-3 transition-colors hover:border-slate-700"
                  >
                    <div className="flex items-start justify-between gap-3">
                      <div className="flex-1">
                        <div className="flex items-center gap-2 mb-1">
                          <span className="text-xs font-bold px-2 py-0.5 rounded bg-slate-800 text-teal-400 font-mono">
                            {obj.codObjCapacitacion || `OBJ-${i + 1}`}
                          </span>
                          <span className="text-xs font-semibold text-slate-400">
                            Peso: {obj.peso}% • Umbral: {threshold} pts
                          </span>
                          {obj.esObligatorio && (
                            <span className="text-xs font-bold text-amber-400 bg-amber-400/10 px-2 py-0.5 rounded-full">
                              Obligatorio
                            </span>
                          )}
                        </div>
                        <h4 className="text-sm font-semibold text-slate-200">
                          {obj.enunciadoOC}
                        </h4>
                        {obj.descripcionOC && (
                          <p className="text-xs text-slate-400 mt-1 leading-relaxed">
                            {obj.descripcionOC}
                          </p>
                        )}
                      </div>

                      <div className="text-right shrink-0">
                        <div className={`text-base font-bold font-mono ${isPassed ? "text-emerald-400" : "text-amber-400"}`}>
                          {currentScore} pts
                        </div>
                        <span className={`text-[10px] font-semibold uppercase ${isPassed ? "text-emerald-400" : "text-amber-400"}`}>
                          {isPassed ? "Cumplido" : "Bajo Umbral"}
                        </span>
                      </div>
                    </div>

                    {/* Interactive Score Slider for Testing */}
                    <div className="space-y-1 pt-1">
                      <div className="flex justify-between text-[11px] text-slate-500">
                        <span>Ajustar puntuación obtenida en VR:</span>
                        <span className="font-mono text-slate-300 font-semibold">{currentScore}%</span>
                      </div>
                      <input
                        type="range"
                        min="0"
                        max="100"
                        step="5"
                        disabled={submitting || isTimeOver}
                        value={currentScore}
                        onChange={(e) => {
                          const val = Number(e.target.value);
                          setObjectiveScores((prev) => ({ ...prev, [obj.idObjetivoCapacitacion]: val }));
                          setObjectiveCompleted((prev) => ({ ...prev, [obj.idObjetivoCapacitacion]: val >= threshold }));
                        }}
                        className="w-full h-1.5 bg-slate-800 rounded-lg appearance-none cursor-pointer accent-teal-500 disabled:opacity-40"
                      />
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        </div>

        {/* Right Col: Control Panel & Submission */}
        <div className="space-y-6">
          {/* Critical Errors & Penalties Panel */}
          <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl space-y-4">
            <div className="flex items-center gap-2 border-b border-slate-800 pb-3">
              <ShieldCheck size={18} className="text-teal-400" />
              <h3 className="font-bold text-white text-base">Control de Seguridad VR</h3>
            </div>

            <div className="space-y-3">
              <div>
                <label className="text-xs font-semibold text-slate-300 block mb-1.5">
                  Errores Críticos Detectados en VR:
                </label>
                <div className="flex items-center gap-3">
                  <button
                    type="button"
                    disabled={submitting || isTimeOver}
                    onClick={() => setCriticalErrors(Math.max(0, criticalErrors - 1))}
                    className="w-9 h-9 rounded-xl bg-slate-800 hover:bg-slate-700 text-white font-bold flex items-center justify-center transition-colors disabled:opacity-40"
                  >
                    -
                  </button>
                  <span className="flex-1 text-center font-mono font-bold text-lg text-white bg-slate-950 py-1.5 rounded-xl border border-slate-800">
                    {criticalErrors}
                  </span>
                  <button
                    type="button"
                    disabled={submitting || isTimeOver}
                    onClick={() => setCriticalErrors(criticalErrors + 1)}
                    className="w-9 h-9 rounded-xl bg-slate-800 hover:bg-slate-700 text-white font-bold flex items-center justify-center transition-colors disabled:opacity-40"
                  >
                    +
                  </button>
                </div>
                <p className="text-[11px] text-slate-500 mt-1">
                  Cada error crítico descuenta 15 puntos sobre la calificación final (RN01).
                </p>
              </div>

              {isOfflineMode && (
                <div className="p-3 rounded-xl bg-amber-500/10 border border-amber-500/20 text-amber-300 text-xs leading-relaxed flex items-start gap-2">
                  <WifiOff size={16} className="shrink-0 mt-0.5" />
                  <span>
                    <strong>Modo Offline Simulado:</strong> Los resultados se empaquetarán localmente y se sincronizarán mediante el endpoint batch de recuperación (CA6).
                  </span>
                </div>
              )}
            </div>
          </div>

          {/* Action Card */}
          <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl space-y-4">
            <h3 className="font-bold text-white text-base border-b border-slate-800 pb-3">
              Finalizar Sesión
            </h3>

            <p className="text-xs text-slate-400 leading-relaxed">
              Al presionar <strong>Finalizar Simulación</strong>, el sistema computará la nota ponderada con las métricas de evaluación registradas, comparará contra el umbral mínimo y actualizará tu progreso general en el programa.
            </p>

            <div className="space-y-2.5 pt-2">
              <button
                type="button"
                disabled={submitting || isTimeOver}
                onClick={() => handleFinishSimulation("COMPLETADA")}
                className="w-full flex items-center justify-center gap-2 py-3 px-4 rounded-xl text-sm font-bold text-white transition-all shadow-lg active:scale-95 disabled:opacity-50"
                style={{ backgroundColor: colors.success }}
              >
                <Send size={16} />
                {submitting ? "Enviando resultados..." : "Finalizar Simulación y Enviar"}
              </button>

              <button
                type="button"
                disabled={submitting || isTimeOver}
                onClick={() => handleFinishSimulation("ABANDONADA")}
                className="w-full flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl text-xs font-semibold text-slate-400 hover:text-red-400 hover:bg-red-500/10 border border-slate-800 hover:border-red-500/30 transition-all active:scale-95 disabled:opacity-50"
              >
                <XCircle size={14} /> Abandonar Simulación (CA7)
              </button>
            </div>
          </div>
        </div>
      </main>
    </div>
  );
}
