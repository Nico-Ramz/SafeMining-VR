// @ts-nocheck
import { useState, useEffect, useRef } from "react";
import { X, Plus, Trash2, Check, AlertCircle, Loader2, Minus, Info, ChevronDown } from "lucide-react";
import { PrimaryBtn, SecondaryBtn, colors } from "../shared";
import { notify } from "../../shared/utils/notification";
import { PreguntaService } from "../../services/PreguntaService";
import { CATEGORIAS_PREGUNTAS_PREDEFINIDAS } from "../../types";
import type { IPreguntaListItem, IPreguntaRequest } from "../../types";

interface QuestionForm {
  text: string;
  options: string[];
  correct: number;
  category: string;
}

interface QuestionDrawerProps {
  onClose: () => void;
  onSuccess?: (savedQuestion?: IPreguntaListItem) => void;
  questionToEdit?: IPreguntaListItem;
  viewOnly?: boolean;
}

export function QuestionDrawer({
  onClose,
  onSuccess,
  questionToEdit,
  viewOnly = false,
}: QuestionDrawerProps) {
  const isReadOnly = viewOnly || (questionToEdit ? (questionToEdit.usedIn > 0 || questionToEdit.hasAttempts) : false);
  const [saving, setSaving] = useState(false);
  const [isCategoryOpen, setIsCategoryOpen] = useState(false);
  const categoryRef = useRef<HTMLDivElement>(null);

  const [form, setForm] = useState<QuestionForm>({
    text: "",
    options: ["", "", "", ""],
    correct: 0,
    category: "",
  });

  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (categoryRef.current && !categoryRef.current.contains(event.target as Node)) {
        setIsCategoryOpen(false);
      }
    };
    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, []);

  useEffect(() => {
    if (questionToEdit) {
      const opts = questionToEdit.opciones && questionToEdit.opciones.length > 0
        ? questionToEdit.opciones.map(o => o.textoOpcionPregunta)
        : ["", "", "", ""];
      
      const correctIdx = questionToEdit.opciones
        ? Math.max(0, questionToEdit.opciones.findIndex(o => o.esCorrecta))
        : 0;

      setForm({
        text: questionToEdit.enunciadoPregunta || "",
        options: opts,
        correct: correctIdx,
        category: questionToEdit.categoria || "",
      });
    } else {
      setForm({
        text: "",
        options: ["", "", "", ""],
        correct: 0,
        category: "",
      });
    }
  }, [questionToEdit]);


  const addOption = () => {
    if (form.options.length < 5) {
      setForm(p => ({ ...p, options: [...p.options, ""] }));
    }
  };

  const removeOption = (i: number) => {
    if (form.options.length > 2) {
      setForm(p => {
        const newOptions = p.options.filter((_, idx) => idx !== i);
        const newCorrect = p.correct >= newOptions.length ? 0 : p.correct;
        return { ...p, options: newOptions, correct: newCorrect };
      });
    }
  };

  const updateOption = (i: number, v: string) => {
    setForm(p => ({
      ...p,
      options: p.options.map((o, idx) => (idx === i ? v : o)),
    }));
  };

  const handleSubmit = async () => {
    if (!form.text.trim()) {
      notify.error("El texto de la pregunta es obligatorio");
      return;
    }

    const validOptions = form.options.map(o => o.trim());
    if (validOptions.some(o => !o)) {
      notify.error("Todas las opciones de respuesta deben tener texto");
      return;
    }

    if (validOptions.length < 2 || validOptions.length > 5) {
      notify.error("Debe ingresar entre 2 y 5 opciones de respuesta");
      return;
    }

    try {
      setSaving(true);
      const payload: IPreguntaRequest = {
        enunciadoPregunta: form.text.trim(),
        categoria: form.category.trim() || undefined,
        opciones: form.options.map((opt, index) => ({
          textoOpcionPregunta: opt.trim(),
          esCorrecta: index === form.correct,
          ordenOpcionPregunta: index + 1,
        })),
      };

      let result: IPreguntaListItem;
      if (questionToEdit && questionToEdit.idPregunta) {
        result = await PreguntaService.update(questionToEdit.idPregunta, payload);
        notify.success("Pregunta actualizada correctamente");
      } else {
        result = await PreguntaService.create(payload);
        notify.success("Pregunta creada correctamente en el banco");
      }

      if (onSuccess) onSuccess(result);
      onClose();
    } catch (error: any) {
      console.error("Error al guardar la pregunta:", error);
      notify.error(error, "Error al guardar la pregunta");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex">
      <div className="absolute inset-0 bg-black/40" onClick={onClose} />
      <div className="absolute right-0 top-0 bottom-0 w-[520px] bg-card shadow-2xl flex flex-col z-10">
        <div className="flex items-center justify-between px-6 py-5 border-b" style={{ borderColor: colors.border }}>
          <h3 className="font-semibold" style={{ color: colors.textPrimary }}>
            {isReadOnly ? "Ver Pregunta" : (questionToEdit ? "Editar Pregunta" : "Nueva Pregunta")}
          </h3>
          <button onClick={onClose} className="p-1.5 rounded-lg hover:bg-muted transition-colors" style={{ color: colors.textSecondary }}>
            <X size={18} />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto p-6 space-y-4">
          {!viewOnly && isReadOnly && (
            <div className="bg-amber-500/10 border border-amber-500/30 p-3 rounded-lg flex gap-3 text-sm text-amber-700 dark:text-amber-400">
              <Info size={18} className="shrink-0 mt-0.5" />
              <p>Esta pregunta está vinculada a uno o más exámenes o cuenta con intentos registrados. Para preservar la integridad de los datos, no se puede modificar.</p>
            </div>
          )}

          <div>
            <label className="block text-sm font-medium mb-1" style={{ color: colors.textPrimary }}>
              Texto de la Pregunta *
            </label>
            <textarea
              value={form.text}
              onChange={e => setForm(p => ({ ...p, text: e.target.value }))}
              rows={3}
              placeholder="Ingresa la pregunta aquí..."
              disabled={isReadOnly}
              className={`w-full px-3 py-2.5 rounded-lg border text-sm outline-none resize-none ${isReadOnly ? 'bg-gray-50 text-gray-500 cursor-not-allowed' : ''}`}
              style={{ borderColor: colors.border }}
            />
          </div>

          <div className="relative" ref={categoryRef}>
            <label className="block text-sm font-medium mb-1" style={{ color: colors.textPrimary }}>
              Categoría Temática
            </label>
            <div className="relative flex items-center">
              <input
                type="text"
                value={form.category}
                onChange={e => {
                  setForm(p => ({ ...p, category: e.target.value }));
                  setIsCategoryOpen(true);
                }}
                onFocus={() => setIsCategoryOpen(true)}
                placeholder="Escribe o busca una categoría temática..."
                disabled={isReadOnly}
                className={`w-full px-3 py-2.5 pr-10 rounded-lg border text-sm outline-none transition-all ${
                  isReadOnly ? 'bg-gray-50 text-gray-500 cursor-not-allowed' : 'bg-card'
                }`}
                style={{ borderColor: colors.border, color: colors.textPrimary }}
              />
              {!isReadOnly && (
                <button
                  type="button"
                  onClick={() => setIsCategoryOpen(prev => !prev)}
                  className="absolute right-2 p-1.5 rounded-md hover:bg-muted text-gray-400 hover:text-gray-600 transition-colors"
                  tabIndex={-1}
                  title="Mostrar categorías"
                >
                  <ChevronDown
                    size={16}
                    className={`transition-transform duration-200 ${isCategoryOpen ? 'rotate-180' : ''}`}
                  />
                </button>
              )}
            </div>

            {isCategoryOpen && !isReadOnly && (
              <div
                className="absolute left-0 right-0 top-full mt-1 max-h-60 overflow-y-auto rounded-lg border shadow-xl z-50 py-1 bg-card"
                style={{ borderColor: colors.border }}
              >
                {CATEGORIAS_PREGUNTAS_PREDEFINIDAS.filter(cat =>
                  !form.category.trim() || cat.toLowerCase().includes(form.category.trim().toLowerCase())
                ).length > 0 ? (
                  CATEGORIAS_PREGUNTAS_PREDEFINIDAS.filter(cat =>
                    !form.category.trim() || cat.toLowerCase().includes(form.category.trim().toLowerCase())
                  ).map(cat => {
                    const isSelected = form.category.trim().toLowerCase() === cat.toLowerCase();
                    return (
                      <button
                        key={cat}
                        type="button"
                        onClick={() => {
                          setForm(p => ({ ...p, category: cat }));
                          setIsCategoryOpen(false);
                        }}
                        className={`w-full text-left px-3 py-2 text-sm flex items-center justify-between hover:bg-muted/70 transition-colors ${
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
                  <div className="px-3 py-2.5 text-xs text-muted-foreground flex items-center justify-between">
                    <span>Categoría personalizada: <strong className="text-foreground">"{form.category}"</strong></span>
                    <span className="text-[10px] px-1.5 py-0.5 rounded bg-blue-50 text-blue-600 border border-blue-200 font-medium">Válida</span>
                  </div>
                )}
              </div>
            )}
          </div>

          <div>
            <div className="flex items-center justify-between mb-2">
              <label className="text-sm font-medium" style={{ color: colors.textPrimary }}>
                Opciones de Respuesta *
              </label>
              {!isReadOnly && form.options.length < 5 && (
                <button onClick={addOption} className="text-xs font-medium flex items-center gap-1" style={{ color: colors.primary }}>
                  <Plus size={12} /> Añadir opción
                </button>
              )}
            </div>

            <div className="space-y-2">
              {form.options.map((opt, i) => (
                <div key={i} className="flex items-center gap-2">
                  <input
                    type="radio"
                    name="correctOption"
                    checked={form.correct === i}
                    onChange={() => setForm(p => ({ ...p, correct: i }))}
                    disabled={isReadOnly}
                    style={{ accentColor: colors.success }}
                    title="Marcar como respuesta correcta"
                  />
                  <input
                    value={opt}
                    onChange={e => updateOption(i, e.target.value)}
                    placeholder={`Opción ${i + 1}`}
                    disabled={isReadOnly}
                    className={`flex-1 px-3 py-2 rounded-lg border text-sm outline-none ${isReadOnly ? 'bg-gray-50 text-gray-500 cursor-not-allowed' : ''}`}
                    style={{
                      borderColor: form.correct === i ? colors.success : colors.border,
                      borderWidth: form.correct === i ? "2px" : "1px",
                    }}
                  />
                  {!isReadOnly && form.options.length > 2 && (
                    <button onClick={() => removeOption(i)} className="p-1 rounded hover:bg-red-50">
                      <Minus size={14} style={{ color: colors.error }} />
                    </button>
                  )}
                </div>
              ))}
            </div>
            {!isReadOnly && (
              <p className="text-xs mt-2" style={{ color: colors.textSecondary }}>
                Selecciona el botón circular junto a la respuesta correcta (se resaltará en verde)
              </p>
            )}
          </div>
        </div>

        <div className="px-6 py-4 border-t flex justify-end gap-3" style={{ borderColor: colors.border }}>
          {isReadOnly ? (
            <PrimaryBtn onClick={onClose}>Cerrar</PrimaryBtn>
          ) : (
            <>
              <button
                onClick={onClose}
                disabled={saving}
                className="px-4 py-2 rounded-lg border text-sm font-medium"
                style={{ borderColor: colors.border, color: colors.textSecondary }}
              >
                Cancelar
              </button>
              <PrimaryBtn onClick={handleSubmit} disabled={saving}>
                {saving ? "Guardando..." : (questionToEdit ? "Guardar Cambios" : "Guardar Pregunta")}
              </PrimaryBtn>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
