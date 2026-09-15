// @ts-nocheck
import { useState, useEffect, useCallback } from "react";
import { useNavigate } from "react-router-dom";
import { Plus, Pencil, Trash2, Eye, Loader2 } from "lucide-react";
import { PageHeader, PrimaryBtn, StatusBadge, colors, EmptyState } from "../shared";
import { Dialog, DialogTitle, DialogContent, DialogContentText, DialogActions, Button } from "@mui/material";
import { notify } from "../../shared/utils/notification";
import { ExamenService } from "../../services/ExamenService";
import { PreguntaService } from "../../services/PreguntaService";
import { QuestionDrawer } from "./QuestionDrawer";
import { ExamDetailModal } from "./ExamDetailModal";
import type { IExamenListItem, IPreguntaListItem } from "../../types";

export function ExamManagement() {
  const navigate = useNavigate();
  const [activeTab, setActiveTab] = useState<"exams" | "questions">("exams");
  
  // Modals / Drawers
  const [showQuestionDrawer, setShowQuestionDrawer] = useState(false);
  const [questionToEdit, setQuestionToEdit] = useState<IPreguntaListItem | undefined>(undefined);
  const [viewOnlyDrawer, setViewOnlyDrawer] = useState(false);
  const [detailExamId, setDetailExamId] = useState<number | null>(null);

  // State for Exams (HU-140)
  const [exams, setExams] = useState<IExamenListItem[]>([]);
  const [loadingExams, setLoadingExams] = useState<boolean>(true);
  const [deleteExamId, setDeleteExamId] = useState<number | null>(null);
  const [deletingExam, setDeletingExam] = useState<boolean>(false);

  // State for Question Bank (HU-145, HU-147)
  const [questions, setQuestions] = useState<IPreguntaListItem[]>([]);
  const [loadingQuestions, setLoadingQuestions] = useState<boolean>(true);
  const [deleteQuestionId, setDeleteQuestionId] = useState<number | null>(null);
  const [deletingQuestion, setDeletingQuestion] = useState<boolean>(false);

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
            <table className="w-full text-sm">
              <thead style={{ backgroundColor: colors.bg, borderBottom: `1px solid ${colors.border}` }}>
                <tr>
                  {["Nombre del Examen", "Preguntas", "Duración", "Intentos Máx", "Usado En", "Estado", "Acciones"].map(h => (
                    <th key={h} className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>{h}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {exams.map((e, i) => (
                  <tr 
                    key={e.idExamen} 
                    className="transition-colors hover:bg-muted/40"
                    style={{ borderBottom: i < exams.length - 1 ? `1px solid ${colors.border}` : "none" }}
                  >
                    <td className="px-5 py-3.5 font-medium" style={{ color: colors.textPrimary }}>{e.nombreExamen}</td>
                    <td className="px-5 py-3.5" style={{ color: colors.textSecondary }}>{e.preguntas}</td>
                    <td className="px-5 py-3.5 font-mono text-xs" style={{ color: colors.textSecondary }}>{e.tiempoLimiteExamen || 20} min</td>
                    <td className="px-5 py-3.5" style={{ color: colors.textSecondary }}>{e.intentosMax}</td>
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
                        {e.usedIn === 0 && (
                          <button
                            className="p-1.5 rounded-lg hover:bg-red-50 transition-colors"
                            title="Eliminar examen"
                            onClick={() => setDeleteExamId(e.idExamen)}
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
            <table className="w-full text-sm">
              <thead style={{ backgroundColor: colors.bg, borderBottom: `1px solid ${colors.border}` }}>
                <tr>
                  {["Pregunta", "Categoría", "Opciones", "Usado En", "Acciones"].map(h => (
                    <th key={h} className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>{h}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {questions.map((q, i) => (
                  <tr 
                    key={q.idPregunta} 
                    className="transition-colors hover:bg-muted/40"
                    style={{ borderBottom: i < questions.length - 1 ? `1px solid ${colors.border}` : "none" }}
                  >
                    <td className="px-5 py-3.5 max-w-xs">
                      <p className="text-sm font-medium line-clamp-2" style={{ color: colors.textPrimary }}>{q.enunciadoPregunta}</p>
                    </td>
                    <td className="px-5 py-3.5">
                      {q.categoria ? (
                        <span className="text-xs px-2 py-1 rounded-full font-medium" style={{ backgroundColor: `color-mix(in srgb, ${colors.primary} 8%, transparent)`, color: colors.primary }}>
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
                          onClick={() => handleEditQuestion(q, true)}
                        >
                          <Eye size={15} style={{ color: colors.textSecondary }} />
                        </button>
                        <button 
                          className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors" 
                          title="Editar pregunta" 
                          onClick={() => handleEditQuestion(q, false)}
                        >
                          <Pencil size={15} style={{ color: colors.textSecondary }} />
                        </button>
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
          )}
        </div>
      )}

      {/* Drawer para Ver / Crear / Editar Pregunta */}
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
