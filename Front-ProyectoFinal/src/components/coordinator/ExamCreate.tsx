// @ts-nocheck
import { useState, useEffect, useCallback, useRef } from "react";
import { useNavigate, useParams, useLocation } from "react-router-dom";
import { ArrowLeft, Search, Plus, Trash2, GripVertical, ChevronUp, ChevronDown, Loader2, Check } from "lucide-react";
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
  moveQuestion, 
  removeQuestion, 
  moveUp, 
  moveDown, 
  total 
}: { 
  question: IPreguntaListItem; 
  index: number; 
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
      className={`p-4 bg-card border rounded-xl flex gap-3 items-center ${isDragging ? 'opacity-50' : 'opacity-100'} mb-2`}
      style={{ borderColor: colors.border }}
    >
      <div className="cursor-grab text-gray-400">
        <GripVertical size={20} />
      </div>
      <div className="flex-1 min-w-0">
        <p className="text-sm font-medium line-clamp-2" style={{ color: colors.textPrimary }}>{question.enunciadoPregunta}</p>
        <div className="flex gap-2 mt-1">
          {question.categoria && (
            <span className="text-xs px-2 py-0.5 rounded-md font-medium" style={{ backgroundColor: `color-mix(in srgb, ${colors.primary} 8%, transparent)`, color: colors.primary }}>
              {question.categoria}
            </span>
          )}
        </div>
      </div>
      <div className="flex items-center gap-1">
        <div className="flex flex-col gap-0.5 mr-2">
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
  const [searchQuery, setSearchQuery] = useState("");
  const [selectedCategory, setSelectedCategory] = useState("");
  
  const [availableQuestions, setAvailableQuestions] = useState<IPreguntaListItem[]>([]);
  const [loadingQuestions, setLoadingQuestions] = useState<boolean>(true);
  const [selectedQuestions, setSelectedQuestions] = useState<IPreguntaListItem[]>([]);
  const [saving, setSaving] = useState(false);
  const [loadingExam, setLoadingExam] = useState<boolean>(isEditing);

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
            const attemptsExist = Boolean(exam.hasAttempts || exam.canEdit === false);
            setHasAttempts(attemptsExist);
            if (attemptsExist) {
              notify.error("Este examen ya fue rendido por usuarios y no puede ser modificado.");
            }
            if (exam.preguntasDetalle && exam.preguntasDetalle.length > 0) {
              const unique = Array.from(new Map(exam.preguntasDetalle.map(q => [q.idPregunta, q])).values());
              setSelectedQuestions(unique);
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

  const handleSave = async () => {
    if (hasAttempts) {
      notify.error("No se puede guardar cambios: el examen ya fue rendido por usuarios.");
      return;
    }
    if (!name.trim()) {
      notify.error("El nombre del examen es obligatorio");
      return;
    }
    if (!description.trim()) {
      notify.error("La descripción es obligatoria");
      return;
    }
    if (!durationMinutes || durationMinutes <= 0) {
      notify.error("El tiempo límite debe ser mayor a 0 minutos");
      return;
    }
    if (selectedQuestions.length === 0) {
      notify.error("Debe seleccionar al menos 1 pregunta");
      return;
    }

    try {
      setSaving(true);
      const payload: IExamenCreateRequest = {
        nombreExamen: name.trim(),
        descripcionExamen: description.trim(),
        categoria: category.trim() || undefined,
        categoriaExamen: category.trim() || undefined,
        tiempoLimiteExamen: Number(durationMinutes),
        ordenAleatorio: isRandom,
        preguntasIds: selectedQuestions.map(q => q.idPregunta)
      };

      if (isEditing && id) {
        await ExamenService.update(id, payload);
        notify.success("Examen actualizado correctamente");
      } else {
        await ExamenService.create(payload);
        notify.success("Examen creado correctamente en estado Borrador");
      }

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
      setSelectedQuestions(selectedQuestions.filter(q => q.idPregunta !== question.idPregunta));
    } else {
      setSelectedQuestions([...selectedQuestions, question]);
    }
  };

  const handleQuestionCreated = async (newQuestion?: IPreguntaListItem) => {
    const updatedQuestions = await loadQuestions();
    if (newQuestion) {
      const found = updatedQuestions.find(q => q.idPregunta === newQuestion.idPregunta) || newQuestion;
      setSelectedQuestions(prev => {
        if (prev.some(q => q.idPregunta === found.idPregunta)) return prev;
        return [...prev, found];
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
        <div className="flex items-center gap-3 mb-6">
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

        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="lg:col-span-2 space-y-6">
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
                <div className="pt-2">
                  <FormControlLabel
                    control={<Switch checked={isRandom} onChange={(e) => setIsRandom(e.target.checked)} color="primary" />}
                    label={
                      <div>
                        <span className="text-sm font-medium block" style={{ color: colors.textPrimary }}>Orden Aleatorio de Preguntas</span>
                        <span className="text-xs text-gray-500">Si se activa, las preguntas se mostrarán en orden aleatorio en cada intento del empleado.</span>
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
                <h3 className="font-semibold mb-4 flex items-center justify-between" style={{ color: colors.textPrimary }}>
                  <span>Preguntas Seleccionadas</span>
                  <span className="text-xs bg-blue-100 text-blue-700 px-2 py-0.5 rounded-full font-medium">{selectedQuestions.length}</span>
                </h3>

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
                          moveQuestion={moveQuestion}
                          removeQuestion={(id) => setSelectedQuestions(prev => prev.filter(x => x.idPregunta !== id))}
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
          </div>

          {/* Action Sidebar */}
          <div className="space-y-6">
            <div className="bg-card p-6 rounded-2xl border sticky top-6" style={{ borderColor: colors.border }}>
              <h3 className="font-semibold mb-4" style={{ color: colors.textPrimary }}>Resumen del Examen</h3>
              
              <div className="space-y-3 mb-6 text-sm">
                <div className="flex justify-between">
                  <span style={{ color: colors.textSecondary }}>Preguntas totales:</span>
                  <span className="font-medium" style={{ color: colors.textPrimary }}>{selectedQuestions.length}</span>
                </div>
                <div className="flex justify-between">
                  <span style={{ color: colors.textSecondary }}>Orden:</span>
                  <span className="font-medium" style={{ color: colors.textPrimary }}>{isRandom ? "Aleatorio" : "Fijo"}</span>
                </div>
                <div className="flex justify-between">
                  <span style={{ color: colors.textSecondary }}>Estado:</span>
                  <span className="font-medium text-orange-600 bg-orange-50 px-2 py-0.5 rounded-md">
                    {isEditing ? "Edición" : "Borrador"}
                  </span>
                </div>
              </div>

              <div className="flex flex-col gap-3">
                <PrimaryBtn onClick={handleSave} disabled={saving || hasAttempts} className="w-full justify-center">
                  {saving ? "Guardando..." : (isEditing ? (hasAttempts ? "Examen no editable (con intentos)" : "Guardar Cambios") : "Guardar Examen")}
                </PrimaryBtn>
                <button 
                  onClick={() => navigate(examsListPath)} 
                  disabled={saving}
                  className="w-full py-2.5 px-4 rounded-xl text-sm font-semibold border transition-colors hover:bg-gray-50"
                  style={{ borderColor: colors.border, color: colors.textPrimary }}
                >
                  Cancelar
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>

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
