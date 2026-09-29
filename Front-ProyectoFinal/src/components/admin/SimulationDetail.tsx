// @ts-nocheck
import { useState, useEffect } from "react";
import { useNavigate, useParams } from "react-router-dom";
import {
  Plus,
  Trash2,
  AlertCircle,
  Check,
  Percent,
} from "lucide-react";
import {
  PageHeader,
  PrimaryBtn,
  OutlinedBtn,
  InputField,
  SelectField,
  Toggle,
  SectionLabel,
  Breadcrumb,
  colors,
  Card,
} from "../shared";
import { CompanyService } from "../../services/CompanyService";
import { SimulacionService, IMetricaEvaluacion } from "../../services/SimulacionService";
import { notify } from "../../shared/utils/notification";

interface ICompanyOption {
  id: number;
  name: string;
}

export function SimulationDetail() {
  const { id } = useParams();
  const navigate = useNavigate();
  const isNew = !id || id === "new" || id === "undefined";

  const [form, setForm] = useState({
    name: "",
    description: "",
    category: "General",
    difficulty: "Intermedio",
    duration: 15,
    version: "1.0",
    sceneId: "",
    assetUrl: "",
    status: true,
  });

  const [metrics, setMetrics] = useState<IMetricaEvaluacion[]>([
    {
      id: 1,
      name: "Tiempo de Respuesta",
      description: "Tiempo para iniciar la maniobra de seguridad",
      weight: 30,
      threshold: 70,
    },
    {
      id: 2,
      name: "Cumplimiento de Procedimiento",
      description: "Pasos y protocolos seguidos correctamente",
      weight: 40,
      threshold: 75,
    },
    {
      id: 3,
      name: "Uso de EPP",
      description: "Uso adecuado del equipamiento de protección personal",
      weight: 30,
      threshold: 80,
    },
  ]);

  const [companies, setCompanies] = useState<ICompanyOption[]>([]);
  const [selectedCompanies, setSelectedCompanies] = useState<number[]>([]);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [loading, setLoading] = useState(false);

  // Cargar empresas reales del sistema
  useEffect(() => {
    const fetchCompanies = async () => {
      try {
        const data = await CompanyService.getAll();
        const mapped = data
          .filter((c: any) => !c.fechaBajaEmpresa)
          .map((c: any) => ({
            id: c.idEmpresa,
            name: c.razonSocialEmpresa || c.nombreComercial || `Empresa #${c.idEmpresa}`,
          }));
        setCompanies(mapped);
      } catch (err) {
        console.error("Error al cargar empresas:", err);
      }
    };

    fetchCompanies();
  }, []);

  // Cargar datos de simulación si es modo edición o visualización
  useEffect(() => {
    if (!isNew && id) {
      const fetchDetail = async () => {
        setLoading(true);
        try {
          const sim = await SimulacionService.getById(id);
          setForm({
            name: sim.name || "",
            description: sim.description || "",
            category: sim.category || "General",
            difficulty: sim.difficulty || "Intermedio",
            duration: sim.duration || 15,
            version: sim.version || "1.0",
            sceneId: sim.sceneId || "",
            assetUrl: sim.assetUrl || "",
            status: sim.status !== false,
          });
          if (sim.metrics && sim.metrics.length > 0) {
            setMetrics(sim.metrics);
          }
          if (sim.selectedCompanyIds) {
            setSelectedCompanies(sim.selectedCompanyIds);
          }
        } catch (err: any) {
          console.error("Error al cargar simulación:", err);
          notify.error(err, "No se pudo cargar la simulación");
        } finally {
          setLoading(false);
        }
      };

      fetchDetail();
    }
  }, [id, isNew]);

  const totalWeight = metrics.reduce((sum, m) => sum + (Number(m.weight) || 0), 0);
  const weightOk = Math.abs(totalWeight - 100) < 0.01;

  const addMetric = () => {
    setMetrics((prev) => [
      ...prev,
      {
        id: Date.now(),
        name: "",
        description: "",
        weight: 0,
        threshold: 75,
      },
    ]);
  };

  const removeMetric = (metricId?: number) => {
    if (!metricId) return;
    setMetrics((prev) => prev.filter((m) => m.id !== metricId));
  };

  const updateMetric = (
    metricId: number | undefined,
    field: keyof IMetricaEvaluacion,
    value: string | number
  ) => {
    if (metricId === undefined) return;
    setMetrics((prev) =>
      prev.map((m) =>
        m.id === metricId
          ? {
              ...m,
              [field]: typeof value === "string" && (field === "weight" || field === "threshold") ? Number(value) : value,
            }
          : m
      )
    );
  };

  const toggleCompany = (companyId: number) => {
    setSelectedCompanies((prev) =>
      prev.includes(companyId)
        ? prev.filter((c) => c !== companyId)
        : [...prev, companyId]
    );
  };

  const selectAll = () => setSelectedCompanies(companies.map((c) => c.id));
  const deselectAll = () => setSelectedCompanies([]);

  const handleSave = async () => {
    const newErrors: Record<string, string> = {};
    if (!form.name.trim()) newErrors.name = "El nombre de la simulación es obligatorio";
    if (!form.description.trim()) newErrors.description = "La descripción es obligatoria";
    if (!form.duration || Number(form.duration) <= 0) newErrors.duration = "La duración debe ser mayor a 0 minutos";
    if (!form.sceneId.trim()) newErrors.sceneId = "El ID de la escena Unity es obligatorio";

    if (Object.keys(newErrors).length > 0) {
      setErrors(newErrors);
      notify.error("Corrige los errores en los campos obligatorios");
      return;
    }
    setErrors({});

    if (metrics.length > 0 && !weightOk) {
      notify.error(
        `Los pesos de las métricas deben sumar exactamente 100% (actual: ${totalWeight}%)`
      );
      return;
    }

    setIsSubmitting(true);
    try {
      const payload = {
        nombre: form.name.trim(),
        descripcion: form.description.trim(),
        dificultad: form.difficulty,
        duracion: Number(form.duration),
        version: form.version ? form.version.trim() : "",
        idEscenaUnity: form.sceneId.trim(),
        urlAssetBundle: form.assetUrl.trim(),
        status: form.status,
        metricas: metrics,
        empresaIds: selectedCompanies,
      };

      if (isNew) {
        await SimulacionService.create(payload);
      } else {
        await SimulacionService.update(id, payload);
      }

      const companyMsg =
        selectedCompanies.length > 0
          ? `Asignada a ${selectedCompanies.length} empresas.`
          : "No asignada a ninguna empresa.";

      notify.success(
        isNew
          ? `Simulación creada exitosamente. ${companyMsg}`
          : `Nueva versión de simulación guardada y publicada exitosamente. Se actualizó en los programas activos y se preservó el historial de intentos previos.`
      );

      setTimeout(() => {
        navigate("/admin/simulations");
      }, 2000);
    } catch (err: any) {
      console.error("Error al guardar simulación:", err);
      notify.error(err, "Error al guardar la simulación");
    } finally {
      setIsSubmitting(false);
    }
  };

  const hasUnsavedChanges = Boolean(form.name || form.description || form.sceneId);

  return (
    <div>
      <Breadcrumb
        items={[
          {
            label: "Simulaciones",
            onClick: () => {
              if (hasUnsavedChanges) {
                if (confirm("¿Estás seguro de que deseas salir? Se perderán los cambios no guardados.")) {
                  navigate("/admin/simulations");
                }
              } else {
                navigate("/admin/simulations");
              }
            },
          },
          {
            label: isNew
              ? "Nueva Simulación"
              : form.name || "Detalle de Simulación",
          },
        ]}
      />

      <PageHeader
        title={
          isNew
            ? form.name || "Nueva Simulación"
            : form.name || "Detalle de Simulación"
        }
        actions={
          <>
            <OutlinedBtn
              onClick={() => {
                if (hasUnsavedChanges) {
                  if (confirm("¿Estás seguro de que deseas cancelar?")) {
                    navigate("/admin/simulations");
                  }
                } else {
                  navigate("/admin/simulations");
                }
              }}
            >
              Cancelar
            </OutlinedBtn>
            <PrimaryBtn onClick={handleSave} disabled={isSubmitting}>
              {isSubmitting ? "Guardando..." : "Guardar Simulación"}
            </PrimaryBtn>
          </>
        }
      />

      <div className="space-y-6 pb-20">
        {/* Información Básica */}
        <Card>
          <SectionLabel>Información Básica</SectionLabel>
          <div className="grid grid-cols-2 gap-5">
            <InputField
              label="Nombre de la Simulación"
              value={form.name}
              onChange={(v) => setForm((p) => ({ ...p, name: v }))}
              placeholder="Ej. Evacuación de Incendios en Mina"
              required
              error={errors.name}
              className="col-span-2"
            />
            <div className="col-span-2">
              <label
                className="block text-sm font-medium mb-1"
                style={{ color: colors.textPrimary }}
              >
                Descripción <span className="text-red-500 ml-1">*</span>
              </label>
              <textarea
                value={form.description}
                onChange={(e) => setForm((p) => ({ ...p, description: e.target.value }))}
                rows={3}
                placeholder="Describe el propósito y objetivos de esta simulación VR..."
                className="w-full px-3 py-2.5 rounded-lg border text-sm outline-none resize-none transition-all"
                style={{
                  borderColor: errors.description ? colors.error : colors.border,
                  backgroundColor: "var(--input-background, transparent)",
                  color: colors.textPrimary,
                }}
              />
              {errors.description && <p className="text-xs text-red-500 mt-1">{errors.description}</p>}
            </div>

            <SelectField
              label="Dificultad"
              value={form.difficulty}
              onChange={(v) => setForm((p) => ({ ...p, difficulty: v }))}
              options={["Básico", "Intermedio", "Avanzado"].map((v) => ({ label: v, value: v }))}
            />
            <InputField
              label="Duración (minutos)"
              type="number"
              value={form.duration}
              onChange={(v) => setForm((p) => ({ ...p, duration: v }))}
              required
              error={errors.duration}
            />
            <div>
              <label
                className="block text-sm font-medium mb-1"
                style={{ color: colors.textPrimary }}
              >
                Versión
              </label>
              <div
                className="flex items-center gap-2 px-3 py-2 rounded-lg border text-sm font-semibold"
                style={{
                  borderColor: colors.border,
                  backgroundColor: "rgba(99, 102, 241, 0.06)",
                  color: "#4f46e5",
                }}
              >
                <span className="px-2.5 py-0.5 rounded-full bg-indigo-100 text-indigo-700 text-xs font-bold tracking-wide">
                  v{form.version ? form.version.replace(/^[vV]/, "") : "1.0"}
                </span>
                <span className="text-xs text-slate-500 font-normal">
                  {isNew ? "(Versión inicial)" : "(Versión actual publicada)"}
                </span>
              </div>
              <p className="text-[11px] text-slate-500 mt-1.5 leading-relaxed">
                ℹ️ <strong>Versionado automático:</strong> Cambios mayores (escena o métricas agregadas/removidas) incrementan a +1.0. Cambios menores (textos o pesos) incrementan +0.1. Los empleados que ya rindieron conservan sus resultados intactos.
              </p>
            </div>
            <InputField
              label="ID de Escena Unity"
              value={form.sceneId}
              onChange={(v) => setForm((p) => ({ ...p, sceneId: v }))}
              placeholder="unity_scene_id"
              required
              error={errors.sceneId}
            />
          </div>
          <div className="mt-5">
            <Toggle
              label="Simulación activa"
              checked={form.status}
              onChange={(v) => setForm((p) => ({ ...p, status: v }))}
            />
          </div>
        </Card>

        {/* Métricas de Evaluación (Objetivos de Capacitación) */}
        <Card>
          <div className="flex items-center justify-between mb-4">
            <div>
              <SectionLabel>Métricas de Evaluación</SectionLabel>
              <p className="text-xs -mt-2" style={{ color: colors.textSecondary }}>
                Define los objetivos ponderados de la simulación. La suma de los pesos debe ser exactamente 100%.
              </p>
            </div>
            <div className="flex items-center gap-3">
              <span
                className={`text-xs font-semibold px-2.5 py-1 rounded-full flex items-center gap-1 ${
                  weightOk
                    ? "bg-green-500/15 text-green-600 dark:text-green-400"
                    : "bg-red-500/15 text-red-600 dark:text-red-400"
                }`}
              >
                <Percent size={13} />
                Total: {totalWeight}% {weightOk ? "(Correcto)" : "(Debe ser 100%)"}
              </span>
              <OutlinedBtn onClick={addMetric}>
                <Plus size={14} className="mr-1" /> Agregar Métrica
              </OutlinedBtn>
            </div>
          </div>

          {metrics.length === 0 ? (
            <div className="text-center py-6 border border-dashed rounded-xl" style={{ borderColor: colors.border }}>
              <p className="text-sm" style={{ color: colors.textSecondary }}>
                No hay métricas configuradas. Haz clic en "Agregar Métrica" para definir los criterios de evaluación.
              </p>
            </div>
          ) : (
            <div className="space-y-3">
              {metrics.map((metric, idx) => (
                <div
                  key={metric.id || idx}
                  className="p-4 rounded-xl border flex flex-col md:flex-row items-start md:items-center gap-3 transition-all"
                  style={{ borderColor: colors.border, backgroundColor: "var(--card)" }}
                >
                  <div className="flex-1 grid grid-cols-1 md:grid-cols-4 gap-3 w-full">
                    <div className="md:col-span-1">
                      <label className="block text-xs font-medium mb-1" style={{ color: colors.textSecondary }}>
                        Nombre Métrica
                      </label>
                      <input
                        type="text"
                        value={metric.name}
                        placeholder="Ej. Tiempo de respuesta"
                        onChange={(e) => updateMetric(metric.id, "name", e.target.value)}
                        className="w-full px-3 py-1.5 rounded-lg border text-sm outline-none"
                        style={{
                          borderColor: colors.border,
                          backgroundColor: "var(--input-background, transparent)",
                          color: colors.textPrimary,
                        }}
                      />
                    </div>
                    <div className="md:col-span-1">
                      <label className="block text-xs font-medium mb-1" style={{ color: colors.textSecondary }}>
                        Descripción
                      </label>
                      <input
                        type="text"
                        value={metric.description}
                        placeholder="Criterio de evaluación..."
                        onChange={(e) => updateMetric(metric.id, "description", e.target.value)}
                        className="w-full px-3 py-1.5 rounded-lg border text-sm outline-none"
                        style={{
                          borderColor: colors.border,
                          backgroundColor: "var(--input-background, transparent)",
                          color: colors.textPrimary,
                        }}
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-medium mb-1" style={{ color: colors.textSecondary }}>
                        Peso (%)
                      </label>
                      <input
                        type="number"
                        min="0"
                        max="100"
                        value={metric.weight}
                        onChange={(e) => updateMetric(metric.id, "weight", e.target.value)}
                        className="w-full px-3 py-1.5 rounded-lg border text-sm outline-none"
                        style={{
                          borderColor: colors.border,
                          backgroundColor: "var(--input-background, transparent)",
                          color: colors.textPrimary,
                        }}
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-medium mb-1" style={{ color: colors.textSecondary }}>
                        Umbral Mín. (%)
                      </label>
                      <input
                        type="number"
                        min="0"
                        max="100"
                        value={metric.threshold}
                        onChange={(e) => updateMetric(metric.id, "threshold", e.target.value)}
                        className="w-full px-3 py-1.5 rounded-lg border text-sm outline-none"
                        style={{
                          borderColor: colors.border,
                          backgroundColor: "var(--input-background, transparent)",
                          color: colors.textPrimary,
                        }}
                      />
                    </div>
                  </div>
                  <button
                    onClick={() => removeMetric(metric.id)}
                    className="p-2 rounded-lg text-red-500 hover:bg-red-50 dark:hover:bg-red-950/30 transition-colors self-end md:self-center"
                    title="Eliminar métrica"
                  >
                    <Trash2 size={16} />
                  </button>
                </div>
              ))}
            </div>
          )}
        </Card>

        {/* Asignación a Empresas (CA10, CA11, CA12, CA13) */}
        <Card>
          <div className="flex items-center justify-between mb-4">
            <SectionLabel>Asignación a Empresas</SectionLabel>
            <div className="flex items-center gap-1">
              <button
                onClick={selectAll}
                className="text-xs font-semibold px-2 py-1.5 rounded-md hover:bg-gray-100 dark:hover:bg-gray-800 transition-colors"
                style={{ color: colors.primary }}
              >
                Seleccionar todas
              </button>
              <span className="text-gray-300 dark:text-gray-600">|</span>
              <button
                onClick={deselectAll}
                className="text-xs font-semibold px-2 py-1.5 rounded-md hover:bg-gray-100 dark:hover:bg-gray-800 transition-colors"
                style={{ color: colors.textSecondary }}
              >
                Desmarcar todas
              </button>
            </div>
          </div>

          {companies.length === 0 ? (
            <p className="text-sm py-4" style={{ color: colors.textSecondary }}>
              No hay empresas registradas en el sistema.
            </p>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-3">
              {companies.map((company) => {
                const isSelected = selectedCompanies.includes(company.id);
                return (
                  <label
                    key={company.id}
                    className={`flex items-center gap-3 p-3 rounded-xl border cursor-pointer transition-all hover:shadow-sm ${
                      isSelected ? "bg-blue-50/40 dark:bg-blue-950/20" : "bg-card"
                    }`}
                    style={{
                      borderColor: isSelected ? colors.primary : colors.border,
                    }}
                  >
                    <div
                      className={`w-5 h-5 rounded border flex items-center justify-center transition-colors ${
                        isSelected ? "bg-primary border-primary" : "bg-card border-gray-300 dark:border-gray-600"
                      }`}
                      style={{
                        backgroundColor: isSelected ? colors.primary : "transparent",
                        borderColor: isSelected ? colors.primary : undefined,
                      }}
                    >
                      {isSelected && <Check size={14} className="text-white" strokeWidth={3} />}
                      <input
                        type="checkbox"
                        className="hidden"
                        checked={isSelected}
                        onChange={() => toggleCompany(company.id)}
                      />
                    </div>
                    <span
                      className="text-sm font-medium"
                      style={{
                        color: isSelected ? colors.primary : colors.textPrimary,
                      }}
                    >
                      {company.name}
                    </span>
                  </label>
                );
              })}
            </div>
          )}

          <div
            className="mt-4 p-3 rounded-lg flex items-center gap-2"
            style={{ backgroundColor: colors.bg }}
          >
            <AlertCircle size={16} style={{ color: colors.textSecondary }} />
            <p className="text-xs" style={{ color: colors.textSecondary }}>
              {selectedCompanies.length === 0
                ? "La simulación no será visible para ninguna empresa hasta que se le asigne visibilidad."
                : `Simulación habilitada y visible únicamente para las ${selectedCompanies.length} empresas seleccionadas.`}
            </p>
          </div>
        </Card>
      </div>
    </div>
  );
}