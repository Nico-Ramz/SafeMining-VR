// @ts-nocheck
import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { Plus, Eye, Pencil, ToggleLeft, ToggleRight, Search, Filter, Building2, Loader2 } from "lucide-react";
import { PageHeader, PrimaryBtn, StatusBadge, OutlinedBtn, colors, EmptyState, Toast } from "../shared";
import { CompanyService } from "../../services";
import type { IEmpresa } from "../../types";

export function CompaniesScreen() {
  const navigate = useNavigate();
  const [companies, setCompanies] = useState<IEmpresa[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("all");
  const [toast, setToast] = useState<{ message: string; type: 'success' | 'error' } | null>(null);

  const fetchCompanies = async () => {
    try {
      setLoading(true);
      const data = await CompanyService.getAll();
      setCompanies(data);
    } catch (err: any) {
      console.error("Error al cargar empresas:", err);
      setToast({ message: "No se pudieron cargar las empresas", type: "error" });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchCompanies();
  }, []);

  const filtered = companies.filter(c => {
    const term = search.toLowerCase();
    const matchSearch = (c.razonSocialEmpresa || "").toLowerCase().includes(term) ||
                        (c.nombreComercial || "").toLowerCase().includes(term) ||
                        (c.mailEmpresa || "").toLowerCase().includes(term) ||
                        (c.cuitEmpresa || "").toLowerCase().includes(term);
    const matchStatus = statusFilter === "all" ||
                        (statusFilter === "active" && c.activo) ||
                        (statusFilter === "inactive" && !c.activo);
    return matchSearch && matchStatus;
  });

  const handleToggleStatus = async (id: number) => {
    try {
      const updated = await CompanyService.toggleStatus(id);
      setCompanies(prev => prev.map(c => c.idEmpresa === id ? updated : c));
      setToast({
        message: updated.activo ? "Empresa reactivada exitosamente" : "Empresa dada de baja exitosamente",
        type: "success"
      });
    } catch (err: any) {
      console.error("Error al cambiar estado:", err);
      setToast({ message: "Error al modificar el estado de la empresa", type: "error" });
    }
  };

  return (
    <div>
      <PageHeader
        title="Empresas"
        subtitle={`${companies.length} empresas en total`}
        actions={
          <PrimaryBtn onClick={() => navigate("/admin/companies/new")}>
            <Plus size={16} /> Nueva Empresa
          </PrimaryBtn>
        }
      />

      {/* Filters */}
      <div className="bg-card rounded-xl border p-4 mb-5 flex items-center gap-3 flex-wrap" style={{ borderColor: colors.border }}>
        <div className="relative flex-1 min-w-48">
          <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2" style={{ color: colors.textSecondary }} />
          <input
            placeholder="Buscar empresas por razón social, CUIT o email..."
            value={search}
            onChange={e => setSearch(e.target.value)}
            className="w-full pl-9 pr-4 py-2 rounded-lg border text-sm outline-none"
            style={{ borderColor: colors.border, color: colors.textPrimary }}
          />
        </div>
        <div className="flex items-center gap-2">
          <Filter size={14} style={{ color: colors.textSecondary }} />
          {["todos", "activos", "inactivos"].map(s => {
            const statusMap: Record<string, string> = { "todos": "all", "activos": "active", "inactivos": "inactive" };
            const actualStatus = statusMap[s];
            return (
              <button
                key={s}
                onClick={() => setStatusFilter(actualStatus)}
                className="px-3 py-1.5 rounded-lg text-sm font-medium capitalize transition-colors"
                style={{
                  backgroundColor: statusFilter === actualStatus ? colors.primary : "transparent",
                  color: statusFilter === actualStatus ? "white" : colors.textSecondary,
                  border: `1px solid ${statusFilter === actualStatus ? colors.primary : colors.border}`,
                }}
              >
                {s}
              </button>
            );
          })}
        </div>
      </div>

      {/* Table */}
      <div className="bg-card rounded-xl border overflow-hidden shadow-sm" style={{ borderColor: colors.border }}>
        {loading ? (
          <div className="flex flex-col items-center justify-center py-16 gap-3">
            <Loader2 className="animate-spin text-primary" size={32} style={{ color: colors.primary }} />
            <p className="text-sm font-medium" style={{ color: colors.textSecondary }}>Cargando empresas...</p>
          </div>
        ) : (
          <table className="w-full text-sm">
            <thead style={{ backgroundColor: colors.bg, borderBottom: `1px solid ${colors.border}` }}>
              <tr>
                {["Razón Social", "CUIT", "Email de Contacto", "Estado", "Fecha de Alta", "Acciones"].map(h => (
                  <th key={h} className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {filtered.length === 0 ? (
                <tr><td colSpan={6}><EmptyState title="No se encontraron empresas" subtitle="Intenta ajustar tu búsqueda o filtros" /></td></tr>
              ) : filtered.map((c, i) => (
                <tr
                  key={c.idEmpresa}
                  className="transition-colors"
                  style={{ borderBottom: i < filtered.length - 1 ? `1px solid ${colors.border}` : "none" }}
                  onMouseEnter={e => (e.currentTarget as HTMLTableRowElement).style.backgroundColor = "#F8FAFC"}
                  onMouseLeave={e => (e.currentTarget as HTMLTableRowElement).style.backgroundColor = ""}
                >
                  <td className="px-5 py-3.5">
                    <div className="flex items-center gap-3">
                      <div className="w-9 h-9 rounded-lg flex items-center justify-center flex-shrink-0" style={{ backgroundColor: `color-mix(in srgb, ${colors.primary} 8%, transparent)` }}>
                        <Building2 size={16} style={{ color: colors.primary }} />
                      </div>
                      <div>
                        <div 
                          onClick={() => navigate(`/admin/companies/${c.idEmpresa}/view`)}
                          className="font-medium hover:underline cursor-pointer transition-colors"
                          style={{ color: colors.textPrimary }}
                          title="Visualizar empresa"
                        >
                          {c.razonSocialEmpresa}
                        </div>
                        <div className="text-xs" style={{ color: colors.textSecondary }}>
                          {c.nombreComercial ? `${c.nombreComercial} • ` : ""}ID: #{c.idEmpresa}
                        </div>
                      </div>
                    </div>
                  </td>
                  <td className="px-5 py-3.5 font-mono text-xs" style={{ color: colors.textSecondary }}>{c.cuitEmpresa}</td>
                  <td className="px-5 py-3.5" style={{ color: colors.textSecondary }}>{c.mailEmpresa}</td>
                  <td className="px-5 py-3.5">
                    <StatusBadge status={c.activo ? "active" : "inactive"} />
                  </td>
                  <td className="px-5 py-3.5 text-xs" style={{ color: colors.textSecondary }}>
                    {c.fechaAltaEmpresa ? new Date(c.fechaAltaEmpresa).toLocaleDateString("es-ES", { year: "numeric", month: "short", day: "numeric" }) : "-"}
                  </td>
                  <td className="px-5 py-3.5">
                    <div className="flex items-center gap-1.5">
                      <button
                        onClick={() => navigate(`/admin/companies/${c.idEmpresa}/view`)}
                        className="p-1.5 rounded-lg hover:bg-blue-50 text-gray-500 hover:text-blue-600 transition-colors cursor-pointer"
                        title="Visualizar Empresa"
                      >
                        <Eye size={16} />
                      </button>
                      <button
                        onClick={() => navigate(`/admin/companies/${c.idEmpresa}`)}
                        className="p-1.5 rounded-lg hover:bg-orange-50 text-gray-500 hover:text-orange-600 transition-colors cursor-pointer"
                        title="Editar Empresa"
                      >
                        <Pencil size={16} />
                      </button>
                      <button
                        onClick={() => handleToggleStatus(c.idEmpresa)}
                        className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors cursor-pointer"
                        title={c.activo ? "Dar de baja" : "Reactivar"}
                      >
                        {c.activo ? (
                          <ToggleRight size={20} style={{ color: colors.success }} />
                        ) : (
                          <ToggleLeft size={20} style={{ color: colors.error }} />
                        )}
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {/* Pagination summary */}
      <div className="flex items-center justify-between mt-4">
        <span className="text-sm" style={{ color: colors.textSecondary }}>Mostrando {filtered.length} de {companies.length} empresas</span>
      </div>

      {toast && <Toast message={toast.message} type={toast.type} onClose={() => setToast(null)} />}
    </div>
  );
}
