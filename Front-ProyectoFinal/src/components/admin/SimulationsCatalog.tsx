// @ts-nocheck
import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import {
  Plus,
  Search,
  MoreVertical,
  Flame,
  Zap,
  Wind,
  Shield,
  RotateCw,
  RefreshCw,
  ExternalLink,
} from "lucide-react";
import { PageHeader, PrimaryBtn, StatusBadge, colors } from "../shared";
import {
  SimulacionService,
  ISimulacionResumen,
} from "../../services/SimulacionService";
import { notify } from "../../shared/utils/notification";

const CATEGORY_ICONS: Record<string, React.ReactNode> = {
  Fuego: <Flame size={24} />,
  Energía: <Zap size={24} />,
  Energia: <Zap size={24} />,
  Confinado: <Wind size={24} />,
  General: <Shield size={24} />,
  Químico: <Flame size={24} />,
  Quimico: <Flame size={24} />,
  Fire: <Flame size={24} />,
  Energy: <Zap size={24} />,
  Confined: <Wind size={24} />,
  Chemical: <Flame size={24} />,
};

const CATEGORY_COLORS: Record<string, string> = {
  Fuego: "#EF4444",
  Energía: "#EAB308",
  Energia: "#EAB308",
  Confinado: "#3B82F6",
  General: "#22C55E",
  Químico: "#F97316",
  Quimico: "#F97316",
  Fire: "#EF4444",
  Energy: "#EAB308",
  Confined: "#3B82F6",
  Chemical: "#F97316",
};

const DIFF_COLORS: Record<string, string> = {
  Básico: "#22C55E",
  Intermedio: "#EAB308",
  Avanzado: "#EF4444",
  Basic: "#22C55E",
  Intermediate: "#EAB308",
  Advanced: "#EF4444",
};

export function SimulationsCatalog() {
  const navigate = useNavigate();
  const location = window.location;
  const basePath = location.pathname.split("/")[1]; // "admin", "company", "coordinator"
  const isAdmin = basePath === "admin";
  const [search, setSearch] = useState("");
  const [categoryFilter, setCategoryFilter] = useState("Todas");
  const [difficultyFilter, setDifficultyFilter] = useState("Todas");
  const [openMenu, setOpenMenu] = useState<number | null>(null);
  const [simulations, setSimulations] = useState<ISimulacionResumen[]>([]);
  const [loading, setLoading] = useState(true);
  const [syncing, setSyncing] = useState(false);

  const categories = [
    "Todas",
    "Fuego",
    "Energía",
    "Confinado",
    "General",
    "Químico",
  ];
  const difficulties = ["Todas", "Básico", "Intermedio", "Avanzado"];

  const loadSimulations = async () => {
    setLoading(true);
    try {
      const data = await SimulacionService.getAll();
      setSimulations(Array.isArray(data) ? data : []);
    } catch (err) {
      console.error("Error al cargar simulaciones:", err);
      setSimulations([]);
    } finally {
      setLoading(false);
    }
  };

  const handleSyncGithub = async () => {
    setSyncing(true);
    try {
      const res = await SimulacionService.sincronizarCatalogo();
      notify.success(
        res.message || "Catálogo sincronizado exitosamente con SafeMiningVR",
      );
      await loadSimulations();
    } catch (err: any) {
      console.error("Error al sincronizar con GitHub:", err);
      notify.error(err, "Error al sincronizar catálogo con GitHub");
    } finally {
      setSyncing(false);
    }
  };

  useEffect(() => {
    loadSimulations();
  }, []);

  const filtered = simulations.filter((s) => {
    const matchSearch = (s.name || "")
      .toLowerCase()
      .includes(search.toLowerCase());
    const simCat = (s.category || "General").trim().toLowerCase();
    const targetCat = categoryFilter.trim().toLowerCase();
    const matchCat = categoryFilter === "Todas" || simCat === targetCat;

    const simDiff = (s.difficulty || "Intermedio").trim().toLowerCase();
    const targetDiff = difficultyFilter.trim().toLowerCase();
    const matchDiff = difficultyFilter === "Todas" || simDiff === targetDiff;

    return matchSearch && matchCat && matchDiff;
  });

  return (
    <div>
      <PageHeader
        title="Simulaciones VR"
        subtitle={`${simulations.length} simulaciones en el catálogo`}
        actions={
          <div className="flex items-center gap-3">
            <button
              onClick={loadSimulations}
              className="p-2 rounded-lg border hover:bg-gray-100 dark:hover:bg-gray-800 transition-colors"
              style={{
                borderColor: colors.border,
                color: colors.textSecondary,
              }}
              title="Recargar catálogo"
            >
              <RotateCw size={16} className={loading ? "animate-spin" : ""} />
            </button>
            {isAdmin && (
              <PrimaryBtn onClick={handleSyncGithub} disabled={syncing}>
                <RefreshCw
                  size={16}
                  className={syncing ? "animate-spin" : ""}
                />
                {syncing ? "Sincronizando..." : "Sincronizar Catálogo VR"}
              </PrimaryBtn>
            )}
          </div>
        }
      />

      {/* Filters */}
      <div
        className="bg-card rounded-xl border p-4 mb-6 space-y-3"
        style={{ borderColor: colors.border }}
      >
        <div className="relative">
          <Search
            size={14}
            className="absolute left-3 top-1/2 -translate-y-1/2"
            style={{ color: colors.textSecondary }}
          />
          <input
            placeholder="Buscar simulaciones..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-full pl-9 pr-4 py-2 rounded-lg border text-sm outline-none"
            style={{
              borderColor: colors.border,
              backgroundColor: "var(--input-background, transparent)",
              color: colors.textPrimary,
            }}
          />
        </div>
        <div className="flex gap-4 flex-wrap">
          <div className="flex items-center gap-2">
            <span
              className="text-xs font-medium"
              style={{ color: colors.textSecondary }}
            >
              Categoría:
            </span>
            {categories.map((c) => (
              <button
                key={c}
                onClick={() => setCategoryFilter(c)}
                className="px-2.5 py-1 rounded-lg text-xs font-medium transition-colors"
                style={{
                  backgroundColor:
                    categoryFilter === c ? colors.primary : "transparent",
                  color: categoryFilter === c ? "white" : colors.textSecondary,
                  border: `1px solid ${categoryFilter === c ? colors.primary : colors.border}`,
                }}
              >
                {c}
              </button>
            ))}
          </div>
          <div className="flex items-center gap-2">
            <span
              className="text-xs font-medium"
              style={{ color: colors.textSecondary }}
            >
              Dificultad:
            </span>
            {difficulties.map((d) => (
              <button
                key={d}
                onClick={() => setDifficultyFilter(d)}
                className="px-2.5 py-1 rounded-lg text-xs font-medium transition-colors"
                style={{
                  backgroundColor:
                    difficultyFilter === d ? colors.primary : "transparent",
                  color:
                    difficultyFilter === d ? "white" : colors.textSecondary,
                  border: `1px solid ${difficultyFilter === d ? colors.primary : colors.border}`,
                }}
              >
                {d}
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* Loading state */}
      {loading && (
        <div className="flex items-center justify-center py-16">
          <div
            className="animate-spin rounded-full h-8 w-8 border-b-2"
            style={{ borderColor: colors.primary }}
          ></div>
        </div>
      )}

      {/* Empty state */}
      {!loading && filtered.length === 0 && (
        <div
          className="bg-card rounded-2xl border p-12 text-center"
          style={{ borderColor: colors.border }}
        >
          <Shield
            size={48}
            className="mx-auto mb-3 opacity-30"
            style={{ color: colors.primary }}
          />
          <h3
            className="font-semibold text-lg mb-1"
            style={{ color: colors.textPrimary }}
          >
            No se encontraron simulaciones
          </h3>
          <p
            className="text-sm max-w-md mx-auto mb-6"
            style={{ color: colors.textSecondary }}
          >
            {search
              ? "No hay simulaciones que coincidan con los filtros aplicados."
              : "Aún no hay simulaciones registradas en el catálogo."}
          </p>
          {isAdmin && (
            <PrimaryBtn onClick={handleSyncGithub} disabled={syncing}>
              <RefreshCw size={16} className={syncing ? "animate-spin" : ""} />{" "}
              Sincronizar con SafeMiningVR
            </PrimaryBtn>
          )}
        </div>
      )}

      {/* Grid */}
      {!loading && filtered.length > 0 && (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {filtered.map((sim) => {
            const cat = sim.category || "General";
            const catColor = CATEGORY_COLORS[cat] || "#22C55E";
            const diffColor = DIFF_COLORS[sim.difficulty] || "#EAB308";
            const isImplemented = sim.implemented !== false;

            return (
              <div
                key={sim.id}
                className="bg-card rounded-xl border shadow-sm overflow-hidden flex flex-col justify-between transition-all hover:shadow-md"
                style={{ borderColor: colors.border }}
              >
                {/* Thumbnail */}
                <div
                  className="h-36 flex flex-col items-center justify-center relative"
                  style={{
                    background: `linear-gradient(135deg, ${catColor}20, ${catColor}40)`,
                  }}
                >
                  <div style={{ color: catColor }}>
                    {CATEGORY_ICONS[cat] || <Shield size={24} />}
                  </div>
                  <div className="absolute top-3 right-3 flex items-center gap-1.5">
                    <span
                      className={`text-[10px] font-semibold px-2 py-0.5 rounded-full shadow-sm ${
                        isImplemented
                          ? "bg-emerald-600/90 text-white"
                          : "bg-amber-600/90 text-white"
                      }`}
                    >
                      {isImplemented ? "VR Jugable" : "Ficha"}
                    </span>
                    <div className="relative">
                      <button
                        onClick={() =>
                          setOpenMenu(openMenu === sim.id ? null : sim.id)
                        }
                        className="p-1.5 rounded-lg bg-card/80 hover:bg-card transition-colors shadow-sm"
                      >
                        <MoreVertical
                          size={14}
                          style={{ color: colors.textSecondary }}
                        />
                      </button>
                      {openMenu === sim.id && (
                        <>
                          <div
                            className="fixed inset-0 z-30"
                            onClick={() => setOpenMenu(null)}
                          />
                          <div
                            className="absolute right-0 top-8 z-40 bg-card rounded-lg shadow-lg border py-1 w-36"
                            style={{ borderColor: colors.border }}
                          >
                            <button
                              onClick={() => {
                                setOpenMenu(null);
                                navigate(
                                  `/${basePath}/simulations/${sim.id}/view`,
                                );
                              }}
                              className="w-full text-left px-4 py-2 text-sm hover:bg-gray-100 dark:hover:bg-gray-800 transition-colors"
                              style={{ color: colors.textPrimary }}
                            >
                              Ver detalle
                            </button>
                            {(isAdmin || basePath === "company") && (
                              <button
                                onClick={() => {
                                  setOpenMenu(null);
                                  navigate(
                                    `/${basePath}/simulations/${sim.id}/edit`,
                                  );
                                }}
                                className="w-full text-left px-4 py-2 text-sm hover:bg-gray-100 dark:hover:bg-gray-800 transition-colors"
                                style={{ color: colors.textPrimary }}
                              >
                                Editar
                              </button>
                            )}
                          </div>
                        </>
                      )}
                    </div>
                  </div>
                  <span
                    className="absolute bottom-3 left-3 text-xs font-medium px-2.5 py-0.5 rounded-full text-white shadow-sm"
                    style={{ backgroundColor: catColor }}
                  >
                    {cat}
                  </span>
                </div>

                {/* Content */}
                <div className="p-4 flex-1 flex flex-col justify-between">
                  <div>
                    <h4
                      className="font-semibold text-base leading-snug mb-2"
                      style={{ color: colors.textPrimary }}
                    >
                      {sim.name}
                    </h4>
                    <div className="flex items-center gap-2 mb-4 flex-wrap">
                      <span
                        className="text-xs font-medium px-2 py-0.5 rounded-full"
                        style={{
                          backgroundColor: `${diffColor}20`,
                          color: diffColor,
                        }}
                      >
                        {sim.difficulty}
                      </span>
                      <span
                        className="text-xs"
                        style={{ color: colors.textSecondary }}
                      >
                        {sim.duration}
                      </span>
                      <span
                        className="text-xs"
                        style={{ color: colors.textSecondary }}
                      >
                        {sim.version}
                      </span>
                    </div>
                  </div>

                  <div
                    className="flex items-center justify-between pt-3 border-t gap-2"
                    style={{ borderColor: colors.border }}
                  >
                    <div className="flex items-center gap-2">
                      <StatusBadge status={sim.status || "activo"} />
                      <a
                        href={
                          sim.repoVrUrl ||
                          "https://github.com/AguExposito/SafeMiningVR"
                        }
                        target="_blank"
                        rel="noopener noreferrer"
                        className="flex items-center gap-1 text-[11px] font-medium text-slate-500 hover:text-blue-600 transition-colors"
                        title="Ver repositorio principal SafeMiningVR"
                      >
                        <ExternalLink size={12} />
                        <span>Repo VR</span>
                      </a>
                    </div>
                    <button
                      onClick={() =>
                        navigate(`/${basePath}/simulations/${sim.id}/view`)
                      }
                      className="text-xs font-semibold hover:underline"
                      style={{ color: colors.primary }}
                    >
                      Ver detalle →
                    </button>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
