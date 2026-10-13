import { useState, useRef, useEffect } from "react";
import {
  Award,
  Save,
  RotateCcw,
  Upload,
  Trash2,
  Eye,
  CheckCircle2,
  FileText,
  Shield,
  PenTool,
  Sliders,
  Maximize2,
  X,
  Building2,
  Info,
  Edit3
} from "lucide-react";
import { PlantillaCertificadoDto } from "../../services/PlantillaCertificadoService";
import { notify } from "../../shared/utils/notification";
import { SignaturePadModal } from "./SignaturePadModal";

interface CertificateEditorProps {
  mode: "admin" | "company";
  data: PlantillaCertificadoDto;
  onSave: (data: PlantillaCertificadoDto) => Promise<void>;
  onReset?: () => Promise<void>;
}

export function CertificateEditor({
  mode,
  data,
  onSave,
  onReset
}: CertificateEditorProps) {
  const [formData, setFormData] = useState<PlantillaCertificadoDto>({
    ...data,
    mostrarNota: data?.mostrarNota ?? true,
    mostrarFecha: data?.mostrarFecha ?? true,
    mostrarCodigoValidacion: data?.mostrarCodigoValidacion ?? true,
  });

  useEffect(() => {
    if (data) {
      setFormData({
        ...data,
        mostrarNota: data.mostrarNota ?? true,
        mostrarFecha: data.mostrarFecha ?? true,
        mostrarCodigoValidacion: data.mostrarCodigoValidacion ?? true,
      });
    }
  }, [data]);

  const [saving, setSaving] = useState(false);
  const [resetting, setResetting] = useState(false);
  const [showResetConfirm, setShowResetConfirm] = useState(false);
  const [showFullPreview, setShowFullPreview] = useState(false);
  const [showFirma2Pad, setShowFirma2Pad] = useState(false);
  const [activeTab, setActiveTab] = useState<"textos" | "logo" | "firmas" | "opciones">("textos");

  const logoInputRef = useRef<HTMLInputElement>(null);
  const firma2InputRef = useRef<HTMLInputElement>(null);

  const handleChange = (field: keyof PlantillaCertificadoDto, value: any) => {
    setFormData(prev => ({ ...prev, [field]: value }));
  };

  const handleFileUpload = (
    e: React.ChangeEvent<HTMLInputElement>,
    field: "logoUrl" | "firma1Imagen" | "firma2Imagen"
  ) => {
    const file = e.target.files?.[0];
    if (!file) return;

    if (!file.type.startsWith("image/")) {
      notify.error(new Error("Formato inválido"), "Por favor selecciona un archivo de imagen válido (PNG, JPG, SVG).");
      return;
    }

    if (file.size > 2 * 1024 * 1024) {
      notify.error(new Error("Archivo muy pesado"), "La imagen no debe superar los 2MB de tamaño.");
      return;
    }

    const reader = new FileReader();
    reader.onload = (event) => {
      const base64 = event.target?.result as string;
      handleChange(field, base64);
      notify.success("Imagen cargada correctamente");
    };
    reader.onerror = () => {
      notify.error(new Error("Error de lectura"), "No se pudo procesar la imagen seleccionada.");
    };
    reader.readAsDataURL(file);
  };

  const handleRemoveImage = (field: "logoUrl" | "firma1Imagen" | "firma2Imagen") => {
    handleChange(field, "");
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!formData.titulo || formData.titulo.trim() === "") {
      notify.error(new Error("Campo obligatorio"), "El título del certificado no puede estar vacío.");
      return;
    }

    try {
      setSaving(true);
      await onSave(formData);
    } finally {
      setSaving(false);
    }
  };

  const handleConfirmReset = async () => {
    if (!onReset) return;
    try {
      setResetting(true);
      await onReset();
      setShowResetConfirm(false);
    } finally {
      setResetting(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Banner de Estado para Empresa */}
      {mode === "company" && (
        <div className={`p-4 rounded-xl border flex items-start sm:items-center justify-between gap-4 transition-all ${
          formData.esPersonalizada
            ? "bg-emerald-50/70 border-emerald-200 dark:bg-emerald-950/20 dark:border-emerald-800"
            : "bg-amber-50/70 border-amber-200 dark:bg-amber-950/20 dark:border-amber-800"
        }`}>
          <div className="flex items-center gap-3">
            {formData.esPersonalizada ? (
              <CheckCircle2 className="w-5 h-5 text-emerald-600 dark:text-emerald-400 shrink-0" />
            ) : (
              <Info className="w-5 h-5 text-amber-600 dark:text-amber-400 shrink-0" />
            )}
            <div>
              <div className="flex items-center gap-2">
                <span className={`text-xs font-bold uppercase tracking-wider px-2 py-0.5 rounded-full ${
                  formData.esPersonalizada
                    ? "bg-emerald-100 text-emerald-800 dark:bg-emerald-900/50 dark:text-emerald-300"
                    : "bg-amber-100 text-amber-800 dark:bg-amber-900/50 dark:text-amber-300"
                }`}>
                  {formData.esPersonalizada ? "Plantilla Personalizada" : "Modelo Base Sugerido"}
                </span>
                <span className="text-sm font-semibold text-gray-800 dark:text-gray-200">
                  {formData.esPersonalizada
                    ? "Tu empresa cuenta con su propio diseño y firmas activas"
                    : "Actualmente estás visualizando el modelo oficial base del sistema"}
                </span>
              </div>
              <p className="text-xs text-gray-500 dark:text-gray-400 mt-0.5">
                {formData.esPersonalizada
                  ? "Cualquier cambio guardado aquí solo afectará a los certificados emitidos por tu empresa."
                  : "Puedes editar los textos, logo y firmas para personalizar los certificados de tu empresa. Hasta que guardes cambios, se usará el modelo base sugerido."}
              </p>
            </div>
          </div>

          {formData.esPersonalizada && onReset && (
            <button
              type="button"
              onClick={() => setShowResetConfirm(true)}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium text-gray-700 dark:text-gray-300 bg-white dark:bg-gray-800 hover:bg-gray-100 dark:hover:bg-gray-700 border border-gray-300 dark:border-gray-600 rounded-lg shadow-sm transition-colors shrink-0"
            >
              <RotateCcw className="w-3.5 h-3.5" />
              Restaurar Modelo Base
            </button>
          )}
        </div>
      )}

      {/* Grid Principal: Formulario a la Izquierda y Live Preview a la Derecha */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
        
        {/* Columna Izquierda: Formulario y Editor (7 cols) */}
        <div className="lg:col-span-7 space-y-6">
          <div className="bg-white dark:bg-gray-800 rounded-2xl shadow-sm border border-gray-200 dark:border-gray-700 overflow-hidden">
            {/* Navegación interna por Pestañas del Editor */}
            <div className="flex border-b border-gray-200 dark:border-gray-700 bg-gray-50/50 dark:bg-gray-900/50 p-2 gap-1 overflow-x-auto">
              <button
                type="button"
                onClick={() => setActiveTab("textos")}
                className={`flex items-center gap-2 px-3.5 py-2 rounded-lg text-sm font-medium transition-all ${
                  activeTab === "textos"
                    ? "bg-white dark:bg-gray-800 text-blue-600 dark:text-blue-400 shadow-sm"
                    : "text-gray-600 dark:text-gray-400 hover:text-gray-900 hover:bg-gray-100/50 dark:hover:bg-gray-800/50"
                }`}
              >
                <FileText className="w-4 h-4" />
                Textos
              </button>
              <button
                type="button"
                onClick={() => setActiveTab("logo")}
                className={`flex items-center gap-2 px-3.5 py-2 rounded-lg text-sm font-medium transition-all ${
                  activeTab === "logo"
                    ? "bg-white dark:bg-gray-800 text-blue-600 dark:text-blue-400 shadow-sm"
                    : "text-gray-600 dark:text-gray-400 hover:text-gray-900 hover:bg-gray-100/50 dark:hover:bg-gray-800/50"
                }`}
              >
                <Building2 className="w-4 h-4" />
                Logotipo
              </button>
              <button
                type="button"
                onClick={() => setActiveTab("firmas")}
                className={`flex items-center gap-2 px-3.5 py-2 rounded-lg text-sm font-medium transition-all ${
                  activeTab === "firmas"
                    ? "bg-white dark:bg-gray-800 text-blue-600 dark:text-blue-400 shadow-sm"
                    : "text-gray-600 dark:text-gray-400 hover:text-gray-900 hover:bg-gray-100/50 dark:hover:bg-gray-800/50"
                }`}
              >
                <PenTool className="w-4 h-4" />
                Firmas y Sellos
              </button>
              <button
                type="button"
                onClick={() => setActiveTab("opciones")}
                className={`flex items-center gap-2 px-3.5 py-2 rounded-lg text-sm font-medium transition-all ${
                  activeTab === "opciones"
                    ? "bg-white dark:bg-gray-800 text-blue-600 dark:text-blue-400 shadow-sm"
                    : "text-gray-600 dark:text-gray-400 hover:text-gray-900 hover:bg-gray-100/50 dark:hover:bg-gray-800/50"
                }`}
              >
                <Sliders className="w-4 h-4" />
                Opciones
              </button>
            </div>

            <form onSubmit={handleSubmit} className="p-6 space-y-6">
              
              {/* TAB 1: Textos */}
              {activeTab === "textos" && (
                <div className="space-y-5 animate-in fade-in duration-200">
                  <div>
                    <label className="block text-sm font-semibold text-gray-900 dark:text-white mb-1.5">
                      Título Principal del Certificado
                    </label>
                    <input
                      type="text"
                      value={formData.titulo}
                      onChange={(e) => handleChange("titulo", e.target.value)}
                      placeholder="Ej. CERTIFICADO DE FINALIZACIÓN"
                      required
                      className="block w-full rounded-lg border border-gray-300 dark:border-gray-600 px-3.5 py-2.5 text-sm bg-white dark:bg-gray-900 text-gray-900 dark:text-white focus:ring-2 focus:ring-blue-500 focus:border-blue-500 transition-colors"
                    />
                    <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">
                      Aparece centrado con tipografía destacada en la parte superior del diploma.
                    </p>
                  </div>

                  <div>
                    <label className="block text-sm font-semibold text-gray-900 dark:text-white mb-1.5">
                      Texto de Introducción
                    </label>
                    <textarea
                      value={formData.subtitulo || ""}
                      onChange={(e) => handleChange("subtitulo", e.target.value)}
                      rows={2}
                      placeholder="Ej. Se hace constar por medio del presente documento que:"
                      className="block w-full rounded-lg border border-gray-300 dark:border-gray-600 p-3 text-sm bg-white dark:bg-gray-900 text-gray-900 dark:text-white focus:ring-2 focus:ring-blue-500 focus:border-blue-500 transition-colors resize-none"
                    />
                    <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">
                      Precede al nombre completo del empleado participante.
                    </p>
                  </div>

                  <div>
                    <label className="block text-sm font-semibold text-gray-900 dark:text-white mb-1.5">
                      Texto de Acreditación / Mérito
                    </label>
                    <textarea
                      value={formData.textoAcreditacion || ""}
                      onChange={(e) => handleChange("textoAcreditacion", e.target.value)}
                      rows={2}
                      placeholder="Ej. Ha cumplido y aprobado satisfactoriamente todos los módulos y evaluaciones del programa:"
                      className="block w-full rounded-lg border border-gray-300 dark:border-gray-600 p-3 text-sm bg-white dark:bg-gray-900 text-gray-900 dark:text-white focus:ring-2 focus:ring-blue-500 focus:border-blue-500 transition-colors resize-none"
                    />
                    <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">
                      Describe el logro alcanzado antes de especificar el nombre del programa.
                    </p>
                  </div>

                  <div>
                    <label className="block text-sm font-semibold text-gray-900 dark:text-white mb-1.5">
                      Texto Institucional del Pie de Página
                    </label>
                    <input
                      type="text"
                      value={formData.piePagina || ""}
                      onChange={(e) => handleChange("piePagina", e.target.value)}
                      placeholder="Ej. SafeMining VR | Plataforma de Entrenamiento de Seguridad Minera"
                      className="block w-full rounded-lg border border-gray-300 dark:border-gray-600 px-3.5 py-2.5 text-sm bg-white dark:bg-gray-900 text-gray-900 dark:text-white focus:ring-2 focus:ring-blue-500 focus:border-blue-500 transition-colors"
                    />
                  </div>
                </div>
              )}

              {/* TAB 2: Logotipo y Empresa */}
              {activeTab === "logo" && (
                <div className="space-y-5 animate-in fade-in duration-200">
                  {mode === "company" && (
                    <div className="p-4 bg-blue-50/50 dark:bg-blue-950/20 border border-blue-200 dark:border-blue-800/60 rounded-xl space-y-2">
                      <div className="flex items-center justify-between">
                        <label className="block text-xs font-bold text-gray-900 dark:text-white flex items-center gap-1.5">
                          <Building2 className="w-3.5 h-3.5 text-blue-600 dark:text-blue-400" />
                          Nombre / Razón Social de la Empresa Emisora
                        </label>
                        <span className="text-[10px] font-semibold text-blue-700 dark:text-blue-300 bg-blue-100 dark:bg-blue-900/40 px-2 py-0.5 rounded-full">
                          Acreditación Oficial
                        </span>
                      </div>
                      <input
                        type="text"
                        value={formData.nombreEmpresa || ""}
                        onChange={(e) => handleChange("nombreEmpresa", e.target.value)}
                        placeholder="Ej. Minera Andina S.A."
                        className="block w-full rounded-lg border border-gray-300 dark:border-gray-600 px-3.5 py-2 text-sm bg-white dark:bg-gray-900 text-gray-900 dark:text-white focus:ring-2 focus:ring-blue-500 transition-colors"
                      />
                      <p className="text-[11px] text-gray-500 dark:text-gray-400">
                        Este nombre figurará en la cabecera principal, el detalle del curso y en la firma de dirección como entidad emisora del certificado.
                      </p>
                    </div>
                  )}

                  <div>
                    <label className="block text-sm font-semibold text-gray-900 dark:text-white mb-1">
                      Logotipo del Certificado
                    </label>
                    <p className="text-xs text-gray-500 dark:text-gray-400 mb-3">
                      {mode === "admin"
                        ? "Logotipo predeterminado de la plataforma que se mostrará en los certificados."
                        : "Sube el logo de tu empresa para que aparezca impreso en los certificados emitidos a tus empleados."}
                    </p>

                    <input
                      ref={logoInputRef}
                      type="file"
                      accept="image/*"
                      className="hidden"
                      onChange={(e) => handleFileUpload(e, "logoUrl")}
                    />

                    {formData.logoUrl ? (
                      <div className="flex items-center gap-4 p-4 border border-gray-200 dark:border-gray-700 rounded-xl bg-gray-50 dark:bg-gray-900/50">
                        <div className="w-24 h-16 bg-white dark:bg-gray-800 rounded-lg border border-gray-200 dark:border-gray-700 p-2 flex items-center justify-center overflow-hidden">
                          <img
                            src={formData.logoUrl}
                            alt="Logo preview"
                            className="max-h-full max-w-full object-contain"
                          />
                        </div>
                        <div className="flex-1 min-w-0">
                          <p className="text-sm font-medium text-gray-900 dark:text-white truncate">
                            Logotipo cargado
                          </p>
                          <p className="text-xs text-gray-500 dark:text-gray-400">
                            Visible en la cabecera del certificado
                          </p>
                        </div>
                        <div className="flex gap-2">
                          <button
                            type="button"
                            onClick={() => logoInputRef.current?.click()}
                            className="p-2 text-gray-600 hover:text-blue-600 dark:text-gray-300 dark:hover:text-blue-400 hover:bg-white dark:hover:bg-gray-800 rounded-lg transition-colors"
                            title="Cambiar imagen"
                          >
                            <Upload className="w-4 h-4" />
                          </button>
                          <button
                            type="button"
                            onClick={() => handleRemoveImage("logoUrl")}
                            className="p-2 text-gray-600 hover:text-rose-600 dark:text-gray-300 dark:hover:text-rose-400 hover:bg-white dark:hover:bg-gray-800 rounded-lg transition-colors"
                            title="Eliminar imagen"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        </div>
                      </div>
                    ) : (
                      <div
                        onClick={() => logoInputRef.current?.click()}
                        className="border-2 border-dashed border-gray-300 dark:border-gray-600 hover:border-blue-500 dark:hover:border-blue-400 rounded-xl p-8 text-center cursor-pointer hover:bg-blue-50/20 dark:hover:bg-blue-900/10 transition-colors"
                      >
                        <div className="w-12 h-12 bg-blue-100 dark:bg-blue-900/40 text-blue-600 dark:text-blue-400 rounded-full flex items-center justify-center mx-auto mb-3">
                          <Upload className="w-6 h-6" />
                        </div>
                        <p className="text-sm font-medium text-gray-900 dark:text-white">
                          Haz clic para subir un logotipo
                        </p>
                        <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">
                          PNG, JPG o SVG (Recomendado fondo transparente, máx 2MB)
                        </p>
                      </div>
                    )}
                  </div>
                </div>
              )}

              {/* TAB 3: Firmas y Sellos */}
              {activeTab === "firmas" && (
                <div className="space-y-6 animate-in fade-in duration-200">
                  {/* Sello Oficial */}
                  <div className="p-4 bg-amber-50/40 dark:bg-amber-950/20 border border-amber-200 dark:border-amber-800/50 rounded-xl">
                    <label className="block text-sm font-semibold text-gray-900 dark:text-white mb-1 flex items-center gap-2">
                      <Shield className="w-4 h-4 text-amber-600 dark:text-amber-400" />
                      Texto del Sello Central
                    </label>
                    <input
                      type="text"
                      value={formData.selloTexto || ""}
                      onChange={(e) => handleChange("selloTexto", e.target.value)}
                      placeholder="Ej. SELLO OFICIAL - SAFEMINING VR"
                      className="block w-full rounded-lg border border-gray-300 dark:border-gray-600 px-3.5 py-2 text-sm bg-white dark:bg-gray-900 text-gray-900 dark:text-white focus:ring-2 focus:ring-blue-500 focus:border-blue-500 transition-colors"
                    />
                    <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">
                      Aparece en la insignia central de autenticación y validación digital.
                    </p>
                  </div>

                  {/* Firmante 1: Coordinador Dinámico */}
                  <div className="border border-blue-200 dark:border-blue-800/60 bg-blue-50/20 dark:bg-blue-950/10 rounded-xl p-5 space-y-4">
                    <div className="flex items-center justify-between pb-2 border-b border-blue-100 dark:border-blue-900/40">
                      <div className="flex items-center gap-2">
                        <PenTool className="w-4 h-4 text-blue-600 dark:text-blue-400" />
                        <h4 className="text-sm font-bold text-gray-900 dark:text-white">
                          Firmante 1: Coordinador del Programa
                        </h4>
                      </div>
                      <span className="text-[11px] font-semibold px-2 py-0.5 rounded-full bg-blue-100 dark:bg-blue-900/50 text-blue-800 dark:text-blue-300">
                        100% Dinámico
                      </span>
                    </div>

                    <div className="p-3 bg-white dark:bg-gray-900/60 rounded-lg border border-blue-100 dark:border-blue-900/30 text-xs text-gray-600 dark:text-gray-300">
                      <p>
                        💡 <strong>Asignación Automatizada:</strong> El nombre y la firma digitalizada del firmante 1 se determinan automáticamente según el <strong>coordinador responsable asignado a cada programa</strong>. Por motivos de seguridad y privacidad, cada coordinador registra su propia firma desde la sección <strong>Mi Perfil</strong>.
                      </p>
                    </div>

                    <div>
                      <label className="block text-xs font-semibold text-gray-700 dark:text-gray-300 mb-1">
                        Cargo Sugerido por Defecto
                      </label>
                      <input
                        type="text"
                        value={formData.firma1Cargo || ""}
                        onChange={(e) => handleChange("firma1Cargo", e.target.value)}
                        placeholder="Ej. Coordinador de Seguridad y Capacitación"
                        className="block w-full rounded-lg border border-gray-300 dark:border-gray-600 px-3 py-2 text-sm bg-white dark:bg-gray-900 text-gray-900 dark:text-white focus:ring-2 focus:ring-blue-500"
                      />
                      <p className="text-[11px] text-gray-500 mt-1">
                        Se utilizará como cargo predeterminado si el coordinador no tiene uno específico asignado.
                      </p>
                    </div>
                  </div>

                  {/* Firmante 2: Institucional de Empresa */}
                  <div className="border border-gray-200 dark:border-gray-700 rounded-xl p-5 space-y-4">
                    <div className="flex items-center justify-between pb-2 border-b border-gray-100 dark:border-gray-700/60">
                      <div className="flex items-center gap-2">
                        <Building2 className="w-4 h-4 text-emerald-600 dark:text-emerald-400" />
                        <h4 className="text-sm font-bold text-gray-900 dark:text-white">
                          Firmante 2: Dirección / Autoridad de la Empresa
                        </h4>
                      </div>
                      <span className="text-[11px] font-semibold px-2 py-0.5 rounded-full bg-emerald-100 dark:bg-emerald-950/50 text-emerald-800 dark:text-emerald-300">
                        {mode === "admin" ? "Sugerido Base" : "Firma Empresa"}
                      </span>
                    </div>

                    {mode === "admin" ? (
                      <div className="space-y-3">
                        <p className="text-xs text-gray-500">
                          Define el cargo base sugerido para la autoridad que firma en representación de la empresa. Cada empresa configurará su nombre real y firma institucional.
                        </p>
                        <div>
                          <label className="block text-xs font-semibold text-gray-700 dark:text-gray-300 mb-1">
                            Cargo Sugerido Base
                          </label>
                          <input
                            type="text"
                            value={formData.firma2Cargo || ""}
                            onChange={(e) => handleChange("firma2Cargo", e.target.value)}
                            placeholder="Ej. Dirección de Operaciones"
                            className="block w-full rounded-lg border border-gray-300 dark:border-gray-600 px-3 py-2 text-sm bg-white dark:bg-gray-900 text-gray-900 dark:text-white focus:ring-2 focus:ring-blue-500"
                          />
                        </div>
                      </div>
                    ) : (
                      <>
                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                          <div>
                            <label className="block text-xs font-semibold text-gray-700 dark:text-gray-300 mb-1">
                              Nombre y Apellido de la Autoridad
                            </label>
                            <input
                              type="text"
                              value={formData.firma2Nombre || ""}
                              onChange={(e) => handleChange("firma2Nombre", e.target.value)}
                              placeholder="Ej. Ing. Carlos Rodríguez"
                              className="block w-full rounded-lg border border-gray-300 dark:border-gray-600 px-3 py-2 text-sm bg-white dark:bg-gray-900 text-gray-900 dark:text-white focus:ring-2 focus:ring-blue-500"
                            />
                          </div>
                          <div>
                            <label className="block text-xs font-semibold text-gray-700 dark:text-gray-300 mb-1">
                              Cargo o Título
                            </label>
                            <input
                              type="text"
                              value={formData.firma2Cargo || ""}
                              onChange={(e) => handleChange("firma2Cargo", e.target.value)}
                              placeholder="Ej. Gerente General / Dirección de Operaciones"
                              className="block w-full rounded-lg border border-gray-300 dark:border-gray-600 px-3 py-2 text-sm bg-white dark:bg-gray-900 text-gray-900 dark:text-white focus:ring-2 focus:ring-blue-500"
                            />
                          </div>
                        </div>

                        <div>
                          <label className="block text-xs font-semibold text-gray-700 dark:text-gray-300 mb-1">
                            Firma Digitalizada / Imagen (Opcional)
                          </label>
                          <input
                            ref={firma2InputRef}
                            type="file"
                            accept="image/*"
                            className="hidden"
                            onChange={(e) => handleFileUpload(e, "firma2Imagen")}
                          />
                          {formData.firma2Imagen ? (
                            <div className="flex items-center gap-3 p-3 bg-gray-50 dark:bg-gray-900/40 rounded-lg border border-gray-200 dark:border-gray-700">
                              <img
                                src={formData.firma2Imagen}
                                alt="Firma Empresa"
                                className="h-10 max-w-[140px] object-contain bg-white dark:bg-gray-800 p-1 rounded"
                              />
                              <span className="text-xs text-gray-500 flex-1">Firma institucional cargada</span>
                              <button
                                type="button"
                                onClick={() => handleRemoveImage("firma2Imagen")}
                                className="p-1.5 text-rose-600 hover:bg-rose-50 rounded"
                              >
                                <Trash2 className="w-4 h-4" />
                              </button>
                            </div>
                          ) : (
                            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                              <button
                                type="button"
                                onClick={() => setShowFirma2Pad(true)}
                                className="py-2.5 px-3 border border-dashed border-gray-300 dark:border-gray-600 hover:border-emerald-500 rounded-lg text-xs font-medium text-gray-700 dark:text-gray-300 hover:text-emerald-600 dark:hover:text-emerald-400 flex items-center justify-center gap-2 transition-colors bg-white dark:bg-gray-800"
                              >
                                <Edit3 className="w-3.5 h-3.5" />
                                Dibujar con lápiz digital
                              </button>
                              <button
                                type="button"
                                onClick={() => firma2InputRef.current?.click()}
                                className="py-2.5 px-3 border border-dashed border-gray-300 dark:border-gray-600 hover:border-blue-500 rounded-lg text-xs font-medium text-gray-700 dark:text-gray-300 hover:text-blue-600 dark:hover:text-blue-400 flex items-center justify-center gap-2 transition-colors bg-white dark:bg-gray-800"
                              >
                                <Upload className="w-3.5 h-3.5" />
                                Subir imagen escaneada
                              </button>
                            </div>
                          )}
                        </div>
                      </>
                    )}
                  </div>
                </div>
              )}

              {/* TAB 4: Opciones de Visualización */}
              {activeTab === "opciones" && (
                <div className="space-y-4 animate-in fade-in duration-200">
                  <div className="flex items-center justify-between p-4 bg-gray-50 dark:bg-gray-900/50 rounded-xl border border-gray-200 dark:border-gray-700">
                    <div>
                      <span className="text-sm font-semibold text-gray-900 dark:text-white block">
                        Mostrar Calificación Final
                      </span>
                      <span className="text-xs text-gray-500 dark:text-gray-400">
                        Si está activo, imprime el puntaje numérico (ej. 95.5/100). Si se desactiva, solo mostrará "Aprobado".
                      </span>
                    </div>
                    <label className="relative inline-flex items-center cursor-pointer">
                      <input
                        type="checkbox"
                        checked={formData.mostrarNota}
                        onChange={(e) => handleChange("mostrarNota", e.target.checked)}
                        className="sr-only peer"
                      />
                      <div className="w-11 h-6 bg-gray-200 peer-focus:outline-none rounded-full peer dark:bg-gray-700 peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all peer-checked:bg-blue-600"></div>
                    </label>
                  </div>

                  <div className="flex items-center justify-between p-4 bg-gray-50 dark:bg-gray-900/50 rounded-xl border border-gray-200 dark:border-gray-700">
                    <div>
                      <span className="text-sm font-semibold text-gray-900 dark:text-white block">
                        Mostrar Fecha de Emisión
                      </span>
                      <span className="text-xs text-gray-500 dark:text-gray-400">
                        Imprime la fecha en la que el empleado finalizó y aprobó el programa.
                      </span>
                    </div>
                    <label className="relative inline-flex items-center cursor-pointer">
                      <input
                        type="checkbox"
                        checked={formData.mostrarFecha}
                        onChange={(e) => handleChange("mostrarFecha", e.target.checked)}
                        className="sr-only peer"
                      />
                      <div className="w-11 h-6 bg-gray-200 peer-focus:outline-none rounded-full peer dark:bg-gray-700 peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all peer-checked:bg-blue-600"></div>
                    </label>
                  </div>

                  <div className="flex items-center justify-between p-4 bg-gray-50 dark:bg-gray-900/50 rounded-xl border border-gray-200 dark:border-gray-700">
                    <div>
                      <span className="text-sm font-semibold text-gray-900 dark:text-white block">
                        Código de Validación Digital y QR
                      </span>
                      <span className="text-xs text-gray-500 dark:text-gray-400">
                        Imprime el identificador criptográfico único para verificación anti-fraude.
                      </span>
                    </div>
                    <label className="relative inline-flex items-center cursor-pointer">
                      <input
                        type="checkbox"
                        checked={formData.mostrarCodigoValidacion}
                        onChange={(e) => handleChange("mostrarCodigoValidacion", e.target.checked)}
                        className="sr-only peer"
                      />
                      <div className="w-11 h-6 bg-gray-200 peer-focus:outline-none rounded-full peer dark:bg-gray-700 peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all peer-checked:bg-blue-600"></div>
                    </label>
                  </div>
                </div>
              )}

              {/* Botón de Guardado */}
              <div className="pt-4 border-t border-gray-200 dark:border-gray-700 flex justify-end gap-3">
                <button
                  type="submit"
                  disabled={saving}
                  className="inline-flex items-center gap-2 px-6 py-2.5 rounded-xl font-medium text-sm text-white bg-blue-600 hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:ring-offset-2 disabled:opacity-50 transition-all shadow-sm"
                >
                  <Save className="w-4 h-4" />
                  {saving
                    ? "Guardando cambios..."
                    : mode === "admin"
                      ? "Guardar Modelo Base"
                      : "Guardar Plantilla de Empresa"}
                </button>
              </div>

            </form>
          </div>
        </div>

        {/* Columna Derecha: Live Preview en tiempo real (5 cols) */}
        <div className="lg:col-span-5 space-y-3 lg:sticky lg:top-6">
          <div className="flex items-center justify-between px-1">
            <h3 className="text-sm font-bold text-gray-700 dark:text-gray-300 flex items-center gap-2">
              <Eye className="w-4 h-4 text-blue-600" />
              Previsualización en Vivo
            </h3>
            <button
              type="button"
              onClick={() => setShowFullPreview(true)}
              className="inline-flex items-center gap-1.5 text-xs font-semibold text-blue-600 dark:text-blue-400 hover:underline"
            >
              <Maximize2 className="w-3.5 h-3.5" />
              Pantalla completa
            </button>
          </div>

          {/* Canvas de previsualización con proporción 4:3 / A4 Horizontal */}
          <div className="bg-gradient-to-br from-slate-900 to-slate-800 p-3 sm:p-5 rounded-2xl shadow-xl border border-slate-700">
            <DiplomaPreview data={formData} mode={mode} />
          </div>
          
          <p className="text-center text-xs text-gray-400 dark:text-gray-500">
            Los nombres de empleados y cursos se insertarán dinámicamente al momento de cada emisión.
          </p>
        </div>

      </div>

      {/* Modal de Previsualización en Pantalla Completa */}
      {showFullPreview && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm animate-in fade-in duration-150">
          <div className="relative bg-slate-900 p-6 sm:p-8 rounded-2xl shadow-2xl max-w-4xl w-full max-h-[90vh] overflow-y-auto border border-slate-700">
            <button
              type="button"
              onClick={() => setShowFullPreview(false)}
              className="absolute top-4 right-4 p-2 text-slate-400 hover:text-white bg-slate-800 hover:bg-slate-700 rounded-full transition-colors"
            >
              <X className="w-5 h-5" />
            </button>
            <div className="mb-4">
              <h2 className="text-lg font-bold text-white flex items-center gap-2">
                <Award className="w-5 h-5 text-amber-400" />
                Certificado Oficial en Formato de Emisión
              </h2>
              <p className="text-xs text-slate-400">
                Así se generará e imprimirá el documento PDF oficial descargado por los usuarios aprobados.
              </p>
            </div>
            <DiplomaPreview data={formData} mode={mode} isExpanded />
          </div>
        </div>
      )}

      {/* Modal de Confirmación para Restaurar Plantilla Base */}
      {showResetConfirm && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm">
          <div className="bg-white dark:bg-gray-800 rounded-2xl p-6 max-w-md w-full shadow-2xl border border-gray-200 dark:border-gray-700 space-y-4">
            <div className="w-12 h-12 bg-amber-100 dark:bg-amber-900/30 text-amber-600 dark:text-amber-400 rounded-full flex items-center justify-center mx-auto">
              <RotateCcw className="w-6 h-6" />
            </div>
            <div className="text-center">
              <h3 className="text-lg font-bold text-gray-900 dark:text-white">
                ¿Restaurar a la plantilla base?
              </h3>
              <p className="text-sm text-gray-500 dark:text-gray-400 mt-2">
                Se descartarán las personalizaciones de textos y firmas específicas de tu empresa y se reestablecerán las sugerencias predeterminadas del Administrador del Sistema.
              </p>
            </div>
            <div className="flex gap-3 pt-2">
              <button
                type="button"
                onClick={() => setShowResetConfirm(false)}
                className="flex-1 px-4 py-2 text-sm font-medium text-gray-700 dark:text-gray-300 bg-gray-100 dark:bg-gray-700 hover:bg-gray-200 dark:hover:bg-gray-600 rounded-lg transition-colors"
              >
                Cancelar
              </button>
              <button
                type="button"
                onClick={handleConfirmReset}
                disabled={resetting}
                className="flex-1 px-4 py-2 text-sm font-medium text-white bg-amber-600 hover:bg-amber-700 rounded-lg transition-colors disabled:opacity-50"
              >
                {resetting ? "Restaurando..." : "Sí, restaurar"}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Modal de Firma Digitalizada */}
      <SignaturePadModal
        isOpen={showFirma2Pad}
        title="Dibujar Firma de Dirección / Empresa"
        subtitle="Dibuja el trazo de la firma que se estampará en los certificados emitidos por la empresa."
        onClose={() => setShowFirma2Pad(false)}
        onSave={(signatureBase64) => {
          handleChange("firma2Imagen", signatureBase64);
          notify.success("Firma capturada", { description: "Trazo de firma registrado correctamente para el certificado." });
        }}
      />

    </div>
  );
}

/**
 * Componente Visual del Diploma / Certificado con acabado premium y proporciones armoniosas.
 */
function DiplomaPreview({
  data,
  mode = "admin",
  isExpanded = false
}: {
  data: PlantillaCertificadoDto;
  mode?: "admin" | "company";
  isExpanded?: boolean;
}) {
  return (
    <div
      className={`w-full bg-[#fcfcf9] text-gray-900 rounded-xl overflow-hidden shadow-2xl border-4 border-[#0F2942] relative select-none transition-all ${
        isExpanded ? "p-8 sm:p-12" : "p-4 sm:p-6 text-[10px]"
      }`}
      style={{ fontFamily: "'Georgia', 'Times New Roman', serif" }}
    >
      {/* Borde ornamental interior dorado */}
      <div className="absolute inset-1.5 sm:inset-2.5 border-2 border-[#D4AF37] pointer-events-none rounded" />
      <div className="absolute inset-2 sm:inset-3 border border-[#0F2942]/20 pointer-events-none rounded" />

      {/* Franja superior azul profunda */}
      <div className="bg-[#0F2942] text-white -mx-4 -mt-4 sm:-mx-6 sm:-mt-6 p-3 sm:p-4 mb-4 sm:mb-6 flex items-center justify-between border-b-2 border-[#D4AF37]">
        <div className="flex items-center gap-3">
          {data.logoUrl ? (
            <div className="bg-white px-2 py-1 rounded-md shadow-xs flex items-center justify-center max-h-10 max-w-[140px] border border-amber-400/40">
              <img
                src={data.logoUrl}
                alt="Logo"
                className="max-h-7 sm:max-h-8 max-w-[120px] object-contain"
              />
            </div>
          ) : (
            <div className="w-7 h-7 sm:w-8 sm:h-8 rounded bg-amber-500/20 border border-amber-400 flex items-center justify-center font-sans font-black text-amber-300 text-xs sm:text-sm">
              VR
            </div>
          )}
          <div>
            <div className="font-sans font-bold tracking-wider text-xs sm:text-sm uppercase text-amber-200">
              {data.nombreEmpresa || (mode === "company" ? "Tu Empresa" : "SafeMining VR")}
            </div>
            <div className="font-sans text-[8px] sm:text-[10px] text-gray-300 tracking-wide">
              {data.nombreEmpresa
                ? "En alianza con SafeMining VR | Certificación y Acreditación de Competencias"
                : "Plataforma de Entrenamiento Minero y Acreditación de Competencias"}
            </div>
          </div>
        </div>

        <div className="font-sans text-[9px] sm:text-xs text-amber-300 font-semibold tracking-widest uppercase border border-amber-400/40 px-2 py-0.5 rounded">
          Oficial
        </div>
      </div>

      {/* Contenido Central */}
      <div className="text-center space-y-2 sm:space-y-3.5 my-2">
        <h2 className="text-base sm:text-xl md:text-2xl font-bold uppercase tracking-wider text-[#0F2942]">
          {data.titulo || "CERTIFICADO DE FINALIZACIÓN"}
        </h2>
        <div className="w-24 sm:w-36 h-0.5 bg-[#008080] mx-auto my-1" />

        <p className="italic text-gray-600 text-[10px] sm:text-xs max-w-lg mx-auto">
          {data.subtitulo || "Se hace constar por medio del presente documento que:"}
        </p>

        {/* Nombre del participante de muestra */}
        <div className="my-2">
          <div className="text-sm sm:text-lg md:text-xl font-bold text-[#0F2942] uppercase tracking-wide border-b border-gray-300 inline-block px-8 py-0.5">
            JUAN PÉREZ
          </div>
        </div>

        <p className="text-gray-600 text-[9px] sm:text-xs max-w-lg mx-auto px-2">
          {data.textoAcreditacion || "Ha cumplido y aprobado satisfactoriamente todos los módulos y evaluaciones del programa:"}
        </p>

        {/* Nombre del programa de muestra */}
        <div className="bg-gray-100/90 rounded-lg p-2 sm:p-3 border border-gray-200/80 max-w-md mx-auto my-1 font-sans">
          <div className="font-bold text-[#0F2942] text-xs sm:text-sm">
            Seguridad Operativa en Minería Subterránea
          </div>
          <div className="text-gray-500 text-[9px] sm:text-[11px] flex flex-wrap items-center justify-center gap-x-3 gap-y-1 mt-1">
            {data.nombreEmpresa && <span className="font-medium text-gray-700">Empresa: {data.nombreEmpresa}</span>}
            {data.mostrarFecha && <span>Emisión: 24 May, 2026</span>}
            {data.mostrarNota && <span className="font-semibold text-emerald-700">Calificación: 96.0/100</span>}
          </div>
        </div>
      </div>

      {/* Firmas y Sello */}
      <div className="grid grid-cols-3 gap-2 sm:gap-4 items-end pt-4 sm:pt-6 mt-4 border-t border-gray-200 font-sans">
        
        {/* Firmante 1: Coordinador dinámico */}
        <div className="text-center">
          <div className="h-8 sm:h-12 flex items-end justify-center mb-1">
            {data.firma1Imagen ? (
              <img
                src={data.firma1Imagen}
                alt="Firma 1"
                className="max-h-full max-w-[100px] object-contain"
              />
            ) : (
              <div className="font-serif italic text-blue-900 text-xs sm:text-sm opacity-60">
                [Firma Coordinador]
              </div>
            )}
          </div>
          <div className="w-full border-t border-gray-400 pt-1" />
          <div className="font-bold text-[9px] sm:text-xs text-[#0F2942]">
            {mode === "admin" ? "[Coordinador del Programa]" : "[Coordinador Asignado]"}
          </div>
          <div className="text-[8px] sm:text-[10px] text-gray-500">
            {data.firma1Cargo || "Coordinador de Capacitación"}
          </div>
        </div>

        {/* Sello Oficial Central */}
        <div className="text-center flex flex-col items-center justify-center">
          <div className="w-12 h-12 sm:w-16 sm:h-16 rounded-full border-2 border-dashed border-[#D4AF37] bg-amber-50/70 p-1 flex flex-col items-center justify-center shadow-inner">
            <Award className="w-4 h-4 sm:w-6 sm:h-6 text-[#D4AF37]" />
            <span className="text-[6px] sm:text-[7px] font-bold text-[#0F2942] uppercase tracking-tighter text-center leading-none mt-0.5">
              {data.selloTexto ? data.selloTexto.slice(0, 20) : "OFICIAL"}
            </span>
          </div>
        </div>

        {/* Firmante 2: Institucional de Empresa */}
        <div className="text-center">
          <div className="h-8 sm:h-12 flex items-end justify-center mb-1">
            {data.firma2Imagen ? (
              <img
                src={data.firma2Imagen}
                alt="Firma 2"
                className="max-h-full max-w-[100px] object-contain"
              />
            ) : (
              <div className="font-serif italic text-blue-900 text-xs sm:text-sm opacity-60">
                {data.firma2Nombre ? "[Firma Digital]" : "[Firma Dirección]"}
              </div>
            )}
          </div>
          <div className="w-full border-t border-gray-400 pt-1" />
          <div className="font-bold text-[9px] sm:text-xs text-[#0F2942]">
            {mode === "admin" ? "[Dirección de la Empresa]" : (data.firma2Nombre || "Dirección de Operaciones")}
          </div>
          <div className="text-[8px] sm:text-[10px] text-gray-500">
            {data.firma2Cargo || (mode === "admin" ? "Gerencia / Autoridad" : "Dirección General")}
            {data.nombreEmpresa && ` - ${data.nombreEmpresa}`}
          </div>
        </div>

      </div>

      {/* Pie de página institucional */}
      <div className="text-center pt-3 sm:pt-4 text-[8px] sm:text-[10px] text-gray-500 font-sans border-t border-gray-200/50 mt-3">
        <p>{data.piePagina || "SafeMining VR | Plataforma de Entrenamiento de Seguridad Minera"}</p>
        {data.mostrarCodigoValidacion && (
          <p className="text-gray-400 text-[7px] sm:text-[9px] mt-0.5 font-mono">
            Código de Verificación Digital: SMVR-CERT-948102-8314 | app.safemining.vr/verify
          </p>
        )}
      </div>
    </div>
  );
}
