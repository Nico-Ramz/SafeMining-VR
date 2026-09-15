import React, { useState, useEffect } from "react";
import { notify } from "../../shared/utils/notification";
import { GlobalConfigService, GlobalConfigDto } from "../../services/GlobalConfigService";
import { Save, Clock, ShieldAlert, Shield } from "lucide-react";

export function GlobalConfig() {
  const [config, setConfig] = useState({
    jwtDurationMinutes: "" as number | string,
    maxLoginAttempts: "" as number | string,
    lockDurationMinutes: "" as number | string
  });
  
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    GlobalConfigService.getConfig()
      .then((data) => {
        setConfig({
          jwtDurationMinutes: data.jwtDurationMinutes,
          maxLoginAttempts: data.maxLoginAttempts,
          lockDurationMinutes: data.lockDurationMinutes
        });
        setLoading(false);
      })
      .catch((error) => {
        notify.error(error, "Error cargando la configuración global");
        setLoading(false);
      });
  }, []);

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const { name, value } = e.target;
    setConfig(prev => ({
      ...prev,
      [name]: value === "" ? "" : Number(value)
    }));
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      setSaving(true);
      const updated = await GlobalConfigService.updateConfig(config as GlobalConfigDto);
      setConfig({
        jwtDurationMinutes: updated.jwtDurationMinutes,
        maxLoginAttempts: updated.maxLoginAttempts,
        lockDurationMinutes: updated.lockDurationMinutes
      });
      notify.success("Configuración global actualizada correctamente");
    } catch (err: any) {
      notify.error(err, "Ocurrió un problema al guardar la configuración");
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center p-12">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600"></div>
      </div>
    );
  }

  return (
    <div className="max-w-3xl mx-auto p-4 sm:p-6 lg:p-8">
      <div className="mb-8">
        <h1 className="text-3xl font-bold text-gray-900 dark:text-white flex items-center gap-3">
          <Shield className="w-8 h-8 text-blue-600" />
          Configuración Global del Sistema
        </h1>
        <p className="mt-2 text-gray-600 dark:text-gray-400">
          Ajustes técnicos y políticas de seguridad aplicables a todas las empresas del sistema.
        </p>
      </div>
      
      <div className="bg-white dark:bg-gray-800 rounded-2xl shadow-sm border border-gray-200 dark:border-gray-700 overflow-hidden">
        <form onSubmit={handleSave} className="divide-y divide-gray-200 dark:divide-gray-700">
          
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
                  onChange={handleChange}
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
                onChange={handleChange}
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
                  onChange={handleChange}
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
              disabled={saving}
              className="inline-flex items-center gap-2 px-6 py-3 border border-transparent text-sm font-medium rounded-lg shadow-sm text-white bg-blue-600 hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500 disabled:opacity-50 transition-colors"
            >
              <Save className="w-4 h-4" />
              {saving ? 'Guardando cambios...' : 'Guardar Configuración'}
            </button>
          </div>

        </form>
      </div>
    </div>
  );
}
