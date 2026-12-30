import React, { useEffect, useState } from "react";
import { X, CheckCircle2, AlertTriangle, RotateCw, History, Award } from "lucide-react";
import { ProgramaService } from "../../services/ProgramaService";
import type { ExamenResultadoResponseDTO } from "../../types/examenRendicion.types";
import type { SimulacionResultadoResponseDTO } from "../../services/SimulacionEjecucionService";

interface AttemptReviewModalProps {
  isOpen: boolean;
  onClose: () => void;
  idPrograma: number | string;
  programTitle: string;
  idEmpleado: number;
  nombreEmpleado: string;
  item: {
    itemId?: number;
    nombreItem: string;
    tipo?: string;
    resultado?: string;
    mejorNota?: number | null;
    intentosUtilizados?: number;
    intentosMaximos?: number;
  };
}

const colors = {
  primary: "#1E3A8A",
  secondary: "#F97316",
  success: "#10B981",
  error: "#EF4444",
  border: "#E2E8F0",
  bg: "#F8FAFC",
  textPrimary: "#0F172A",
  textSecondary: "#64748B",
};

export const AttemptReviewModal: React.FC<AttemptReviewModalProps> = ({
  isOpen,
  onClose,
  idPrograma,
  programTitle,
  idEmpleado,
  nombreEmpleado,
  item,
}) => {
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [examenAttempts, setExamenAttempts] = useState<ExamenResultadoResponseDTO[]>([]);
  const [simAttempts, setSimAttempts] = useState<SimulacionResultadoResponseDTO[]>([]);
  const [selectedAttemptIndex, setSelectedAttemptIndex] = useState<number>(0);

  const isExam = item.tipo?.toLowerCase() === "exam";

  useEffect(() => {
    if (!isOpen) return;

    let isMounted = true;
    const fetchReviewData = async () => {
      setLoading(true);
      setError(null);
      setExamenAttempts([]);
      setSimAttempts([]);
      setSelectedAttemptIndex(0);

      try {
        if (!item.itemId) {
          setError("Identificador de evaluación no disponible.");
          setLoading(false);
          return;
        }

        if (isExam) {
          try {
            const list = await ProgramaService.getRevisionIntentosExamen(idPrograma, idEmpleado, item.itemId);
            if (isMounted) {
              const attempts = Array.isArray(list) ? list : [list];
              setExamenAttempts(attempts);
              // Seleccionar por defecto el de mejor puntaje
              let bestIdx = 0;
              let maxScore = -1;
              attempts.forEach((att, idx) => {
                const score = att.puntajeObtenido ?? 0;
                if (score > maxScore) {
                  maxScore = score;
                  bestIdx = idx;
                }
              });
              setSelectedAttemptIndex(bestIdx);
            }
          } catch (err: any) {
            // Fallback a mejor-intento si el listado falla
            const single = await ProgramaService.getRevisionMejorIntentoExamen(idPrograma, idEmpleado, item.itemId);
            if (isMounted) {
              setExamenAttempts([single]);
              setSelectedAttemptIndex(0);
            }
          }
        } else {
          try {
            const list = await ProgramaService.getRevisionIntentosSimulacion(idPrograma, idEmpleado, item.itemId);
            if (isMounted) {
              const attempts = Array.isArray(list) ? list : [list];
              setSimAttempts(attempts);
              let bestIdx = 0;
              let maxScore = -1;
              attempts.forEach((att, idx) => {
                const score = att.puntajeObtenido ?? 0;
                if (score > maxScore) {
                  maxScore = score;
                  bestIdx = idx;
                }
              });
              setSelectedAttemptIndex(bestIdx);
            }
          } catch (err: any) {
            const single = await ProgramaService.getRevisionMejorIntentoSimulacion(idPrograma, idEmpleado, item.itemId);
            if (isMounted) {
              setSimAttempts([single]);
              setSelectedAttemptIndex(0);
            }
          }
        }
      } catch (err: any) {
        console.error("Error al cargar revisión de intentos:", err);
        if (isMounted) {
          setError(
            err.response?.data?.message ||
              err.message ||
              "No se pudieron cargar los detalles de los intentos para esta evaluación."
          );
        }
      } finally {
        if (isMounted) setLoading(false);
      }
    };

    fetchReviewData();

    return () => {
      isMounted = false;
    };
  }, [isOpen, idPrograma, idEmpleado, item.itemId, isExam]);

  if (!isOpen) return null;

  const currentExamenData: ExamenResultadoResponseDTO | null =
    examenAttempts.length > 0 && selectedAttemptIndex < examenAttempts.length
      ? examenAttempts[selectedAttemptIndex]
      : null;

  const currentSimData: SimulacionResultadoResponseDTO | null =
    simAttempts.length > 0 && selectedAttemptIndex < simAttempts.length
      ? simAttempts[selectedAttemptIndex]
      : null;

  const totalAttemptsCount = isExam ? examenAttempts.length : simAttempts.length;

  // Encontrar el índice del mejor intento para mostrar el badge descriptivo en las tabs
  let bestAttemptIndex = 0;
  let highestScore = -1;
  if (isExam) {
    examenAttempts.forEach((att, idx) => {
      const score = att.puntajeObtenido ?? 0;
      if (score > highestScore) {
        highestScore = score;
        bestAttemptIndex = idx;
      }
    });
  } else {
    simAttempts.forEach((att, idx) => {
      const score = att.puntajeObtenido ?? 0;
      if (score > highestScore) {
        highestScore = score;
        bestAttemptIndex = idx;
      }
    });
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-xs animate-fade-in">
      <div
        className="bg-white rounded-2xl border shadow-2xl max-w-3xl w-full max-h-[90vh] flex flex-col overflow-hidden animate-scale-up"
        style={{ borderColor: colors.border }}
      >
        {/* Modal Header */}
        <div className="px-6 py-4 border-b flex items-center justify-between bg-slate-50/80" style={{ borderColor: colors.border }}>
          <div>
            <div className="flex items-center gap-2">
              <span
                className={`text-[10px] font-bold uppercase tracking-wider px-2 py-0.5 rounded-full ${
                  isExam
                    ? "bg-orange-100 text-orange-800 border border-orange-200"
                    : "bg-blue-100 text-blue-800 border border-blue-200"
                }`}
              >
                {isExam ? "Examen Teórico" : "Simulación VR"}
              </span>
              <h2 className="text-base font-bold" style={{ color: colors.textPrimary }}>
                Historial y Revisión de Intentos
              </h2>
            </div>
            <p className="text-xs text-gray-500 mt-0.5">
              Programa: <strong className="text-gray-800">{programTitle}</strong> · Participante: <strong className="text-gray-800">{nombreEmpleado}</strong> · {item.nombreItem}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="p-1.5 rounded-lg text-gray-400 hover:text-gray-700 hover:bg-gray-100 transition-colors cursor-pointer"
          >
            <X size={18} />
          </button>
        </div>

        {/* PESTAÑAS (TABS) DE INTENTOS */}
        {!loading && !error && totalAttemptsCount > 0 && (
          <div className="px-6 pt-3 pb-2 border-b bg-white flex items-center gap-2 overflow-x-auto scrollbar-thin" style={{ borderColor: colors.border }}>
            <div className="flex items-center gap-1.5 text-xs text-gray-500 font-semibold mr-2 shrink-0">
              <History size={14} className="text-blue-900" />
              <span>Intentos ({totalAttemptsCount}):</span>
            </div>
            <div className="flex items-center gap-2">
              {isExam
                ? examenAttempts.map((att, idx) => {
                    const isSelected = idx === selectedAttemptIndex;
                    const isBest = idx === bestAttemptIndex && totalAttemptsCount > 1;
                    return (
                      <button
                        key={idx}
                        type="button"
                        onClick={() => setSelectedAttemptIndex(idx)}
                        className={`flex items-center gap-2 px-3.5 py-1.5 rounded-xl text-xs font-semibold transition-all border shrink-0 cursor-pointer ${
                          isSelected
                            ? "bg-blue-900 text-white border-blue-900 shadow-sm"
                            : "bg-gray-50 hover:bg-gray-100 text-gray-700 border-gray-200"
                        }`}
                      >
                        <span
                          className={`w-2 h-2 rounded-full shrink-0 ${
                            att.aprobado ? "bg-emerald-400" : "bg-red-400"
                          }`}
                        />
                        <span>Intento #{att.numeroIntento ?? idx + 1}</span>
                        <span
                          className={`text-[11px] px-1.5 py-0.2 rounded font-bold ${
                            isSelected
                              ? "bg-blue-800 text-blue-100"
                              : "bg-gray-200 text-gray-700"
                          }`}
                        >
                          {att.puntajeObtenido}%
                        </span>
                        {isBest && (
                          <span
                            className={`flex items-center gap-0.5 text-[10px] font-bold px-1.5 py-0.2 rounded-full ${
                              isSelected
                                ? "bg-amber-400 text-amber-950"
                                : "bg-amber-100 text-amber-800 border border-amber-200"
                            }`}
                            title="Nota más alta obtenida"
                          >
                            <Award size={10} />
                            Mejor
                          </span>
                        )}
                      </button>
                    );
                  })
                : simAttempts.map((att, idx) => {
                    const isSelected = idx === selectedAttemptIndex;
                    const isBest = idx === bestAttemptIndex && totalAttemptsCount > 1;
                    return (
                      <button
                        key={idx}
                        type="button"
                        onClick={() => setSelectedAttemptIndex(idx)}
                        className={`flex items-center gap-2 px-3.5 py-1.5 rounded-xl text-xs font-semibold transition-all border shrink-0 cursor-pointer ${
                          isSelected
                            ? "bg-blue-900 text-white border-blue-900 shadow-sm"
                            : "bg-gray-50 hover:bg-gray-100 text-gray-700 border-gray-200"
                        }`}
                      >
                        <span
                          className={`w-2 h-2 rounded-full shrink-0 ${
                            att.aprobado ? "bg-emerald-400" : "bg-red-400"
                          }`}
                        />
                        <span>Intento #{att.nroDeIntento ?? idx + 1}</span>
                        <span
                          className={`text-[11px] px-1.5 py-0.2 rounded font-bold ${
                            isSelected
                              ? "bg-blue-800 text-blue-100"
                              : "bg-gray-200 text-gray-700"
                          }`}
                        >
                          {att.puntajeObtenido}%
                        </span>
                        {isBest && (
                          <span
                            className={`flex items-center gap-0.5 text-[10px] font-bold px-1.5 py-0.2 rounded-full ${
                              isSelected
                                ? "bg-amber-400 text-amber-950"
                                : "bg-amber-100 text-amber-800 border border-amber-200"
                            }`}
                            title="Nota más alta obtenida"
                          >
                            <Award size={10} />
                            Mejor
                          </span>
                        )}
                      </button>
                    );
                  })}
            </div>
          </div>
        )}

        {/* Modal Content */}
        <div className="p-6 overflow-y-auto space-y-6 flex-1 bg-slate-50/30">
          {loading && (
            <div className="py-16 text-center space-y-3">
              <RotateCw size={28} className="animate-spin text-blue-900 mx-auto" />
              <p className="text-sm font-medium text-gray-600">
                Cargando historial de intentos y desglose pedagógico...
              </p>
            </div>
          )}

          {!loading && error && (
            <div className="p-4 rounded-xl border border-red-200 bg-red-50 text-red-700 text-sm space-y-1">
              <div className="flex items-center gap-2 font-semibold">
                <AlertTriangle size={16} />
                <span>No se pudieron obtener los intentos</span>
              </div>
              <p className="text-xs text-red-600">{error}</p>
            </div>
          )}

          {!loading && !error && totalAttemptsCount === 0 && (
            <div className="py-12 text-center text-gray-500 space-y-2">
              <History size={32} className="mx-auto text-gray-400" />
              <p className="text-sm font-medium">No se registraron intentos para esta evaluación.</p>
            </div>
          )}

          {/* VISTA PARA EXÁMENES TEÓRICOS */}
          {!loading && !error && isExam && currentExamenData && (
            <>
              {/* Tarjeta 1: Resumen del Intento Seleccionado */}
              <div className="bg-white rounded-2xl border p-5 shadow-xs" style={{ borderColor: colors.border }}>
                <div className="flex items-center justify-between pb-3 mb-4 border-b border-gray-100">
                  <div className="flex items-center gap-2.5">
                    <div
                      className={`w-10 h-10 rounded-xl flex items-center justify-center ${
                        currentExamenData.aprobado ? "bg-emerald-100 text-emerald-600" : "bg-red-100 text-red-600"
                      }`}
                    >
                      {currentExamenData.aprobado ? <CheckCircle2 size={22} /> : <AlertTriangle size={22} />}
                    </div>
                    <div>
                      <h3 className="text-sm font-bold" style={{ color: colors.textPrimary }}>
                        {currentExamenData.aprobado ? "Evaluación Aprobada" : "Evaluación No Aprobada"}
                      </h3>
                      <p className="text-xs text-gray-500">
                        Intento #{currentExamenData.numeroIntento} de {currentExamenData.maxIntentos}
                        {selectedAttemptIndex === bestAttemptIndex && totalAttemptsCount > 1 && (
                          <span className="ml-2 font-semibold text-amber-700 bg-amber-50 border border-amber-200 px-1.5 py-0.5 rounded text-[10px]">
                            Mejor calificación
                          </span>
                        )}
                      </p>
                    </div>
                  </div>
                  <span
                    className={`text-xs font-bold px-3 py-1 rounded-full border ${
                      currentExamenData.aprobado
                        ? "bg-emerald-50 text-emerald-700 border-emerald-200"
                        : "bg-red-50 text-red-700 border-red-200"
                    }`}
                  >
                    {currentExamenData.aprobado ? "APROBADO" : "DESAPROBADO"}
                  </span>
                </div>

                {/* Grid de 4 Métricas Clave */}
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-center">
                  <div className="p-3 rounded-xl border bg-slate-50/50" style={{ borderColor: colors.border }}>
                    <span className="text-[10px] block uppercase font-medium text-gray-500">
                      Calificación
                    </span>
                    <span
                      className="text-lg font-bold"
                      style={{ color: currentExamenData.aprobado ? colors.success : colors.error }}
                    >
                      {currentExamenData.puntajeObtenido}%
                    </span>
                  </div>

                  <div className="p-3 rounded-xl border bg-slate-50/50" style={{ borderColor: colors.border }}>
                    <span className="text-[10px] block uppercase font-medium text-gray-500">
                      Nota Mínima
                    </span>
                    <span className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                      {currentExamenData.notaMinima}%
                    </span>
                  </div>

                  <div className="p-3 rounded-xl border bg-slate-50/50" style={{ borderColor: colors.border }}>
                    <span className="text-[10px] block uppercase font-medium text-gray-500">
                      Aciertos
                    </span>
                    <span className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                      {currentExamenData.preguntasAcertadas ?? 0} de {currentExamenData.preguntasTotales ?? (currentExamenData.desglose?.length || 0)}
                    </span>
                  </div>

                  <div className="p-3 rounded-xl border bg-slate-50/50" style={{ borderColor: colors.border }}>
                    <span className="text-[10px] block uppercase font-medium text-gray-500">
                      Intento Evaluado
                    </span>
                    <span className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                      #{currentExamenData.numeroIntento} / {currentExamenData.maxIntentos}
                    </span>
                  </div>
                </div>
              </div>

              {/* Tarjeta 2: Desglose de Preguntas y Respuestas */}
              <div className="bg-white rounded-2xl border p-5 shadow-xs" style={{ borderColor: colors.border }}>
                <div className="flex items-center justify-between mb-4 pb-2 border-b border-gray-100">
                  <div>
                    <h3 className="text-sm font-bold" style={{ color: colors.textPrimary }}>
                      Desglose de Preguntas y Respuestas (Intento #{currentExamenData.numeroIntento})
                    </h3>
                    <p className="text-xs text-gray-500">
                      Análisis detallado de las elecciones del alumno y respuestas correctas en este intento
                    </p>
                  </div>
                  <span className="text-xs font-semibold px-2.5 py-1 rounded-lg bg-blue-50 text-blue-900 border border-blue-200">
                    {currentExamenData.preguntasAcertadas ?? 0} / {currentExamenData.desglose?.length || 0} acertadas
                  </span>
                </div>

                {(!currentExamenData.desglose || currentExamenData.desglose.length === 0) ? (
                  <p className="text-sm text-gray-500 text-center py-6">
                    No se registran preguntas o respuestas en el detalle de este intento.
                  </p>
                ) : (
                  <div className="space-y-4">
                    {currentExamenData.desglose.map((q, idx) => (
                      <div
                        key={q.idPregunta || idx}
                        className={`p-4 rounded-xl border transition-colors ${
                          q.esCorrecta
                            ? "border-emerald-200 bg-emerald-50/20"
                            : "border-red-200 bg-red-50/20"
                        }`}
                      >
                        <div className="flex items-start justify-between gap-3 mb-2.5">
                          <span className="text-xs font-bold" style={{ color: colors.textPrimary }}>
                            {idx + 1}. {q.enunciadoPregunta}
                          </span>
                          <span
                            className={`shrink-0 text-[11px] font-bold px-2 py-0.5 rounded-full border ${
                              q.esCorrecta
                                ? "bg-emerald-100 text-emerald-800 border-emerald-300"
                                : "bg-red-100 text-red-800 border-red-300"
                            }`}
                          >
                            {q.esCorrecta ? "✓ Correcta" : "✗ Incorrecta"}
                          </span>
                        </div>

                        {/* Opciones y respuestas */}
                        <div className="space-y-2 mt-3 text-xs">
                          {/* Opción que seleccionó el alumno */}
                          <div
                            className={`p-2.5 rounded-lg border flex items-start gap-2 ${
                              q.esCorrecta
                                ? "border-emerald-300 bg-emerald-50 text-emerald-900"
                                : "border-red-300 bg-red-50 text-red-900"
                            }`}
                          >
                            <span className="font-semibold shrink-0">Respuesta del alumno:</span>
                            <span className="font-medium">{q.textoOpcionSeleccionada || "(Sin responder)"}</span>
                          </div>

                          {/* Respuesta Correcta */}
                          {!q.esCorrecta && q.textoOpcionCorrecta && (
                            <div className="p-2.5 rounded-lg border border-emerald-300 bg-emerald-50 text-emerald-900 flex items-start gap-2">
                              <span className="font-semibold shrink-0 text-emerald-800">Respuesta correcta:</span>
                              <span className="font-medium text-emerald-800">{q.textoOpcionCorrecta}</span>
                            </div>
                          )}
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </>
          )}

          {/* VISTA PARA SIMULACIONES VR */}
          {!loading && !error && !isExam && currentSimData && (
            <>
              {/* Tarjeta 1: Resumen de Simulación */}
              <div className="bg-white rounded-2xl border p-5 shadow-xs" style={{ borderColor: colors.border }}>
                <div className="flex items-center justify-between pb-3 mb-4 border-b border-gray-100">
                  <div className="flex items-center gap-2.5">
                    <div
                      className={`w-10 h-10 rounded-xl flex items-center justify-center ${
                        currentSimData.aprobado ? "bg-emerald-100 text-emerald-600" : "bg-red-100 text-red-600"
                      }`}
                    >
                      {currentSimData.aprobado ? <CheckCircle2 size={22} /> : <AlertTriangle size={22} />}
                    </div>
                    <div>
                      <h3 className="text-sm font-bold" style={{ color: colors.textPrimary }}>
                        {currentSimData.aprobado ? "Simulación VR Aprobada" : "Simulación VR No Aprobada"}
                      </h3>
                      <p className="text-xs text-gray-500">
                        Intento #{currentSimData.nroDeIntento} de {currentSimData.maxIntentos}
                        {selectedAttemptIndex === bestAttemptIndex && totalAttemptsCount > 1 && (
                          <span className="ml-2 font-semibold text-amber-700 bg-amber-50 border border-amber-200 px-1.5 py-0.5 rounded text-[10px]">
                            Mejor calificación
                          </span>
                        )}
                      </p>
                    </div>
                  </div>
                  <span
                    className={`text-xs font-bold px-3 py-1 rounded-full border ${
                      currentSimData.aprobado
                        ? "bg-emerald-50 text-emerald-700 border-emerald-200"
                        : "bg-red-50 text-red-700 border-red-200"
                    }`}
                  >
                    {currentSimData.estado || (currentSimData.aprobado ? "APROBADO" : "REPROBADO")}
                  </span>
                </div>

                {/* Grid de Métricas */}
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-center">
                  <div className="p-3 rounded-xl border bg-slate-50/50" style={{ borderColor: colors.border }}>
                    <span className="text-[10px] block uppercase font-medium text-gray-500">
                      Puntaje Obtenido
                    </span>
                    <span
                      className="text-lg font-bold"
                      style={{ color: currentSimData.aprobado ? colors.success : colors.error }}
                    >
                      {currentSimData.puntajeObtenido}%
                    </span>
                  </div>

                  <div className="p-3 rounded-xl border bg-slate-50/50" style={{ borderColor: colors.border }}>
                    <span className="text-[10px] block uppercase font-medium text-gray-500">
                      Umbral Requerido
                    </span>
                    <span className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                      {currentSimData.umbralAprobacion}%
                    </span>
                  </div>

                  <div className="p-3 rounded-xl border bg-slate-50/50" style={{ borderColor: colors.border }}>
                    <span className="text-[10px] block uppercase font-medium text-gray-500">
                      Duración
                    </span>
                    <span className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                      {currentSimData.duracionSegundos
                        ? `${Math.floor(currentSimData.duracionSegundos / 60)}m ${currentSimData.duracionSegundos % 60}s`
                        : "N/D"}
                    </span>
                  </div>

                  <div className="p-3 rounded-xl border bg-slate-50/50" style={{ borderColor: colors.border }}>
                    <span className="text-[10px] block uppercase font-medium text-gray-500">
                      Errores Críticos
                    </span>
                    <span
                      className="text-lg font-bold"
                      style={{ color: (currentSimData.erroresCriticos || 0) > 0 ? colors.error : colors.success }}
                    >
                      {currentSimData.erroresCriticos ?? 0}
                    </span>
                  </div>
                </div>
              </div>

              {/* Tarjeta 2: Desglose de Objetivos y Procedimientos */}
              <div className="bg-white rounded-2xl border p-5 shadow-xs" style={{ borderColor: colors.border }}>
                <div className="flex items-center justify-between mb-4 pb-2 border-b border-gray-100">
                  <div>
                    <h3 className="text-sm font-bold" style={{ color: colors.textPrimary }}>
                      Desglose de Objetivos y Protocolos (Intento #{currentSimData.nroDeIntento})
                    </h3>
                    <p className="text-xs text-gray-500">
                      Evaluación individual por cada objetivo de la simulación en este intento
                    </p>
                  </div>
                  <span className="text-xs font-semibold px-2.5 py-1 rounded-lg bg-blue-50 text-blue-900 border border-blue-200">
                    {currentSimData.desgloseObjetivos?.filter((o) => o.aprobado).length || 0} /{" "}
                    {currentSimData.desgloseObjetivos?.length || 0} objetivos cumplidos
                  </span>
                </div>

                {(!currentSimData.desgloseObjetivos || currentSimData.desgloseObjetivos.length === 0) ? (
                  <p className="text-sm text-gray-500 text-center py-6">
                    No se registran objetivos evaluados en este intento.
                  </p>
                ) : (
                  <div className="space-y-3">
                    {currentSimData.desgloseObjetivos.map((obj, idx) => (
                      <div
                        key={idx}
                        className={`p-3.5 rounded-xl border ${
                          obj.aprobado
                            ? "border-emerald-200 bg-emerald-50/15"
                            : "border-red-200 bg-red-50/15"
                        }`}
                      >
                        <div className="flex items-start justify-between gap-3">
                          <div className="space-y-1">
                            <span className="text-xs font-bold" style={{ color: colors.textPrimary }}>
                              {idx + 1}. {obj.enunciadoOC}
                              {obj.esObligatorio && (
                                <span className="ml-2 text-[10px] font-semibold text-amber-700 bg-amber-50 border border-amber-200 px-1.5 py-0.5 rounded">
                                  Obligatorio
                                </span>
                              )}
                            </span>
                            <div className="flex items-center gap-3 text-[11px] text-gray-500">
                              <span>Peso: <strong>{obj.peso}%</strong></span>
                              <span>·</span>
                              <span>Umbral: <strong>{obj.umbralObjetivo}%</strong></span>
                              <span>·</span>
                              <span>Puntaje: <strong style={{ color: obj.aprobado ? colors.success : colors.error }}>{obj.puntaje}%</strong></span>
                            </div>
                            {obj.observaciones && (
                              <p className="text-[11px] text-gray-500 italic mt-1">
                                {obj.observaciones}
                              </p>
                            )}
                          </div>
                          <span
                            className={`shrink-0 text-[10px] font-bold px-2 py-0.5 rounded-full border ${
                              obj.aprobado
                                ? "bg-emerald-100 text-emerald-800 border-emerald-300"
                                : "bg-red-100 text-red-800 border-red-300"
                            }`}
                          >
                            {obj.aprobado ? "Cumplido" : "No Cumplido"}
                          </span>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </>
          )}
        </div>

        {/* Modal Footer */}
        <div className="px-6 py-3 border-t bg-slate-50 flex items-center justify-end" style={{ borderColor: colors.border }}>
          <button
            type="button"
            onClick={onClose}
            className="px-4 py-2 rounded-xl text-xs font-semibold bg-gray-200 text-gray-800 hover:bg-gray-300 transition-colors cursor-pointer"
          >
            Cerrar
          </button>
        </div>
      </div>
    </div>
  );
};
