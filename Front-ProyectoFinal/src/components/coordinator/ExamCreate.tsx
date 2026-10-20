// @ts-nocheck
import { useState, useEffect, useCallback, useRef } from "react";
import { useNavigate, useParams, useLocation } from "react-router-dom";
import { ArrowLeft, Search, Plus, Trash2, GripVertical, ChevronUp, ChevronDown, Loader2, Check, Pin, CheckCircle2, AlertCircle, X, ClipboardCheck, Clock, FileText } from "lucide-react";
import { PrimaryBtn, colors } from "../shared";
import { Switch, FormControlLabel } from "@mui/material";
import { notify } from "../../shared/utils/notification";
import { DndProvider, useDrag, useDrop } from "react-dnd";
import { HTML5Backend } from "react-dnd-html5-backend";
import { PreguntaService } from "../../services/PreguntaService";
import { ExamenService } from "../../services/ExamenService";
import { QuestionDrawer } from "./QuestionDrawer";
import { CATEGORIAS_PREGUNTAS_PREDEFINIDAS } from "../../types";
import type { IPreguntaListItem, IExamenCreateRequest } from "../../types";

const ItemType = "QUESTION";

const DraggableQuestion = ({ 
  question, 
  index, 
  isFixed,
  weight,
  onWeightChange,
  onToggleFixed,
  moveQuestion, 
  removeQuestion, 
  moveUp, 
  moveDown, 
  total 
}: { 
  question: IPreguntaListItem; 
  index: number; 
  isFixed: boolean;
  weight?: number | string;
  onWeightChange?: (id: number, value: string) => void;
  onToggleFixed: (id: number) => void;
  moveQuestion: (dragIndex: number, hoverIndex: number) => void;
  removeQuestion: (id: number) => void;
  moveUp: (index: number) => void;
  moveDown: (index: number) => void;
  total: number;
}) => {
  const [{ isDragging }, drag] = useDrag({
    type: ItemType,
    item: { index },
    collect: (monitor) => ({
      isDragging: monitor.isDragging(),
    }),
  });

  const [, drop] = useDrop({
    accept: ItemType,
    hover(item: { index: number }) {
      if (item.index !== index) {
        moveQuestion(item.index, index);
        item.index = index;
      }
    },
  });

  return (
    <div 
      ref={(node) => drag(drop(node))} 
      className={`p-4 bg-card border rounded-xl flex gap-3 items-center ${isDragging ? 'opacity-50' : 'opacity-100'} ${isFixed ? 'border-amber-300 ring-1 ring-amber-200/60 bg-amber-50/20' : ''} mb-2 transition-all`}
      style={{ borderColor: isFixed ? '#fcd34d' : colors.border }}
    >
      <div className="cursor-grab text-gray-400">
        <GripVertical size={20} />
      </div>
      <div className="flex-1 min-w-0">
        <p className="text-sm font-medium line-clamp-2" style={{ color: colors.textPrimary }}>{question.enunciadoPregunta}</p>
        <div className="flex flex-wrap items-center gap-1.5 mt-1.5">
          {isFixed && (
            <span className="text-[11px] px-2 py-0.5 rounded-md font-semibold bg-amber-100 text-amber-800 border border-amber-300 flex items-center gap-1 shadow-xs whitespace-nowrap">
              <Pin size={11} className="rotate-45" /> Fija (Siempre en el examen)
            </span>
          )}
          {question.categoria && (
            <span className="text-xs px-2 py-0.5 rounded-md font-medium" style={{ backgroundColor: `color-mix(in srgb, ${colors.primary} 8%, transparent)`, color: colors.primary }}>
              {question.categoria}
            </span>
          )}
        </div>
      </div>
      <div className="flex items-center gap-2">
        {/* Ponderación / Valor individual de la pregunta */}
        <div className="flex items-center gap-1.5 shrink-0 bg-muted/40 border rounded-xl px-2.5 py-1.5" style={{ borderColor: colors.border }} title="Puntaje o valor que aporta esta pregunta al examen">
          <span className="text-xs font-medium text-gray-500">Valor:</span>
          <input
            type="number"
            step="any"
            min="0.1"
            value={weight !== undefined && weight !== null ? weight : ""}
            onChange={(e) => onWeightChange && onWeightChange(question.idPregunta, e.target.value)}
            className="w-14 text-center text-xs font-bold py-0.5 px-1 rounded-lg border bg-background outline-none transition-all focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
            style={{ borderColor: colors.border, color: colors.textPrimary }}
            placeholder="pts"
          />
          <span className="text-[11px] font-semibold text-gray-400">pts</span>
        </div>

        {/* Botón para fijar/desfijar pregunta obligatoria */}
        <button
          type="button"
          onClick={() => onToggleFixed(question.idPregunta)}
          className={`p-2 rounded-lg border transition-colors ${
            isFixed 
              ? 'bg-amber-100 text-amber-800 border-amber-300 hover:bg-amber-200' 
              : 'text-gray-400 border-transparent hover:text-amber-600 hover:bg-amber-50'
          }`}
          title={isFixed ? "Pregunta fijada: aparece en todos los intentos. Clic para desmarcar." : "Fijar pregunta: asegurar que aparezca obligatoriamente en cada intento."}
        >
          <Pin size={16} className={isFixed ? "rotate-45 fill-amber-600" : ""} />
        </button>

        <div className="flex flex-col gap-0.5 mr-1">
          <button onClick={() => moveUp(index)} disabled={index === 0} className={`p-0.5 rounded hover:bg-gray-100 ${index === 0 ? 'opacity-30' : ''}`}>
            <ChevronUp size={16} />
          </button>
          <button onClick={() => moveDown(index)} disabled={index === total - 1} className={`p-0.5 rounded hover:bg-gray-100 ${index === total - 1 ? 'opacity-30' : ''}`}>
            <ChevronDown size={16} />
          </button>
        </div>
        <button onClick={() => removeQuestion(question.idPregunta)} className="p-2 rounded-lg hover:bg-red-50 text-gray-500 hover:text-red-500 transition-colors">
          <Trash2 size={16} />
        </button>
      </div>
    </div>
  );
};

export function ExamCreate() {
  const navigate = useNavigate();
  const location = useLocation();
  const { id } = useParams<{ id: string }>();
  const isEditing = Boolean(id);
  const basePath = location.pathname.split("/")[1] || "coordinator";
  const examsListPath = `/${basePath}/exams`;

  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [category, setCategory] = useState("");
  const [isCategoryOpen, setIsCategoryOpen] = useState(false);
  const categoryRef = useRef<HTMLDivElement>(null);
  const [durationMinutes, setDurationMinutes] = useState<number>(20);
  const [isRandom, setIsRandom] = useState(false);
  const [cantidadPreguntas, setCantidadPreguntas] = useState<number | string>("");
  const [fixedQuestionIds, setFixedQuestionIds] = useState<Set<number>>(new Set());
  const [searchQuery, setSearchQuery] = useState("");
  const [selectedCategory, setSelectedCategory] = useState("");
  
  const [availableQuestions, setAvailableQuestions] = useState<IPreguntaListItem[]>([]);
  const [loadingQuestions, setLoadingQuestions] = useState<boolean>(true);
  const [selectedQuestions, setSelectedQuestions] = useState<IPreguntaListItem[]>([]);
  const [weights, setWeights] = useState<Record<number, number | string>>({});
  const hasManuallyEditedWeights = useRef<boolean>(false);
  const [saving, setSaving] = useState(false);
  const [loadingExam, setLoadingExam] = useState<boolean>(isEditing);
  const [showConfirmModal, setShowConfirmModal] = useState<boolean>(false);

  // Número de preguntas que efectivamente se evaluarán por cada intento
  const targetAttemptsCount = (cantidadPreguntas && Number(cantidadPreguntas) > 0 && Number(cantidadPreguntas) <= selectedQuestions.length)
    ? Number(cantidadPreguntas)
    : selectedQuestions.length;

  const isSampling = targetAttemptsCount < selectedQuestions.length && targetAttemptsCount > 0;

  // Función para distribuir puntajes equitativamente sumando exactamente target (100 o 10)
  const distributeWeights = (
    questions: IPreguntaListItem[], 
    target: 100 | 10,
    overrideCount?: number
  ) => {
    if (!questions || questions.length === 0) return {};
    const count = questions.length;
    const effectiveCount = overrideCount !== undefined
      ? overrideCount
      : ((cantidadPreguntas && Number(cantidadPreguntas) > 0 && Number(cantidadPreguntas) <= count)
          ? Number(cantidadPreguntas)
          : count);

    const sampling = effectiveCount < count && effectiveCount > 0;

    if (!sampling) {
      // Caso estándar (sin muestreo): todas las preguntas aparecen en el examen
      const raw = target / count;
      const rounded = Number((Math.round(raw * 10) / 10).toFixed(1));
      const newWeights: Record<number, number> = {};
      let currentSum = 0;
      questions.forEach((q, idx) => {
        if (idx === count - 1) {
          const diff = Number((target - currentSum).toFixed(1));
          newWeights[q.idPregunta] = diff > 0 ? diff : rounded;
        } else {
          newWeights[q.idPregunta] = rounded;
          currentSum += rounded;
        }
      });
      return newWeights;
    } else {
      // Caso muestreo (banco mayor a las preguntas por intento):
      // Cada pregunta evaluada en el intento debe aportar su cuota equitativa (target / effectiveCount)
      // Ejemplo: 2 preguntas de 3 a evaluar a base 100 -> cada una vale 50 pts
      const perQuestionWeight = Number((target / effectiveCount).toFixed(1));
      const newWeights: Record<number, number> = {};
      questions.forEach((q) => {
        newWeights[q.idPregunta] = perQuestionWeight;
      });
      return newWeights;
    }
  };

  // Cálculo del puntaje total estimado por cada intento del examen
  const attemptScore = (() => {
    if (selectedQuestions.length === 0) return 0;
    if (!isSampling) {
      return selectedQuestions.reduce((acc, q) => {
        const val = parseFloat(String(weights[q.idPregunta] ?? 0));
        return acc + (isNaN(val) ? 0 : val);
      }, 0);
    } else {
      const fixedQuestions = selectedQuestions.filter(q => fixedQuestionIds.has(q.idPregunta));
      const poolQuestions = selectedQuestions.filter(q => !fixedQuestionIds.has(q.idPregunta));
      
      const fixedSum = fixedQuestions.reduce((acc, q) => {
        const val = parseFloat(String(weights[q.idPregunta] ?? 0));
        return acc + (isNaN(val) ? 0 : val);
      }, 0);

      const poolPicks = Math.max(0, targetAttemptsCount - fixedQuestions.length);
      if (poolQuestions.length > 0 && poolPicks > 0) {
        const poolAvg = poolQuestions.reduce((acc, q) => {
          const val = parseFloat(String(weights[q.idPregunta] ?? 0));
          return acc + (isNaN(val) ? 0 : val);
        }, 0) / poolQuestions.length;
        return fixedSum + (poolPicks * poolAvg);
      }
      return fixedSum;
    }
  })();

  const roundedAttemptScore = Number(attemptScore.toFixed(1));
  const isValidSum = Math.abs(roundedAttemptScore - 10) <= 0.2 || Math.abs(roundedAttemptScore - 100) <= 0.5;

  // Verificamos si las preguntas del pool aleatorio tienen pesos dispares
  const poolQuestions = selectedQuestions.filter(q => !fixedQuestionIds.has(q.idPregunta));
  const poolWeights = poolQuestions.map(q => parseFloat(String(weights[q.idPregunta] ?? 0)));
  const hasInconsistentPoolWeights = isSampling && poolWeights.length > 1 && poolWeights.some(w => Math.abs(w - poolWeights[0]) > 0.1);

  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (categoryRef.current && !categoryRef.current.contains(event.target as Node)) {
        setIsCategoryOpen(false);
      }
    };
    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, []);

  // Drawer para crear pregunta directamente desde esta pantalla
  const [showQuestionDrawer, setShowQuestionDrawer] = useState(false);

  const loadQuestions = useCallback(async () => {
    try {
      setLoadingQuestions(true);
      const data = await PreguntaService.getAll();
      const uniqueBank = Array.from(new Map((data || []).map(q => [q.idPregunta, q])).values());
      setAvailableQuestions(uniqueBank);
      return uniqueBank;
    } catch (error: any) {
      console.error("Error al cargar preguntas del banco:", error);
      notify.error(error, "No se pudieron cargar las preguntas del banco.");
      return [];
    } finally {
      setLoadingQuestions(false);
    }
  }, []);

  useEffect(() => {
    loadQuestions();
  }, [loadQuestions]);

  const [hasAttempts, setHasAttempts] = useState<boolean>(false);

  // Si estamos en modo edición, cargar datos del examen existente
  useEffect(() => {
    if (isEditing && id) {
      setLoadingExam(true);
      ExamenService.getById(id)
        .then(exam => {
          if (exam) {
            setName(exam.nombreExamen || "");
            setDescription(exam.descripcionExamen || "");
            setCategory(exam.categoriaExamen || exam.categoria || "");
            setDurationMinutes(exam.tiempoLimiteExamen || 20);
            setIsRandom(Boolean(exam.ordenAleatorio));
            setCantidadPreguntas(exam.cantidadPreguntas || "");
            const attemptsExist = Boolean(exam.hasAttempts || exam.canEdit === false);
            setHasAttempts(attemptsExist);
            if (attemptsExist) {
              notify.error("Este examen ya fue rendido por usuarios y no puede ser modificado.");
            }
            if (exam.preguntasDetalle && exam.preguntasDetalle.length > 0) {
              const unique = Array.from(new Map(exam.preguntasDetalle.map(q => [q.idPregunta, q])).values());
              setSelectedQuestions(unique);

              // Cargar ponderaciones existentes si las tiene
              const loadedWeights: Record<number, number> = {};
              if (exam.ponderaciones) {
                Object.entries(exam.ponderaciones).forEach(([k, v]) => {
                  loadedWeights[Number(k)] = Number(v);
                });
              } else {
                unique.forEach(q => {
                  if (q.ponderacion !== undefined && q.ponderacion !== null) {
                    loadedWeights[q.idPregunta] = Number(q.ponderacion);
                  }
                });
              }

              if (Object.keys(loadedWeights).length === unique.length) {
                setWeights(loadedWeights);
                hasManuallyEditedWeights.current = true;
              } else {
                // Distribuir equitativamente a base 100 por defecto
                setWeights(distributeWeights(unique, 100));
              }
            }
            if (exam.preguntasFijasIds && exam.preguntasFijasIds.length > 0) {
              setFixedQuestionIds(new Set(exam.preguntasFijasIds));
            } else if (exam.preguntasDetalle) {
              const fijas = exam.preguntasDetalle.filter(q => q.esFija).map(q => q.idPregunta);
              if (fijas.length > 0) {
                setFixedQuestionIds(new Set(fijas));
              }
            }
          }
        })
        .catch(err => {
          console.error("Error al cargar examen para editar:", err);
          notify.error(err, "No se pudo cargar la información del examen.");
        })
        .finally(() => {
          setLoadingExam(false);
        });
    }
  }, [isEditing, id]);

  const handleToggleFixed = (questionId: number) => {
    setFixedQuestionIds(prev => {
      const next = new Set(prev);
      if (next.has(questionId)) {
        next.delete(questionId);
        notify.success("Pregunta desmarcada como fija.");
      } else {
        if (cantidadPreguntas !== "" && cantidadPreguntas !== null && cantidadPreguntas !== undefined) {
          const limit = Number(cantidadPreguntas);
          if (next.size + 1 > limit) {
            notify.error(`No puedes fijar más de ${limit} preguntas (cantidad definida para cada intento).`);
            return prev;
          }
        }
        next.add(questionId);
        notify.success("Pregunta marcada como fija (aparecerá obligatoriamente en cada intento).");
      }
      return next;
    });
  };

  const handleWeightChange = (questionId: number, value: string) => {
    hasManuallyEditedWeights.current = true;
    setWeights(prev => ({
      ...prev,
      [questionId]: value
    }));
  };

  const validateExam = (): boolean => {
    if (hasAttempts) {
      notify.error("No se puede guardar cambios: el examen ya fue rendido por usuarios.");
      return false;
    }
    if (!name.trim()) {
      notify.error("El nombre del examen es obligatorio");
      return false;
    }
    if (!description.trim()) {
      notify.error("La descripción es obligatoria");
      return false;
    }
    if (!durationMinutes || durationMinutes <= 0) {
      notify.error("El tiempo límite debe ser mayor a 0 minutos");
      return false;
    }
    if (selectedQuestions.length === 0) {
      notify.error("Debe seleccionar al menos 1 pregunta");
      return false;
    }

    // Validar que todas las preguntas tengan valor mayor a 0
    const missingWeight = selectedQuestions.some(q => {
      const val = parseFloat(String(weights[q.idPregunta]));
      return isNaN(val) || val <= 0;
    });
    if (missingWeight) {
      notify.error("Todas las preguntas deben tener un puntaje (valor) asignado mayor a 0.");
      return false;
    }

    // Validar que el puntaje del intento sume 10 o 100
    if (!isValidSum) {
      notify.error(
        isSampling
          ? `El puntaje por intento (${targetAttemptsCount} preguntas) debe sumar 10 o 100 puntos (actualmente suma ${roundedAttemptScore} pts). Haz clic en "Distribuir 100 pts" para equiponderar las preguntas a ${(100 / targetAttemptsCount).toFixed(1)} pts c/u.`
          : `La sumatoria de los puntajes de las preguntas debe ser exactamente 10 o 100 puntos (actualmente suma ${roundedAttemptScore} pts).`
      );
      return false;
    }

    if (cantidadPreguntas !== "" && cantidadPreguntas !== null && cantidadPreguntas !== undefined) {
      const num = Number(cantidadPreguntas);
      if (isNaN(num) || num <= 0) {
        notify.error("La cantidad de preguntas por intento debe ser un número mayor a 0");
        return false;
      }
      if (num > selectedQuestions.length) {
        notify.error(`La cantidad de preguntas por intento (${num}) no puede superar el total de preguntas seleccionadas (${selectedQuestions.length})`);
        return false;
      }
      if (fixedQuestionIds.size > num) {
        notify.error(`Tienes ${fixedQuestionIds.size} preguntas fijadas, lo cual supera la cantidad a evaluar por intento (${num})`);
        return false;
      }
    }

    return true;
  };

  const handleOpenConfirmModal = () => {
    if (validateExam()) {
      setShowConfirmModal(true);
    }
  };

  const handleConfirmSave = async () => {
    if (!validateExam()) {
      setShowConfirmModal(false);
      return;
    }

    try {
      setSaving(true);
      const ponderacionesMap: Record<number, number> = {};
      selectedQuestions.forEach(q => {
        ponderacionesMap[q.idPregunta] = parseFloat(String(weights[q.idPregunta]));
      });

      const payload: IExamenCreateRequest = {
        nombreExamen: name.trim(),
        descripcionExamen: description.trim(),
        categoria: category.trim() || undefined,
        categoriaExamen: category.trim() || undefined,
        tiempoLimiteExamen: Number(durationMinutes),
        ordenAleatorio: isRandom,
        cantidadPreguntas: cantidadPreguntas ? Number(cantidadPreguntas) : null,
        preguntasFijasIds: Array.from(fixedQuestionIds),
        preguntasIds: selectedQuestions.map(q => q.idPregunta),
        ponderaciones: ponderacionesMap
      };

      if (isEditing && id) {
        await ExamenService.update(id, payload);
        notify.success("Examen actualizado correctamente");
      } else {
        await ExamenService.create(payload);
        notify.success("Examen creado correctamente en estado Borrador");
      }

      setShowConfirmModal(false);
      navigate(examsListPath);
    } catch (error: any) {
      console.error("Error al guardar examen:", error);
      notify.error(error, "Error al guardar el examen.");
    } finally {
      setSaving(false);
    }
  };

  const handleToggleQuestion = (question: IPreguntaListItem) => {
    if (selectedQuestions.find(q => q.idPregunta === question.idPregunta)) {
      const nextSelected = selectedQuestions.filter(q => q.idPregunta !== question.idPregunta);
      setSelectedQuestions(nextSelected);
      setFixedQuestionIds(prev => {
        const next = new Set(prev);
        next.delete(question.idPregunta);
        return next;
      });
      if (!hasManuallyEditedWeights.current && nextSelected.length > 0) {
        setWeights(distributeWeights(nextSelected, 100));
      } else {
        setWeights(prev => {
          const copy = { ...prev };
          delete copy[question.idPregunta];
          return copy;
        });
      }
    } else {
      const nextSelected = [...selectedQuestions, question];
      setSelectedQuestions(nextSelected);
      if (!hasManuallyEditedWeights.current) {
        setWeights(distributeWeights(nextSelected, 100));
      } else {
        setWeights(prev => ({
          ...prev,
          [question.idPregunta]: 10
        }));
      }
    }
  };

  const handleQuestionCreated = async (newQuestion?: IPreguntaListItem) => {
    const updatedQuestions = await loadQuestions();
    if (newQuestion) {
      const found = updatedQuestions.find(q => q.idPregunta === newQuestion.idPregunta) || newQuestion;
      setSelectedQuestions(prev => {
        if (prev.some(q => q.idPregunta === found.idPregunta)) return prev;
        const next = [...prev, found];
        if (!hasManuallyEditedWeights.current) {
          setWeights(distributeWeights(next, 100));
        } else {
          setWeights(w => ({ ...w, [found.idPregunta]: 10 }));
        }
        return next;
      });
      notify.success("Pregunta agregada a las seleccionadas.");
    }
  };

  const moveQuestion = (dragIndex: number, hoverIndex: number) => {
    const newSelected = [...selectedQuestions];
    const draggedItem = newSelected[dragIndex];
    newSelected.splice(dragIndex, 1);
    newSelected.splice(hoverIndex, 0, draggedItem);
    setSelectedQuestions(newSelected);
  };

  const moveUp = (index: number) => {
    if (index === 0) return;
    moveQuestion(index, index - 1);
  };

  const moveDown = (index: number) => {
    if (index === selectedQuestions.length - 1) return;
    moveQuestion(index, index + 1);
  };

  const filteredBank = availableQuestions.filter(q => {
    const matchesSearch = !searchQuery.trim() || 
      q.enunciadoPregunta.toLowerCase().includes(searchQuery.toLowerCase()) || 
      (q.categoria && q.categoria.toLowerCase().includes(searchQuery.toLowerCase()));
    const matchesCategory = !selectedCategory || 
      (q.categoria && q.categoria.toLowerCase() === selectedCategory.toLowerCase());
    return matchesSearch && matchesCategory;
  });

  if (loadingExam) {
    return (
      <div className="flex flex-col items-center justify-center py-24 text-gray-500">
        <Loader2 className="animate-spin mb-3" size={36} style={{ color: colors.primary }} />
        <p className="text-sm font-medium">Cargando información del examen...</p>
      </div>
    );
  }

  return (
    <DndProvider backend={HTML5Backend}>
      <div className="pb-10">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-6">
          <div className="flex items-center gap-3">
            <button onClick={() => navigate(examsListPath)} className="p-2 rounded-lg hover:bg-gray-100 transition-colors">
              <ArrowLeft size={20} style={{ color: colors.textSecondary }} />
            </button>
            <div>
              <h1 className="text-2xl font-bold" style={{ color: colors.textPrimary }}>
                {isEditing ? "Editar Examen Teórico" : "Nuevo Examen Teórico"}
              </h1>
              <p className="text-sm mt-1" style={{ color: colors.textSecondary }}>
                {isEditing ? "Modifica los datos y preguntas del examen" : "Crea un examen a partir del banco de preguntas"}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-3">
            <button 
              type="button"
              onClick={() => navigate(examsListPath)} 
              disabled={saving}
              className="py-2.5 px-4 rounded-xl text-sm font-semibold border transition-colors hover:bg-gray-50"
              style={{ borderColor: colors.border, color: colors.textPrimary }}
            >
              Cancelar
            </button>
            <PrimaryBtn 
              onClick={handleOpenConfirmModal} 
              disabled={saving || hasAttempts}
            >
              {isEditing ? "Guardar Cambios" : "Guardar Examen"}
            </PrimaryBtn>
          </div>
        </div>

        <div className="space-y-6">
            {/* General Data Card */}
            <div className="bg-card p-6 rounded-2xl border" style={{ borderColor: colors.border }}>
              <h2 className="text-lg font-semibold mb-4" style={{ color: colors.textPrimary }}>Datos Generales</h2>
              <div className="space-y-4">
                <div>
                  <label className="block text-sm font-medium mb-1.5" style={{ color: colors.textPrimary }}>Nombre del Examen *</label>
                  <input
                    type="text"
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    placeholder="Ej. Evaluación de Trabajo en Alturas"
                    className="w-full px-4 py-2.5 rounded-xl border text-sm outline-none transition-colors"
                    style={{ borderColor: colors.border }}
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium mb-1.5" style={{ color: colors.textPrimary }}>Descripción *</label>
                  <textarea
                    value={description}
                    onChange={(e) => setDescription(e.target.value)}
                    placeholder="Breve descripción del propósito del examen..."
                    rows={3}
                    className="w-full px-4 py-2.5 rounded-xl border text-sm outline-none resize-none transition-colors"
                    style={{ borderColor: colors.border }}
                  />
                </div>
                <div className="relative" ref={categoryRef}>
                  <label className="block text-sm font-medium mb-1.5" style={{ color: colors.textPrimary }}>
                    Categoría Temática
                  </label>
                  <div className="relative flex items-center">
                    <input
                      type="text"
                      value={category}
                      onChange={(e) => {
                        setCategory(e.target.value);
                        setIsCategoryOpen(true);
                      }}
                      onFocus={() => setIsCategoryOpen(true)}
                      placeholder="Escribe o selecciona una categoría temática..."
                      className="w-full px-4 py-2.5 pr-10 rounded-xl border text-sm outline-none transition-colors"
                      style={{ borderColor: colors.border }}
                    />
                    <button
                      type="button"
                      onClick={() => setIsCategoryOpen(prev => !prev)}
                      className="absolute right-2.5 p-1.5 rounded-lg hover:bg-muted text-gray-400 hover:text-gray-600 transition-colors"
                      tabIndex={-1}
                      title="Mostrar categorías"
                    >
                      <ChevronDown
                        size={16}
                        className={`transition-transform duration-200 ${isCategoryOpen ? 'rotate-180' : ''}`}
                      />
                    </button>
                  </div>

                  {isCategoryOpen && (
                    <div
                      className="absolute left-0 right-0 top-full mt-1 max-h-56 overflow-y-auto rounded-xl border shadow-xl z-50 py-1 bg-card"
                      style={{ borderColor: colors.border }}
                    >
                      {CATEGORIAS_PREGUNTAS_PREDEFINIDAS.filter(cat =>
                        !category.trim() || cat.toLowerCase().includes(category.trim().toLowerCase())
                      ).length > 0 ? (
                        CATEGORIAS_PREGUNTAS_PREDEFINIDAS.filter(cat =>
                          !category.trim() || cat.toLowerCase().includes(category.trim().toLowerCase())
                        ).map(cat => {
                          const isSelected = category.trim().toLowerCase() === cat.toLowerCase();
                          return (
                            <button
                              key={cat}
                              type="button"
                              onClick={() => {
                                setCategory(cat);
                                setIsCategoryOpen(false);
                              }}
                              className={`w-full text-left px-4 py-2 text-sm flex items-center justify-between hover:bg-muted/70 transition-colors ${
                                isSelected ? 'font-medium bg-muted/40' : ''
                              }`}
                              style={{ color: colors.textPrimary }}
                            >
                              <span>{cat}</span>
                              {isSelected && <Check size={14} style={{ color: colors.primary }} />}
                            </button>
                          );
                        })
                      ) : (
                        <div className="px-4 py-2.5 text-xs text-muted-foreground flex items-center justify-between">
                          <span>Categoría personalizada: <strong className="text-foreground">"{category}"</strong></span>
                          <span className="text-[10px] px-1.5 py-0.5 rounded bg-blue-50 text-blue-600 border border-blue-200 font-medium">Válida</span>
                        </div>
                      )}
                    </div>
                  )}
                  <span className="text-xs text-gray-500 mt-1 block">
                    Permite clasificar el examen para facilitar su búsqueda y asignación en programas de capacitación.
                  </span>
                </div>
                <div>
                  <label className="block text-sm font-medium mb-1.5" style={{ color: colors.textPrimary }}>
                    Tiempo Límite (minutos) *
                  </label>
                  <div className="relative">
                    <input
                      type="number"
                      min={1}
                      max={180}
                      value={durationMinutes}
                      onChange={(e) => setDurationMinutes(Math.max(1, parseInt(e.target.value) || 0))}
                      placeholder="Ej. 20"
                      className="w-full px-4 py-2.5 rounded-xl border text-sm outline-none transition-colors"
                      style={{ borderColor: colors.border }}
                    />
                    <span className="absolute right-3.5 top-1/2 -translate-y-1/2 text-xs font-semibold text-gray-400">
                      min
                    </span>
                  </div>
                  <span className="text-xs text-gray-500 mt-1 block">
                    Tiempo máximo que tendrá el usuario para resolver y enviar la evaluación antes del corte automático.
                  </span>
                </div>
                <div>
                  <div className="flex items-center justify-between mb-1.5">
                    <label className="text-sm font-medium" style={{ color: colors.textPrimary }}>
                      Cantidad de Preguntas por Intento (Muestreo Aleatorio)
                    </label>
                    {cantidadPreguntas && selectedQuestions.length > 0 && (
                      <span className="text-xs px-2.5 py-0.5 rounded-full font-medium bg-blue-50 text-blue-700 border border-blue-200">
                        {cantidadPreguntas} de {selectedQuestions.length} preguntas
                      </span>
                    )}
                  </div>
                  <div className="relative">
                    <input
                      type="number"
                      min={1}
                      max={selectedQuestions.length || 100}
                      value={cantidadPreguntas}
                      onChange={(e) => {
                        const val = e.target.value;
                        if (val === "") {
                          setCantidadPreguntas("");
                          if (!hasManuallyEditedWeights.current && selectedQuestions.length > 0) {
                            setWeights(distributeWeights(selectedQuestions, 100, selectedQuestions.length));
                          }
                        } else {
                          const num = parseInt(val);
                          const cleanNum = isNaN(num) ? "" : Math.max(1, num);
                          setCantidadPreguntas(cleanNum);
                          if (!hasManuallyEditedWeights.current && selectedQuestions.length > 0 && typeof cleanNum === "number") {
                            setWeights(distributeWeights(selectedQuestions, 100, cleanNum));
                          }
                        }
                      }}
                      placeholder={`Opcional (por defecto se evalúan todas: ${selectedQuestions.length || 0})`}
                      className="w-full px-4 py-2.5 rounded-xl border text-sm outline-none transition-colors"
                      style={{ borderColor: colors.border }}
                    />
                    <span className="absolute right-3.5 top-1/2 -translate-y-1/2 text-xs font-semibold text-gray-400">
                      preguntas
                    </span>
                  </div>
                  <span className="text-xs text-gray-500 mt-1 block">
                    Si defines un número menor al total (ej. 10 de 40), cada empleado recibirá aleatoriamente esa cantidad de preguntas por intento. Puedes marcar preguntas como <strong>fijas</strong> para que aparezcan siempre.
                  </span>
                  {cantidadPreguntas && Number(cantidadPreguntas) > selectedQuestions.length && (
                    <span className="text-xs text-red-500 mt-1 font-medium block">
                      ⚠️ No puede ser mayor al número total de preguntas seleccionadas ({selectedQuestions.length}).
                    </span>
                  )}
                  {cantidadPreguntas && fixedQuestionIds.size > Number(cantidadPreguntas) && (
                    <span className="text-xs text-red-500 mt-1 font-medium block">
                      ⚠️ Hay {fixedQuestionIds.size} preguntas marcadas como fijas, superando el límite de {cantidadPreguntas} por intento.
                    </span>
                  )}
                </div>

                <div className="pt-2">
                  <FormControlLabel
                    control={<Switch checked={isRandom} onChange={(e) => setIsRandom(e.target.checked)} color="primary" />}
                    label={
                      <div>
                        <span className="text-sm font-medium block" style={{ color: colors.textPrimary }}>Orden Aleatorio de Preguntas</span>
                        <span className="text-xs text-gray-500">Si se activa, las preguntas se barajarán en orden aleatorio en cada intento del empleado.</span>
                      </div>
                    }
                  />
                </div>
              </div>
            </div>

            {/* Questions Selection Panels */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
              {/* Question Bank (Left) */}
              <div className="bg-card p-5 rounded-2xl border flex flex-col h-[600px]" style={{ borderColor: colors.border }}>
                <div className="flex items-center justify-between mb-4">
                  <h3 className="font-semibold flex items-center gap-2" style={{ color: colors.textPrimary }}>
                    Banco de Preguntas
                    <span className="text-xs bg-gray-100 text-gray-600 px-2 py-0.5 rounded-full">{availableQuestions.length}</span>
                  </h3>
                  {/* Botón para crear nueva pregunta desde aquí mismo */}
                  <button
                    onClick={() => setShowQuestionDrawer(true)}
                    className="text-xs font-semibold px-2.5 py-1.5 rounded-lg flex items-center gap-1 border hover:bg-gray-50 transition-colors"
                    style={{ borderColor: colors.primary, color: colors.primary }}
                    title="Crear nueva pregunta y agregarla a este examen"
                  >
                    <Plus size={13} /> Nueva Pregunta
                  </button>
                </div>
                
                <div className="flex gap-2 mb-4">
                  <div className="relative flex-1">
                    <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
                    <input
                      type="text"
                      value={searchQuery}
                      onChange={(e) => setSearchQuery(e.target.value)}
                      placeholder="Buscar pregunta..."
                      className="w-full pl-9 pr-3 py-2 rounded-xl border text-sm outline-none bg-background"
                      style={{ borderColor: colors.border }}
                    />
                  </div>
                  <select
                    value={selectedCategory}
                    onChange={(e) => setSelectedCategory(e.target.value)}
                    className="px-3 py-2 rounded-xl border text-xs font-medium outline-none bg-card max-w-[150px] truncate cursor-pointer"
                    style={{ 
                      borderColor: selectedCategory ? colors.primary : colors.border,
                      color: selectedCategory ? colors.primary : colors.textSecondary 
                    }}
                    title="Filtrar por categoría"
                  >
                    <option value="">Todas</option>
                    {Array.from(new Set([...CATEGORIAS_PREGUNTAS_PREDEFINIDAS, ...availableQuestions.map(q => q.categoria).filter(Boolean)])).sort().map(cat => (
                      <option key={cat} value={cat}>{cat}</option>
                    ))}
                  </select>
                </div>

                <div className="flex-1 overflow-y-auto space-y-2 pr-1">
                  {loadingQuestions ? (
                    <div className="flex flex-col items-center justify-center h-48 text-gray-400">
                      <Loader2 className="animate-spin mb-2" size={24} style={{ color: colors.primary }} />
                      <span className="text-xs">Cargando preguntas...</span>
                    </div>
                  ) : filteredBank.length === 0 ? (
                    <div className="text-center py-10 text-gray-500 text-sm">
                      <p>No se encontraron preguntas</p>
                      <button 
                        onClick={() => setShowQuestionDrawer(true)}
                        className="mt-2 text-xs font-semibold text-blue-600 hover:underline"
                      >
                        Crear una pregunta ahora
                      </button>
                    </div>
                  ) : (
                    filteredBank.map(q => {
                      const isSelected = selectedQuestions.some(sq => sq.idPregunta === q.idPregunta);
                      return (
                        <div 
                          key={q.idPregunta}
                          onClick={() => handleToggleQuestion(q)}
                          className={`p-3 border rounded-xl cursor-pointer transition-colors ${isSelected ? 'bg-blue-50/50 border-blue-200' : 'bg-card hover:bg-gray-50'}`}
                          style={{ borderColor: isSelected ? colors.primary : colors.border }}
                        >
                          <div className="flex gap-3">
                            <div className="mt-0.5">
                              <div className={`w-4 h-4 rounded-sm border flex items-center justify-center ${isSelected ? 'bg-blue-600 border-blue-600' : 'border-gray-300'}`}>
                                {isSelected && <svg width="10" height="8" viewBox="0 0 10 8" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M1 4L3.5 6.5L9 1" stroke="white" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"/></svg>}
                              </div>
                            </div>
                            <div>
                              <p className="text-sm font-medium line-clamp-2" style={{ color: colors.textPrimary }}>{q.enunciadoPregunta}</p>
                              {q.categoria && (
                                <span className="inline-block mt-1.5 text-[11px] px-2 py-0.5 rounded font-medium bg-gray-100 text-gray-600">
                                  {q.categoria}
                                </span>
                              )}
                            </div>
                          </div>
                        </div>
                      )
                    })
                  )}
                </div>
              </div>

              {/* Selected Questions (Right) */}
              <div className="bg-gray-50 p-5 rounded-2xl border flex flex-col h-[600px]" style={{ borderColor: colors.border }}>
                <div className="mb-3">
                  <div className="flex items-center justify-between mb-2">
                    <h3 className="font-semibold flex items-center gap-2" style={{ color: colors.textPrimary }}>
                      <span>Preguntas Seleccionadas</span>
                      <span className="text-xs bg-blue-100 text-blue-700 px-2 py-0.5 rounded-full font-medium">{selectedQuestions.length}</span>
                    </h3>
                    {fixedQuestionIds.size > 0 && (
                      <span className="text-xs bg-amber-100 text-amber-800 border border-amber-300 px-2 py-0.5 rounded-full font-medium flex items-center gap-1">
                        <Pin size={10} className="rotate-45" /> {fixedQuestionIds.size} fijas
                      </span>
                    )}
                  </div>

                  {/* Barra de estado de ponderación y sumatoria */}
                  {selectedQuestions.length > 0 && (
                    <div className="space-y-2">
                      <div className="flex flex-wrap items-center justify-between gap-2 p-2.5 rounded-xl bg-white border" style={{ borderColor: colors.border }}>
                        <div className="flex items-center gap-1.5 flex-wrap">
                          {isValidSum ? (
                            <span className="text-xs px-2.5 py-1 rounded-lg font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200 flex items-center gap-1">
                              <CheckCircle2 size={13} className="text-emerald-600" />
                              {isSampling ? `Intento: ${roundedAttemptScore} pts` : `Suma: ${roundedAttemptScore} pts`}
                            </span>
                          ) : (
                            <span className="text-xs px-2.5 py-1 rounded-lg font-semibold bg-amber-50 text-amber-800 border border-amber-300 flex items-center gap-1" title="El puntaje por intento debe ser 10 o 100 pts">
                              <AlertCircle size={13} className="text-amber-600" />
                              {isSampling ? `Intento: ${roundedAttemptScore} pts (debe ser 10 o 100)` : `Suma: ${roundedAttemptScore} pts (debe ser 10 o 100)`}
                            </span>
                          )}
                          {isSampling && (
                            <span className="text-[11px] font-medium text-gray-500">
                              ({targetAttemptsCount} de {selectedQuestions.length} por intento)
                            </span>
                          )}
                        </div>
                        <div className="flex items-center gap-1">
                          <button
                            type="button"
                            onClick={() => {
                              setWeights(distributeWeights(selectedQuestions, 100));
                              hasManuallyEditedWeights.current = false;
                              notify.success(
                                isSampling
                                  ? `Puntajes distribuidos a 100 pts (${(100 / targetAttemptsCount).toFixed(1)} pts c/u para ${targetAttemptsCount} preguntas por intento)`
                                  : "Puntajes distribuidos a base 100 pts"
                              );
                            }}
                            className="text-[11px] font-semibold px-2 py-1 rounded-lg border bg-gray-50 hover:bg-gray-100 text-gray-700 transition-colors"
                            style={{ borderColor: colors.border }}
                            title={isSampling
                              ? `Distribuir equitativamente asignando ${(100 / targetAttemptsCount).toFixed(1)} pts a cada pregunta para que cada intento sume 100 pts`
                              : "Distribuir equitativamente sumando 100 puntos en total"}
                          >
                            Distribuir 100 pts
                          </button>
                          <button
                            type="button"
                            onClick={() => {
                              setWeights(distributeWeights(selectedQuestions, 10));
                              hasManuallyEditedWeights.current = false;
                              notify.success(
                                isSampling
                                  ? `Puntajes distribuidos a 10 pts (${(10 / targetAttemptsCount).toFixed(1)} pts c/u para ${targetAttemptsCount} preguntas por intento)`
                                  : "Puntajes distribuidos a base 10 pts"
                              );
                            }}
                            className="text-[11px] font-semibold px-2 py-1 rounded-lg border bg-gray-50 hover:bg-gray-100 text-gray-700 transition-colors"
                            style={{ borderColor: colors.border }}
                            title={isSampling
                              ? `Distribuir equitativamente asignando ${(10 / targetAttemptsCount).toFixed(1)} pts a cada pregunta para que cada intento sume 10 pts`
                              : "Distribuir equitativamente sumando 10 puntos en total"}
                          >
                            Distribuir 10 pts
                          </button>
                        </div>
                      </div>
                      {hasInconsistentPoolWeights && (
                        <p className="text-[11px] text-amber-800 bg-amber-50 p-2 rounded-lg border border-amber-200">
                          ⚠️ Las preguntas aleatorias del banco tienen valores distintos. Se recomienda hacer clic en <strong>Distribuir 100 pts</strong> para que cada una tenga {Number((100 / targetAttemptsCount).toFixed(1))} pts y todos los intentos sumen igual.
                        </p>
                      )}
                    </div>
                  )}
                </div>

                <div className="flex-1 overflow-y-auto pr-1">
                  {selectedQuestions.length === 0 ? (
                    <div className="flex flex-col items-center justify-center h-full text-center p-6 text-gray-500">
                      <div className="w-12 h-12 rounded-full bg-gray-100 flex items-center justify-center mb-3">
                        <Plus size={24} className="text-gray-400" />
                      </div>
                      <p className="text-sm font-medium text-gray-700 mb-1">Ninguna pregunta seleccionada</p>
                      <p className="text-xs">Selecciona preguntas del panel izquierdo o crea una nueva para añadirla.</p>
                    </div>
                  ) : (
                    <div>
                      {selectedQuestions.map((q, index) => (
                        <DraggableQuestion
                          key={`${q.idPregunta}-${index}`}
                          index={index}
                          question={q}
                          isFixed={fixedQuestionIds.has(q.idPregunta)}
                          weight={weights[q.idPregunta]}
                          onWeightChange={handleWeightChange}
                          onToggleFixed={handleToggleFixed}
                          moveQuestion={moveQuestion}
                          removeQuestion={(id) => {
                            const nextSelected = selectedQuestions.filter(x => x.idPregunta !== id);
                            setSelectedQuestions(nextSelected);
                            setFixedQuestionIds(prev => {
                              const next = new Set(prev);
                              next.delete(id);
                              return next;
                            });
                            if (!hasManuallyEditedWeights.current && nextSelected.length > 0) {
                              setWeights(distributeWeights(nextSelected, 100));
                            } else {
                              setWeights(prev => {
                                const copy = { ...prev };
                                delete copy[id];
                                return copy;
                              });
                            }
                          }}
                          moveUp={moveUp}
                          moveDown={moveDown}
                          total={selectedQuestions.length}
                        />
                      ))}
                    </div>
                  )}
                </div>
              </div>
            </div>
          {/* Barra de Acciones Inferior */}
          <div className="flex justify-end items-center gap-3 pt-4 border-t" style={{ borderColor: colors.border }}>
            <button 
              type="button"
              onClick={() => navigate(examsListPath)} 
              disabled={saving}
              className="py-2.5 px-5 rounded-xl text-sm font-semibold border transition-colors hover:bg-gray-50"
              style={{ borderColor: colors.border, color: colors.textPrimary }}
            >
              Cancelar
            </button>
            <PrimaryBtn 
              onClick={handleOpenConfirmModal} 
              disabled={saving || hasAttempts}
            >
              {isEditing ? "Guardar Cambios" : "Guardar Examen"}
            </PrimaryBtn>
          </div>
        </div>
      </div>

      {/* Modal de confirmación y resumen del examen */}
      {showConfirmModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-xs">
          <div 
            className="bg-card w-full max-w-lg rounded-2xl border shadow-2xl overflow-hidden flex flex-col max-h-[90vh] animate-in fade-in zoom-in-95 duration-150"
            style={{ borderColor: colors.border }}
          >
            {/* Cabecera del modal */}
            <div className="p-5 border-b flex items-center justify-between bg-muted/20" style={{ borderColor: colors.border }}>
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl bg-blue-50 text-blue-600 flex items-center justify-center font-bold">
                  <ClipboardCheck size={22} style={{ color: colors.primary }} />
                </div>
                <div>
                  <h3 className="text-base font-bold" style={{ color: colors.textPrimary }}>
                    Resumen del Examen
                  </h3>
                  <p className="text-xs text-muted-foreground">
                    Revisa los datos antes de confirmar el guardado
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setShowConfirmModal(false)}
                disabled={saving}
                className="p-1.5 rounded-lg text-gray-400 hover:text-gray-600 hover:bg-gray-100 transition-colors"
              >
                <X size={18} />
              </button>
            </div>

            {/* Cuerpo del modal con el resumen */}
            <div className="p-6 overflow-y-auto space-y-4 text-sm">
              <div className="p-4 rounded-xl bg-muted/30 border space-y-1.5" style={{ borderColor: colors.border }}>
                <span className="text-[11px] font-semibold uppercase tracking-wider text-muted-foreground block">
                  Nombre del Examen
                </span>
                <span className="font-bold text-base block" style={{ color: colors.textPrimary }}>
                  {name}
                </span>
                {description && (
                  <p className="text-xs text-muted-foreground line-clamp-2 pt-1 border-t border-muted/50">
                    {description}
                  </p>
                )}
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div className="p-3 rounded-xl border bg-card" style={{ borderColor: colors.border }}>
                  <span className="text-xs text-muted-foreground block mb-1">Categoría Temática</span>
                  <span className="font-semibold text-xs px-2 py-0.5 rounded-md inline-block bg-muted/60" style={{ color: colors.textPrimary }}>
                    {category.trim() || "Sin categoría"}
                  </span>
                </div>

                <div className="p-3 rounded-xl border bg-card" style={{ borderColor: colors.border }}>
                  <span className="text-xs text-muted-foreground block mb-1">Tiempo Límite</span>
                  <span className="font-semibold text-xs flex items-center gap-1.5" style={{ color: colors.textPrimary }}>
                    <Clock size={14} className="text-blue-500" />
                    {durationMinutes} minutos
                  </span>
                </div>

                <div className="p-3 rounded-xl border bg-card" style={{ borderColor: colors.border }}>
                  <span className="text-xs text-muted-foreground block mb-1">Preguntas en Banco</span>
                  <span className="font-bold text-sm" style={{ color: colors.textPrimary }}>
                    {selectedQuestions.length} seleccionadas
                  </span>
                </div>

                <div className="p-3 rounded-xl border bg-card" style={{ borderColor: colors.border }}>
                  <span className="text-xs text-muted-foreground block mb-1">Preguntas por Intento</span>
                  <span className="font-bold text-sm" style={{ color: colors.primary }}>
                    {cantidadPreguntas ? `${cantidadPreguntas} (Aleatorias)` : `${selectedQuestions.length} (Todas)`}
                  </span>
                </div>

                <div className="p-3 rounded-xl border bg-card" style={{ borderColor: colors.border }}>
                  <span className="text-xs text-muted-foreground block mb-1">Preguntas Obligatorias</span>
                  <span className="font-semibold text-xs flex items-center gap-1 text-amber-700">
                    <Pin size={13} className="rotate-45" />
                    {fixedQuestionIds.size > 0 ? `${fixedQuestionIds.size} fijas` : "Ninguna fija"}
                  </span>
                </div>

                <div className="p-3 rounded-xl border bg-card" style={{ borderColor: colors.border }}>
                  <span className="text-xs text-muted-foreground block mb-1">
                    {isSampling ? "Puntaje por Intento" : "Suma de Puntajes"}
                  </span>
                  <span className={`font-bold text-xs px-2 py-0.5 rounded-full inline-flex items-center gap-1 ${
                    isValidSum ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'
                  }`}>
                    {roundedAttemptScore} pts {isValidSum ? '✓' : '⚠️'}
                  </span>
                  {isSampling && (
                    <span className="text-[10px] text-muted-foreground block mt-0.5">
                      {targetAttemptsCount} preguntas por intento
                    </span>
                  )}
                </div>

                <div className="p-3 rounded-xl border bg-card" style={{ borderColor: colors.border }}>
                  <span className="text-xs text-muted-foreground block mb-1">Orden de Preguntas</span>
                  <span className="font-semibold text-xs" style={{ color: colors.textPrimary }}>
                    {isRandom ? "Aleatorio" : "Fijo"}
                  </span>
                </div>

                <div className="p-3 rounded-xl border bg-card" style={{ borderColor: colors.border }}>
                  <span className="text-xs text-muted-foreground block mb-1">Estado Resultante</span>
                  <span className="font-semibold text-xs px-2 py-0.5 rounded-md text-orange-600 bg-orange-50">
                    {isEditing ? "Edición" : "Borrador"}
                  </span>
                </div>
              </div>
            </div>

            {/* Footer con acciones */}
            <div className="p-4 border-t flex items-center justify-end gap-3 bg-muted/20" style={{ borderColor: colors.border }}>
              <button
                type="button"
                onClick={() => setShowConfirmModal(false)}
                disabled={saving}
                className="py-2.5 px-4 rounded-xl text-sm font-semibold border transition-colors hover:bg-gray-50"
                style={{ borderColor: colors.border, color: colors.textPrimary }}
              >
                Volver a editar
              </button>
              <PrimaryBtn
                onClick={handleConfirmSave}
                disabled={saving}
              >
                {saving ? (
                  <span className="flex items-center gap-2">
                    <Loader2 className="animate-spin" size={16} /> Guardando...
                  </span>
                ) : (
                  isEditing ? "Confirmar y Guardar Cambios" : "Confirmar y Guardar Examen"
                )}
              </PrimaryBtn>
            </div>
          </div>
        </div>
      )}

      {/* Drawer para crear pregunta inline */}
      {showQuestionDrawer && (
        <QuestionDrawer
          onClose={() => setShowQuestionDrawer(false)}
          onSuccess={handleQuestionCreated}
        />
      )}
    </DndProvider>
  );
}
