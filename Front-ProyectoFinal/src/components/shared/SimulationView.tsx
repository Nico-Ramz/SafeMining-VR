// @ts-nocheck
import { useState, useEffect } from "react";
import { useNavigate, useParams, useLocation } from "react-router-dom";
import {
  Breadcrumb,
  PageHeader,
  PrimaryBtn,
  OutlinedBtn,
  Card,
  colors,
  SectionLabel,
} from "./index";
import { ImageWithFallback } from "../figma/ImageWithFallback";
import {
  AlertCircle,
  Check,
  Loader2,
  ShieldCheck,
  Flame,
  Zap,
  Wind,
  ExternalLink,
} from "lucide-react";
import {
  SimulacionService,
  ISimulacionDetalle,
} from "../../services/SimulacionService";
import { CompanyService } from "../../services/CompanyService";
import type { IEmpresa } from "../../types";

export function SimulationView() {
  const { id } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const basePath = location.pathname.split("/")[1]; // "admin", "company", "coordinator", "employee"
  const isAdmin = basePath === "admin";
  const isEmployee = basePath === "employee";

  const [loading, setLoading] = useState(true);
  const [simulation, setSimulation] = useState<ISimulacionDetalle | null>(null);
  const [companies, setCompanies] = useState<IEmpresa[]>([]);

  useEffect(() => {
    const fetchData = async () => {
      setLoading(true);
      try {
        if (id) {
          const simData = await SimulacionService.getById(id);
          setSimulation(simData);
        }
        if (isAdmin) {
          const comps = await CompanyService.getAll();
          setCompanies(comps || []);
        }
      } catch (err) {
        console.error("Error al cargar la simulación:", err);
      } finally {
        setLoading(false);
      }
    };
    fetchData();
  }, [id, isAdmin]);

  const simName = simulation?.name || "Detalle de Simulación";

  const breadcrumbItems = isEmployee
    ? [{ label: "Programa", onClick: () => navigate(-1) }, { label: simName }]
    : [
        {
          label: "Simulaciones",
          onClick: () => navigate(`/${basePath}/simulations`),
        },
        { label: simName },
      ];

  if (loading) {
    return (
      <div className="flex flex-col items-center justify-center py-24 gap-3">
        <Loader2
          className="animate-spin text-primary"
          size={36}
          style={{ color: colors.primary }}
        />
        <p
          className="text-sm font-medium"
          style={{ color: colors.textSecondary }}
        >
          Cargando simulación...
        </p>
      </div>
    );
  }

  const defaultImage =
    "https://images.unsplash.com/photo-1592478411213-6153e4ebc07d?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHx2aXJ0dWFsJTIwcmVhbGl0eSUyMG1pbmluZyUyMHNpbXVsYXRpb258ZW58MXx8fHwxNzgwOTkwMDE2fDA&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral";

  const assignedCompanyIds = simulation?.selectedCompanyIds || [];
  const assignedCompanies = companies.filter((c) =>
    assignedCompanyIds.includes(c.idEmpresa),
  );

  const versionDisplay = simulation?.version
    ? simulation.version.toLowerCase().startsWith("v")
      ? simulation.version
      : `v${simulation.version}`
    : "v1.0";

  return (
    <div>
      <Breadcrumb items={breadcrumbItems} />

      <PageHeader
        title={simName}
        subtitle={`Versión ${versionDisplay} • Escena: ${simulation?.sceneId || "VR"}`}
        actions={
          <div className="flex gap-3 items-center">
            <OutlinedBtn onClick={() => navigate(-1)}>Volver</OutlinedBtn>
            <a
              href={
                simulation?.repoVrUrl ||
                "https://github.com/AguExposito/SafeMiningVR"
              }
              target="_blank"
              rel="noopener noreferrer"
              className="px-3.5 py-2 rounded-lg border text-sm font-semibold flex items-center gap-1.5 hover:bg-gray-100 dark:hover:bg-gray-800 transition-colors"
              style={{ borderColor: colors.border, color: colors.textPrimary }}
              title="Ir al repositorio principal SafeMiningVR"
            >
              <ExternalLink size={15} />
              <span>Repositorio VR</span>
            </a>
            {(isAdmin || basePath === "company") && (
              <PrimaryBtn
                onClick={() => navigate(`/${basePath}/simulations/${id}/edit`)}
              >
                Editar
              </PrimaryBtn>
            )}
          </div>
        }
      />

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 pb-20">
        <div className="lg:col-span-2 space-y-6">
          <Card>
            <div
              className="w-full h-64 bg-slate-900 rounded-xl mb-6 overflow-hidden relative border"
              style={{ borderColor: colors.border }}
            >
              <ImageWithFallback
                src={simulation?.assetUrl || defaultImage}
                alt={simName}
                className="w-full h-full object-cover"
              />
            </div>
            <SectionLabel>Información Básica</SectionLabel>
            <div className="mt-4">
              <p
                className="text-sm leading-relaxed mb-6"
                style={{ color: colors.textSecondary }}
              >
                {simulation?.description || "Sin descripción disponible."}
              </p>

              <div
                className="grid grid-cols-2 md:grid-cols-4 gap-4 p-4 rounded-xl border bg-muted/20"
                style={{ borderColor: colors.border }}
              >
                <div>
                  <span
                    className="block text-xs font-semibold uppercase mb-1"
                    style={{ color: colors.textSecondary }}
                  >
                    Categoría
                  </span>
                  <span
                    className="text-sm font-semibold"
                    style={{ color: colors.textPrimary }}
                  >
                    {simulation?.category || "General"}
                  </span>
                </div>
                <div>
                  <span
                    className="block text-xs font-semibold uppercase mb-1"
                    style={{ color: colors.textSecondary }}
                  >
                    Dificultad
                  </span>
                  <span
                    className="text-sm font-semibold"
                    style={{ color: colors.textPrimary }}
                  >
                    {simulation?.difficulty || "Intermedio"}
                  </span>
                </div>
                <div>
                  <span
                    className="block text-xs font-semibold uppercase mb-1"
                    style={{ color: colors.textSecondary }}
                  >
                    Duración
                  </span>
                  <span
                    className="text-sm font-semibold"
                    style={{ color: colors.textPrimary }}
                  >
                    ~{simulation?.duration || 15} min
                  </span>
                </div>
                <div>
                  <span
                    className="block text-xs font-semibold uppercase mb-1"
                    style={{ color: colors.textSecondary }}
                  >
                    Versión
                  </span>
                  <span
                    className="text-sm font-semibold"
                    style={{ color: colors.textPrimary }}
                  >
                    {versionDisplay}
                  </span>
                </div>
              </div>
            </div>
          </Card>

          {isAdmin && (
            <Card>
              <div className="flex items-center justify-between mb-2">
                <SectionLabel>Visibilidad en Empresas Asignadas</SectionLabel>
                <button
                  onClick={() => navigate(`/admin/simulations/${id}/edit`)}
                  className="text-xs font-semibold hover:underline"
                  style={{ color: colors.primary }}
                >
                  Gestionar empresas →
                </button>
              </div>
              <div className="mt-4 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
                {assignedCompanies.length === 0 ? (
                  <p className="text-xs text-muted-foreground col-span-full">
                    No hay empresas asignadas específicamente.
                  </p>
                ) : (
                  assignedCompanies.map((company) => (
                    <div
                      key={company.idEmpresa}
                      className="flex items-center gap-3 p-3 rounded-xl border bg-muted/20 transition-colors"
                      style={{ borderColor: colors.border }}
                    >
                      <div className="w-6 h-6 rounded-full flex items-center justify-center bg-blue-500/20 text-blue-400">
                        <Check size={14} strokeWidth={3} />
                      </div>
                      <span
                        className="text-sm font-medium"
                        style={{ color: colors.textPrimary }}
                      >
                        {company.razonSocialEmpresa}
                      </span>
                    </div>
                  ))
                )}
              </div>
              <div className="mt-4 p-3 rounded-lg flex items-center gap-2.5 bg-blue-500/10 border border-blue-500/20 text-blue-400">
                <AlertCircle size={16} />
                <p className="text-xs font-medium">
                  Esta configuración define qué empresas tienen disponible esta
                  simulación en su catálogo.
                </p>
              </div>
            </Card>
          )}
        </div>

        <div className="space-y-6">
          <Card>
            <SectionLabel>Niveles de Evaluación</SectionLabel>
            <div className="mt-4 space-y-3">
              {!simulation?.metrics || simulation.metrics.length === 0 ? (
                <p className="text-xs text-muted-foreground">
                  No hay niveles configurados.
                </p>
              ) : (
                simulation.metrics.map((m, idx) => (
                  <div
                    key={idx}
                    className="p-3.5 rounded-xl border bg-muted/20 transition-colors"
                    style={{ borderColor: colors.border }}
                  >
                    <div className="flex justify-between items-center mb-1">
                      <span
                        className="text-sm font-semibold"
                        style={{ color: colors.textPrimary }}
                      >
                        {m.name}
                      </span>
                      <span className="text-xs font-bold px-2 py-0.5 rounded-full bg-blue-500/20 text-blue-400">
                        {m.weight}%
                      </span>
                    </div>
                    {m.description && (
                      <p
                        className="text-xs mb-1.5 line-clamp-2"
                        style={{ color: colors.textSecondary }}
                      >
                        {m.description}
                      </p>
                    )}
                    <div
                      className="flex items-center gap-1.5 mt-2 pt-2 border-t border-border/40 text-xs"
                      style={{ color: colors.textSecondary }}
                    >
                      <ShieldCheck size={13} className="text-primary" />
                      <span>
                        Umbral mínimo:{" "}
                        <strong style={{ color: colors.textPrimary }}>
                          {m.threshold} pts
                        </strong>
                      </span>
                    </div>
                  </div>
                ))
              )}
            </div>
          </Card>
        </div>
      </div>
    </div>
  );
}
