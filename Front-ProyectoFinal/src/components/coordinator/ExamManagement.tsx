// @ts-nocheck
import { useState, useEffect, useCallback } from "react";
import { useNavigate } from "react-router-dom";
import { Plus, Pencil, Trash2, Eye, Loader2, Copy, Search, X, Power, PowerOff } from "lucide-react";
import { PageHeader, PrimaryBtn, StatusBadge, colors, EmptyState } from "../shared";
import { Dialog, DialogTitle, DialogContent, DialogContentText, DialogActions, Button } from "@mui/material";
import { notify } from "../../shared/utils/notification";
import { ExamenService } from "../../services/ExamenService";
import { PreguntaService } from "../../services/PreguntaService";
import { QuestionDrawer } from "./QuestionDrawer";
import { ExamDetailModal } from "./ExamDetailModal";
import { QuestionDetailModal } from "./QuestionDetailModal";
import { CATEGORIAS_PREGUNTAS_PREDEFINIDAS } from "../../types";
import type { IExamenListItem, IPreguntaListItem } from "../../types";

export function ExamManagement() {
  const navigate = useNavigate();
  const [activeTab, setActiveTab] = useState<"exams" | "questions">("exams");
  
  // Modals / Drawers
  const [showQuestionDrawer, setShowQuestionDrawer] = useState(false);
  const [questionToEdit, setQuestionToEdit] = useState<IPreguntaListItem | undefined>(undefined);
  const [viewOnlyDrawer, setViewOnlyDrawer] = useState(false);
  const [detailExamId, setDetailExamId] = useState<number | null>(null);
  const [detailQuestionId, setDetailQuestionId] = useState<number | null>(null);

  // State for Exams (HU-140)
  const [exams, setExams] = useState<IExamenListItem[]>([]);
  const [loadingExams, setLoadingExams] = useState<boolean>(true);
  const [deleteExamId, setDeleteExamId] = useState<number | null>(null);
  const [deletingExam, setDeletingExam] = useState<boolean>(false);
  const [duplicatingExamId, setDuplicatingExamId] = useState<number | null>(null);
  const [statusTogglingExamId, setStatusTogglingExamId] = useState<number | null>(null);
  const [examSearch, setExamSearch] = useState<string>("");
  const [examCategoryFilter, setExamCategoryFilter] = useState<string>("");

  // State for Question Bank (HU-145, HU-147)
  const [questions, setQuestions] = useState<IPreguntaListItem[]>([]);
  const [loadingQuestions, setLoadingQuestions] = useState<boolean>(true);
  const [deleteQuestionId, setDeleteQuestionId] = useState<number | null>(null);
  const [deletingQuestion, setDeletingQuestion] = useState<boolean>(false);
  const [questionSearch, setQuestionSearch] = useState<string>("");
  const [questionCategoryFilter, setQuestionCategoryFilter] = useState<string>("");

  const loadExams = useCallback(async () => {
    try {
      setLoadingExams(true);
      const data = await ExamenService.getAll();
      setExams(data || []);
    } catch (error: any) {
      console.error("Error al cargar exámenes:", error);
      notify.error(error, "No se pudieron cargar los exámenes teóricos.");
    } finally {
      setLoadingExams(false);
    }
  }, []);

  const loadQuestions = useCallback(async () => {
    try {
      setLoadingQuestions(true);
      const data = await PreguntaService.getAll();
      setQuestions(data || []);
    } catch (error: any) {
      console.error("Error al cargar preguntas:", error);
      notify.error(error, "No se pudieron cargar las preguntas del banco.");
    } finally {
      setLoadingQuestions(false);
    }
  }, []);

  useEffect(() => {
    if (activeTab === "exams") {
      loadExams();
    } else {
      loadQuestions();
    }
  }, [activeTab, loadExams, loadQuestions]);

  const handleCreateQuestion = () => {
    setQuestionToEdit(undefined);
    setViewOnlyDrawer(false);
    setShowQuestionDrawer(true);
  };

  const handleEditQuestion = (q: IPreguntaListItem, viewOnly = false) => {
    setQuestionToEdit(q);
    setViewOnlyDrawer(viewOnly);
    setShowQuestionDrawer(true);
  };

  const handleConfirmDeleteQuestion = async () => {
    if (deleteQuestionId === null) return;
    try {
      setDeletingQuestion(true);
      await PreguntaService.delete(deleteQuestionId);
      setQuestions(prev => prev.filter(q => q.idPregunta !== deleteQuestionId));
      notify.success("Pregunta eliminada del banco de preguntas.");
      setDeleteQuestionId(null);
    } catch (error: any) {
      console.error("Error al eliminar pregunta:", error);
      notify.error(error, "Error al eliminar la pregunta.");
    } finally {
      setDeletingQuestion(false);
    }
  };

  const handleConfirmDeleteExam = async () => {
    if (deleteExamId === null) return;
    try {
      setDeletingExam(true);
      await ExamenService.delete(deleteExamId);
      setExams(prev => prev.filter(e => e.idExamen !== deleteExamId));
      notify.success("Examen eliminado correctamente.");
      setDeleteExamId(null);
    } catch (error: any) {
      console.error("Error al eliminar examen:", error);
      notify.error(error, "Error al eliminar el examen.");
    } finally {
      setDeletingExam(false);
    }
  };

  const handleDuplicateExam = async (id: number) => {
    try {
      setDuplicatingExamId(id);
      await ExamenService.duplicar(id);
      notify.success("Examen duplicado exitosamente en estado borrador.");
      await loadExams();
    } catch (error: any) {
      console.error("Error al duplicar examen:", error);
      notify.error(error, "Error al duplicar el examen.");
    } finally {
      setDuplicatingExamId(null);
    }
  };

  const handleToggleExamStatus = async (exam: IExamenListItem) => {
    try {
      setStatusTogglingExamId(exam.idExamen);
      const isCurrentlyInactive = exam.estado === "inactivo" || exam.activoExamen === false;
      if (isCurrentlyInactive) {
        await ExamenService.activar(exam.idExamen);
        notify.success(`Examen "${exam.nombreExamen}" reactivado exitosamente.`);
      } else {
        await ExamenService.desactivar(exam.idExamen);
        notify.success(`Examen "${exam.nombreExamen}" desactivado. No estará disponible en nuevos programas.`);
      }
      await loadExams();
    } catch (error: any) {
      console.error("Error al cambiar estado del examen:", error);
      notify.error(error, "Error al actualizar el estado del examen.");
    } finally {
      setStatusTogglingExamId(null);
    }
  };

  return (
    <div>
      <PageHeader
        title="Exámenes Teóricos"
        actions={
          activeTab === "exams"
            ? <PrimaryBtn onClick={() => navigate("new")}><Plus size={16} /> Nuevo Examen</PrimaryBtn>
            : <PrimaryBtn onClick={handleCreateQuestion}><Plus size={16} /> Nueva Pregunta</PrimaryBtn>
        }
      />

      <div className="flex gap-1 mb-6 p-1 bg-card rounded-xl border w-fit" style={{ borderColor: colors.border }}>
        {[{ key: "exams", label: "Exámenes" }, { key: "questions", label: "Banco de Preguntas" }].map(tab => (
          <button
            key={tab.key}
            onClick={() => setActiveTab(tab.key as "exams" | "questions")}
            className="px-4 py-2 rounded-lg text-sm font-medium transition-colors"
            style={{ backgroundColor: activeTab === tab.key ? colors.primary : "transparent", color: activeTab === tab.key ? "white" : colors.textSecondary }}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {activeTab === "exams" ? (
        <div className="bg-card rounded-xl border overflow-hidden shadow-sm" style={{ borderColor: colors.border }}>
          {loadingExams ? (
            <div className="flex flex-col items-center justify-center py-16 text-gray-500">
              <Loader2 className="animate-spin mb-3" size={32} style={{ color: colors.primary }} />
              <p className="text-sm">Cargando exámenes teóricos...</p>
            </div>
          ) : exams.length === 0 ? (
            <div className="p-8">
              <EmptyState
                title="No hay exámenes teóricos aún"
                subtitle="Crea tu primer examen teórico seleccionando preguntas del banco de preguntas"
                action={
                  <PrimaryBtn onClick={() => navigate("new")}>
                    <Plus size={16} /> Nuevo Examen
                  </PrimaryBtn>
                }
              />
            </div>
          ) : (
            <div>
              {/* Barra de Búsqueda y Filtro por Categoría para Exámenes */}
              <div className="p-4 border-b flex flex-col sm:flex-row gap-3 items-center justify-between bg-card" style={{ borderColor: colors.border }}>
                <div className="flex flex-1 w-full sm:w-auto items-center gap-2">
                  <div className="relative flex-1 max-w-sm">
                    <Search size={15} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
                    <input
                      type="text"
                      value={examSearch}
                      onChange={e => setExamSearch(e.target.value)}
                      placeholder="Buscar por nombre o categoría..."
                      className="w-full pl-9 pr-7 py-2 rounded-xl border text-sm outline-none bg-background transition-colors"
                      style={{ borderColor: colors.border }}
                    />
                    {examSearch && (
                      <button 
                        onClick={() => setExamSearch("")}
                        className="absolute right-2.5 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                        title="Borrar texto"
                      >
                        <X size={13} />
                      </button>
                    )}
                  </div>

                  <div className="relative">
                    <select
                      value={examCategoryFilter}
                      onChange={e => setExamCategoryFilter(e.target.value)}
                      className="px-3 py-2 rounded-xl border text-xs font-medium outline-none bg-card cursor-pointer"
                      style={{ 
                        borderColor: examCategoryFilter ? colors.primary : colors.border,
                        color: examCategoryFilter ? colors.primary : colors.textSecondary,
                        fontWeight: examCategoryFilter ? 600 : 500
                      }}
                    >
                      <option value="">Todas las categorías</option>
                      {Array.from(new Set([...CATEGORIAS_PREGUNTAS_PREDEFINIDAS, ...exams.map(e => e.categoria).filter(Boolean)])).sort().map(cat => (
                        <option key={cat} value={cat}>{cat}</option>
                      ))}
                    </select>
                  </div>

                  {(examSearch || examCategoryFilter) && (
                    <button
                      onClick={() => {
                        setExamSearch("");
                        setExamCategoryFilter("");
                      }}
                      className="text-xs px-2.5 py-2 rounded-xl border font-medium text-gray-600 hover:bg-muted transition-colors"
                      style={{ borderColor: colors.border }}
                    >
                      Limpiar
                    </button>
                  )}
                </div>

                <div className="text-xs text-gray-500 font-medium shrink-0">
                  {examSearch || examCategoryFilter ? (
                    <span>
                      {exams.filter(e => {
                        const mSearch = !examSearch.trim() || 
                          e.nombreExamen.toLowerCase().includes(examSearch.toLowerCase()) ||
                          (e.descripcionExamen && e.descripcionExamen.toLowerCase().includes(examSearch.toLowerCase())) ||
                          (e.categoria && e.categoria.toLowerCase().includes(examSearch.toLowerCase()));
                        const mCat = !examCategoryFilter ||
                          (e.categoria && e.categoria.toLowerCase() === examCategoryFilter.toLowerCase());
                        return mSearch && mCat;
                      }).length} de {exams.length} exámenes
                    </span>
                  ) : (
                    <span>Total: {exams.length} exámenes</span>
                  )}
                </div>
              </div>

              <table className="w-full text-sm">
                <thead style={{ backgroundColor: colors.bg, borderBottom: `1px solid ${colors.border}` }}>
                  <tr>
                    {["Nombre del Examen", "Categoría", "Preguntas", "Duración", "Usado En", "Estado", "Acciones"].map(h => (
                      <th key={h} className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>{h}</th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {exams.filter(e => {
                    const mSearch = !examSearch.trim() || 
                      e.nombreExamen.toLowerCase().includes(examSearch.toLowerCase()) ||
                      (e.descripcionExamen && e.descripcionExamen.toLowerCase().includes(examSearch.toLowerCase())) ||
                      (e.categoria && e.categoria.toLowerCase().includes(examSearch.toLowerCase()));
                    const mCat = !examCategoryFilter ||
                      (e.categoria && e.categoria.toLowerCase() === examCategoryFilter.toLowerCase());
                    return mSearch && mCat;
                  }).map((e, i, arr) => (
                    <tr 
                      key={e.idExamen} 
                      className="transition-colors hover:bg-muted/40"
                      style={{ borderBottom: i < arr.length - 1 ? `1px solid ${colors.border}` : "none" }}
                    >
                      <td className="px-5 py-3.5 font-medium" style={{ color: colors.textPrimary }}>{e.nombreExamen}</td>
                      <td className="px-5 py-3.5">
                        {e.categoria ? (
                          <button
                            onClick={() => setExamCategoryFilter(e.categoria!)}
                            className="text-xs px-2.5 py-0.5 rounded-full font-medium transition-transform hover:scale-105"
                            style={{
                              backgroundColor: `color-mix(in srgb, ${colors.primary} 10%, transparent)`,
                              color: colors.primary,
                              border: `1px solid color-mix(in srgb, ${colors.primary} 25%, transparent)`
                            }}
                            title={`Filtrar por categoría "${e.categoria}"`}
                          >
                            {e.categoria}
                          </button>
                        ) : (
                          <span className="text-xs text-gray-400 italic">Sin categoría</span>
                        )}
                      </td>
                      <td className="px-5 py-3.5" style={{ color: colors.textSecondary }}>
                        {e.cantidadPreguntas && e.cantidadPreguntas < e.preguntas ? (
                          <span className="cursor-help" title={`Muestreo aleatorio: se evalúan ${e.cantidadPreguntas} preguntas por intento de un banco de ${e.preguntas}`}>
                            <span className="font-semibold" style={{ color: colors.textPrimary }}>{e.cantidadPreguntas}</span>
                            <span className="text-xs text-gray-400"> / {e.preguntas}</span>
                          </span>
                        ) : (
                          e.preguntas
                        )}
                      </td>
                      <td className="px-5 py-3.5 font-mono text-xs" style={{ color: colors.textSecondary }}>{e.tiempoLimiteExamen || 20} min</td>
                      <td className="px-5 py-3.5" style={{ color: colors.textSecondary }}>{e.usedIn} programa{e.usedIn !== 1 ? "s" : ""}</td>
                      <td className="px-5 py-3.5"><StatusBadge status={e.estado} /></td>
                      <td className="px-5 py-3.5">
                        <div className="flex items-center gap-2">
                          <button 
                            className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors" 
                            title="Ver detalle del examen" 
                            onClick={() => setDetailExamId(e.idExamen)}
                          >
                            <Eye size={15} style={{ color: colors.textSecondary }} />
                          </button>
                          {(!e.hasAttempts && e.canEdit !== false) && (
                            <button 
                              className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors" 
                              title="Editar examen" 
                              onClick={() => navigate(`${e.idExamen}/edit`)}
                            >
                              <Pencil size={15} style={{ color: colors.textSecondary }} />
                            </button>
                          )}
                          <button
                            className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors disabled:opacity-50"
                            title="Duplicar examen"
                            disabled={duplicatingExamId === e.idExamen}
                            onClick={() => handleDuplicateExam(e.idExamen)}
                          >
                            {duplicatingExamId === e.idExamen ? (
                              <Loader2 size={15} className="animate-spin" style={{ color: colors.primary }} />
                            ) : (
                              <Copy size={15} style={{ color: colors.textSecondary }} />
                            )}
                          </button>
                          {e.usedIn === 0 ? (
                            <button
                              className="p-1.5 rounded-lg hover:bg-red-50 transition-colors"
                              title="Eliminar examen borrador"
                              onClick={() => setDeleteExamId(e.idExamen)}
                            >
                              <Trash2 size={15} style={{ color: colors.error }} />
                            </button>
                          ) : (
                            <button
                              className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors disabled:opacity-50"
                              title={
                                e.estado === "inactivo" || e.activoExamen === false
                                  ? "Reactivar examen para nuevos programas"
                                  : "Desactivar examen (dejará de estar disponible para nuevos programas)"
                              }
                              disabled={statusTogglingExamId === e.idExamen}
                              onClick={() => handleToggleExamStatus(e)}
                            >
                              {statusTogglingExamId === e.idExamen ? (
                                <Loader2 size={15} className="animate-spin" style={{ color: colors.primary }} />
                              ) : (e.estado === "inactivo" || e.activoExamen === false) ? (
                                <Power size={15} className="text-emerald-600 hover:text-emerald-700" />
                              ) : (
                                <PowerOff size={15} className="text-amber-600 hover:text-amber-700" />
                              )}
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      ) : (
        <div className="bg-card rounded-xl border overflow-hidden shadow-sm" style={{ borderColor: colors.border }}>
          {loadingQuestions ? (
            <div className="flex flex-col items-center justify-center py-16 text-gray-500">
              <Loader2 className="animate-spin mb-3" size={32} style={{ color: colors.primary }} />
              <p className="text-sm">Cargando banco de preguntas...</p>
            </div>
          ) : questions.length === 0 ? (
            <div className="p-8">
              <EmptyState 
                title="No hay preguntas aún" 
                subtitle="Crea tu primera pregunta usando el botón de arriba" 
                action={<PrimaryBtn onClick={handleCreateQuestion}><Plus size={16} /> Nueva Pregunta</PrimaryBtn>} 
              />
            </div>
          ) : (
            <div>
              {/* Barra de Búsqueda y Filtro por Categoría */}
              <div className="p-4 border-b flex flex-col sm:flex-row gap-3 items-center justify-between bg-card" style={{ borderColor: colors.border }}>
                <div className="flex flex-1 w-full sm:w-auto items-center gap-2">
                  <div className="relative flex-1 max-w-sm">
                    <Search size={15} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
                    <input
                      type="text"
                      value={questionSearch}
                      onChange={e => setQuestionSearch(e.target.value)}
                      placeholder="Buscar por texto o categoría..."
                      className="w-full pl-9 pr-7 py-2 rounded-xl border text-sm outline-none bg-background transition-colors"
                      style={{ borderColor: colors.border }}
                    />
                    {questionSearch && (
                      <button 
                        onClick={() => setQuestionSearch("")}
                        className="absolute right-2.5 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                        title="Borrar texto"
                      >
                        <X size={13} />
                      </button>
                    )}
                  </div>

                  <div className="relative">
                    <select
                      value={questionCategoryFilter}
                      onChange={e => setQuestionCategoryFilter(e.target.value)}
                      className="px-3 py-2 rounded-xl border text-xs font-medium outline-none bg-card cursor-pointer"
                      style={{ 
                        borderColor: questionCategoryFilter ? colors.primary : colors.border,
                        color: questionCategoryFilter ? colors.primary : colors.textSecondary,
                        fontWeight: questionCategoryFilter ? 600 : 500
                      }}
                    >
                      <option value="">Todas las categorías</option>
                      {Array.from(new Set([...CATEGORIAS_PREGUNTAS_PREDEFINIDAS, ...questions.map(q => q.categoria).filter(Boolean)])).sort().map(cat => (
                        <option key={cat} value={cat}>{cat}</option>
                      ))}
                    </select>
                  </div>

                  {(questionSearch || questionCategoryFilter) && (
                    <button
                      onClick={() => {
                        setQuestionSearch("");
                        setQuestionCategoryFilter("");
                      }}
                      className="text-xs px-2.5 py-2 rounded-xl border font-medium text-gray-600 hover:bg-muted transition-colors"
                      style={{ borderColor: colors.border }}
                    >
                      Limpiar
                    </button>
                  )}
                </div>

                <div className="text-xs text-gray-500 font-medium shrink-0">
                  {questionSearch || questionCategoryFilter ? (
                    <span>
                      {questions.filter(q => {
                        const mSearch = !questionSearch.trim() || 
                          q.enunciadoPregunta.toLowerCase().includes(questionSearch.toLowerCase()) ||
                          (q.categoria && q.categoria.toLowerCase().includes(questionSearch.toLowerCase()));
                        const mCat = !questionCategoryFilter ||
                          (q.categoria && q.categoria.toLowerCase() === questionCategoryFilter.toLowerCase());
                        return mSearch && mCat;
                      }).length} de {questions.length} preguntas
                    </span>
                  ) : (
                    <span>Total: {questions.length} preguntas</span>
                  )}
                </div>
              </div>

              {/* Contenido / Tabla */}
              {(() => {
                const filtered = questions.filter(q => {
                  const mSearch = !questionSearch.trim() || 
                    q.enunciadoPregunta.toLowerCase().includes(questionSearch.toLowerCase()) ||
                    (q.categoria && q.categoria.toLowerCase().includes(questionSearch.toLowerCase()));
                  const mCat = !questionCategoryFilter ||
                    (q.categoria && q.categoria.toLowerCase() === questionCategoryFilter.toLowerCase());
                  return mSearch && mCat;
                });

                if (filtered.length === 0) {
                  return (
                    <div className="py-12 text-center text-gray-500">
                      <p className="text-sm font-medium">No se encontraron preguntas con los filtros seleccionados.</p>
                      <button
                        onClick={() => {
                          setQuestionSearch("");
                          setQuestionCategoryFilter("");
                        }}
                        className="mt-2 text-xs font-semibold text-blue-600 hover:underline"
                      >
                        Restablecer filtros
                      </button>
                    </div>
                  );
                }

                return (
                  <table className="w-full text-sm">
                    <thead style={{ backgroundColor: colors.bg, borderBottom: `1px solid ${colors.border}` }}>
                      <tr>
                        {["Pregunta", "Categoría", "Opciones", "Usado En", "Acciones"].map(h => (
                          <th key={h} className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>{h}</th>
                        ))}
                      </tr>
                    </thead>
                    <tbody>
                      {filtered.map((q, i) => (
                        <tr 
                          key={q.idPregunta} 
                          className="transition-colors hover:bg-muted/40"
                          style={{ borderBottom: i < filtered.length - 1 ? `1px solid ${colors.border}` : "none" }}
                        >
                          <td className="px-5 py-3.5 max-w-xs">
                            <p className="text-sm font-medium line-clamp-2" style={{ color: colors.textPrimary }}>{q.enunciadoPregunta}</p>
                          </td>
                          <td className="px-5 py-3.5">
                            {q.categoria ? (
                              <span 
                                onClick={() => setQuestionCategoryFilter(q.categoria)}
                                className="text-xs px-2.5 py-1 rounded-full font-medium cursor-pointer transition-transform hover:scale-105" 
                                style={{ backgroundColor: `color-mix(in srgb, ${colors.primary} 8%, transparent)`, color: colors.primary }}
                                title="Filtrar por esta categoría"
                              >
                                {q.categoria}
                              </span>
                            ) : (
                              <span className="text-xs text-gray-400">General</span>
                            )}
                          </td>
                          <td className="px-5 py-3.5" style={{ color: colors.textSecondary }}>{q.opcionesCount}</td>
                          <td className="px-5 py-3.5" style={{ color: colors.textSecondary }}>{q.usedIn} examen{q.usedIn !== 1 ? "es" : ""}</td>
                          <td className="px-5 py-3.5">
                            <div className="flex items-center gap-2">
                              <button 
                                className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors" 
                                title="Ver pregunta" 
                                onClick={() => setDetailQuestionId(q.idPregunta)}
                              >
                                <Eye size={15} style={{ color: colors.textSecondary }} />
                              </button>
                              {q.usedIn === 0 && !q.hasAttempts && (
                                <button 
                                  className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors" 
                                  title="Editar pregunta" 
                                  onClick={() => handleEditQuestion(q, false)}
                                >
                                  <Pencil size={15} style={{ color: colors.textSecondary }} />
                                </button>
                              )}
                              {q.usedIn === 0 && !q.hasAttempts && (
                                <button 
                                  className="p-1.5 rounded-lg hover:bg-red-50 transition-colors" 
                                  title="Eliminar pregunta" 
                                  onClick={() => setDeleteQuestionId(q.idPregunta)}
                                >
                                  <Trash2 size={15} style={{ color: colors.error }} />
                                </button>
                              )}
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                );
              })()}
            </div>
          )}
        </div>
      )}

      {/* Drawer para Crear / Editar Pregunta */}
      {showQuestionDrawer && (
        <QuestionDrawer 
          onClose={() => setShowQuestionDrawer(false)} 
          onSuccess={loadQuestions}
          questionToEdit={questionToEdit} 
          viewOnly={viewOnlyDrawer} 
        />
      )}

      {/* Modal para Ver Detalle de Examen */}
      <ExamDetailModal
        examId={detailExamId}
        onClose={() => setDetailExamId(null)}
        onEdit={(id) => {
          setDetailExamId(null);
          navigate(`${id}/edit`);
        }}
      />

      {/* Modal para Ver Detalle de Pregunta */}
      <QuestionDetailModal
        questionId={detailQuestionId}
        onClose={() => setDetailQuestionId(null)}
        onEdit={(question) => {
          setDetailQuestionId(null);
          handleEditQuestion(question, false);
        }}
      />


      {/* Dialog Confirmación Eliminar Examen (HU-140 CA2) */}
      <Dialog 
        open={deleteExamId !== null} 
        onClose={() => !deletingExam && setDeleteExamId(null)}
        PaperProps={{ style: { borderRadius: '12px' } }}
      >
        <DialogTitle className="font-semibold" style={{ color: colors.textPrimary }}>Eliminar Examen Teórico</DialogTitle>
        <DialogContent>
          <DialogContentText className="text-sm" style={{ color: colors.textSecondary, marginTop: '8px' }}>
            ¿Estás seguro de que deseas eliminar este examen? Esta acción realizará una baja lógica y no se mostrará en las evaluaciones disponibles.
          </DialogContentText>
        </DialogContent>
        <DialogActions style={{ padding: '16px 24px' }}>
          <Button 
            onClick={() => setDeleteExamId(null)} 
            disabled={deletingExam}
            style={{ color: colors.textSecondary, textTransform: 'none', fontWeight: 500 }}
          >
            Cancelar
          </Button>
          <Button 
            onClick={handleConfirmDeleteExam} 
            disabled={deletingExam}
            style={{ color: colors.error, textTransform: 'none', fontWeight: 600 }} 
            autoFocus
          >
            {deletingExam ? "Eliminando..." : "Eliminar"}
          </Button>
        </DialogActions>
      </Dialog>

      {/* Dialog Confirmación Eliminar Pregunta (HU-147 CA2) */}
      <Dialog 
        open={!!deleteQuestionId} 
        onClose={() => !deletingQuestion && setDeleteQuestionId(null)}
        PaperProps={{ style: { borderRadius: '12px' } }}
      >
        <DialogTitle className="font-semibold" style={{ color: colors.textPrimary }}>Eliminar Pregunta</DialogTitle>
        <DialogContent>
          <DialogContentText className="text-sm" style={{ color: colors.textSecondary, marginTop: '8px' }}>
            ¿Estás seguro de que deseas eliminar esta pregunta? Esta acción no se puede deshacer.
          </DialogContentText>
        </DialogContent>
        <DialogActions style={{ padding: '16px 24px' }}>
          <Button 
            onClick={() => setDeleteQuestionId(null)} 
            disabled={deletingQuestion}
            style={{ color: colors.textSecondary, textTransform: 'none', fontWeight: 500 }}
          >
            Cancelar
          </Button>
          <Button 
            onClick={handleConfirmDeleteQuestion} 
            disabled={deletingQuestion}
            style={{ color: colors.error, textTransform: 'none', fontWeight: 600 }} 
            autoFocus
          >
            {deletingQuestion ? "Eliminando..." : "Eliminar"}
          </Button>
        </DialogActions>
      </Dialog>
    </div>
  );
}
