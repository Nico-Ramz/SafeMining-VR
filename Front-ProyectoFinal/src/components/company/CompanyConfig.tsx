import { useState, useEffect } from "react";
import { notify } from "../../shared/utils/notification";
import {
  PlantillaCertificadoService,
  PlantillaCertificadoDto
} from "../../services/PlantillaCertificadoService";
import { CertificateEditor } from "../shared/CertificateEditor";
import { EmailTemplatesManager } from "../shared/EmailTemplatesManager";
import { Settings, Award, Mail } from "lucide-react";

export function CompanyConfig() {
  const [activeTab, setActiveTab] = useState<"certificados" | "correos">("certificados");
  const [companyTemplate, setCompanyTemplate] = useState<PlantillaCertificadoDto | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    loadCompanyTemplate();
  }, []);

  const loadCompanyTemplate = async () => {
    try {
      setLoading(true);
      const data = await PlantillaCertificadoService.getCompanyTemplate();
      setCompanyTemplate(data);
    } catch (err: any) {
      notify.error(err, "Error al cargar la configuración de certificados de la empresa");
    } finally {
      setLoading(false);
    }
  };

  const handleSave = async (updatedData: PlantillaCertificadoDto) => {
    try {
      const saved = await PlantillaCertificadoService.updateCompanyTemplate(updatedData);
      setCompanyTemplate(saved);
      notify.success("Plantilla de certificado de la empresa guardada correctamente");
    } catch (err: any) {
      notify.error(err, "Ocurrió un error al guardar la plantilla de la empresa");
      throw err;
    }
  };

  const handleReset = async () => {
    try {
      const restored = await PlantillaCertificadoService.resetToDefaultCompanyTemplate();
      setCompanyTemplate(restored);
      notify.success("La plantilla se ha restaurado al modelo base del sistema");
    } catch (err: any) {
      notify.error(err, "No se pudo restaurar la plantilla al modelo base");
      throw err;
    }
  };

  return (
    <div className="max-w-7xl mx-auto p-4 sm:p-6 lg:p-8 space-y-8">
      {/* Encabezado Principal de Empresa */}
      <div>
        <h1 className="text-3xl font-bold text-gray-900 dark:text-white flex items-center gap-3">
          <Settings className="w-8 h-8 text-blue-600" />
          Configuración de Empresa
        </h1>
        <p className="mt-2 text-gray-600 dark:text-gray-400">
          Personaliza los certificados oficiales y las plantillas de correo electrónico generadas para tu organización.
        </p>
      </div>

      {/* Tabs Modernas */}
      <div className="flex border-b border-gray-200 dark:border-gray-700 space-x-2">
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
          Diseño del Certificado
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

      {/* PESTAÑA 1: Certificados */}
      {activeTab === "certificados" && (
        <>
          {loading || !companyTemplate ? (
            <div className="flex items-center justify-center p-16">
              <div className="animate-spin rounded-full h-10 w-10 border-b-2 border-blue-600"></div>
            </div>
          ) : (
            <div className="space-y-6">
              <CertificateEditor
                mode="company"
                data={companyTemplate}
                onSave={handleSave}
                onReset={handleReset}
              />
            </div>
          )}
        </>
      )}

      {/* PESTAÑA 2: Correos */}
      {activeTab === "correos" && (
        <EmailTemplatesManager mode="company" />
      )}
    </div>
  );
}
