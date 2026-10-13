import { useState, useEffect, useRef } from "react";
import {
  PlantillaCertificadoDto,
} from "../../services/PlantillaCertificadoService";
import { notify } from "../../shared/utils/notification";
import {
  PenTool,
  Upload,
  Trash2,
  Building2,
  ShieldCheck,
  RefreshCw,
  Edit3,
  Lock,
  UserCheck,
} from "lucide-react";
import { SignaturePadModal } from "../shared/SignaturePadModal";

interface Props {
  companyTemplate: PlantillaCertificadoDto;
  onUpdateTemplate: (updated: PlantillaCertificadoDto) => Promise<void>;
  onRefreshTemplate?: () => Promise<void>;
}

export function CompanySignaturesManager({
  companyTemplate,
  onUpdateTemplate,
  onRefreshTemplate,
}: Props) {
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [savingEmpresa, setSavingEmpresa] = useState(false);
  const [showSignPad, setShowSignPad] = useState(false);
  const empresaInputRef = useRef<HTMLInputElement>(null);

  // Estado para la Firma Institucional de la Dirección de la Empresa
  const [empresaFirma, setEmpresaFirma] = useState({
    nombre: companyTemplate.firma2Nombre || "",
    cargo: companyTemplate.firma2Cargo || "",
    imagen: companyTemplate.firma2Imagen || "",
  });

  useEffect(() => {
    setEmpresaFirma({
      nombre: companyTemplate.firma2Nombre || "",
      cargo: companyTemplate.firma2Cargo || "",
      imagen: companyTemplate.firma2Imagen || "",
    });
  }, [companyTemplate]);

  const handleRefreshAll = async () => {
    try {
      setIsRefreshing(true);
      if (onRefreshTemplate) {
        await onRefreshTemplate();
      }
      notify.success("Datos de firmas sincronizados con la empresa");
    } catch (err: any) {
      notify.error(err, "Error al refrescar las firmas");
    } finally {
      setIsRefreshing(false);
    }
  };

  const handleEmpresaFileUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    if (!file.type.startsWith("image/")) {
      notify.error(new Error("Formato inválido"), "Por favor selecciona un archivo de imagen (PNG, JPG).");
      return;
    }
    if (file.size > 2 * 1024 * 1024) {
      notify.error(new Error("Archivo muy pesado"), "La imagen de firma no debe superar los 2MB.");
      return;
    }

    const reader = new FileReader();
    reader.onload = (event) => {
      const base64 = event.target?.result as string;
      setEmpresaFirma((prev) => ({ ...prev, imagen: base64 }));
      notify.success("Imagen de firma de empresa cargada");
    };
    reader.readAsDataURL(file);
  };

  const handleSaveEmpresaFirma = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      setSavingEmpresa(true);
      const updated: PlantillaCertificadoDto = {
        ...companyTemplate,
        firma2Nombre: empresaFirma.nombre,
        firma2Cargo: empresaFirma.cargo,
        firma2Imagen: empresaFirma.imagen,
      };
      await onUpdateTemplate(updated);
      notify.success("Firma institucional de la empresa guardada exitosamente");
    } catch (err: any) {
      notify.error(err, "Error al guardar la firma de la empresa");
    } finally {
      setSavingEmpresa(false);
    }
  };

  const handleRemoveEmpresaFirma = () => {
    setEmpresaFirma((prev) => ({ ...prev, imagen: "" }));
  };

  return (
    <div className="space-y-8 animate-in fade-in duration-200">
      {/* Banner de Sincronización y Políticas de Firma */}
      <div className="p-5 rounded-2xl border border-blue-200 bg-blue-50/70 dark:bg-blue-950/20 dark:border-blue-900 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div className="flex items-start gap-3.5">
          <ShieldCheck className="w-5 h-5 text-blue-600 dark:text-blue-400 shrink-0 mt-0.5" />
          <div className="text-sm">
            <h4 className="font-bold text-blue-900 dark:text-blue-300">
              Firma Institucional de la Empresa
            </h4>
            <p className="text-blue-800 dark:text-blue-400 mt-1 leading-relaxed text-xs sm:text-sm">
              Como administrador de empresa configuras la rúbrica oficial de la Dirección. Esta firma representará a la empresa como autoridad emisora en todos los certificados oficiales.
            </p>
          </div>
        </div>
        <button
          type="button"
          onClick={handleRefreshAll}
          disabled={isRefreshing}
          className="shrink-0 flex items-center gap-2 px-3.5 py-2 rounded-xl text-xs font-semibold bg-white dark:bg-gray-800 border border-blue-200 dark:border-blue-800 text-blue-700 dark:text-blue-300 hover:bg-blue-100 dark:hover:bg-blue-900/40 transition-colors shadow-xs disabled:opacity-50"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${isRefreshing ? "animate-spin" : ""}`} />
          Sincronizar Datos
        </button>
      </div>

      {/* SECCIÓN: Firma Institucional de la Dirección de la Empresa */}
      <div className="bg-white dark:bg-gray-800 rounded-2xl border border-gray-200 dark:border-gray-700 p-6 shadow-sm space-y-6">
        <div className="flex items-center gap-3 pb-4 border-b border-gray-100 dark:border-gray-700">
          <div className="w-10 h-10 rounded-xl bg-blue-100 dark:bg-blue-900/40 text-blue-600 dark:text-blue-400 flex items-center justify-center">
            <Building2 className="w-5 h-5" />
          </div>
          <div>
            <h3 className="text-lg font-bold text-gray-900 dark:text-white">
              Firma de Dirección / Autoridad de la Empresa
            </h3>
            <p className="text-xs text-gray-500 dark:text-gray-400">
              Corresponde al Firmante 2 de los certificados (Gerente General, Director de Operaciones o Representante Legal).
            </p>
          </div>
        </div>

        <form onSubmit={handleSaveEmpresaFirma} className="space-y-5">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-gray-700 dark:text-gray-300 mb-1">
                Nombre y Apellido de la Autoridad
              </label>
              <input
                type="text"
                value={empresaFirma.nombre}
                onChange={(e) => setEmpresaFirma((prev) => ({ ...prev, nombre: e.target.value }))}
                placeholder="Ej. Ing. Carlos Rodríguez"
                required
                className="block w-full rounded-lg border border-gray-300 dark:border-gray-600 px-3.5 py-2 text-sm bg-white dark:bg-gray-900 text-gray-900 dark:text-white focus:ring-2 focus:ring-blue-500 transition-colors"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-gray-700 dark:text-gray-300 mb-1">
                Cargo o Título Institucional
              </label>
              <input
                type="text"
                value={empresaFirma.cargo}
                onChange={(e) => setEmpresaFirma((prev) => ({ ...prev, cargo: e.target.value }))}
                placeholder="Ej. Gerente General / Dirección de Operaciones"
                required
                className="block w-full rounded-lg border border-gray-300 dark:border-gray-600 px-3.5 py-2 text-sm bg-white dark:bg-gray-900 text-gray-900 dark:text-white focus:ring-2 focus:ring-blue-500 transition-colors"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-gray-700 dark:text-gray-300 mb-1.5">
              Rúbrica / Firma Digitalizada Institucional
            </label>

            {/* Input oculto para subida de archivo */}
            <input
              ref={empresaInputRef}
              type="file"
              accept="image/*"
              className="hidden"
              onChange={handleEmpresaFileUpload}
            />

            {empresaFirma.imagen ? (
              <div className="flex flex-col sm:flex-row items-center justify-between gap-4 p-4 rounded-xl border border-gray-200 dark:border-gray-700 bg-gray-50 dark:bg-gray-900/40">
                <div className="flex items-center gap-4">
                  <div className="h-16 w-36 bg-white dark:bg-gray-800 rounded-lg border border-gray-200 dark:border-gray-700 p-2 flex items-center justify-center overflow-hidden shadow-xs">
                    <img
                      src={empresaFirma.imagen}
                      alt="Firma Empresa"
                      className="max-h-full max-w-full object-contain"
                    />
                  </div>
                  <div>
                    <span className="text-xs font-semibold text-emerald-600 dark:text-emerald-400 flex items-center gap-1">
                      ✓ Firma registrada
                    </span>
                    <p className="text-[11px] text-gray-500 dark:text-gray-400 mt-0.5">
                      Se estampará en los certificados emitidos.
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-2 w-full sm:w-auto">
                  <button
                    type="button"
                    onClick={() => setShowSignPad(true)}
                    className="flex-1 sm:flex-none inline-flex items-center justify-center gap-1.5 px-3 py-2 text-xs font-semibold rounded-lg border border-gray-300 dark:border-gray-600 hover:bg-white dark:hover:bg-gray-800 text-gray-700 dark:text-gray-300 transition-colors"
                  >
                    <Edit3 className="w-3.5 h-3.5" />
                    Volver a trazar
                  </button>
                  <button
                    type="button"
                    onClick={handleRemoveEmpresaFirma}
                    className="p-2 text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/30 rounded-lg transition-colors"
                    title="Eliminar firma"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <button
                  type="button"
                  onClick={() => setShowSignPad(true)}
                  className="border-2 border-dashed border-gray-300 dark:border-gray-600 hover:border-emerald-500 rounded-xl p-5 text-center cursor-pointer hover:bg-emerald-50/20 dark:hover:bg-emerald-900/10 transition-colors flex flex-col items-center justify-center group"
                >
                  <div className="w-9 h-9 rounded-full bg-emerald-100 dark:bg-emerald-950/40 text-emerald-600 dark:text-emerald-400 flex items-center justify-center mb-2 group-hover:scale-110 transition-transform">
                    <Edit3 className="w-4 h-4" />
                  </div>
                  <p className="text-xs font-bold text-gray-900 dark:text-white">
                    Dibujar con lápiz digital
                  </p>
                  <p className="text-[10px] text-gray-500 dark:text-gray-400 mt-0.5">
                    Trazar firma con mouse o pantalla táctil
                  </p>
                </button>

                <button
                  type="button"
                  onClick={() => empresaInputRef.current?.click()}
                  className="border-2 border-dashed border-gray-300 dark:border-gray-600 hover:border-blue-500 rounded-xl p-5 text-center cursor-pointer hover:bg-blue-50/20 dark:hover:bg-blue-900/10 transition-colors flex flex-col items-center justify-center group"
                >
                  <div className="w-9 h-9 rounded-full bg-gray-100 dark:bg-gray-800 text-gray-600 dark:text-gray-300 flex items-center justify-center mb-2 group-hover:scale-110 transition-transform">
                    <Upload className="w-4 h-4" />
                  </div>
                  <p className="text-xs font-bold text-gray-900 dark:text-white">
                    Subir imagen escaneada
                  </p>
                  <p className="text-[10px] text-gray-500 dark:text-gray-400 mt-0.5">
                    PNG o JPG con fondo transparente (máx 2MB)
                  </p>
                </button>
              </div>
            )}
          </div>

          <div className="flex justify-end pt-2">
            <button
              type="submit"
              disabled={savingEmpresa}
              className="inline-flex items-center gap-2 px-6 py-2.5 rounded-xl bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold shadow-xs disabled:opacity-50 transition-colors"
            >
              <PenTool className="w-4 h-4" />
              {savingEmpresa ? "Guardando..." : "Guardar Firma Institucional"}
            </button>
          </div>
        </form>
      </div>

      {/* Tarjeta de Seguridad y Autonomía de Firmas de Coordinadores */}
      <div className="p-6 rounded-2xl border border-gray-200 dark:border-gray-700 bg-white dark:bg-gray-800/80 shadow-xs flex flex-col sm:flex-row items-start gap-4">
        <div className="w-12 h-12 rounded-xl bg-emerald-100 dark:bg-emerald-900/30 text-emerald-600 dark:text-emerald-400 flex items-center justify-center shrink-0">
          <Lock className="w-6 h-6" />
        </div>
        <div className="space-y-1.5 flex-1">
          <div className="flex items-center gap-2">
            <h4 className="font-bold text-sm text-gray-900 dark:text-white">
              Privacidad y Seguridad: Firmas de los Coordinadores
            </h4>
            <span className="text-[10px] font-semibold px-2 py-0.5 rounded-full bg-emerald-100 dark:bg-emerald-950/50 text-emerald-800 dark:text-emerald-300 flex items-center gap-1">
              <UserCheck className="w-3 h-3" /> Personal e Intransferible
            </span>
          </div>
          <p className="text-xs text-gray-600 dark:text-gray-300 leading-relaxed">
            Por motivos de validez legal, autenticidad y seguridad, las firmas de los coordinadores ya no pueden ser trazadas ni administradas por terceros. Cada coordinador debe registrar de forma autónoma su propia firma manuscrita desde la sección <strong>Mi Perfil</strong> con su cuenta personal.
          </p>
          <p className="text-[11px] text-gray-500 dark:text-gray-400 pt-1">
            Al finalizar y aprobar un programa, el sistema vinculará y estampará automáticamente la firma registrada del coordinador responsable asignado a dicho programa.
          </p>
        </div>
      </div>

      {/* Modal de Lienzo de Firma Interactivo para Dirección */}
      <SignaturePadModal
        isOpen={showSignPad}
        onClose={() => setShowSignPad(false)}
        onSave={(b64) => {
          setEmpresaFirma((prev) => ({ ...prev, imagen: b64 }));
          notify.success("Firma de la dirección trazada", {
            description: "Haz clic en 'Guardar Firma Institucional' para confirmar los cambios.",
          });
        }}
        title="Dibujar Firma de la Dirección de Empresa"
        subtitle="Traza la firma con el mouse o panel táctil que representará a la empresa en los certificados."
      />
    </div>
  );
}
