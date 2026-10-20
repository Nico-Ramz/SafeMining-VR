import { useState, useEffect, useRef, useMemo } from "react";
import {
  PlantillaCorreoService,
  PlantillaCorreoDto
} from "../../services/PlantillaCorreoService";
import { useBranding } from "../../contexts/BrandingContext";
import { notify } from "../../shared/utils/notification";
import {
  Mail,
  RotateCcw,
  Save,
  CheckCircle2,
  Sparkles,
  Eye,
  Check,
  Type,
  Palette,
  Highlighter,
  BookmarkPlus,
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
  Plus,
  ChevronDown,
  ChevronUp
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
    description: "Nombre del instructor o supervisor a cargo del programa",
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
  "{{descripcionPrograma}}": {
    tag: "{{descripcionPrograma}}",
    label: "Descripción del Programa",
    description: "Resumen o alcance formativo del programa",
    sample: "Entrenamiento práctico y teórico en procedimientos de faena.",
    icon: "📄"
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
  "{{fechaInicio}}": {
    tag: "{{fechaInicio}}",
    label: "Fecha de Inicio",
    description: "Fecha fijada para el comienzo de las actividades",
    sample: "15/10/2026",
    icon: "📅"
  },
  "{{fechaFin}}": {
    tag: "{{fechaFin}}",
    label: "Fecha de Cierre",
    description: "Fecha programada de culminación del programa",
    sample: "15/11/2026",
    icon: "🏁"
  },
  "{{fechaLimite}}": {
    tag: "{{fechaLimite}}",
    label: "Fecha Límite para Rendir",
    description: "Plazo límite sugerido para completar el programa o actividad",
    sample: "28/10/2026",
    icon: "⏰"
  },
  "{{actividadFallida}}": {
    tag: "{{actividadFallida}}",
    label: "Módulo o Examen Afectado",
    description: "Evaluación o simulación donde se agotaron los intentos",
    sample: "Examen: Procedimientos de Evacuación Minera",
    icon: "❌"
  },
  "{{actividadesHabilitadas}}": {
    tag: "{{actividadesHabilitadas}}",
    label: "Actividades con Nuevos Intentos",
    description: "Simulaciones y evaluaciones habilitadas para reintento",
    sample: "Examen: Procedimientos de Evacuación",
    icon: "🔄"
  },
  "{{notaFinal}}": {
    tag: "{{notaFinal}}",
    label: "Calificación Final",
    description: "Puntaje final obtenido sobre 100 puntos",
    sample: "95",
    icon: "🏆"
  },
  "{{fechaAprobacion}}": {
    tag: "{{fechaAprobacion}}",
    label: "Fecha de Aprobación",
    description: "Fecha y hora en que se acreditó la aprobación del programa",
    sample: "19/10/2026 14:30",
    icon: "🎉"
  },
  "{{fechaReprobacion}}": {
    tag: "{{fechaReprobacion}}",
    label: "Fecha de Reprobación",
    description: "Fecha y hora en que se consumieron los intentos permitidos",
    sample: "19/10/2026 18:00",
    icon: "⚠️"
  },
  "{{fechaHabilitacion}}": {
    tag: "{{fechaHabilitacion}}",
    label: "Fecha de Habilitación",
    description: "Momento en que el coordinador concedió nuevos intentos",
    sample: "19/10/2026 19:15",
    icon: "🔓"
  },
  "{{fechaRevocacion}}": {
    tag: "{{fechaRevocacion}}",
    label: "Fecha de Revocación",
    description: "Fecha y hora en que se removió la asignación",
    sample: "19/10/2026 16:45",
    icon: "🚫"
  },
  "{{fechaActual}}": {
    tag: "{{fechaActual}}",
    label: "Fecha de Emisión",
    description: "Fecha actual en que se genera y despacha el correo",
    sample: "19/10/2026",
    icon: "🗓️"
  },
  "{{correoContacto}}": {
    tag: "{{correoContacto}}",
    label: "Correo de Soporte",
    description: "Email de contacto y soporte institucional",
    sample: "soporte@safemining.com",
    icon: "✉️"
  },
  "{{plataforma}}": {
    tag: "{{plataforma}}",
    label: "Nombre de la Plataforma",
    description: "Nombre comercial del sistema",
    sample: "SafeMining VR",
    icon: "🌐"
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
  }
};

export function EmailTemplatesManager({ mode }: EmailTemplatesManagerProps) {
  const { branding } = useBranding();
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
  const [activeTab, setActiveTab] = useState<"visual" | "preview">("visual");
  const [activeDropdown, setActiveDropdown] = useState<
    "size" | "color" | "highlight" | "callout" | null
  >(null);
  const [insertedVarTag, setInsertedVarTag] = useState<string | null>(null);
  const [showResetConfirm, setShowResetConfirm] = useState(false);
  const [resetting, setResetting] = useState(false);
  const [showAllVariables, setShowAllVariables] = useState(false);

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

  const handleTabChange = (newTab: "visual" | "preview") => {
    setActiveTab(newTab);
    setActiveDropdown(null);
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

  const execTextColor = (color: string) => {
    if (editorRef.current) {
      editorRef.current.focus();
      restoreSelection();
      document.execCommand("foreColor", false, color);
      saveSelection();
      handleEditorInput();
      setActiveDropdown(null);
    }
  };

  const execHighlight = (color: string) => {
    if (editorRef.current) {
      editorRef.current.focus();
      restoreSelection();
      try {
        if (!document.execCommand("hiliteColor", false, color)) {
          document.execCommand("backColor", false, color);
        }
      } catch {
        document.execCommand("backColor", false, color);
      }
      saveSelection();
      handleEditorInput();
      setActiveDropdown(null);
    }
  };

  const execFormatBlock = (tag: string) => {
    if (editorRef.current) {
      editorRef.current.focus();
      restoreSelection();
      document.execCommand("formatBlock", false, tag);
      saveSelection();
      handleEditorInput();
      setActiveDropdown(null);
    }
  };

  const insertCallout = (type: "info" | "warning" | "success" | "danger") => {
    let calloutHtml = "";
    switch (type) {
      case "info":
        calloutHtml = `<div style="background-color: #EFF6FF; border-left: 4px solid #2563EB; padding: 12px 14px; border-radius: 6px; margin: 12px 0; color: #1E40AF;"><strong style="display:block; margin-bottom: 4px;">📌 Información Importante:</strong> Escribe aquí los detalles destacados...</div><p><br></p>`;
        break;
      case "warning":
        calloutHtml = `<div style="background-color: #FFFBEB; border-left: 4px solid #F59E0B; padding: 12px 14px; border-radius: 6px; margin: 12px 0; color: #92400E;"><strong style="display:block; margin-bottom: 4px;">⚠️ Plazo Límite:</strong> Tienes tiempo hasta el <strong>{{fechaLimite}}</strong> para rendir.</div><p><br></p>`;
        break;
      case "success":
        calloutHtml = `<div style="background-color: #F0FDF4; border-left: 4px solid #16A34A; padding: 12px 14px; border-radius: 6px; margin: 12px 0; color: #166534;"><strong style="display:block; margin-bottom: 4px;">✅ Aprobación Exitosa:</strong> Felicitaciones por completar satisfactoriamente el programa.</div><p><br></p>`;
        break;
      case "danger":
        calloutHtml = `<div style="background-color: #FEF2F2; border-left: 4px solid #DC2626; padding: 12px 14px; border-radius: 6px; margin: 12px 0; color: #991B1B;"><strong style="display:block; margin-bottom: 4px;">❌ Actividad a Reforzar:</strong> No se alcanzó el puntaje en <strong>{{actividadFallida}}</strong>.</div><p><br></p>`;
        break;
    }

    if (editorRef.current) {
      editorRef.current.focus();
      restoreSelection();
      try {
        const ok = document.execCommand("insertHTML", false, calloutHtml);
        if (!ok) {
          editorRef.current.innerHTML += calloutHtml;
        }
      } catch {
        editorRef.current.innerHTML += calloutHtml;
      }
      saveSelection();
      handleEditorInput();
      setActiveDropdown(null);
      notify.success("Bloque destacado insertado");
    }
  };

  const insertVariableAtCursor = (variableTag: string) => {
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

  // Variables recomendadas para la plantilla seleccionada
  const templateSpecificTags = useMemo(() => {
    if (!currentTemplate?.variablesDisponibles) return new Set<string>();
    return new Set(
      currentTemplate.variablesDisponibles
        .split(",")
        .map((s) => s.trim())
        .filter(Boolean)
    );
  }, [currentTemplate?.variablesDisponibles]);

  const recommendedVars = useMemo(() => {
    return Array.from(templateSpecificTags).map((tag) => {
      return (
        KNOWN_VARIABLES[tag] || {
          tag,
          label: tag.replace(/[{}]/g, ""),
          description: "Dato dinámico del sistema",
          sample: "Ejemplo",
          icon: "🏷️"
        }
      );
    });
  }, [templateSpecificTags]);

  const otherVars = useMemo(() => {
    return Object.values(KNOWN_VARIABLES).filter(
      (v) => !templateSpecificTags.has(v.tag)
    );
  }, [templateSpecificTags]);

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
                      </div>
                    </div>

                    {/* VISTA 1: EDITOR VISUAL WYSIWYG */}
                    <div className={activeTab === "visual" ? "block" : "hidden"}>
                      <div className="rounded-2xl border border-gray-300 dark:border-gray-700 bg-white dark:bg-gray-900 shadow-xs overflow-hidden">
                        {/* Barra de herramientas enriquecida */}
                        <div className="relative p-2 bg-gray-50 dark:bg-gray-800/60 border-b border-gray-200 dark:border-gray-700/80 flex flex-wrap items-center gap-1.5 select-none">
                          {/* Backdrop invisible para cerrar menús al hacer clic afuera */}
                          {activeDropdown && (
                            <div
                              className="fixed inset-0 z-20 cursor-default"
                              onClick={() => setActiveDropdown(null)}
                            />
                          )}

                          {/* 1. Selector de Tamaño / Formato de Párrafo */}
                          <div className="relative">
                            <button
                              type="button"
                              onClick={() =>
                                setActiveDropdown((prev) => (prev === "size" ? null : "size"))
                              }
                              className={`p-1.5 px-2 rounded-lg text-xs font-medium flex items-center gap-1 transition-colors cursor-pointer border ${
                                activeDropdown === "size"
                                  ? "bg-blue-100 dark:bg-blue-900/40 text-blue-600 border-blue-300 dark:border-blue-700"
                                  : "hover:bg-gray-200 dark:hover:bg-gray-700 text-gray-700 dark:text-gray-200 border-transparent"
                              }`}
                              title="Tamaño y jerarquía del texto"
                            >
                              <Type className="w-3.5 h-3.5" />
                              <span className="hidden sm:inline">Formato</span>
                              <ChevronDown className="w-3 h-3 text-gray-400" />
                            </button>

                            {activeDropdown === "size" && (
                              <div className="absolute top-full left-0 mt-1 z-30 bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-xl shadow-xl p-1.5 min-w-[170px] space-y-1 animate-in fade-in zoom-in-95 duration-100">
                                <button
                                  type="button"
                                  onClick={() => execFormatBlock("<p>")}
                                  className="w-full text-left px-2.5 py-1.5 rounded-lg text-xs hover:bg-blue-50 dark:hover:bg-blue-950/40 text-gray-800 dark:text-gray-200 flex flex-col"
                                >
                                  <span className="font-normal text-sm">Párrafo Normal</span>
                                  <span className="text-[10px] text-gray-400">Texto estándar (14px)</span>
                                </button>
                                <button
                                  type="button"
                                  onClick={() => execFormatBlock("<h3>")}
                                  className="w-full text-left px-2.5 py-1.5 rounded-lg text-xs hover:bg-blue-50 dark:hover:bg-blue-950/40 text-gray-800 dark:text-gray-200 flex flex-col"
                                >
                                  <span className="font-bold text-base text-gray-900 dark:text-white">Título Grande</span>
                                  <span className="text-[10px] text-gray-400">Encabezado principal</span>
                                </button>
                                <button
                                  type="button"
                                  onClick={() => execFormatBlock("<h4>")}
                                  className="w-full text-left px-2.5 py-1.5 rounded-lg text-xs hover:bg-blue-50 dark:hover:bg-blue-950/40 text-gray-800 dark:text-gray-200 flex flex-col"
                                >
                                  <span className="font-semibold text-sm text-gray-900 dark:text-white">Subtítulo Mediano</span>
                                  <span className="text-[10px] text-gray-400">Sección intermedia</span>
                                </button>
                              </div>
                            )}
                          </div>

                          <div className="h-5 w-px bg-gray-300 dark:bg-gray-700 mx-0.5" />

                          {/* 2. Negrita, Cursiva, Subrayado */}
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

                          <div className="h-5 w-px bg-gray-300 dark:bg-gray-700 mx-0.5" />

                          {/* 3. Color de Texto (Paleta) */}
                          <div className="relative">
                            <button
                              type="button"
                              onClick={() =>
                                setActiveDropdown((prev) => (prev === "color" ? null : "color"))
                              }
                              className={`p-1.5 px-2 rounded-lg text-xs font-medium flex items-center gap-1.5 transition-colors cursor-pointer border ${
                                activeDropdown === "color"
                                  ? "bg-blue-100 dark:bg-blue-900/40 text-blue-600 border-blue-300 dark:border-blue-700"
                                  : "hover:bg-gray-200 dark:hover:bg-gray-700 text-gray-700 dark:text-gray-200 border-transparent"
                              }`}
                              title="Color de texto"
                            >
                              <Palette className="w-3.5 h-3.5" />
                              <span className="hidden md:inline">Color</span>
                              <ChevronDown className="w-3 h-3 text-gray-400" />
                            </button>

                            {activeDropdown === "color" && (
                              <div className="absolute top-full left-0 mt-1 z-30 bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-xl shadow-xl p-2.5 min-w-[190px] animate-in fade-in zoom-in-95 duration-100">
                                <p className="text-[10px] font-bold uppercase tracking-wider text-gray-400 mb-2">
                                  Color del texto
                                </p>
                                <div className="grid grid-cols-4 gap-1.5">
                                  {[
                                    { label: "Predeterminado", color: "#1F2937", bg: "bg-gray-800" },
                                    { label: "Azul Marino", color: "#18365F", bg: "bg-[#18365F]" },
                                    { label: "Azul Primario", color: "#2563EB", bg: "bg-blue-600" },
                                    { label: "Verde Éxito", color: "#16A34A", bg: "bg-emerald-600" },
                                    { label: "Ámbar Aviso", color: "#D97706", bg: "bg-amber-600" },
                                    { label: "Rojo Alerta", color: "#DC2626", bg: "bg-red-600" },
                                    { label: "Púrpura", color: "#7C3AED", bg: "bg-purple-600" },
                                    { label: "Gris", color: "#6B7280", bg: "bg-gray-500" }
                                  ].map((c) => (
                                    <button
                                      key={c.color}
                                      type="button"
                                      onClick={() => execTextColor(c.color)}
                                      className="flex flex-col items-center p-1 rounded-lg hover:bg-gray-100 dark:hover:bg-gray-700 transition-colors group cursor-pointer"
                                      title={c.label}
                                    >
                                      <span
                                        className={`w-6 h-6 rounded-full border border-black/10 shadow-2xs group-hover:scale-110 transition-transform ${c.bg}`}
                                      />
                                      <span className="text-[9px] text-gray-500 dark:text-gray-400 truncate max-w-[42px] mt-0.5">
                                        {c.label.split(" ")[0]}
                                      </span>
                                    </button>
                                  ))}
                                </div>
                              </div>
                            )}
                          </div>

                          {/* 4. Color de Resaltado (Highlighter) */}
                          <div className="relative">
                            <button
                              type="button"
                              onClick={() =>
                                setActiveDropdown((prev) =>
                                  prev === "highlight" ? null : "highlight"
                                )
                              }
                              className={`p-1.5 px-2 rounded-lg text-xs font-medium flex items-center gap-1.5 transition-colors cursor-pointer border ${
                                activeDropdown === "highlight"
                                  ? "bg-blue-100 dark:bg-blue-900/40 text-blue-600 border-blue-300 dark:border-blue-700"
                                  : "hover:bg-gray-200 dark:hover:bg-gray-700 text-gray-700 dark:text-gray-200 border-transparent"
                              }`}
                              title="Resaltar texto con color de fondo"
                            >
                              <Highlighter className="w-3.5 h-3.5" />
                              <span className="hidden md:inline">Fondo</span>
                              <ChevronDown className="w-3 h-3 text-gray-400" />
                            </button>

                            {activeDropdown === "highlight" && (
                              <div className="absolute top-full left-0 mt-1 z-30 bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-xl shadow-xl p-2.5 min-w-[190px] animate-in fade-in zoom-in-95 duration-100">
                                <p className="text-[10px] font-bold uppercase tracking-wider text-gray-400 mb-2">
                                  Resaltador
                                </p>
                                <div className="grid grid-cols-3 gap-1.5">
                                  {[
                                    { label: "Sin Resaltado", color: "transparent", bg: "border border-dashed border-gray-400 bg-transparent text-[10px] flex items-center justify-center font-bold text-gray-400" },
                                    { label: "Amarillo", color: "#FEF08A", bg: "bg-yellow-200 border border-yellow-300" },
                                    { label: "Verde", color: "#DCFCE7", bg: "bg-emerald-200 border border-emerald-300" },
                                    { label: "Azul", color: "#DBEAFE", bg: "bg-blue-200 border border-blue-300" },
                                    { label: "Naranja", color: "#FFEDD5", bg: "bg-orange-200 border border-orange-300" },
                                    { label: "Rojo", color: "#FEE2E2", bg: "bg-red-200 border border-red-300" }
                                  ].map((h) => (
                                    <button
                                      key={h.color}
                                      type="button"
                                      onClick={() => execHighlight(h.color)}
                                      className="flex flex-col items-center p-1 rounded-lg hover:bg-gray-100 dark:hover:bg-gray-700 transition-colors group cursor-pointer"
                                      title={h.label}
                                    >
                                      <span
                                        className={`w-6 h-6 rounded-md shadow-2xs group-hover:scale-110 transition-transform ${h.bg}`}
                                      >
                                        {h.color === "transparent" ? "✕" : ""}
                                      </span>
                                      <span className="text-[9px] text-gray-500 dark:text-gray-400 truncate max-w-[48px] mt-0.5">
                                        {h.label.split(" ")[0]}
                                      </span>
                                    </button>
                                  ))}
                                </div>
                              </div>
                            )}
                          </div>

                          <div className="h-5 w-px bg-gray-300 dark:bg-gray-700 mx-0.5" />

                          {/* 5. Cajas de Aviso / Bloques Destacados */}
                          <div className="relative">
                            <button
                              type="button"
                              onClick={() =>
                                setActiveDropdown((prev) =>
                                  prev === "callout" ? null : "callout"
                                )
                              }
                              className={`p-1.5 px-2 rounded-lg text-xs font-medium flex items-center gap-1.5 transition-colors cursor-pointer border ${
                                activeDropdown === "callout"
                                  ? "bg-blue-100 dark:bg-blue-900/40 text-blue-600 border-blue-300 dark:border-blue-700"
                                  : "hover:bg-gray-200 dark:hover:bg-gray-700 text-gray-700 dark:text-gray-200 border-transparent"
                              }`}
                              title="Insertar aviso o recuadro destacado"
                            >
                              <BookmarkPlus className="w-3.5 h-3.5 text-blue-500" />
                              <span className="hidden sm:inline">Caja Destacada</span>
                              <ChevronDown className="w-3 h-3 text-gray-400" />
                            </button>

                            {activeDropdown === "callout" && (
                              <div className="absolute top-full left-0 mt-1 z-30 bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-xl shadow-xl p-2 min-w-[260px] space-y-1.5 animate-in fade-in zoom-in-95 duration-100">
                                <p className="text-[10px] font-bold uppercase tracking-wider text-gray-400 px-1 mb-1">
                                  Insertar bloque destacado
                                </p>
                                <button
                                  type="button"
                                  onClick={() => insertCallout("info")}
                                  className="w-full text-left p-2 rounded-lg border border-blue-200 bg-blue-50/70 hover:bg-blue-100 dark:bg-blue-950/40 dark:border-blue-900 text-blue-900 dark:text-blue-200 text-xs transition-colors cursor-pointer"
                                >
                                  <strong className="block font-semibold">📌 Nota Informativa (Azul)</strong>
                                  <span className="text-[10px] text-blue-700/80 dark:text-blue-300/80">
                                    Para aclaraciones o información general
                                  </span>
                                </button>
                                <button
                                  type="button"
                                  onClick={() => insertCallout("warning")}
                                  className="w-full text-left p-2 rounded-lg border border-amber-200 bg-amber-50/70 hover:bg-amber-100 dark:bg-amber-950/40 dark:border-amber-900 text-amber-900 dark:text-amber-200 text-xs transition-colors cursor-pointer"
                                >
                                  <strong className="block font-semibold">⚠️ Plazo Límite (Ámbar)</strong>
                                  <span className="text-[10px] text-amber-700/80 dark:text-amber-300/80">
                                    Para fechas de vencimiento y plazos
                                  </span>
                                </button>
                                <button
                                  type="button"
                                  onClick={() => insertCallout("success")}
                                  className="w-full text-left p-2 rounded-lg border border-emerald-200 bg-emerald-50/70 hover:bg-emerald-100 dark:bg-emerald-950/40 dark:border-emerald-900 text-emerald-900 dark:text-emerald-200 text-xs transition-colors cursor-pointer"
                                >
                                  <strong className="block font-semibold">✅ Aprobado / Éxito (Verde)</strong>
                                  <span className="text-[10px] text-emerald-700/80 dark:text-emerald-300/80">
                                    Para felicitaciones y habilitaciones
                                  </span>
                                </button>
                                <button
                                  type="button"
                                  onClick={() => insertCallout("danger")}
                                  className="w-full text-left p-2 rounded-lg border border-red-200 bg-red-50/70 hover:bg-red-100 dark:bg-red-950/40 dark:border-red-900 text-red-900 dark:text-red-200 text-xs transition-colors cursor-pointer"
                                >
                                  <strong className="block font-semibold">❌ Advertencia / Reprobado (Rojo)</strong>
                                  <span className="text-[10px] text-red-700/80 dark:text-red-300/80">
                                    Para actividades reprobadas o reintentos
                                  </span>
                                </button>
                              </div>
                            )}
                          </div>

                          <div className="h-5 w-px bg-gray-300 dark:bg-gray-700 mx-0.5" />

                          {/* 6. Listas */}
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

                          <div className="h-5 w-px bg-gray-300 dark:bg-gray-700 mx-0.5" />

                          {/* 7. Limpiar formato, Deshacer, Rehacer */}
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

                          <span className="ml-auto text-[11px] text-gray-400 hidden lg:inline-flex items-center gap-1">
                            <HelpCircle className="w-3.5 h-3.5 text-blue-500" />
                            Redacción con formato enriquecido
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
                          className="min-h-[240px] max-h-[460px] overflow-y-auto p-5 text-sm leading-relaxed text-gray-800 dark:text-gray-100 outline-none focus:ring-2 focus:ring-blue-500/20 [&>p]:mb-3 [&>h3]:text-base [&>h3]:font-bold [&>h3]:mb-2 [&>h3]:text-gray-900 dark:[&>h3]:text-white [&>h4]:text-sm [&>h4]:font-semibold [&>h4]:mb-2 [&>ul]:list-disc [&>ul]:pl-6 [&>ul]:mb-3 [&>ol]:list-decimal [&>ol]:pl-6 [&>ol]:mb-3 [&>strong]:font-bold [&>em]:italic"
                        />
                      </div>
                    </div>

                    {/* VISTA 2: VISTA PREVIA SIMULADA DE CORREO */}
                    <div className={activeTab === "preview" ? "block" : "hidden"}>
                      <div className="rounded-2xl border border-gray-200 dark:border-gray-800 bg-[#F7F8F3] dark:bg-gray-950 p-6 md:p-8 shadow-inner overflow-hidden">
                        <div className="max-w-lg mx-auto bg-white dark:bg-gray-900 rounded-2xl overflow-hidden shadow-lg border border-gray-100 dark:border-gray-800">
                          {/* Header Institucional */}
                          <div className="bg-gradient-to-br from-[#18365F] to-[#0F233E] p-6 text-center text-white">
                            {branding.logoUrl ? (
                              <div className="mb-2">
                                <img
                                  src={branding.logoUrl}
                                  alt={branding.nombrePlataforma}
                                  className="max-h-12 max-w-[180px] mx-auto object-contain bg-white/10 p-1 rounded-lg border border-white/20"
                                />
                              </div>
                            ) : (
                              <div className="inline-flex items-center justify-center bg-[#F97316] w-12 h-12 rounded-xl shadow-md mb-2">
                                <span className="text-xl">⛏</span>
                              </div>
                            )}
                            <h4 className="text-lg font-extrabold tracking-tight">
                              {branding.nombrePlataforma}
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
                              className="text-xs leading-relaxed text-gray-600 dark:text-gray-300 space-y-2.5 [&>ul]:list-disc [&>ul]:pl-5 [&>ul]:space-y-1 [&>ol]:list-decimal [&>ol]:pl-5 [&>ol]:space-y-1 [&>p]:leading-relaxed [&>h3]:text-sm [&>h3]:font-bold [&>h3]:text-gray-900 dark:[&>h3]:text-white [&>h4]:text-xs [&>h4]:font-semibold"
                              dangerouslySetInnerHTML={{ __html: simulated.body }}
                            />
                          </div>

                          {/* Footer Simulado */}
                          <div className="bg-[#F7F8F3] dark:bg-gray-950/80 p-4 text-center border-t border-gray-200 dark:border-gray-800 text-[10px] text-gray-500">
                            © 2026 {branding.razonSocialEmisor} - {branding.nombrePlataforma}. Contacto: {branding.correoContacto}
                          </div>
                        </div>

                        <div className="mt-3 text-center text-[11px] text-muted-foreground">
                          Previsualización en vivo: Los datos dinámicos están simulados con valores de ejemplo.
                        </div>
                      </div>
                    </div>
                  </div>

                  {/* Panel de Inserción de Datos Dinámicos Amigables */}
                  <div className="p-4 rounded-2xl bg-blue-50/50 dark:bg-blue-950/20 border border-blue-200/60 dark:border-blue-900/40 space-y-3">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center gap-2 text-xs font-bold text-gray-900 dark:text-white">
                        <Sparkles className="w-4 h-4 text-blue-600" />
                        Variables sugeridas para este tipo de correo
                      </div>
                      <span className="text-[11px] text-muted-foreground hidden sm:inline">
                        Haz clic en cualquiera para insertarlo en el texto
                      </span>
                    </div>

                    {/* Variables recomendadas principales */}
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                      {recommendedVars.map((v) => (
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

                    {/* Sección Expandible: Otras variables disponibles del sistema */}
                    {otherVars.length > 0 && (
                      <div className="pt-2 border-t border-blue-200/50 dark:border-blue-900/40">
                        <button
                          type="button"
                          onClick={() => setShowAllVariables(!showAllVariables)}
                          className="inline-flex items-center gap-1.5 text-xs font-semibold text-blue-600 dark:text-blue-400 hover:text-blue-700 dark:hover:text-blue-300 transition-colors cursor-pointer py-1"
                        >
                          {showAllVariables ? (
                            <>
                              <ChevronUp className="w-4 h-4" />
                              Ocultar variables adicionales del sistema
                            </>
                          ) : (
                            <>
                              <ChevronDown className="w-4 h-4" />
                              Ver más variables del sistema disponibles ({otherVars.length} adicionales: fechas, soporte, plataforma...)
                            </>
                          )}
                        </button>

                        {showAllVariables && (
                          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 mt-2 pt-2 animate-in fade-in duration-200">
                            {otherVars.map((v) => (
                              <button
                                key={v.tag}
                                type="button"
                                onClick={() => insertVariableAtCursor(v.tag)}
                                className="flex items-center justify-between p-2.5 rounded-xl border bg-white/80 dark:bg-gray-800/80 border-gray-200 dark:border-gray-700 hover:border-blue-500 hover:bg-blue-50/70 dark:hover:bg-blue-950/40 transition-all text-left cursor-pointer group shadow-2xs"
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
                        )}
                      </div>
                    )}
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
