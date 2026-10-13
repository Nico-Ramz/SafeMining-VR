import React, { useState, useEffect } from "react";
import { notify } from "../../shared/utils/notification";
import { GlobalConfigService, GlobalConfigDto } from "../../services/GlobalConfigService";
import {
  PlantillaCertificadoService,
  PlantillaCertificadoDto
} from "../../services/PlantillaCertificadoService";
import { CertificateEditor } from "../shared/CertificateEditor";
import { EmailTemplatesManager } from "../shared/EmailTemplatesManager";
import { Save, Clock, ShieldAlert, Shield, Award, Mail } from "lucide-react";

export function GlobalConfig() {
  const [activeTab, setActiveTab] = useState<"seguridad" | "certificados" | "correos">("seguridad");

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
    // Carga inicial de configuración técnica de seguridad
    GlobalConfigService.getConfig()
      .then((data) => {
        setConfig({
          jwtDurationMinutes: data.jwtDurationMinutes,
          maxLoginAttempts: data.maxLoginAttempts,
          lockDurationMinutes: data.lockDurationMinutes
        });
        setLoadingConfig(false);
      })
      .catch((error) => {
        notify.error(error, "Error cargando la configuración global de seguridad");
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

  const handleChangeConfig = (e: React.ChangeEvent<HTMLInputElement>) => {
    const { name, value } = e.target;
    setConfig(prev => ({
      ...prev,
      [name]: value === "" ? "" : Number(value)
    }));
  };

  const handleSaveSecurity = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      setSavingConfig(true);
      const updated = await GlobalConfigService.updateConfig(config as GlobalConfigDto);
      setConfig({
        jwtDurationMinutes: updated.jwtDurationMinutes,
        maxLoginAttempts: updated.maxLoginAttempts,
        lockDurationMinutes: updated.lockDurationMinutes
      });
      notify.success("Configuración de seguridad actualizada correctamente");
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
          Configuración Global del Sistema
        </h1>
        <p className="mt-2 text-gray-600 dark:text-gray-400">
          Ajustes técnicos, políticas de seguridad y modelos base aplicables a todas las empresas del sistema.
        </p>
      </div>

      {/* Tabs Modernas para Organizar los Apartados */}
      <div className="flex border-b border-gray-200 dark:border-gray-700 space-x-2">
        <button
          type="button"
          onClick={() => setActiveTab("seguridad")}
          className={`flex items-center gap-2.5 pb-3.5 px-4 text-sm font-semibold border-b-2 transition-all ${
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
          className={`flex items-center gap-2.5 pb-3.5 px-4 text-sm font-semibold border-b-2 transition-all ${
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
          className={`flex items-center gap-2.5 pb-3.5 px-4 text-sm font-semibold border-b-2 transition-all ${
            activeTab === "correos"
              ? "border-blue-600 text-blue-600 dark:text-blue-400"
              : "border-transparent text-gray-500 hover:text-gray-700 dark:text-gray-400 dark:hover:text-gray-300"
          }`}
        >
          <Mail className="w-4 h-4" />
          Plantillas de Correo
        </button>
      </div>

      {/* PESTAÑA 1: Seguridad y Accesos */}
      {activeTab === "seguridad" && (
        <div className="max-w-3xl">
          {loadingConfig ? (
            <div className="flex items-center justify-center p-12">
              <div className="animate-spin rounded-full h-10 w-10 border-b-2 border-blue-600"></div>
            </div>
          ) : (
            <div className="bg-white dark:bg-gray-800 rounded-2xl shadow-sm border border-gray-200 dark:border-gray-700 overflow-hidden">
              <form onSubmit={handleSaveSecurity} className="divide-y divide-gray-200 dark:divide-gray-700">
                
                <div className="p-6 sm:p-8 grid grid-cols-1 md:grid-cols-3 gap-6">
                  <div className="md:col-span-1">
                    <label className="flex items-center gap-2 text-sm font-semibold text-gray-900 dark:text-white mb-1">
                      <Clock className="w-4 h-4 text-gray-500" />
                      Duración de Sesión
                    </label>
                    <p className="text-sm text-gray-500 dark:text-gray-400">
                      Tiempo de validez del token JWT en minutos.
                    </p>
                  </div>
                  <div className="md:col-span-2">
                    <div className="relative rounded-md shadow-sm">
                      <input
                        type="number"
                        name="jwtDurationMinutes"
                        value={config.jwtDurationMinutes}
                        onChange={handleChangeConfig}
                        min="1"
                        required
                        className="block w-full rounded-lg border-gray-300 dark:border-gray-600 pl-4 pr-16 py-3 focus:border-blue-500 focus:ring-blue-500 sm:text-sm bg-gray-50 dark:bg-gray-900 dark:text-white transition-colors"
                        placeholder="Ej. 1440"
                      />
                      <div className="absolute inset-y-0 right-0 flex items-center pr-4 pointer-events-none">
                        <span className="text-gray-500 dark:text-gray-400 sm:text-sm">minutos</span>
                      </div>
                    </div>
                  </div>
                </div>

                <div className="p-6 sm:p-8 grid grid-cols-1 md:grid-cols-3 gap-6">
                  <div className="md:col-span-1">
                    <label className="flex items-center gap-2 text-sm font-semibold text-gray-900 dark:text-white mb-1">
                      <ShieldAlert className="w-4 h-4 text-gray-500" />
                      Intentos Fallidos
                    </label>
                    <p className="text-sm text-gray-500 dark:text-gray-400">
                      Número máximo de errores antes de bloquear la cuenta.
                    </p>
                  </div>
                  <div className="md:col-span-2">
                    <input
                      type="number"
                      name="maxLoginAttempts"
                      value={config.maxLoginAttempts}
                      onChange={handleChangeConfig}
                      min="1"
                      max="20"
                      required
                      className="block w-full rounded-lg border-gray-300 dark:border-gray-600 px-4 py-3 focus:border-blue-500 focus:ring-blue-500 sm:text-sm bg-gray-50 dark:bg-gray-900 dark:text-white transition-colors"
                      placeholder="Ej. 5"
                    />
                  </div>
                </div>

                <div className="p-6 sm:p-8 grid grid-cols-1 md:grid-cols-3 gap-6">
                  <div className="md:col-span-1">
                    <label className="flex items-center gap-2 text-sm font-semibold text-gray-900 dark:text-white mb-1">
                      <Clock className="w-4 h-4 text-gray-500" />
                      Tiempo de Bloqueo
                    </label>
                    <p className="text-sm text-gray-500 dark:text-gray-400">
                      Duración del castigo tras agotar los intentos.
                    </p>
                  </div>
                  <div className="md:col-span-2">
                    <div className="relative rounded-md shadow-sm">
                      <input
                        type="number"
                        name="lockDurationMinutes"
                        value={config.lockDurationMinutes}
                        onChange={handleChangeConfig}
                        min="1"
                        required
                        className="block w-full rounded-lg border-gray-300 dark:border-gray-600 pl-4 pr-16 py-3 focus:border-blue-500 focus:ring-blue-500 sm:text-sm bg-gray-50 dark:bg-gray-900 dark:text-white transition-colors"
                        placeholder="Ej. 15"
                      />
                      <div className="absolute inset-y-0 right-0 flex items-center pr-4 pointer-events-none">
                        <span className="text-gray-500 dark:text-gray-400 sm:text-sm">minutos</span>
                      </div>
                    </div>
                  </div>
                </div>

                <div className="p-6 sm:p-8 bg-gray-50 dark:bg-gray-800/50 flex justify-end">
                  <button
                    type="submit"
                    disabled={savingConfig}
                    className="inline-flex items-center gap-2 px-6 py-3 border border-transparent text-sm font-medium rounded-lg shadow-sm text-white bg-blue-600 hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500 disabled:opacity-50 transition-colors"
                  >
                    <Save className="w-4 h-4" />
                    {savingConfig ? 'Guardando cambios...' : 'Guardar Configuración'}
                  </button>
                </div>

              </form>
            </div>
          )}
        </div>
      )}

      {/* PESTAÑA 2: Modelo Base de Certificados */}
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

      {/* PESTAÑA 3: Plantillas Base de Correo */}
      {activeTab === "correos" && (
        <EmailTemplatesManager mode="admin" />
      )}

    </div>
  );
}
