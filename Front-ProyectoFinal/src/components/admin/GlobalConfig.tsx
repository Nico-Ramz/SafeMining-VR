import React, { useState, useEffect } from "react";
import { notify } from "../../shared/utils/notification";
import { GlobalConfigService, GlobalConfigDto } from "../../services/GlobalConfigService";
import {
  PlantillaCertificadoService,
  PlantillaCertificadoDto
} from "../../services/PlantillaCertificadoService";
import { CertificateEditor } from "../shared/CertificateEditor";
import { EmailTemplatesManager } from "../shared/EmailTemplatesManager";
import { useBranding } from "../../contexts/BrandingContext";
import {
  Save,
  Clock,
  ShieldAlert,
  Shield,
  Award,
  Mail,
  Building,
  Upload,
  Trash2,
  CheckCircle2,
  Send,
  Eye,
  EyeOff,
  HelpCircle,
  Key,
  History,
  RotateCcw,
  Check,
  Lock,
  Unlock,
  AlertTriangle
} from "lucide-react";

export function GlobalConfig() {
  const [activeTab, setActiveTab] = useState<"general" | "seguridad" | "certificados" | "correos">("general");
  const { updateBrandingState, refreshBranding } = useBranding();

  // Estados de Desbloqueo y Modo Lectura ("Unlock to Edit")
  const [isGeneralUnlocked, setIsGeneralUnlocked] = useState(false);
  const [isSecurityUnlocked, setIsSecurityUnlocked] = useState(false);
  const [isMailUnlocked, setIsMailUnlocked] = useState(false);

  // Snapshots para cancelar y revertir a los valores previamente guardados
  const [savedGeneralSnapshot, setSavedGeneralSnapshot] = useState({
    nombrePlataforma: "SafeMining VR",
    razonSocialEmisor: "SafeMining Corp.",
    logoUrl: ""
  });
  const [savedSecuritySnapshot, setSavedSecuritySnapshot] = useState({
    jwtDurationMinutes: 1440 as number | string,
    maxLoginAttempts: 5 as number | string,
    lockDurationMinutes: 15 as number | string
  });
  const [savedMailSnapshot, setSavedMailSnapshot] = useState({
    correoContacto: "admin@safemining.com",
    mailPassword: ""
  });

  // Configuración General / Institucional
  const STORAGE_KEY_LOGO_HISTORY = "safemining_logo_history";
  const [generalForm, setGeneralForm] = useState({
    nombrePlataforma: "SafeMining VR",
    razonSocialEmisor: "SafeMining Corp.",
    correoContacto: "admin@safemining.com",
    logoUrl: "",
    mailPassword: "",
    hasMailPassword: false
  });

  // Historial de logotipos usados
  const [logoHistory, setLogoHistory] = useState<Array<{ id: string; url: string; name: string; date: string }>>(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEY_LOGO_HISTORY);
      if (saved) return JSON.parse(saved);
    } catch (e) {}
    return [];
  });
  const [showMailPassword, setShowMailPassword] = useState(false);
  const [showHelpGoogle, setShowHelpGoogle] = useState(false);
  const [testingEmail, setTestingEmail] = useState(false);
  const [testEmailModalOpen, setTestEmailModalOpen] = useState(false);
  const [testEmailRecipient, setTestEmailRecipient] = useState("");
  const [savingGeneral, setSavingGeneral] = useState(false);
  const [savingMail, setSavingMail] = useState(false);

  // Configuración Técnica / Seguridad
  const [config, setConfig] = useState({
    jwtDurationMinutes: "" as number | string,
    maxLoginAttempts: "" as number | string,
    lockDurationMinutes: "" as number | string
  });
  const [loadingConfig, setLoadingConfig] = useState(true);
  const [savingConfig, setSavingConfig] = useState(false);

  // Plantilla Base de Certificados
  const [baseTemplate, setBaseTemplate] = useState<PlantillaCertificadoDto | null>(null);
  const [loadingTemplate, setLoadingTemplate] = useState(false);

  useEffect(() => {
    // Carga inicial de configuración global
    GlobalConfigService.getConfig()
      .then((data) => {
        const secData = {
          jwtDurationMinutes: data.jwtDurationMinutes,
          maxLoginAttempts: data.maxLoginAttempts,
          lockDurationMinutes: data.lockDurationMinutes
        };
        setConfig(secData);
        setSavedSecuritySnapshot(secData);

        const genData = {
          nombrePlataforma: data.nombrePlataforma || "SafeMining VR",
          razonSocialEmisor: data.razonSocialEmisor || "SafeMining Corp.",
          correoContacto: data.correoContacto || "admin@safemining.com",
          logoUrl: data.logoUrl || "",
          mailPassword: "",
          hasMailPassword: !!data.hasMailPassword
        };
        setGeneralForm(genData);
        setSavedGeneralSnapshot({
          nombrePlataforma: genData.nombrePlataforma,
          razonSocialEmisor: genData.razonSocialEmisor,
          logoUrl: genData.logoUrl
        });
        setSavedMailSnapshot({
          correoContacto: genData.correoContacto,
          mailPassword: ""
        });

        // Registrar en historial si ya había un logo cargado
        if (data.logoUrl) {
          setLogoHistory((prev) => {
            if (prev.some((item) => item.url === data.logoUrl)) return prev;
            const newItem = {
              id: "initial-" + Date.now(),
              url: data.logoUrl!,
              name: "Logo institucional guardado",
              date: "Cargado"
            };
            const updated = [newItem, ...prev].slice(0, 8);
            try {
              localStorage.setItem(STORAGE_KEY_LOGO_HISTORY, JSON.stringify(updated));
            } catch (e) {}
            return updated;
          });
        }

        setTestEmailRecipient(data.correoContacto || "");
        setLoadingConfig(false);
      })
      .catch((error) => {
        notify.error(error, "Error cargando la configuración global");
        setLoadingConfig(false);
      });
  }, []);

  // Cargar plantilla cuando el usuario selecciona la pestaña de certificados
  useEffect(() => {
    if (activeTab === "certificados" && !baseTemplate) {
      setLoadingTemplate(true);
      PlantillaCertificadoService.getBaseTemplate()
        .then((data) => {
          setBaseTemplate(data);
          setLoadingTemplate(false);
        })
        .catch((err) => {
          notify.error(err, "Error al cargar la plantilla base de certificados");
          setLoadingTemplate(false);
        });
    }
  }, [activeTab, baseTemplate]);

  const handleChangeGeneral = (e: React.ChangeEvent<HTMLInputElement>) => {
    const { name, value } = e.target;
    setGeneralForm((prev) => ({
      ...prev,
      [name]: value
    }));
  };

  const addToLogoHistory = (url: string, name?: string) => {
    if (!url) return;
    setLogoHistory((prev) => {
      const filtered = prev.filter((item) => item.url !== url);
      const newItem = {
        id: Date.now().toString(),
        url,
        name: name || "Logo subido",
        date: new Date().toLocaleDateString("es-ES", { day: "2-digit", month: "short", hour: "2-digit", minute: "2-digit" })
      };
      const updated = [newItem, ...filtered].slice(0, 8);
      try {
        localStorage.setItem(STORAGE_KEY_LOGO_HISTORY, JSON.stringify(updated));
      } catch (e) {}
      return updated;
    });
  };

  const isGeneralDirty =
    generalForm.nombrePlataforma !== savedGeneralSnapshot.nombrePlataforma ||
    generalForm.razonSocialEmisor !== savedGeneralSnapshot.razonSocialEmisor ||
    generalForm.logoUrl !== savedGeneralSnapshot.logoUrl;

  const handleLogoUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    if (!file.type.startsWith("image/")) {
      notify.error("Por favor, selecciona un archivo de imagen válido (PNG, JPG, SVG, WEBP)");
      return;
    }

    if (file.size > 2 * 1024 * 1024) {
      notify.error("El archivo excede el tamaño máximo permitido de 2 MB");
      return;
    }

    const reader = new FileReader();
    reader.onload = (uploadEvent) => {
      const base64 = uploadEvent.target?.result as string;
      setGeneralForm((prev) => ({
        ...prev,
        logoUrl: base64
      }));
      addToLogoHistory(base64, file.name);
      setIsGeneralUnlocked(true);
      notify.success("Logotipo cargado en vista previa. Haz clic en 'Guardar Ajustes Institucionales' para aplicar los cambios.");
    };
    reader.readAsDataURL(file);
    e.target.value = "";
  };

  const handleRemoveLogo = () => {
    setGeneralForm((prev) => ({
      ...prev,
      logoUrl: ""
    }));
    setIsGeneralUnlocked(true);
    notify.info("Se seleccionó el emblema oficial predeterminado. Haz clic en 'Guardar Ajustes Institucionales' para aplicar el cambio.");
  };

  const handleSelectHistoricalLogo = (url: string) => {
    setGeneralForm((prev) => ({
      ...prev,
      logoUrl: url
    }));
    setIsGeneralUnlocked(true);
    notify.info("Logotipo seleccionado de la galería. Haz clic en 'Guardar Ajustes Institucionales' para aplicar los cambios.");
  };

  const handleDeleteHistoricalLogo = (id: string, e: React.MouseEvent) => {
    e.stopPropagation();
    setLogoHistory((prev) => {
      const updated = prev.filter((item) => item.id !== id);
      try {
        localStorage.setItem(STORAGE_KEY_LOGO_HISTORY, JSON.stringify(updated));
      } catch (err) {}
      return updated;
    });
    notify.info("Logotipo eliminado del historial");
  };

  const handleCancelGeneral = () => {
    setGeneralForm((prev) => ({
      ...prev,
      nombrePlataforma: savedGeneralSnapshot.nombrePlataforma,
      razonSocialEmisor: savedGeneralSnapshot.razonSocialEmisor,
      logoUrl: savedGeneralSnapshot.logoUrl
    }));
    setIsGeneralUnlocked(false);
    notify.info("Edición cancelada: se restauraron los datos institucionales originales.");
  };

  const handleSaveGeneral = async (e?: React.FormEvent) => {
    if (e) e.preventDefault();
    if (!generalForm.nombrePlataforma.trim()) {
      notify.error("El nombre de la plataforma es obligatorio");
      return;
    }
    if (!generalForm.razonSocialEmisor.trim()) {
      notify.error("La razón social del emisor es obligatoria");
      return;
    }

    try {
      setSavingGeneral(true);
      const payload: GlobalConfigDto = {
        jwtDurationMinutes: Number(config.jwtDurationMinutes) || 1440,
        maxLoginAttempts: Number(config.maxLoginAttempts) || 5,
        lockDurationMinutes: Number(config.lockDurationMinutes) || 15,
        nombrePlataforma: generalForm.nombrePlataforma.trim(),
        razonSocialEmisor: generalForm.razonSocialEmisor.trim(),
        correoContacto: generalForm.correoContacto.trim(),
        logoUrl: generalForm.logoUrl
      };

      const updated = await GlobalConfigService.updateConfig(payload);
      setGeneralForm((prev) => ({
        ...prev,
        nombrePlataforma: updated.nombrePlataforma || "SafeMining VR",
        razonSocialEmisor: updated.razonSocialEmisor || "SafeMining Corp.",
        logoUrl: updated.logoUrl || ""
      }));

      setSavedGeneralSnapshot({
        nombrePlataforma: updated.nombrePlataforma || "SafeMining VR",
        razonSocialEmisor: updated.razonSocialEmisor || "SafeMining Corp.",
        logoUrl: updated.logoUrl || ""
      });

      // Actualizar branding global de inmediato con los datos confirmados del servidor
      updateBrandingState({
        nombrePlataforma: updated.nombrePlataforma || generalForm.nombrePlataforma,
        razonSocialEmisor: updated.razonSocialEmisor || generalForm.razonSocialEmisor,
        correoContacto: updated.correoContacto || generalForm.correoContacto,
        logoUrl: updated.logoUrl !== undefined ? updated.logoUrl : generalForm.logoUrl
      });

      setIsGeneralUnlocked(false);
      notify.success("Datos institucionales guardados correctamente. Modo protegido activado.");
    } catch (err: any) {
      notify.error(err, "Ocurrió un problema al guardar los datos institucionales");
    } finally {
      setSavingGeneral(false);
    }
  };

  const handleCancelMail = () => {
    setGeneralForm((prev) => ({
      ...prev,
      correoContacto: savedMailSnapshot.correoContacto,
      mailPassword: ""
    }));
    setIsMailUnlocked(false);
    notify.info("Edición cancelada: se restauraron las credenciales de correo originales.");
  };

  const handleSaveMail = async () => {
    if (!generalForm.correoContacto.trim()) {
      notify.error("El correo de contacto y envío es obligatorio");
      return;
    }

    try {
      setSavingMail(true);
      const payload: GlobalConfigDto = {
        jwtDurationMinutes: Number(config.jwtDurationMinutes) || 1440,
        maxLoginAttempts: Number(config.maxLoginAttempts) || 5,
        lockDurationMinutes: Number(config.lockDurationMinutes) || 15,
        nombrePlataforma: generalForm.nombrePlataforma,
        razonSocialEmisor: generalForm.razonSocialEmisor,
        correoContacto: generalForm.correoContacto.trim(),
        logoUrl: generalForm.logoUrl,
        mailPassword: generalForm.mailPassword.trim() ? generalForm.mailPassword.trim() : undefined
      };

      const updated = await GlobalConfigService.updateConfig(payload);
      setGeneralForm((prev) => ({
        ...prev,
        correoContacto: updated.correoContacto || "admin@safemining.com",
        mailPassword: "",
        hasMailPassword: !!updated.hasMailPassword
      }));

      setSavedMailSnapshot({
        correoContacto: updated.correoContacto || "admin@safemining.com",
        mailPassword: ""
      });

      updateBrandingState({
        correoContacto: updated.correoContacto
      });
      await refreshBranding();

      setIsMailUnlocked(false);
      notify.success("Servidor de correo y credenciales guardados con éxito. Modo protegido activado.");
    } catch (err: any) {
      notify.error(err, "Error al guardar la configuración de correo");
    } finally {
      setSavingMail(false);
    }
  };

  const handleCancelSecurity = () => {
    setConfig({
      ...savedSecuritySnapshot
    });
    setIsSecurityUnlocked(false);
    notify.info("Edición cancelada: se restauraron los parámetros de seguridad originales.");
  };

  const handleTestEmail = async () => {
    const target = testEmailRecipient.trim() || generalForm.correoContacto.trim();
    if (!target) {
      notify.error("Ingresa una dirección de correo para la prueba");
      return;
    }
    if (!generalForm.correoContacto.trim()) {
      notify.error("Debes ingresar un correo remitente en el formulario antes de probar");
      return;
    }
    try {
      setTestingEmail(true);
      const res = await GlobalConfigService.testEmail({
        email: target,
        senderEmail: generalForm.correoContacto.trim(),
        mailPassword: generalForm.mailPassword.trim() ? generalForm.mailPassword.trim() : undefined,
        nombrePlataforma: generalForm.nombrePlataforma.trim() || undefined,
        razonSocialEmisor: generalForm.razonSocialEmisor.trim() || undefined,
        logoUrl: generalForm.logoUrl || undefined
      });
      notify.success(res.message || "¡Conexión y envío exitoso! Ya puedes guardar los cambios.");
      setTestEmailModalOpen(false);
    } catch (err: any) {
      notify.error(err, "Error al enviar correo de prueba. Verifica las credenciales SMTP");
    } finally {
      setTestingEmail(false);
    }
  };

  const handleChangeConfig = (e: React.ChangeEvent<HTMLInputElement>) => {
    const { name, value } = e.target;
    setConfig((prev) => ({
      ...prev,
      [name]: value === "" ? "" : Number(value)
    }));
  };

  const handleSaveSecurity = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      setSavingConfig(true);
      const payload: GlobalConfigDto = {
        jwtDurationMinutes: Number(config.jwtDurationMinutes) || 1440,
        maxLoginAttempts: Number(config.maxLoginAttempts) || 5,
        lockDurationMinutes: Number(config.lockDurationMinutes) || 15,
        nombrePlataforma: generalForm.nombrePlataforma,
        razonSocialEmisor: generalForm.razonSocialEmisor,
        correoContacto: generalForm.correoContacto,
        logoUrl: generalForm.logoUrl
      };
      const updated = await GlobalConfigService.updateConfig(payload);
      const newSec = {
        jwtDurationMinutes: updated.jwtDurationMinutes,
        maxLoginAttempts: updated.maxLoginAttempts,
        lockDurationMinutes: updated.lockDurationMinutes
      };
      setConfig(newSec);
      setSavedSecuritySnapshot(newSec);
      setIsSecurityUnlocked(false);
      notify.success("Configuración de seguridad guardada con éxito. Modo protegido activado.");
    } catch (err: any) {
      notify.error(err, "Ocurrió un problema al guardar la configuración de seguridad");
    } finally {
      setSavingConfig(false);
    }
  };

  const handleSaveTemplate = async (updatedData: PlantillaCertificadoDto) => {
    try {
      const saved = await PlantillaCertificadoService.updateBaseTemplate(updatedData);
      setBaseTemplate(saved);
      notify.success("Modelo base de certificados actualizado correctamente");
    } catch (err: any) {
      notify.error(err, "Ocurrió un error al guardar la plantilla base de certificados");
      throw err;
    }
  };

  return (
    <div className="max-w-7xl mx-auto p-4 sm:p-6 lg:p-8 space-y-8">
      {/* Encabezado Principal */}
      <div>
        <h1 className="text-3xl font-bold text-gray-900 dark:text-white flex items-center gap-3">
          <Shield className="w-8 h-8 text-blue-600" />
          Configuración del Administrador de Sistema
        </h1>
        <p className="mt-2 text-gray-600 dark:text-gray-400">
          Personaliza la identidad institucional de la plataforma, políticas de seguridad técnica y plantillas base de emisión oficial.
        </p>
      </div>

      {/* Tabs Modernas para Organizar los Apartados */}
      <div className="flex border-b border-gray-200 dark:border-gray-700 space-x-2 overflow-x-auto">
        <button
          type="button"
          onClick={() => setActiveTab("general")}
          className={`flex items-center gap-2.5 pb-3.5 px-4 text-sm font-semibold border-b-2 transition-all whitespace-nowrap ${
            activeTab === "general"
              ? "border-blue-600 text-blue-600 dark:text-blue-400"
              : "border-transparent text-gray-500 hover:text-gray-700 dark:text-gray-400 dark:hover:text-gray-300"
          }`}
        >
          <Building className="w-4 h-4" />
          General & Datos Institucionales
        </button>

        <button
          type="button"
          onClick={() => setActiveTab("seguridad")}
          className={`flex items-center gap-2.5 pb-3.5 px-4 text-sm font-semibold border-b-2 transition-all whitespace-nowrap ${
            activeTab === "seguridad"
              ? "border-blue-600 text-blue-600 dark:text-blue-400"
              : "border-transparent text-gray-500 hover:text-gray-700 dark:text-gray-400 dark:hover:text-gray-300"
          }`}
        >
          <Shield className="w-4 h-4" />
          Seguridad y Accesos
        </button>

        <button
          type="button"
          onClick={() => setActiveTab("certificados")}
          className={`flex items-center gap-2.5 pb-3.5 px-4 text-sm font-semibold border-b-2 transition-all whitespace-nowrap ${
            activeTab === "certificados"
              ? "border-blue-600 text-blue-600 dark:text-blue-400"
              : "border-transparent text-gray-500 hover:text-gray-700 dark:text-gray-400 dark:hover:text-gray-300"
          }`}
        >
          <Award className="w-4 h-4" />
          Modelo Base de Certificados
        </button>

        <button
          type="button"
          onClick={() => setActiveTab("correos")}
          className={`flex items-center gap-2.5 pb-3.5 px-4 text-sm font-semibold border-b-2 transition-all whitespace-nowrap ${
            activeTab === "correos"
              ? "border-blue-600 text-blue-600 dark:text-blue-400"
              : "border-transparent text-gray-500 hover:text-gray-700 dark:text-gray-400 dark:hover:text-gray-300"
          }`}
        >
          <Mail className="w-4 h-4" />
          Servidor y Plantillas de Correo
        </button>
      </div>

      {/* PESTAÑA 1: GENERAL & DATOS INSTITUCIONALES */}
      {activeTab === "general" && (
        <div className="space-y-8">
          <div className="bg-blue-50/70 dark:bg-blue-950/20 border border-blue-200 dark:border-blue-800 rounded-xl p-4 text-sm text-blue-900 dark:text-blue-300 flex items-start gap-3">
            <Building className="w-5 h-5 text-blue-600 dark:text-blue-400 shrink-0 mt-0.5" />
            <div>
              <p className="font-semibold mb-1">Identidad Institucional de la Plataforma</p>
              <p className="text-blue-800/90 dark:text-blue-300/90">
                Los datos configurados aquí (nombre, razón social del emisor, correo de contacto y logotipo) se reflejan de forma centralizada en el <strong>encabezado de la interfaz</strong>, en los <strong>correos de notificación</strong> del sistema y en los <strong>certificados PDF oficiales</strong> emitidos para los capacitados.
              </p>
            </div>
          </div>

          {loadingConfig ? (
            <div className="flex items-center justify-center p-16">
              <div className="animate-spin rounded-full h-10 w-10 border-b-2 border-blue-600"></div>
            </div>
          ) : (
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
              {/* Formulario de Configuración General */}
              <div className="lg:col-span-7 bg-white dark:bg-gray-800 rounded-2xl shadow-sm border border-gray-200 dark:border-gray-700 overflow-hidden">
                <div className="p-6 border-b border-gray-200 dark:border-gray-700 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div>
                    <h2 className="text-lg font-bold text-gray-900 dark:text-white flex items-center gap-2">
                      <Building className="w-5 h-5 text-blue-600" />
                      Parámetros Institucionales y Marca
                    </h2>
                    <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">
                      Identidad corporativa, razón social emisora y logotipo de la plataforma.
                    </p>
                  </div>
                  {isGeneralUnlocked ? (
                    <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-amber-50 text-amber-700 border border-amber-300 dark:bg-amber-950/40 dark:text-amber-300 dark:border-amber-700/60 shrink-0">
                      <Unlock className="w-3.5 h-3.5" /> Edición Habilitada
                    </span>
                  ) : (
                    <button
                      type="button"
                      onClick={() => setIsGeneralUnlocked(true)}
                      className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-lg text-xs font-semibold text-slate-700 dark:text-slate-200 bg-slate-100 dark:bg-slate-700 hover:bg-slate-200 dark:hover:bg-slate-600 border border-slate-300 dark:border-slate-600 transition-colors shadow-xs cursor-pointer shrink-0"
                    >
                      <Lock className="w-3.5 h-3.5 text-blue-500" />
                      Desbloquear para Editar
                    </button>
                  )}
                </div>

                <form onSubmit={handleSaveGeneral} className="p-6 space-y-6">
                  {/* Nombre de la Plataforma */}
                  <div>
                    <label className="block text-sm font-semibold text-gray-800 dark:text-gray-200 mb-1.5">
                      Nombre de la Plataforma <span className="text-red-500">*</span>
                    </label>
                    <input
                      type="text"
                      name="nombrePlataforma"
                      value={generalForm.nombrePlataforma}
                      onChange={handleChangeGeneral}
                      disabled={!isGeneralUnlocked}
                      placeholder="Ej. SafeMining VR"
                      className="w-full px-4 py-2.5 rounded-lg border border-gray-300 dark:border-gray-600 bg-white dark:bg-gray-900 text-gray-900 dark:text-white text-sm focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none transition-all disabled:bg-gray-100/80 dark:disabled:bg-gray-900/50 disabled:text-gray-700 dark:disabled:text-gray-300 disabled:cursor-not-allowed"
                      required
                    />
                    <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">
                      Nombre visible en la barra lateral, encabezado superior y títulos de notificación.
                    </p>
                  </div>

                  {/* Razón Social del Emisor */}
                  <div>
                    <label className="block text-sm font-semibold text-gray-800 dark:text-gray-200 mb-1.5">
                      Razón Social del Emisor <span className="text-red-500">*</span>
                    </label>
                    <input
                      type="text"
                      name="razonSocialEmisor"
                      value={generalForm.razonSocialEmisor}
                      onChange={handleChangeGeneral}
                      disabled={!isGeneralUnlocked}
                      placeholder="Ej. SafeMining Corp. / Centro Minero S.A."
                      className="w-full px-4 py-2.5 rounded-lg border border-gray-300 dark:border-gray-600 bg-white dark:bg-gray-900 text-gray-900 dark:text-white text-sm focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none transition-all disabled:bg-gray-100/80 dark:disabled:bg-gray-900/50 disabled:text-gray-700 dark:disabled:text-gray-300 disabled:cursor-not-allowed"
                      required
                    />
                    <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">
                      Entidad emisora legal que suscribe los certificados PDF y figura en el pie de página legal.
                    </p>
                  </div>


                  {/* Logotipo de la Plataforma e Historial */}
                  <div className="space-y-4">
                    <div className="flex items-center justify-between">
                      <label className="block text-sm font-semibold text-gray-800 dark:text-gray-200">
                        Logotipo de la Plataforma (Imagen de Marca)
                      </label>
                      {generalForm.logoUrl && (
                        <button
                          type="button"
                          onClick={handleRemoveLogo}
                          className="inline-flex items-center gap-1 text-xs text-amber-600 hover:text-amber-700 dark:text-amber-400 font-medium cursor-pointer"
                        >
                          <RotateCcw className="w-3.5 h-3.5" />
                          Restablecer al emblema oficial predeterminado
                        </button>
                      )}
                    </div>

                    {/* Tarjeta del Logotipo Activo */}
                    {generalForm.logoUrl ? (
                      <div className="flex flex-col sm:flex-row items-center gap-4 p-4 rounded-xl border border-gray-200 dark:border-gray-700 bg-gray-50 dark:bg-gray-900/50">
                        <div className="w-28 h-20 rounded-lg bg-white dark:bg-gray-800 p-2 border border-gray-200 dark:border-gray-700 flex items-center justify-center overflow-hidden shrink-0 shadow-xs">
                          <img
                            src={generalForm.logoUrl}
                            alt="Logo Vista Previa"
                            className="max-w-full max-h-full object-contain"
                          />
                        </div>
                        <div className="flex-1 text-center sm:text-left">
                          <div className="flex items-center justify-center sm:justify-start gap-2">
                            <p className="text-xs font-bold text-gray-900 dark:text-white">Logotipo Personalizado</p>
                            {generalForm.logoUrl !== savedGeneralSnapshot.logoUrl ? (
                              <span className="text-[10px] bg-amber-100 text-amber-800 dark:bg-amber-900/40 dark:text-amber-300 font-semibold px-2 py-0.5 rounded-full flex items-center gap-1">
                                <AlertTriangle className="w-3 h-3" /> Pendiente de guardar
                              </span>
                            ) : (
                              <span className="text-[10px] bg-emerald-100 text-emerald-800 dark:bg-emerald-900/40 dark:text-emerald-300 font-semibold px-2 py-0.5 rounded-full">
                                En uso en el sistema
                              </span>
                            )}
                          </div>
                          <p className="text-xs text-gray-500 dark:text-gray-400 mt-0.5">
                            {generalForm.logoUrl !== savedGeneralSnapshot.logoUrl
                              ? "Cambio precargado en vista previa. Debes guardar los ajustes para aplicarlo en todo el sistema."
                              : "Se proyecta en la barra lateral, correos electrónicos y certificados emitidos."}
                          </p>
                        </div>
                        <div className="flex gap-2 shrink-0">
                          <label className="cursor-pointer inline-flex items-center gap-1 px-3 py-1.5 text-xs font-medium bg-blue-50 text-blue-600 hover:bg-blue-100 dark:bg-blue-900/30 dark:text-blue-400 rounded-lg transition-colors">
                            <Upload className="w-3.5 h-3.5" />
                            Subir otro
                            <input
                              type="file"
                              accept="image/png,image/jpeg,image/svg+xml,image/webp"
                              className="hidden"
                              onChange={handleLogoUpload}
                            />
                          </label>
                          <button
                            type="button"
                            onClick={handleRemoveLogo}
                            className="inline-flex items-center gap-1 px-3 py-1.5 text-xs font-medium bg-gray-100 text-gray-600 hover:bg-gray-200 dark:bg-gray-700 dark:text-gray-300 rounded-lg transition-colors cursor-pointer"
                            title="Quitar imagen personalizada y volver al ícono predeterminado"
                          >
                            <RotateCcw className="w-3.5 h-3.5" />
                            Predeterminado
                          </button>
                        </div>
                      </div>
                    ) : (
                      /* Estado Predeterminado Oficial */
                      <div className="p-4 rounded-xl border border-dashed border-gray-300 dark:border-gray-700 bg-gray-50/70 dark:bg-gray-900/30 flex flex-col sm:flex-row items-center justify-between gap-4">
                        <div className="flex items-center gap-3">
                          <div className="w-12 h-12 rounded-xl bg-orange-500 flex items-center justify-center text-white text-xl font-bold shadow-sm shrink-0">
                            ⛏
                          </div>
                          <div>
                            <div className="flex items-center gap-2">
                              <p className="text-xs font-bold text-gray-900 dark:text-white">
                                Emblema Oficial Predeterminado (SafeMining VR)
                              </p>
                              {generalForm.logoUrl !== savedGeneralSnapshot.logoUrl ? (
                                <span className="text-[10px] bg-amber-100 text-amber-800 dark:bg-amber-900/40 dark:text-amber-300 font-semibold px-2 py-0.5 rounded-full flex items-center gap-1">
                                  <AlertTriangle className="w-3 h-3" /> Pendiente de guardar
                                </span>
                              ) : (
                                <span className="text-[10px] bg-blue-100 text-blue-800 dark:bg-blue-900/40 dark:text-blue-300 font-semibold px-2 py-0.5 rounded-full">
                                  Activo por defecto
                                </span>
                              )}
                            </div>
                            <p className="text-xs text-gray-500 dark:text-gray-400 mt-0.5">
                              Es la identidad nativa del sistema con el icono minero. Nunca se perderá.
                            </p>
                          </div>
                        </div>
                        <label className="cursor-pointer inline-flex items-center gap-1.5 px-4 py-2 text-xs font-semibold bg-blue-600 text-white hover:bg-blue-700 rounded-lg transition-colors shadow-xs shrink-0">
                          <Upload className="w-4 h-4" />
                          Subir Logotipo de la Empresa
                          <input
                            type="file"
                            accept="image/png,image/jpeg,image/svg+xml,image/webp"
                            className="hidden"
                            onChange={handleLogoUpload}
                          />
                        </label>
                      </div>
                    )}

                    {/* GALERÍA / HISTORIAL DE LOGOTIPOS GUARDADOS */}
                    <div className="p-4 rounded-xl border border-gray-200 dark:border-gray-700 bg-white dark:bg-gray-800/80 space-y-3">
                      <div className="flex items-center justify-between">
                        <div className="flex items-center gap-2">
                          <History className="w-4 h-4 text-gray-500 dark:text-gray-400" />
                          <h4 className="text-xs font-bold uppercase tracking-wider text-gray-700 dark:text-gray-300">
                            Galería de Logotipos Guardados
                          </h4>
                        </div>
                        <span className="text-[11px] text-gray-400">
                          {logoHistory.length > 0 ? `${logoHistory.length} guardado(s)` : "Sin logotipos previos"}
                        </span>
                      </div>
                      <p className="text-xs text-gray-500 dark:text-gray-400">
                        Cualquier logo que subas queda guardado automáticamente aquí. Si te arrepientes, puedes volver al que tenías con un solo clic.
                      </p>

                      <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 pt-1">
                        {/* Opción 1 fija: Predeterminado Oficial */}
                        <div
                          onClick={() => {
                            if (generalForm.logoUrl) handleRemoveLogo();
                          }}
                          className={`group relative p-2.5 rounded-xl border transition-all cursor-pointer flex flex-col items-center text-center ${
                            !generalForm.logoUrl
                              ? "border-blue-500 bg-blue-50/40 dark:bg-blue-950/20 ring-2 ring-blue-500/20"
                              : "border-gray-200 dark:border-gray-700 hover:border-gray-400 hover:bg-gray-50 dark:hover:bg-gray-700/50"
                          }`}
                        >
                          <div className="w-12 h-10 rounded-lg bg-orange-500 flex items-center justify-center text-white text-lg font-bold mb-2 shadow-xs">
                            ⛏
                          </div>
                          <span className="text-[11px] font-semibold text-gray-800 dark:text-gray-200 line-clamp-1">
                            Predeterminado
                          </span>
                          <span className="text-[10px] text-gray-500 dark:text-gray-400">
                            SafeMining VR
                          </span>
                          {!generalForm.logoUrl ? (
                            <span className="mt-1 inline-flex items-center gap-0.5 text-[10px] font-bold text-blue-600 dark:text-blue-400">
                              <Check className="w-3 h-3" />
                              {savedGeneralSnapshot.logoUrl === "" ? "En uso" : "Seleccionado"}
                            </span>
                          ) : (
                            <span className="mt-1 text-[10px] text-gray-500 group-hover:text-blue-600 dark:group-hover:text-blue-400 font-medium">
                              Restablecer
                            </span>
                          )}
                        </div>

                        {/* Logos del Historial */}
                        {logoHistory.map((item) => {
                          const isCurrent = generalForm.logoUrl === item.url;
                          const isSavedInSystem = savedGeneralSnapshot.logoUrl === item.url;
                          return (
                            <div
                              key={item.id}
                              onClick={() => handleSelectHistoricalLogo(item.url)}
                              className={`group relative p-2.5 rounded-xl border transition-all cursor-pointer flex flex-col items-center text-center ${
                                isCurrent
                                  ? "border-blue-500 bg-blue-50/40 dark:bg-blue-950/20 ring-2 ring-blue-500/20"
                                  : "border-gray-200 dark:border-gray-700 hover:border-gray-400 hover:bg-gray-50 dark:hover:bg-gray-700/50"
                              }`}
                            >
                              <div className="w-full h-10 rounded-lg bg-white dark:bg-gray-900 p-1 border border-gray-200 dark:border-gray-700 flex items-center justify-center overflow-hidden mb-2 shadow-2xs">
                                <img src={item.url} alt={item.name} className="max-h-full max-w-full object-contain" />
                              </div>
                              <span className="text-[11px] font-semibold text-gray-800 dark:text-gray-200 line-clamp-1 w-full" title={item.name}>
                                {item.name}
                              </span>
                              <span className="text-[10px] text-gray-400 truncate w-full">
                                {item.date}
                              </span>

                              {isCurrent ? (
                                <span className={`mt-1 inline-flex items-center gap-0.5 text-[10px] font-bold ${
                                  isSavedInSystem ? "text-blue-600 dark:text-blue-400" : "text-amber-600 dark:text-amber-400"
                                }`}>
                                  <Check className="w-3 h-3" /> {isSavedInSystem ? "En uso" : "Seleccionado"}
                                </span>
                              ) : (
                                <span className="mt-1 text-[10px] text-gray-500 group-hover:text-blue-600 dark:group-hover:text-blue-400 font-medium">
                                  Usar este logo
                                </span>
                              )}

                              {/* Botón para eliminar del historial */}
                              <button
                                type="button"
                                onClick={(e) => handleDeleteHistoricalLogo(item.id, e)}
                                className="absolute top-1 right-1 opacity-0 group-hover:opacity-100 p-1 text-gray-400 hover:text-red-500 rounded-md hover:bg-red-50 dark:hover:bg-red-950/50 transition-opacity"
                                title="Eliminar de la galería"
                              >
                                <Trash2 className="w-3 h-3" />
                              </button>
                            </div>
                          );
                        })}
                      </div>
                    </div>
                  </div>

                  <div className="pt-4 border-t border-gray-200 dark:border-gray-700">
                    {!isGeneralUnlocked ? (
                      <div className="flex flex-col sm:flex-row items-center justify-between gap-3 bg-gray-50/70 dark:bg-gray-900/40 p-3 rounded-xl border border-gray-200/70 dark:border-gray-700/60">
                        <div className="flex items-center gap-2 text-xs text-gray-500 dark:text-gray-400">
                          <Lock className="w-4 h-4 text-gray-400" />
                          <span>Identidad corporativa protegida contra cambios involuntarios.</span>
                        </div>
                        <button
                          type="button"
                          onClick={() => setIsGeneralUnlocked(true)}
                          className="inline-flex items-center gap-1.5 px-3.5 py-1.5 text-xs font-semibold rounded-lg bg-white dark:bg-gray-800 text-blue-600 dark:text-blue-400 border border-gray-300 dark:border-gray-600 hover:bg-gray-50 dark:hover:bg-gray-700 shadow-2xs transition-colors cursor-pointer shrink-0"
                        >
                          <Unlock className="w-3.5 h-3.5" />
                          Desbloquear para Editar
                        </button>
                      </div>
                    ) : (
                      <div className="flex flex-col sm:flex-row items-center justify-between gap-3">
                        <span className={`text-xs flex items-center gap-1.5 font-medium ${isGeneralDirty ? "text-amber-600 dark:text-amber-400 font-semibold" : "text-gray-500 dark:text-gray-400"}`}>
                          <AlertTriangle className="w-3.5 h-3.5" />
                          {isGeneralDirty ? "Tienes cambios pendientes sin guardar" : "Modo edición habilitado"}
                        </span>
                        <div className="flex items-center gap-2.5">
                          <button
                            type="button"
                            onClick={handleCancelGeneral}
                            disabled={savingGeneral}
                            className="px-4 py-2 text-xs font-semibold rounded-lg text-gray-600 dark:text-gray-300 hover:bg-gray-100 dark:hover:bg-gray-700 transition-colors cursor-pointer"
                          >
                            Cancelar
                          </button>
                          <button
                            type="submit"
                            disabled={savingGeneral}
                            className={`inline-flex items-center gap-2 px-5 py-2 border border-transparent text-xs font-semibold rounded-lg shadow-sm text-white bg-blue-600 hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500 disabled:opacity-50 transition-all cursor-pointer ${
                              isGeneralDirty ? "ring-2 ring-blue-500 ring-offset-2 shadow-md font-bold" : ""
                            }`}
                          >
                            <Save className="w-3.5 h-3.5" />
                            {savingGeneral ? "Guardando..." : "Guardar Ajustes Institucionales"}
                          </button>
                        </div>
                      </div>
                    )}
                  </div>
                </form>
              </div>

              {/* Vista Previa Interactiva en Vivo */}
              <div className="lg:col-span-5 space-y-6">
                <div className="bg-white dark:bg-gray-800 rounded-2xl shadow-sm border border-gray-200 dark:border-gray-700 p-6 space-y-6">
                  <div className="border-b border-gray-100 dark:border-gray-700 pb-3">
                    <h3 className="text-sm font-bold uppercase tracking-wider text-gray-500 dark:text-gray-400 flex items-center gap-2">
                      <CheckCircle2 className="w-4 h-4 text-green-500" />
                      Vista Previa de Impacto en Vivo
                    </h3>
                  </div>

                  {/* 1. Vista Previa en Encabezado */}
                  <div className="space-y-2">
                    <span className="text-xs font-semibold text-gray-700 dark:text-gray-300">
                      1. Encabezado de la Interfaz:
                    </span>
                    <div className="p-3 rounded-xl border border-gray-200 dark:border-gray-700 bg-slate-900 text-white flex items-center justify-between shadow-sm">
                      <div className="flex items-center gap-2.5">
                        {generalForm.logoUrl ? (
                          <div className="w-7 h-7 rounded-lg overflow-hidden bg-white/10 p-0.5 border border-white/20 flex items-center justify-center">
                            <img src={generalForm.logoUrl} alt="Logo" className="w-full h-full object-contain" />
                          </div>
                        ) : (
                          <div className="w-7 h-7 rounded-lg bg-amber-500 flex items-center justify-center text-xs font-bold text-white">
                            ⛏
                          </div>
                        )}
                        <div>
                          <div className="text-xs font-bold leading-tight">{generalForm.nombrePlataforma || "Nombre Plataforma"}</div>
                          <div className="text-[10px] text-slate-400 leading-tight">{generalForm.razonSocialEmisor || "Razón Social"}</div>
                        </div>
                      </div>
                      <span className="text-[10px] bg-blue-500/20 text-blue-300 border border-blue-400/30 px-2 py-0.5 rounded-full">
                        Header
                      </span>
                    </div>
                  </div>

                  {/* 2. Vista Previa en Correo de Notificación */}
                  <div className="space-y-2">
                    <span className="text-xs font-semibold text-gray-700 dark:text-gray-300 flex items-center gap-1.5">
                      <Send className="w-3.5 h-3.5 text-blue-500" />
                      2. Correos de Notificación:
                    </span>
                    <div className="rounded-xl border border-gray-200 dark:border-gray-700 bg-gray-50 dark:bg-gray-900/60 p-4 space-y-3 text-xs">
                      <div className="bg-gradient-to-r from-[#18365F] to-[#0F233E] text-white p-3 rounded-lg text-center">
                        {generalForm.logoUrl ? (
                          <img src={generalForm.logoUrl} alt="Logo" className="max-h-6 mx-auto mb-1 object-contain" />
                        ) : (
                          <span className="text-sm">⛏</span>
                        )}
                        <p className="font-bold text-xs">{generalForm.nombrePlataforma || "SafeMining VR"}</p>
                      </div>
                      <div className="bg-white dark:bg-gray-800 p-2.5 rounded border border-gray-200 dark:border-gray-700 text-gray-600 dark:text-gray-300">
                        <p className="font-semibold text-gray-900 dark:text-white">Estimado participante,</p>
                        <p className="mt-1 text-[11px]">Se le notifica que su constancia y progreso han sido actualizados en la plataforma.</p>
                      </div>
                      <div className="text-[10px] text-gray-500 text-center border-t border-gray-200 dark:border-gray-700 pt-2">
                        © 2026 {generalForm.razonSocialEmisor || "SafeMining Corp."} • Contacto: <span className="text-blue-500">{generalForm.correoContacto}</span>
                      </div>
                    </div>
                  </div>



                </div>
              </div>
            </div>
          )}
        </div>
      )}

      {/* PESTAÑA 2: SEGURIDAD Y ACCESOS */}
      {activeTab === "seguridad" && (
        <div className="space-y-6">
          <div className="bg-blue-50/60 dark:bg-blue-950/20 border border-blue-200 dark:border-blue-800 rounded-xl p-4 text-sm text-blue-800 dark:text-blue-300">
            <strong>Configuración de Políticas Globales de Autenticación:</strong> Modifica los parámetros de duración de credenciales y protección contra ataques de fuerza bruta aplicables a todos los usuarios.
          </div>

          {loadingConfig ? (
            <div className="flex items-center justify-center p-16">
              <div className="animate-spin rounded-full h-10 w-10 border-b-2 border-blue-600"></div>
            </div>
          ) : (
            <div className="bg-white dark:bg-gray-800 rounded-2xl shadow-sm border border-gray-200 dark:border-gray-700 overflow-hidden">
              <div className="p-6 border-b border-gray-200 dark:border-gray-700 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div>
                  <h2 className="text-lg font-bold text-gray-900 dark:text-white flex items-center gap-2">
                    <Shield className="w-5 h-5 text-blue-600" />
                    Políticas Globales de Autenticación y Seguridad
                  </h2>
                  <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">
                    Parámetros de sesiones JWT, intentos fallidos y bloqueo automático.
                  </p>
                </div>
                {isSecurityUnlocked ? (
                  <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-amber-50 text-amber-700 border border-amber-300 dark:bg-amber-950/40 dark:text-amber-300 dark:border-amber-700/60 shrink-0">
                    <Unlock className="w-3.5 h-3.5" /> Edición Habilitada
                  </span>
                ) : (
                  <button
                    type="button"
                    onClick={() => setIsSecurityUnlocked(true)}
                    className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-lg text-xs font-semibold text-slate-700 dark:text-slate-200 bg-slate-100 dark:bg-slate-700 hover:bg-slate-200 dark:hover:bg-slate-600 border border-slate-300 dark:border-slate-600 transition-colors shadow-xs cursor-pointer shrink-0"
                  >
                    <Lock className="w-3.5 h-3.5 text-blue-500" />
                    Desbloquear para Editar
                  </button>
                )}
              </div>

              <form onSubmit={handleSaveSecurity}>
                <div className="p-6 sm:p-8 space-y-6">
                  {/* Caducidad JWT */}
                  <div className="grid grid-cols-1 md:grid-cols-3 gap-4 items-center">
                    <div>
                      <label className="text-sm font-semibold text-gray-900 dark:text-white flex items-center gap-2">
                        <Clock className="w-4 h-4 text-blue-500" />
                        Caducidad de Sesión (JWT)
                      </label>
                      <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">
                        Tiempo de validez de la sesión web antes de requerir un nuevo inicio de sesión.
                      </p>
                    </div>
                    <div className="md:col-span-2 relative max-w-xs">
                      <input
                        type="number"
                        min="1"
                        name="jwtDurationMinutes"
                        value={config.jwtDurationMinutes}
                        onChange={handleChangeConfig}
                        disabled={!isSecurityUnlocked}
                        required
                        className="w-full pl-4 pr-16 py-2.5 rounded-lg border border-gray-300 dark:border-gray-600 bg-white dark:bg-gray-900 text-gray-900 dark:text-white text-sm focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none transition-all disabled:bg-gray-100/80 dark:disabled:bg-gray-900/50 disabled:text-gray-700 dark:disabled:text-gray-300 disabled:cursor-not-allowed"
                      />
                      <div className="absolute inset-y-0 right-0 flex items-center pr-4 pointer-events-none">
                        <span className="text-gray-500 dark:text-gray-400 sm:text-sm">minutos</span>
                      </div>
                    </div>
                  </div>

                  <hr className="border-gray-100 dark:border-gray-700" />

                  {/* Intentos Máximos */}
                  <div className="grid grid-cols-1 md:grid-cols-3 gap-4 items-center">
                    <div>
                      <label className="text-sm font-semibold text-gray-900 dark:text-white flex items-center gap-2">
                        <ShieldAlert className="w-4 h-4 text-amber-500" />
                        Intentos Fallidos de Login
                      </label>
                      <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">
                        Número de intentos de acceso incorrectos permitidos antes de bloquear la cuenta.
                      </p>
                    </div>
                    <div className="md:col-span-2 relative max-w-xs">
                      <input
                        type="number"
                        min="1"
                        name="maxLoginAttempts"
                        value={config.maxLoginAttempts}
                        onChange={handleChangeConfig}
                        disabled={!isSecurityUnlocked}
                        required
                        className="w-full pl-4 pr-16 py-2.5 rounded-lg border border-gray-300 dark:border-gray-600 bg-white dark:bg-gray-900 text-gray-900 dark:text-white text-sm focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none transition-all disabled:bg-gray-100/80 dark:disabled:bg-gray-900/50 disabled:text-gray-700 dark:disabled:text-gray-300 disabled:cursor-not-allowed"
                      />
                      <div className="absolute inset-y-0 right-0 flex items-center pr-4 pointer-events-none">
                        <span className="text-gray-500 dark:text-gray-400 sm:text-sm">intentos</span>
                      </div>
                    </div>
                  </div>

                  <hr className="border-gray-100 dark:border-gray-700" />

                  {/* Duración del Bloqueo */}
                  <div className="grid grid-cols-1 md:grid-cols-3 gap-4 items-center">
                    <div>
                      <label className="text-sm font-semibold text-gray-900 dark:text-white flex items-center gap-2">
                        <Clock className="w-4 h-4 text-red-500" />
                        Duración del Bloqueo
                      </label>
                      <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">
                        Tiempo durante el cual el usuario no podrá intentar iniciar sesión tras superar el límite de intentos.
                      </p>
                    </div>
                    <div className="md:col-span-2 relative max-w-xs">
                      <input
                        type="number"
                        min="1"
                        name="lockDurationMinutes"
                        value={config.lockDurationMinutes}
                        onChange={handleChangeConfig}
                        disabled={!isSecurityUnlocked}
                        required
                        className="w-full pl-4 pr-16 py-2.5 rounded-lg border border-gray-300 dark:border-gray-600 bg-white dark:bg-gray-900 text-gray-900 dark:text-white text-sm focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none transition-all disabled:bg-gray-100/80 dark:disabled:bg-gray-900/50 disabled:text-gray-700 dark:disabled:text-gray-300 disabled:cursor-not-allowed"
                      />
                      <div className="absolute inset-y-0 right-0 flex items-center pr-4 pointer-events-none">
                        <span className="text-gray-500 dark:text-gray-400 sm:text-sm">minutos</span>
                      </div>
                    </div>
                  </div>
                </div>

                <div className="p-6 sm:p-8 bg-gray-50 dark:bg-gray-800/50 border-t border-gray-100 dark:border-gray-700">
                  {!isSecurityUnlocked ? (
                    <div className="flex flex-col sm:flex-row items-center justify-between gap-3">
                      <div className="flex items-center gap-2 text-xs text-gray-500 dark:text-gray-400">
                        <Lock className="w-4 h-4 text-gray-400" />
                        <span>Políticas críticas protegidas contra modificaciones involuntarias.</span>
                      </div>
                      <button
                        type="button"
                        onClick={() => setIsSecurityUnlocked(true)}
                        className="inline-flex items-center gap-1.5 px-4 py-2 text-xs font-semibold rounded-lg bg-white dark:bg-gray-800 text-blue-600 dark:text-blue-400 border border-gray-300 dark:border-gray-600 hover:bg-gray-50 dark:hover:bg-gray-700 shadow-2xs transition-colors cursor-pointer shrink-0"
                      >
                        <Unlock className="w-3.5 h-3.5" />
                        Desbloquear Políticas
                      </button>
                    </div>
                  ) : (
                    <div className="flex flex-col sm:flex-row items-center justify-between gap-3">
                      <span className="text-xs text-amber-600 dark:text-amber-400 flex items-center gap-1.5 font-medium">
                        <AlertTriangle className="w-3.5 h-3.5" />
                        Atención: Estos cambios afectarán a todos los usuarios del sistema
                      </span>
                      <div className="flex items-center gap-2.5">
                        <button
                          type="button"
                          onClick={handleCancelSecurity}
                          disabled={savingConfig}
                          className="px-4 py-2 text-xs font-semibold rounded-lg text-gray-600 dark:text-gray-300 hover:bg-gray-100 dark:hover:bg-gray-700 transition-colors cursor-pointer"
                        >
                          Cancelar
                        </button>
                        <button
                          type="submit"
                          disabled={savingConfig}
                          className="inline-flex items-center gap-2 px-6 py-2.5 border border-transparent text-xs font-semibold rounded-lg shadow-sm text-white bg-blue-600 hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500 disabled:opacity-50 transition-colors cursor-pointer"
                        >
                          <Save className="w-4 h-4" />
                          {savingConfig ? "Guardando cambios..." : "Guardar Configuración de Seguridad"}
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              </form>
            </div>
          )}
        </div>
      )}

      {/* PESTAÑA 3: Modelo Base de Certificados */}
      {activeTab === "certificados" && (
        <div className="space-y-6">
          <div className="bg-blue-50/60 dark:bg-blue-950/20 border border-blue-200 dark:border-blue-800 rounded-xl p-4 text-sm text-blue-800 dark:text-blue-300">
            <strong>Modelo Base de Certificados del Sistema:</strong> Esta plantilla define el formato, redacción sugerida y firmas por defecto que visualizarán las empresas al emitir certificados. Cada empresa podrá personalizar su propio diseño a partir de este modelo.
          </div>

          {loadingTemplate || !baseTemplate ? (
            <div className="flex items-center justify-center p-16">
              <div className="animate-spin rounded-full h-10 w-10 border-b-2 border-blue-600"></div>
            </div>
          ) : (
            <CertificateEditor
              mode="admin"
              data={baseTemplate}
              onSave={handleSaveTemplate}
            />
          )}
        </div>
      )}

      {/* PESTAÑA 4: Servidor y Plantillas de Correo */}
      {activeTab === "correos" && (
        <div className="space-y-8">
          {/* Tarjeta del Servidor de Correo Emisor y SMTP */}
          <div className="bg-white dark:bg-gray-800 rounded-2xl shadow-sm border border-gray-200 dark:border-gray-700 p-6 space-y-5">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-gray-100 dark:border-gray-700 pb-4">
              <div className="flex items-center gap-2.5">
                <Mail className="w-5 h-5 text-blue-600 dark:text-blue-400 shrink-0" />
                <div>
                  <h3 className="text-base font-bold text-gray-900 dark:text-white">
                    Servidor de Correo Emisor y Credenciales SMTP
                  </h3>
                  <p className="text-xs text-gray-500 dark:text-gray-400">
                    Configura la cuenta y autenticación Google/SMTP utilizada para emitir todas las notificaciones automáticas.
                  </p>
                </div>
              </div>

              <div className="flex items-center gap-2 shrink-0">
                <button
                  type="button"
                  onClick={() => setShowHelpGoogle(!showHelpGoogle)}
                  className="inline-flex items-center gap-1.5 text-xs font-semibold text-blue-600 dark:text-blue-400 hover:underline cursor-pointer"
                >
                  <HelpCircle className="w-4 h-4" />
                  ¿Cómo obtener clave?
                </button>
                {isMailUnlocked ? (
                  <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-amber-50 text-amber-700 border border-amber-300 dark:bg-amber-950/40 dark:text-amber-300 dark:border-amber-700/60">
                    <Unlock className="w-3.5 h-3.5" /> Edición Habilitada
                  </span>
                ) : (
                  <button
                    type="button"
                    onClick={() => setIsMailUnlocked(true)}
                    className="inline-flex items-center gap-2 px-3 py-1.5 rounded-lg text-xs font-semibold text-slate-700 dark:text-slate-200 bg-slate-100 dark:bg-slate-700 hover:bg-slate-200 dark:hover:bg-slate-600 border border-slate-300 dark:border-slate-600 transition-colors shadow-xs cursor-pointer shrink-0"
                  >
                    <Lock className="w-3.5 h-3.5 text-blue-500" />
                    Desbloquear para Editar
                  </button>
                )}
              </div>
            </div>

            {showHelpGoogle && (
              <div className="p-4 bg-blue-50/70 dark:bg-blue-950/30 rounded-xl border border-blue-200 dark:border-blue-800/60 text-xs text-gray-700 dark:text-gray-300 space-y-2">
                <p className="font-semibold text-blue-700 dark:text-blue-300">
                  Instrucciones para cuentas de Google / Gmail:
                </p>
                <ol className="list-decimal list-inside space-y-1.5 text-gray-600 dark:text-gray-300">
                  <li>Inicia sesión en tu cuenta de Google (<a href="https://myaccount.google.com" target="_blank" rel="noreferrer" className="text-blue-600 underline">myaccount.google.com</a>).</li>
                  <li>Ve a la pestaña <strong>Seguridad</strong> y asegúrate de tener activada la <strong>Verificación en dos pasos</strong>.</li>
                  <li>Busca la sección <strong>Contraseñas de aplicaciones</strong> (o visita <a href="https://myaccount.google.com/apppasswords" target="_blank" rel="noreferrer" className="text-blue-600 underline">apppasswords</a>).</li>
                  <li>Crea una nueva contraseña con el nombre "SafeMining" (Google generará una clave de 16 caracteres, ej: <code>abcd efgh ijkl mnop</code>).</li>
                  <li>Copia esa clave y pégala en el campo de contraseña a continuación.</li>
                </ol>
              </div>
            )}

            <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
              {/* Correo de Contacto y Envío */}
              <div>
                <label className="block text-xs font-semibold text-gray-800 dark:text-gray-200 mb-1.5">
                  Correo de Contacto y Envío de Notificaciones <span className="text-red-500">*</span>
                </label>
                <input
                  type="email"
                  name="correoContacto"
                  value={generalForm.correoContacto}
                  onChange={handleChangeGeneral}
                  disabled={!isMailUnlocked}
                  placeholder="Ej. notificaciones@safemining.com o mineriavr@gmail.com"
                  className="w-full px-4 py-2.5 rounded-lg border border-gray-300 dark:border-gray-600 bg-white dark:bg-gray-900 text-gray-900 dark:text-white text-sm focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none transition-all disabled:bg-gray-100/80 dark:disabled:bg-gray-900/50 disabled:text-gray-700 dark:disabled:text-gray-300 disabled:cursor-not-allowed"
                  required
                />
                <p className="text-[11px] text-gray-500 dark:text-gray-400 mt-1">
                  A partir de este correo se remitirán los mensajes y figurará en el pie de página de certificados y soporte.
                </p>
              </div>

              {/* Contraseña de Aplicación / Clave SMTP */}
              <div>
                <div className="flex items-center justify-between mb-1.5">
                  <label className="block text-xs font-semibold text-gray-800 dark:text-gray-200">
                    Contraseña de Aplicación (Google App Password / Clave SMTP)
                  </label>
                  {generalForm.hasMailPassword && (
                    <span className="text-[11px] font-medium text-emerald-600 dark:text-emerald-400 flex items-center gap-1">
                      <CheckCircle2 className="w-3.5 h-3.5" /> Clave activa en el servidor
                    </span>
                  )}
                </div>

                {/* Indicador visual cuando ya existe una contraseña guardada en el servidor */}
                {generalForm.hasMailPassword && !generalForm.mailPassword && (
                  <div className="mb-2 p-2 rounded-lg bg-emerald-50/70 dark:bg-emerald-950/20 border border-emerald-200 dark:border-emerald-800/40 flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <Key className="w-4 h-4 text-emerald-600 dark:text-emerald-400" />
                      <span className="text-xs text-emerald-900 dark:text-emerald-300 font-mono tracking-widest font-bold">
                        •••• •••• •••• ••••
                      </span>
                      <span className="text-[11px] text-emerald-700 dark:text-emerald-400 ml-1">
                        (Clave guardada y protegida en BD)
                      </span>
                    </div>
                    <span className="text-[10px] bg-emerald-100 dark:bg-emerald-900/50 text-emerald-800 dark:text-emerald-300 px-2 py-0.5 rounded-full font-medium">
                      Activa
                    </span>
                  </div>
                )}

                <div className="relative">
                  <input
                    type={showMailPassword ? "text" : "password"}
                    name="mailPassword"
                    value={generalForm.mailPassword}
                    onChange={handleChangeGeneral}
                    disabled={!isMailUnlocked}
                    autoComplete="new-password"
                    placeholder={
                      !isMailUnlocked
                        ? "Desbloquea el servidor para cambiar la clave"
                        : generalForm.hasMailPassword
                        ? "Escribe una nueva clave solo si deseas cambiarla (o deja vacío para mantener la actual)"
                        : "Pega aquí la clave de 16 caracteres de Google"
                    }
                    className="w-full pl-4 pr-10 py-2.5 rounded-lg border border-gray-300 dark:border-gray-600 bg-white dark:bg-gray-900 text-gray-900 dark:text-white text-sm focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none transition-all disabled:bg-gray-100/80 dark:disabled:bg-gray-900/50 disabled:text-gray-700 dark:disabled:text-gray-300 disabled:cursor-not-allowed"
                  />
                  <button
                    type="button"
                    onClick={() => setShowMailPassword(!showMailPassword)}
                    disabled={!isMailUnlocked && !generalForm.mailPassword}
                    className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600 dark:hover:text-gray-200 cursor-pointer disabled:opacity-40"
                    title={showMailPassword ? "Ocultar contraseña" : "Ver contraseña escrita"}
                  >
                    {showMailPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                  </button>
                </div>
                <p className="text-[11px] text-gray-500 dark:text-gray-400 mt-1">
                  {generalForm.hasMailPassword
                    ? "Por seguridad, el servidor nunca envía tu contraseña real al navegador. Si no deseas cambiarla, deja este campo en blanco."
                    : "Requerida por Google/Gmail para autorizar el envío de correos desde la plataforma de forma segura."}
                </p>
              </div>
            </div>

            {/* Acciones de la Configuración de Correo */}
            <div className="pt-4 border-t border-gray-100 dark:border-gray-700 flex flex-wrap items-center justify-between gap-3">
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => setTestEmailModalOpen(true)}
                  className="inline-flex items-center gap-2 px-4 py-2 text-xs font-semibold rounded-lg bg-blue-50 text-blue-700 border border-blue-200 hover:bg-blue-100 dark:bg-blue-950/40 dark:text-blue-300 dark:border-blue-800 transition-colors shadow-xs cursor-pointer"
                >
                  <Send className="w-3.5 h-3.5" />
                  Probar Envío de Correo
                </button>
                <span className="text-xs text-gray-500 dark:text-gray-400 hidden sm:inline">
                  Verifica que la cuenta y clave funcionen antes de guardar.
                </span>
              </div>

              {!isMailUnlocked ? (
                <button
                  type="button"
                  onClick={() => setIsMailUnlocked(true)}
                  className="inline-flex items-center gap-1.5 px-4 py-2 text-xs font-semibold rounded-lg bg-white dark:bg-gray-800 text-blue-600 dark:text-blue-400 border border-gray-300 dark:border-gray-600 hover:bg-gray-50 dark:hover:bg-gray-700 shadow-2xs transition-colors cursor-pointer"
                >
                  <Unlock className="w-3.5 h-3.5" />
                  Desbloquear para Modificar
                </button>
              ) : (
                <div className="flex items-center gap-2.5">
                  <button
                    type="button"
                    onClick={handleCancelMail}
                    disabled={savingMail}
                    className="px-4 py-2 text-xs font-semibold rounded-lg text-gray-600 dark:text-gray-300 hover:bg-gray-100 dark:hover:bg-gray-700 transition-colors cursor-pointer"
                  >
                    Cancelar
                  </button>
                  <button
                    type="button"
                    onClick={handleSaveMail}
                    disabled={savingMail}
                    className="inline-flex items-center gap-2 px-5 py-2 text-xs font-semibold rounded-lg bg-blue-600 text-white hover:bg-blue-700 shadow-sm disabled:opacity-50 transition-colors cursor-pointer"
                  >
                    <Save className="w-3.5 h-3.5" />
                    {savingMail ? "Guardando..." : "Guardar Servidor de Correo"}
                  </button>
                </div>
              )}
            </div>
          </div>

          {/* Plantillas Base de Correo */}
          <EmailTemplatesManager mode="admin" />
        </div>
      )}

      {/* Modal para Probar Envío de Correo */}
      {testEmailModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm animate-fadeIn">
          <div className="bg-white dark:bg-gray-800 rounded-2xl shadow-xl border border-gray-200 dark:border-gray-700 max-w-md w-full p-6 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-gray-900 dark:text-white flex items-center gap-2">
                <Send className="w-5 h-5 text-blue-600" />
                Probar Envío de Correo
              </h3>
              <button
                type="button"
                onClick={() => setTestEmailModalOpen(false)}
                className="text-gray-400 hover:text-gray-600 dark:hover:text-gray-200 cursor-pointer"
              >
                ✕
              </button>
            </div>
            <p className="text-xs text-gray-600 dark:text-gray-400">
              Se enviará un correo de prueba oficial para confirmar que el servidor SMTP y las credenciales funcionan correctamente antes de guardar.
            </p>

            {/* Resumen de Credenciales a Probar */}
            <div className="p-3 bg-blue-50/70 dark:bg-blue-950/30 rounded-xl border border-blue-200 dark:border-blue-800/50 text-xs space-y-1.5">
              <div className="flex justify-between items-center text-gray-700 dark:text-gray-300">
                <span className="text-gray-500">Cuenta remitente a probar:</span>
                <span className="font-semibold text-blue-600 dark:text-blue-400">{generalForm.correoContacto || "No ingresada"}</span>
              </div>
              <div className="flex justify-between items-center text-gray-700 dark:text-gray-300">
                <span className="text-gray-500">Contraseña de aplicación:</span>
                <span className="font-medium text-emerald-600 dark:text-emerald-400">
                  {generalForm.mailPassword
                    ? "✓ Nueva clave ingresada"
                    : generalForm.hasMailPassword
                    ? "✓ Clave guardada en el servidor"
                    : "⚠️ Sin clave ingresada"}
                </span>
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-gray-800 dark:text-gray-200 mb-1">
                Destinatario de la prueba
              </label>
              <input
                type="email"
                value={testEmailRecipient}
                onChange={(e) => setTestEmailRecipient(e.target.value)}
                placeholder="ejemplo@correo.com"
                className="w-full px-3 py-2 rounded-lg border border-gray-300 dark:border-gray-600 bg-white dark:bg-gray-900 text-gray-900 dark:text-white text-sm outline-none focus:ring-2 focus:ring-blue-500"
              />
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setTestEmailModalOpen(false)}
                className="px-4 py-2 text-xs font-medium rounded-lg text-gray-700 dark:text-gray-300 bg-gray-100 dark:bg-gray-700 hover:bg-gray-200 cursor-pointer"
              >
                Cancelar
              </button>
              <button
                type="button"
                onClick={handleTestEmail}
                disabled={testingEmail || !testEmailRecipient.trim()}
                className="inline-flex items-center gap-1.5 px-4 py-2 text-xs font-semibold rounded-lg bg-blue-600 text-white hover:bg-blue-700 disabled:opacity-50 transition-colors cursor-pointer"
              >
                {testingEmail ? (
                  <>
                    <div className="w-3.5 h-3.5 border-2 border-white border-t-transparent rounded-full animate-spin" />
                    Enviando prueba...
                  </>
                ) : (
                  <>
                    <Send className="w-3.5 h-3.5" />
                    Enviar Correo de Prueba
                  </>
                )}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
