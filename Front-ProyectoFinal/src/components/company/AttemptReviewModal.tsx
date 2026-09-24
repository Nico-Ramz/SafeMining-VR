import React, { useEffect, useState } from "react";
import { X, CheckCircle2, AlertTriangle, RotateCw } from "lucide-react";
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
  const [examenData, setExamenData] = useState<ExamenResultadoResponseDTO | null>(null);
  const [simData, setSimData] = useState<SimulacionResultadoResponseDTO | null>(null);

  const isExam = item.tipo?.toLowerCase() === "exam";

  useEffect(() => {
    if (!isOpen) return;

    let isMounted = true;
    const fetchReviewData = async () => {
      setLoading(true);
      setError(null);
      setExamenData(null);
      setSimData(null);

      try {
        if (!item.itemId) {
          setError("Identificador de evaluación no disponible.");
          setLoading(false);
          return;
        }

        if (isExam) {
          const res = await ProgramaService.getRevisionMejorIntentoExamen(idPrograma, idEmpleado, item.itemId);
          if (isMounted) setExamenData(res);
        } else {
          const res = await ProgramaService.getRevisionMejorIntentoSimulacion(idPrograma, idEmpleado, item.itemId);
          if (isMounted) setSimData(res);
        }
      } catch (err: any) {
        console.error("Error al cargar revisión del mejor intento:", err);
        if (isMounted) {
          setError(
            err.response?.data?.message ||
              err.message ||
              "No se pudieron cargar los detalles del mejor intento para esta evaluación."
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
                Revisión Pedagógica de Intento
              </h2>
            </div>
            <p className="text-xs text-gray-500 mt-0.5">
              Programa: <strong className="text-gray-800">{programTitle}</strong> · Participante: <strong className="text-gray-800">{nombreEmpleado}</strong> · {item.nombreItem}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="p-1.5 rounded-lg text-gray-400 hover:text-gray-700 hover:bg-gray-100 transition-colors"
          >
            <X size={18} />
          </button>
        </div>

        {/* Modal Content */}
        <div className="p-6 overflow-y-auto space-y-6 flex-1 bg-slate-50/30">
          {loading && (
            <div className="py-16 text-center space-y-3">
              <RotateCw size={28} className="animate-spin text-blue-900 mx-auto" />
              <p className="text-sm font-medium text-gray-600">
                Cargando el desglose y respuestas del mejor intento...
              </p>
            </div>
          )}

          {!loading && error && (
            <div className="p-4 rounded-xl border border-red-200 bg-red-50 text-red-700 text-sm space-y-1">
              <div className="flex items-center gap-2 font-semibold">
                <AlertTriangle size={16} />
                <span>No se pudo obtener el intento</span>
              </div>
              <p className="text-xs text-red-600">{error}</p>
            </div>
          )}

          {/* VISTA PARA EXÁMENES TEÓRICOS */}
          {!loading && !error && isExam && examenData && (
            <>
              {/* Tarjeta 1: Resumen del Intento */}
              <div className="bg-white rounded-2xl border p-5 shadow-xs" style={{ borderColor: colors.border }}>
                <div className="flex items-center justify-between pb-3 mb-4 border-b border-gray-100">
                  <div className="flex items-center gap-2.5">
                    <div
                      className={`w-10 h-10 rounded-xl flex items-center justify-center ${
                        examenData.aprobado ? "bg-emerald-100 text-emerald-600" : "bg-red-100 text-red-600"
                      }`}
                    >
                      {examenData.aprobado ? <CheckCircle2 size={22} /> : <AlertTriangle size={22} />}
                    </div>
                    <div>
                      <h3 className="text-sm font-bold" style={{ color: colors.textPrimary }}>
                        {examenData.aprobado ? "Evaluación Aprobada" : "Evaluación No Aprobada"}
                      </h3>
                      <p className="text-xs text-gray-500">
                        Mejor intento registrado · Intento #{examenData.numeroIntento} de {examenData.maxIntentos}
                      </p>
                    </div>
                  </div>
                  <span
                    className={`text-xs font-bold px-3 py-1 rounded-full border ${
                      examenData.aprobado
                        ? "bg-emerald-50 text-emerald-700 border-emerald-200"
                        : "bg-red-50 text-red-700 border-red-200"
                    }`}
                  >
                    {examenData.aprobado ? "APROBADO" : "DESAPROBADO"}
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
                      style={{ color: examenData.aprobado ? colors.success : colors.error }}
                    >
                      {examenData.puntajeObtenido}%
                    </span>
                  </div>

                  <div className="p-3 rounded-xl border bg-slate-50/50" style={{ borderColor: colors.border }}>
                    <span className="text-[10px] block uppercase font-medium text-gray-500">
                      Nota Mínima
                    </span>
                    <span className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                      {examenData.notaMinima}%
                    </span>
                  </div>

                  <div className="p-3 rounded-xl border bg-slate-50/50" style={{ borderColor: colors.border }}>
                    <span className="text-[10px] block uppercase font-medium text-gray-500">
                      Aciertos
                    </span>
                    <span className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                      {examenData.preguntasAcertadas ?? 0} de {examenData.preguntasTotales ?? (examenData.desglose?.length || 0)}
                    </span>
                  </div>

                  <div className="p-3 rounded-xl border bg-slate-50/50" style={{ borderColor: colors.border }}>
                    <span className="text-[10px] block uppercase font-medium text-gray-500">
                      Intento Evaluado
                    </span>
                    <span className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                      #{examenData.numeroIntento} / {examenData.maxIntentos}
                    </span>
                  </div>
                </div>
              </div>

              {/* Tarjeta 2: Desglose de Preguntas y Respuestas */}
              <div className="bg-white rounded-2xl border p-5 shadow-xs" style={{ borderColor: colors.border }}>
                <div className="flex items-center justify-between mb-4 pb-2 border-b border-gray-100">
                  <div>
                    <h3 className="text-sm font-bold" style={{ color: colors.textPrimary }}>
                      Desglose de Preguntas y Respuestas
                    </h3>
                    <p className="text-xs text-gray-500">
                      Análisis detallado de las elecciones del alumno y respuestas correctas
                    </p>
                  </div>
                  <span className="text-xs font-semibold px-2.5 py-1 rounded-lg bg-blue-50 text-blue-900 border border-blue-200">
                    {examenData.preguntasAcertadas ?? 0} / {examenData.desglose?.length || 0} acertadas
                  </span>
                </div>

                {(!examenData.desglose || examenData.desglose.length === 0) ? (
                  <p className="text-sm text-gray-500 text-center py-6">
                    No se registran preguntas o respuestas en el detalle de este intento.
                  </p>
                ) : (
                  <div className="space-y-4">
                    {examenData.desglose.map((q, idx) => (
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

                          {/* Respuesta Correcta (si se equivocó o para certificar) */}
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
          {!loading && !error && !isExam && simData && (
            <>
              {/* Tarjeta 1: Resumen de Simulación */}
              <div className="bg-white rounded-2xl border p-5 shadow-xs" style={{ borderColor: colors.border }}>
                <div className="flex items-center justify-between pb-3 mb-4 border-b border-gray-100">
                  <div className="flex items-center gap-2.5">
                    <div
                      className={`w-10 h-10 rounded-xl flex items-center justify-center ${
                        simData.aprobado ? "bg-emerald-100 text-emerald-600" : "bg-red-100 text-red-600"
                      }`}
                    >
                      {simData.aprobado ? <CheckCircle2 size={22} /> : <AlertTriangle size={22} />}
                    </div>
                    <div>
                      <h3 className="text-sm font-bold" style={{ color: colors.textPrimary }}>
                        {simData.aprobado ? "Simulación VR Aprobada" : "Simulación VR No Aprobada"}
                      </h3>
                      <p className="text-xs text-gray-500">
                        Mejor intento registrado · Intento #{simData.nroDeIntento} de {simData.maxIntentos}
                      </p>
                    </div>
                  </div>
                  <span
                    className={`text-xs font-bold px-3 py-1 rounded-full border ${
                      simData.aprobado
                        ? "bg-emerald-50 text-emerald-700 border-emerald-200"
                        : "bg-red-50 text-red-700 border-red-200"
                    }`}
                  >
                    {simData.estado || (simData.aprobado ? "APROBADO" : "REPROBADO")}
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
                      style={{ color: simData.aprobado ? colors.success : colors.error }}
                    >
                      {simData.puntajeObtenido}%
                    </span>
                  </div>

                  <div className="p-3 rounded-xl border bg-slate-50/50" style={{ borderColor: colors.border }}>
                    <span className="text-[10px] block uppercase font-medium text-gray-500">
                      Umbral Requerido
                    </span>
                    <span className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                      {simData.umbralAprobacion}%
                    </span>
                  </div>

                  <div className="p-3 rounded-xl border bg-slate-50/50" style={{ borderColor: colors.border }}>
                    <span className="text-[10px] block uppercase font-medium text-gray-500">
                      Duración
                    </span>
                    <span className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                      {simData.duracionSegundos
                        ? `${Math.floor(simData.duracionSegundos / 60)}m ${simData.duracionSegundos % 60}s`
                        : "N/D"}
                    </span>
                  </div>

                  <div className="p-3 rounded-xl border bg-slate-50/50" style={{ borderColor: colors.border }}>
                    <span className="text-[10px] block uppercase font-medium text-gray-500">
                      Errores Críticos
                    </span>
                    <span
                      className="text-lg font-bold"
                      style={{ color: (simData.erroresCriticos || 0) > 0 ? colors.error : colors.success }}
                    >
                      {simData.erroresCriticos ?? 0}
                    </span>
                  </div>
                </div>
              </div>

              {/* Tarjeta 2: Desglose de Objetivos y Procedimientos */}
              <div className="bg-white rounded-2xl border p-5 shadow-xs" style={{ borderColor: colors.border }}>
                <div className="flex items-center justify-between mb-4 pb-2 border-b border-gray-100">
                  <div>
                    <h3 className="text-sm font-bold" style={{ color: colors.textPrimary }}>
                      Desglose de Objetivos y Protocolos
                    </h3>
                    <p className="text-xs text-gray-500">
                      Evaluación individual por cada objetivo de la simulación
                    </p>
                  </div>
                  <span className="text-xs font-semibold px-2.5 py-1 rounded-lg bg-blue-50 text-blue-900 border border-blue-200">
                    {simData.desgloseObjetivos?.filter((o) => o.aprobado).length || 0} /{" "}
                    {simData.desgloseObjetivos?.length || 0} objetivos cumplidos
                  </span>
                </div>

                {(!simData.desgloseObjetivos || simData.desgloseObjetivos.length === 0) ? (
                  <p className="text-sm text-gray-500 text-center py-6">
                    No se registran objetivos evaluados en este intento.
                  </p>
                ) : (
                  <div className="space-y-3">
                    {simData.desgloseObjetivos.map((obj, idx) => (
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
            className="px-4 py-2 rounded-xl text-xs font-semibold bg-gray-200 text-gray-800 hover:bg-gray-300 transition-colors"
          >
            Cerrar
          </button>
        </div>
      </div>
    </div>
  );
};
