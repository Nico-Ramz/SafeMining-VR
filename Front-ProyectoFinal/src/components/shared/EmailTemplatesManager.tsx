import { useState, useEffect, useRef } from "react";
import {
  PlantillaCorreoService,
  PlantillaCorreoDto
} from "../../services/PlantillaCorreoService";
import { notify } from "../../shared/utils/notification";
import {
  Mail,
  RotateCcw,
  Save,
  CheckCircle2,
  Sparkles,
  Eye,
  Code2,
  Check,
  UserPlus,
  UserCheck,
  Award,
  AlertTriangle,
  RotateCcw as ReattemptIcon,
  UserMinus,
  Key,
  Bold,
  Italic,
  Underline,
  List,
  ListOrdered,
  Eraser,
  Undo,
  Redo,
  HelpCircle,
  FileEdit,
  Plus
} from "lucide-react";

interface EmailTemplatesManagerProps {
  mode: "admin" | "company";
}

interface VariableMeta {
  tag: string;
  label: string;
  description: string;
  sample: string;
  icon: string;
}

const KNOWN_VARIABLES: Record<string, VariableMeta> = {
  "{{nombreEmpleado}}": {
    tag: "{{nombreEmpleado}}",
    label: "Nombre del Alumno / Empleado",
    description: "Nombre y apellido del usuario o capacitado asignado",
    sample: "Juan Carlos Pérez",
    icon: "👤"
  },
  "{{nombreCoordinador}}": {
    tag: "{{nombreCoordinador}}",
    label: "Coordinador Responsable",
    description: "Nombre del coordinador o instructor a cargo del programa",
    sample: "Ing. Pablo Salgado",
    icon: "👔"
  },
  "{{nombrePrograma}}": {
    tag: "{{nombrePrograma}}",
    label: "Nombre del Programa",
    description: "Título oficial del programa de capacitación",
    sample: "Operación Segura de Camión Minero CAT 797F",
    icon: "📘"
  },
  "{{empresa}}": {
    tag: "{{empresa}}",
    label: "Nombre de la Empresa",
    description: "Razón social de la organización minera",
    sample: "Minera Andina S.A.",
    icon: "🏢"
  },
  "{{simulacionesCount}}": {
    tag: "{{simulacionesCount}}",
    label: "Cantidad de Simulaciones VR",
    description: "Número total de escenarios prácticos VR incluidos",
    sample: "3",
    icon: "🥽"
  },
  "{{examenesCount}}": {
    tag: "{{examenesCount}}",
    label: "Cantidad de Evaluaciones",
    description: "Número total de exámenes teóricos del programa",
    sample: "1",
    icon: "📝"
  },
  "{{fechaLimite}}": {
    tag: "{{fechaLimite}}",
    label: "Fecha Límite Estimada",
    description: "Plazo límite sugerido para completar el programa",
    sample: "28 de Octubre, 2026",
    icon: "⏰"
  },
  "{{fechaInicio}}": {
    tag: "{{fechaInicio}}",
    label: "Fecha de Inicio",
    description: "Fecha fijada para el comienzo de las actividades",
    sample: "15 de Octubre, 2026",
    icon: "📅"
  },
  "{{fechaFin}}": {
    tag: "{{fechaFin}}",
    label: "Fecha de Cierre",
    description: "Fecha programada de culminación del programa",
    sample: "15 de Noviembre, 2026",
    icon: "🏁"
  },
  "{{notaFinal}}": {
    tag: "{{notaFinal}}",
    label: "Calificación Final",
    description: "Puntaje final obtenido sobre 100 puntos",
    sample: "95",
    icon: "🏆"
  },
  "{{codigo}}": {
    tag: "{{codigo}}",
    label: "Código de Seguridad / Acceso",
    description: "PIN numérico temporal de recuperación o acceso",
    sample: "849201",
    icon: "🔐"
  },
  "{{minutosExpiracion}}": {
    tag: "{{minutosExpiracion}}",
    label: "Minutos de Validez",
    description: "Tiempo antes de que expire el código",
    sample: "10",
    icon: "⏱️"
  },
  "{{plataforma}}": {
    tag: "{{plataforma}}",
    label: "Nombre de la Plataforma",
    description: "Nombre comercial del sistema",
    sample: "SafeMining VR",
    icon: "🌐"
  }
};

export function EmailTemplatesManager({ mode }: EmailTemplatesManagerProps) {
  const [templates, setTemplates] = useState<PlantillaCorreoDto[]>([]);
  const [selectedType, setSelectedType] = useState<string>("");
  const [formData, setFormData] = useState<{
    asunto: string;
    tituloEncabezado: string;
    cuerpoHtml: string;
  }>({
    asunto: "",
    tituloEncabezado: "",
    cuerpoHtml: ""
  });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [activeTab, setActiveTab] = useState<"visual" | "preview" | "code">("visual");
  const [insertedVarTag, setInsertedVarTag] = useState<string | null>(null);
  const [showResetConfirm, setShowResetConfirm] = useState(false);
  const [resetting, setResetting] = useState(false);

  const editorRef = useRef<HTMLDivElement>(null);
  const savedSelectionRef = useRef<Range | null>(null);
  const lastLoadedTypeRef = useRef<string>("");

  useEffect(() => {
    loadTemplates();
  }, [mode]);

  const loadTemplates = async () => {
    try {
      setLoading(true);
      const data =
        mode === "admin"
          ? await PlantillaCorreoService.getBaseTemplates()
          : await PlantillaCorreoService.getCompanyTemplates();

      setTemplates(data);
      if (data.length > 0) {
        const initial = selectedType
          ? data.find((t) => t.tipoCorreo === selectedType) || data[0]
          : data[0];
        selectTemplate(initial);
      }
    } catch (err: any) {
      notify.error(err, "Error al cargar las plantillas de correo");
    } finally {
      setLoading(false);
    }
  };

  const selectTemplate = (template: PlantillaCorreoDto) => {
    setSelectedType(template.tipoCorreo);
    const newForm = {
      asunto: template.asunto || "",
      tituloEncabezado: template.tituloEncabezado || "",
      cuerpoHtml: template.cuerpoHtml || ""
    };
    setFormData(newForm);
    lastLoadedTypeRef.current = template.tipoCorreo;

    if (editorRef.current) {
      editorRef.current.innerHTML = newForm.cuerpoHtml;
    }
  };

  const currentTemplate = templates.find((t) => t.tipoCorreo === selectedType);

  // Inicializar o cambiar plantilla en el editor sin tocar el DOM mientras se tipea
  useEffect(() => {
    if (editorRef.current && selectedType && selectedType !== lastLoadedTypeRef.current) {
      editorRef.current.innerHTML = formData.cuerpoHtml || "";
      lastLoadedTypeRef.current = selectedType;
    }
  }, [selectedType, formData.cuerpoHtml]);

  const handleTabChange = (newTab: "visual" | "preview" | "code") => {
    if (activeTab === "code" && newTab !== "code" && editorRef.current) {
      editorRef.current.innerHTML = formData.cuerpoHtml;
    }
    setActiveTab(newTab);
  };

  const handleEditorInput = () => {
    if (editorRef.current) {
      const html = editorRef.current.innerHTML;
      setFormData((prev) => ({ ...prev, cuerpoHtml: html }));
    }
  };

  // Guardar y restaurar la selección de texto para no perder la posición al usar la barra de herramientas
  const saveSelection = () => {
    const sel = window.getSelection();
    if (sel && sel.rangeCount > 0) {
      savedSelectionRef.current = sel.getRangeAt(0);
    }
  };

  const restoreSelection = () => {
    if (savedSelectionRef.current) {
      const sel = window.getSelection();
      if (sel) {
        sel.removeAllRanges();
        sel.addRange(savedSelectionRef.current);
      }
    }
  };

  const execFormat = (cmd: string, val: string | undefined = undefined) => {
    if (editorRef.current) {
      editorRef.current.focus();
      restoreSelection();
      document.execCommand(cmd, false, val);
      saveSelection();
      handleEditorInput();
    }
  };

  const insertVariableAtCursor = (variableTag: string) => {
    if (activeTab === "code") {
      setFormData((prev) => ({
        ...prev,
        cuerpoHtml: prev.cuerpoHtml + " " + variableTag
      }));
      setInsertedVarTag(variableTag);
      setTimeout(() => setInsertedVarTag(null), 1800);
      notify.success(`Dato ${variableTag} insertado`);
      return;
    }

    if (editorRef.current) {
      editorRef.current.focus();
      restoreSelection();

      // Intentar insertar como texto
      const success = document.execCommand("insertText", false, variableTag);
      if (!success) {
        // Fallback manual al final si no hay selección
        editorRef.current.innerHTML += ` ${variableTag}`;
      }

      saveSelection();
      handleEditorInput();
      setInsertedVarTag(variableTag);
      setTimeout(() => setInsertedVarTag(null), 1800);
      notify.success(`Dato ${variableTag} insertado en el texto`);
    }
  };

  const handleSave = async () => {
    if (!selectedType) return;
    if (!formData.asunto.trim() || !formData.tituloEncabezado.trim() || !formData.cuerpoHtml.trim()) {
      notify.error("Todos los campos (asunto, título y cuerpo) son requeridos.");
      return;
    }

    try {
      setSaving(true);
      let updated: PlantillaCorreoDto;
      if (mode === "admin") {
        updated = await PlantillaCorreoService.updateBaseTemplate(selectedType, formData);
        notify.success("Plantilla base del sistema guardada con éxito");
      } else {
        updated = await PlantillaCorreoService.updateCompanyTemplate(selectedType, formData);
        notify.success("Plantilla personalizada guardada para tu empresa");
      }

      setTemplates((prev) =>
        prev.map((t) => (t.tipoCorreo === selectedType ? updated : t))
      );
    } catch (err: any) {
      notify.error(err, "Error al guardar los cambios en la plantilla");
    } finally {
      setSaving(false);
    }
  };

  const handleConfirmReset = async () => {
    if (!selectedType || mode !== "company") return;

    try {
      setResetting(true);
      const restored = await PlantillaCorreoService.resetCompanyTemplate(selectedType);
      notify.success("Plantilla restaurada a la sugerencia base del sistema");
      setTemplates((prev) =>
        prev.map((t) => (t.tipoCorreo === selectedType ? restored : t))
      );
      selectTemplate(restored);
      setShowResetConfirm(false);
    } catch (err: any) {
      notify.error(err, "Error al restaurar la plantilla");
    } finally {
      setResetting(false);
    }
  };

  const getTemplateIcon = (tipo: string) => {
    switch (tipo) {
      case "ASIGNACION_EMPLEADO":
        return <UserPlus className="w-5 h-5 text-blue-600 dark:text-blue-400" />;
      case "ASIGNACION_COORDINADOR":
        return <UserCheck className="w-5 h-5 text-purple-600 dark:text-purple-400" />;
      case "PROGRAMA_APROBADO":
        return <Award className="w-5 h-5 text-amber-600 dark:text-amber-400" />;
      case "PROGRAMA_FINALIZADO_COORDINADOR":
        return <CheckCircle2 className="w-5 h-5 text-emerald-600 dark:text-emerald-400" />;
      case "PROGRAMA_REPROBADO":
      case "PROGRAMA_REPROBADO_COORDINADOR":
        return <AlertTriangle className="w-5 h-5 text-rose-600 dark:text-rose-400" />;
      case "INTENTOS_HABILITADOS":
        return <ReattemptIcon className="w-5 h-5 text-cyan-600 dark:text-cyan-400" />;
      case "ASIGNACION_REVOCADA":
        return <UserMinus className="w-5 h-5 text-gray-600 dark:text-gray-400" />;
      case "RECUPERACION_CONTRASENA":
        return <Key className="w-5 h-5 text-indigo-600 dark:text-indigo-400" />;
      default:
        return <Mail className="w-5 h-5 text-blue-600 dark:text-blue-400" />;
    }
  };

  // Simulación en tiempo real reemplazando variables por datos de prueba
  const renderSimulatedPreview = () => {
    let subject = formData.asunto;
    let title = formData.tituloEncabezado;
    let body = formData.cuerpoHtml;

    Object.entries(KNOWN_VARIABLES).forEach(([key, meta]) => {
      const reg = new RegExp(key.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"), "g");
      subject = subject.replace(reg, meta.sample);
      title = title.replace(reg, meta.sample);
      body = body.replace(reg, meta.sample);
    });

    return { subject, title, body };
  };

  const simulated = renderSimulatedPreview();

  // Lista de variables aplicables para la plantilla seleccionada
  const availableVars = currentTemplate?.variablesDisponibles
    ? currentTemplate.variablesDisponibles
        .split(",")
        .map((s) => s.trim())
        .filter(Boolean)
        .map((tag) => {
          return (
            KNOWN_VARIABLES[tag] || {
              tag,
              label: tag.replace(/[{}]/g, ""),
              description: "Dato dinámico del sistema",
              sample: "Ejemplo",
              icon: "🏷️"
            }
          );
        })
    : [];

  return (
    <div className="space-y-6">
      {/* Banner Explicativo */}
      <div className="bg-gradient-to-r from-blue-50 to-indigo-50 dark:from-blue-950/20 dark:to-indigo-950/20 p-5 rounded-2xl border border-blue-200/60 dark:border-blue-900/40 flex items-start gap-4">
        <div className="p-2.5 rounded-xl bg-blue-600 text-white shadow-xs">
          <Sparkles className="w-5 h-5" />
        </div>
        <div>
          <h3 className="text-sm font-bold text-gray-900 dark:text-white">
            {mode === "admin"
              ? "Plantillas Base de Correo para el Sistema"
              : "Personalización de Plantillas de Correo para tu Empresa"}
          </h3>
          <p className="text-xs text-gray-600 dark:text-gray-300 mt-1 leading-relaxed">
            {mode === "admin"
              ? "Edita las plantillas oficiales que se enviarán por defecto a los usuarios de todas las empresas. No necesitas programar: redacta el mensaje con el editor visual y haz clic en los datos dinámicos (nombre, programa, etc.) para que se autocompleten."
              : "Modifica libremente el texto de los correos que reciben tus alumnos y coordinadores. Podrás redactar los mensajes como en un procesador de texto normal y restaurar la sugerencia base del sistema en cualquier momento."}
          </p>
        </div>
      </div>

      {loading ? (
        <div className="flex items-center justify-center p-16">
          <div className="animate-spin rounded-full h-10 w-10 border-b-2 border-blue-600"></div>
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
          {/* Columna Izquierda: Selector de Plantillas */}
          <div className="lg:col-span-4 space-y-3">
            <h4 className="text-xs font-bold uppercase tracking-wider text-muted-foreground px-1">
              Tipos de Correo ({templates.length})
            </h4>

            <div className="space-y-2">
              {templates.map((t) => {
                const isSelected = t.tipoCorreo === selectedType;
                return (
                  <button
                    key={t.tipoCorreo}
                    type="button"
                    onClick={() => selectTemplate(t)}
                    className={`w-full text-left p-4 rounded-xl border transition-all cursor-pointer flex items-start gap-3.5 ${
                      isSelected
                        ? "bg-blue-50/80 dark:bg-blue-950/40 border-blue-500 shadow-sm ring-1 ring-blue-500/20"
                        : "bg-card hover:bg-muted/40 border-border hover:border-gray-300 dark:hover:border-gray-700"
                    }`}
                  >
                    <div className="p-2 rounded-lg bg-white dark:bg-gray-800 shadow-2xs mt-0.5">
                      {getTemplateIcon(t.tipoCorreo)}
                    </div>
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center justify-between gap-1">
                        <span className="font-semibold text-sm truncate text-gray-900 dark:text-white">
                          {t.nombreDescriptivo}
                        </span>
                      </div>
                      <p className="text-xs text-muted-foreground line-clamp-2 mt-1">
                        {t.descripcion}
                      </p>

                      {mode === "company" && (
                        <div className="mt-2.5">
                          {t.esPersonalizada ? (
                            <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10px] font-semibold bg-emerald-100 text-emerald-800 dark:bg-emerald-950/60 dark:text-emerald-300">
                              <CheckCircle2 className="w-3 h-3" />
                              Personalizado por tu empresa
                            </span>
                          ) : (
                            <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10px] font-semibold bg-blue-100 text-blue-800 dark:bg-blue-950/60 dark:text-blue-300">
                              <Sparkles className="w-3 h-3" />
                              Sugerencia oficial del sistema
                            </span>
                          )}
                        </div>
                      )}
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Columna Derecha: Editor y Previsualización */}
          <div className="lg:col-span-8 space-y-6">
            {currentTemplate && (
              <div className="bg-card rounded-2xl border border-gray-200 dark:border-gray-800 p-6 md:p-8 shadow-xs space-y-6">
                {/* Header del Editor */}
                <div className="flex flex-wrap items-center justify-between gap-4 pb-4 border-b border-border">
                  <div className="flex items-center gap-3">
                    <div className="p-2.5 rounded-xl bg-blue-100 dark:bg-blue-950/40 text-blue-600">
                      {getTemplateIcon(currentTemplate.tipoCorreo)}
                    </div>
                    <div>
                      <h3 className="text-lg font-bold text-gray-900 dark:text-white">
                        {currentTemplate.nombreDescriptivo}
                      </h3>
                      <p className="text-xs text-muted-foreground">
                        {currentTemplate.descripcion}
                      </p>
                    </div>
                  </div>

                  <div className="flex items-center gap-2">
                    {mode === "company" && currentTemplate.esPersonalizada && (
                      <button
                        type="button"
                        onClick={() => setShowResetConfirm(true)}
                        disabled={saving || resetting}
                        className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold rounded-lg border border-amber-300 text-amber-700 dark:border-amber-800 dark:text-amber-400 hover:bg-amber-50 dark:hover:bg-amber-950/30 transition-colors cursor-pointer"
                        title="Restaurar al modelo sugerido por el administrador de sistema"
                      >
                        <RotateCcw className="w-3.5 h-3.5" />
                        Restaurar Sugerencia Base
                      </button>
                    )}

                    <button
                      type="button"
                      onClick={handleSave}
                      disabled={saving}
                      className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl text-white font-semibold text-xs shadow-xs transition-all active:scale-[0.99] cursor-pointer bg-blue-600 hover:bg-blue-700"
                    >
                      <Save className="w-4 h-4" />
                      {saving ? "Guardando..." : "Guardar Plantilla"}
                    </button>
                  </div>
                </div>

                {/* Campos de Edición */}
                <div className="space-y-6">
                  {/* Asunto */}
                  <div>
                    <label className="block text-xs font-bold uppercase tracking-wider mb-1.5 text-gray-800 dark:text-gray-200">
                      Asunto del Correo (Lo que se ve en la bandeja de entrada)
                    </label>
                    <div className="relative">
                      <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-gray-400">
                        <Mail className="w-4 h-4" />
                      </div>
                      <input
                        type="text"
                        value={formData.asunto}
                        onChange={(e) =>
                          setFormData((prev) => ({ ...prev, asunto: e.target.value }))
                        }
                        className="w-full pl-10 pr-4 py-2.5 rounded-xl border text-sm bg-card outline-none transition-colors border-gray-300 dark:border-gray-700 focus:border-blue-500 font-medium"
                        placeholder="Ej. Nuevo Programa Asignado: {{nombrePrograma}}"
                      />
                    </div>
                  </div>

                  {/* Título de Encabezado */}
                  <div>
                    <label className="block text-xs font-bold uppercase tracking-wider mb-1.5 text-gray-800 dark:text-gray-200">
                      Título Destacado del Mensaje
                    </label>
                    <input
                      type="text"
                      value={formData.tituloEncabezado}
                      onChange={(e) =>
                        setFormData((prev) => ({
                          ...prev,
                          tituloEncabezado: e.target.value
                        }))
                      }
                      className="w-full px-4 py-2.5 rounded-xl border text-sm bg-card outline-none transition-colors border-gray-300 dark:border-gray-700 focus:border-blue-500 font-medium"
                      placeholder="Ej. Has sido asignado a un nuevo programa de capacitación"
                    />
                    <p className="text-[11px] text-muted-foreground mt-1">
                      Aparece en letras grandes y en negrita arriba del cuerpo del mensaje.
                    </p>
                  </div>

                  {/* PESTAÑAS DE EDICIÓN: Visual, Vista Previa, Código */}
                  <div className="space-y-2">
                    <div className="flex flex-wrap items-center justify-between gap-2 pb-1">
                      <label className="block text-xs font-bold uppercase tracking-wider text-gray-800 dark:text-gray-200">
                        Contenido del Correo
                      </label>
                      <div className="flex rounded-lg border border-border p-0.5 bg-muted/20">
                        <button
                          type="button"
                          onClick={() => handleTabChange("visual")}
                          className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-md text-xs transition-all cursor-pointer ${
                            activeTab === "visual"
                              ? "bg-white dark:bg-gray-800 text-blue-600 shadow-2xs font-semibold"
                              : "text-muted-foreground hover:text-foreground"
                          }`}
                        >
                          <FileEdit className="w-3.5 h-3.5" />
                          Editor Visual (Redacción)
                        </button>
                        <button
                          type="button"
                          onClick={() => handleTabChange("preview")}
                          className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-md text-xs transition-all cursor-pointer ${
                            activeTab === "preview"
                              ? "bg-white dark:bg-gray-800 text-blue-600 shadow-2xs font-semibold"
                              : "text-muted-foreground hover:text-foreground"
                          }`}
                        >
                          <Eye className="w-3.5 h-3.5" />
                          Vista Previa Real
                        </button>
                        <button
                          type="button"
                          onClick={() => handleTabChange("code")}
                          className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-md text-xs transition-all cursor-pointer ${
                            activeTab === "code"
                              ? "bg-white dark:bg-gray-800 text-blue-600 shadow-2xs font-semibold"
                              : "text-muted-foreground hover:text-foreground"
                          }`}
                        >
                          <Code2 className="w-3.5 h-3.5" />
                          Modo Avanzado (HTML)
                        </button>
                      </div>
                    </div>

                    {/* VISTA 1: EDITOR VISUAL WYSIWYG */}
                    <div className={activeTab === "visual" ? "block" : "hidden"}>
                      <div className="rounded-2xl border border-gray-300 dark:border-gray-700 bg-white dark:bg-gray-900 shadow-xs overflow-hidden">
                        {/* Barra de herramientas estilo procesador de texto */}
                        <div className="p-2.5 bg-gray-50 dark:bg-gray-800/60 border-b border-gray-200 dark:border-gray-700/80 flex flex-wrap items-center gap-1.5 select-none">
                          <button
                            type="button"
                            onMouseDown={(e) => {
                              e.preventDefault();
                              execFormat("bold");
                            }}
                            className="p-1.5 rounded-lg hover:bg-gray-200 dark:hover:bg-gray-700 text-gray-700 dark:text-gray-200 transition-colors cursor-pointer"
                            title="Negrita"
                          >
                            <Bold className="w-4 h-4" />
                          </button>
                          <button
                            type="button"
                            onMouseDown={(e) => {
                              e.preventDefault();
                              execFormat("italic");
                            }}
                            className="p-1.5 rounded-lg hover:bg-gray-200 dark:hover:bg-gray-700 text-gray-700 dark:text-gray-200 transition-colors cursor-pointer"
                            title="Cursiva"
                          >
                            <Italic className="w-4 h-4" />
                          </button>
                          <button
                            type="button"
                            onMouseDown={(e) => {
                              e.preventDefault();
                              execFormat("underline");
                            }}
                            className="p-1.5 rounded-lg hover:bg-gray-200 dark:hover:bg-gray-700 text-gray-700 dark:text-gray-200 transition-colors cursor-pointer"
                            title="Subrayado"
                          >
                            <Underline className="w-4 h-4" />
                          </button>

                          <div className="h-5 w-px bg-gray-300 dark:bg-gray-700 mx-1" />

                          <button
                            type="button"
                            onMouseDown={(e) => {
                              e.preventDefault();
                              execFormat("insertUnorderedList");
                            }}
                            className="p-1.5 rounded-lg hover:bg-gray-200 dark:hover:bg-gray-700 text-gray-700 dark:text-gray-200 transition-colors cursor-pointer"
                            title="Lista con viñetas"
                          >
                            <List className="w-4 h-4" />
                          </button>
                          <button
                            type="button"
                            onMouseDown={(e) => {
                              e.preventDefault();
                              execFormat("insertOrderedList");
                            }}
                            className="p-1.5 rounded-lg hover:bg-gray-200 dark:hover:bg-gray-700 text-gray-700 dark:text-gray-200 transition-colors cursor-pointer"
                            title="Lista numerada"
                          >
                            <ListOrdered className="w-4 h-4" />
                          </button>

                          <div className="h-5 w-px bg-gray-300 dark:bg-gray-700 mx-1" />

                          <button
                            type="button"
                            onMouseDown={(e) => {
                              e.preventDefault();
                              execFormat("removeFormat");
                            }}
                            className="p-1.5 rounded-lg hover:bg-gray-200 dark:hover:bg-gray-700 text-gray-700 dark:text-gray-200 transition-colors cursor-pointer"
                            title="Limpiar formato"
                          >
                            <Eraser className="w-4 h-4" />
                          </button>

                          <div className="h-5 w-px bg-gray-300 dark:bg-gray-700 mx-1" />

                          <button
                            type="button"
                            onMouseDown={(e) => {
                              e.preventDefault();
                              execFormat("undo");
                            }}
                            className="p-1.5 rounded-lg hover:bg-gray-200 dark:hover:bg-gray-700 text-gray-700 dark:text-gray-200 transition-colors cursor-pointer"
                            title="Deshacer"
                          >
                            <Undo className="w-4 h-4" />
                          </button>
                          <button
                            type="button"
                            onMouseDown={(e) => {
                              e.preventDefault();
                              execFormat("redo");
                            }}
                            className="p-1.5 rounded-lg hover:bg-gray-200 dark:hover:bg-gray-700 text-gray-700 dark:text-gray-200 transition-colors cursor-pointer"
                            title="Rehacer"
                          >
                            <Redo className="w-4 h-4" />
                          </button>

                          <span className="ml-auto text-[11px] text-gray-400 hidden sm:inline-flex items-center gap-1">
                            <HelpCircle className="w-3.5 h-3.5 text-blue-500" />
                            Redacta como en Word o Gmail
                          </span>
                        </div>

                        {/* Área de redacción WYSIWYG nativa controlada */}
                        <div
                          ref={editorRef}
                          contentEditable
                          suppressContentEditableWarning={true}
                          onInput={handleEditorInput}
                          onKeyUp={saveSelection}
                          onMouseUp={saveSelection}
                          className="min-h-[240px] max-h-[460px] overflow-y-auto p-5 text-sm leading-relaxed text-gray-800 dark:text-gray-100 outline-none focus:ring-2 focus:ring-blue-500/20 [&>p]:mb-3 [&>ul]:list-disc [&>ul]:pl-6 [&>ul]:mb-3 [&>ol]:list-decimal [&>ol]:pl-6 [&>ol]:mb-3 [&>strong]:font-bold [&>em]:italic"
                        />
                      </div>
                    </div>

                    {/* VISTA 2: VISTA PREVIA SIMULADA DE CORREO */}
                    <div className={activeTab === "preview" ? "block" : "hidden"}>
                      <div className="rounded-2xl border border-gray-200 dark:border-gray-800 bg-[#F7F8F3] dark:bg-gray-950 p-6 md:p-8 shadow-inner overflow-hidden">
                        <div className="max-w-lg mx-auto bg-white dark:bg-gray-900 rounded-2xl overflow-hidden shadow-lg border border-gray-100 dark:border-gray-800">
                          {/* Header SafeMining VR */}
                          <div className="bg-gradient-to-br from-[#18365F] to-[#0F233E] p-6 text-center text-white">
                            <div className="inline-flex items-center justify-center bg-[#F97316] w-12 h-12 rounded-xl shadow-md mb-2">
                              <span className="text-xl">⛏</span>
                            </div>
                            <h4 className="text-lg font-extrabold tracking-tight">
                              SafeMining <span className="text-[#F97316]">VR</span>
                            </h4>
                          </div>

                          {/* Contenido Simulado con Datos Reales de Prueba */}
                          <div className="p-6 md:p-8 text-left space-y-4">
                            <div className="text-xs font-semibold text-blue-600 dark:text-blue-400 pb-2 border-b border-gray-100 dark:border-gray-800">
                              Asunto: <span className="text-gray-700 dark:text-gray-300 font-normal">{simulated.subject}</span>
                            </div>

                            <h5 className="text-base font-bold text-gray-900 dark:text-white pt-1">
                              {simulated.title}
                            </h5>

                            <div
                              className="text-xs leading-relaxed text-gray-600 dark:text-gray-300 space-y-2.5 [&>ul]:list-disc [&>ul]:pl-5 [&>ul]:space-y-1 [&>ol]:list-decimal [&>ol]:pl-5 [&>ol]:space-y-1 [&>p]:leading-relaxed"
                              dangerouslySetInnerHTML={{ __html: simulated.body }}
                            />
                          </div>

                          {/* Footer Simulado */}
                          <div className="bg-[#F7F8F3] dark:bg-gray-950/80 p-4 text-center border-t border-gray-200 dark:border-gray-800 text-[10px] text-gray-500">
                            © 2026 SafeMining VR. Plataforma Integral de Capacitación en Minería.
                          </div>
                        </div>

                        <div className="mt-3 text-center text-[11px] text-muted-foreground">
                          Previsualización en vivo: Los datos dinámicos están simulados con valores de ejemplo.
                        </div>
                      </div>
                    </div>

                    {/* VISTA 3: MODO AVANZADO (CÓDIGO HTML) */}
                    <div className={activeTab === "code" ? "block" : "hidden"}>
                      <div>
                        <textarea
                          rows={11}
                          value={formData.cuerpoHtml}
                          onChange={(e) =>
                            setFormData((prev) => ({ ...prev, cuerpoHtml: e.target.value }))
                          }
                          className="w-full p-4 rounded-xl border text-xs font-mono bg-slate-950 text-emerald-400 outline-none leading-relaxed border-gray-800 focus:border-blue-500 shadow-inner"
                          placeholder="<p>Escribe aquí el contenido...</p>"
                        />
                        <p className="text-[11px] text-muted-foreground mt-1">
                          Modo para soporte técnico o edición de etiquetas HTML avanzadas.
                        </p>
                      </div>
                    </div>
                  </div>

                  {/* Panel de Inserción de Datos Dinámicos Amigables */}
                  <div className="p-4 rounded-2xl bg-blue-50/50 dark:bg-blue-950/20 border border-blue-200/60 dark:border-blue-900/40 space-y-3">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center gap-2 text-xs font-bold text-gray-900 dark:text-white">
                        <Sparkles className="w-4 h-4 text-blue-600" />
                        Datos automáticos disponibles para este correo
                      </div>
                      <span className="text-[11px] text-muted-foreground hidden sm:inline">
                        Haz clic en cualquiera para insertarlo en el texto
                      </span>
                    </div>

                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                      {availableVars.map((v) => (
                        <button
                          key={v.tag}
                          type="button"
                          onClick={() => insertVariableAtCursor(v.tag)}
                          className="flex items-center justify-between p-2.5 rounded-xl border bg-white dark:bg-gray-800 border-blue-200 dark:border-gray-700 hover:border-blue-500 hover:bg-blue-50/70 dark:hover:bg-blue-950/40 transition-all text-left cursor-pointer group shadow-2xs"
                        >
                          <div className="flex items-center gap-2.5 min-w-0">
                            <span className="text-base select-none">{v.icon}</span>
                            <div className="min-w-0">
                              <p className="text-xs font-bold text-gray-900 dark:text-white truncate">
                                {v.label}
                              </p>
                              <p className="text-[10px] text-gray-500 dark:text-gray-400 truncate">
                                {v.description}
                              </p>
                            </div>
                          </div>

                          <div className="ml-2 shrink-0">
                            {insertedVarTag === v.tag ? (
                              <span className="p-1 rounded-md bg-emerald-100 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300">
                                <Check className="w-3.5 h-3.5" />
                              </span>
                            ) : (
                              <span className="p-1 rounded-md bg-gray-100 group-hover:bg-blue-100 dark:bg-gray-700 dark:group-hover:bg-blue-900 text-gray-600 group-hover:text-blue-600 transition-colors">
                                <Plus className="w-3.5 h-3.5" />
                              </span>
                            )}
                          </div>
                        </button>
                      ))}
                    </div>
                  </div>
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Modal de Confirmación para Restaurar Plantilla Base */}
      {showResetConfirm && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-in fade-in duration-200">
          <div className="bg-white dark:bg-gray-800 rounded-2xl p-6 max-w-md w-full shadow-2xl border border-gray-200 dark:border-gray-700 space-y-4">
            <div className="w-12 h-12 bg-amber-100 dark:bg-amber-900/30 text-amber-600 dark:text-amber-400 rounded-full flex items-center justify-center mx-auto">
              <RotateCcw className="w-6 h-6" />
            </div>
            <div className="text-center">
              <h3 className="text-lg font-bold text-gray-900 dark:text-white">
                ¿Restaurar plantilla al modelo base?
              </h3>
              <p className="text-sm text-gray-500 dark:text-gray-400 mt-2">
                Se descartarán las modificaciones particulares de tu empresa para este correo y se volverá a utilizar la plantilla sugerida por el Administrador del Sistema.
              </p>
            </div>
            <div className="flex gap-3 pt-2">
              <button
                type="button"
                onClick={() => setShowResetConfirm(false)}
                disabled={resetting}
                className="flex-1 px-4 py-2.5 text-sm font-semibold text-gray-700 dark:text-gray-300 bg-gray-100 dark:bg-gray-700 hover:bg-gray-200 dark:hover:bg-gray-600 rounded-xl transition-colors cursor-pointer"
              >
                Cancelar
              </button>
              <button
                type="button"
                onClick={handleConfirmReset}
                disabled={resetting}
                className="flex-1 px-4 py-2.5 text-sm font-semibold text-white bg-amber-600 hover:bg-amber-700 rounded-xl transition-colors disabled:opacity-50 cursor-pointer shadow-xs"
              >
                {resetting ? "Restaurando..." : "Sí, restaurar"}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
