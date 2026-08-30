import { useState, useEffect, useCallback } from "react";
import { PageHeader, StatusBadge, colors, Card } from "../shared";
import { SecurityAdminService } from "../../services/SecurityAdminService";
import type { IRole } from "../../types";
import { Loader2, Shield, ChevronDown, ChevronUp } from "lucide-react";
import { toast } from "sonner";

function formatRoleTitle(name: string): string {
  if (name === "ROLE_COMPANY") return "Administrador de Empresa";
  if (name === "ROLE_COORDINATOR") return "Coordinador";
  if (name === "ROLE_USER") return "Empleado / Usuario";
  return name.replace(/^ROLE_/, "");
}

export function CompanyRoles() {
  const [roles, setRoles] = useState<IRole[]>([]);
  const [loading, setLoading] = useState(true);
  const [expandedRole, setExpandedRole] = useState<number | null>(null);

  const loadRoles = useCallback(async () => {
    try {
      setLoading(true);
      const data = await SecurityAdminService.getRoles();
      // Filtrar para mostrar roles aplicables a la empresa (no exclusivo de admin global)
      setRoles((data || []).filter(r => r.name !== "ROLE_ADMIN"));
    } catch (err: any) {
      console.error("Error al cargar roles:", err);
      toast.error("No se pudieron cargar los roles de la empresa");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadRoles();
  }, [loadRoles]);

  return (
    <div>
      <PageHeader
        title="Roles de la Organización"
        subtitle="Visualiza los roles activos configurados en el sistema y los permisos asignados a cada uno"
      />

      {loading ? (
        <div className="flex flex-col items-center justify-center py-16 text-gray-500">
          <Loader2 className="animate-spin mb-3" size={32} style={{ color: colors.primary }} />
          <p className="text-sm">Cargando roles del sistema...</p>
        </div>
      ) : roles.length === 0 ? (
        <Card className="text-center py-10">
          <p className="text-sm" style={{ color: colors.textSecondary }}>No hay roles configurados actualmente.</p>
        </Card>
      ) : (
        <div className="bg-white rounded-xl border overflow-hidden shadow-sm" style={{ borderColor: colors.border }}>
          {roles.map((role, i) => {
            const isExpanded = expandedRole === role.id;
            const permisosCount = role.permisos?.length || 0;
            return (
              <div
                key={role.id}
                style={{ borderBottom: i < roles.length - 1 ? `1px solid ${colors.border}` : "none" }}
              >
                <div
                  className="flex items-center justify-between px-6 py-4 cursor-pointer hover:bg-gray-50 transition-colors"
                  onClick={() => setExpandedRole(isExpanded ? null : role.id!)}
                >
                  <div className="flex items-center gap-3">
                    <div className="p-2 rounded-lg bg-blue-50 text-blue-600">
                      <Shield size={18} />
                    </div>
                    <div>
                      <div className="font-semibold text-sm" style={{ color: colors.textPrimary }}>
                        {formatRoleTitle(role.name)} <span className="text-xs font-normal text-gray-400 font-mono">({role.name})</span>
                      </div>
                      <div className="text-xs mt-0.5" style={{ color: colors.textSecondary }}>
                        {role.descripcion || "Sin descripción"}
                      </div>
                    </div>
                  </div>
                  <div className="flex items-center gap-4">
                    <span className="text-xs font-medium px-2.5 py-1 rounded-full border bg-muted/20" style={{ borderColor: colors.border, color: colors.textSecondary }}>
                      {permisosCount} módulo{permisosCount !== 1 ? "s" : ""} / permiso{permisosCount !== 1 ? "s" : ""}
                    </span>
                    <StatusBadge status={role.fechaHoraBaja ? "inactive" : "active"} />
                    {isExpanded ? (
                      <ChevronUp size={16} style={{ color: colors.textSecondary }} />
                    ) : (
                      <ChevronDown size={16} style={{ color: colors.textSecondary }} />
                    )}
                  </div>
                </div>

                {isExpanded && (
                  <div className="px-6 pb-5 border-t pt-4 bg-muted/10" style={{ borderColor: colors.border }}>
                    <div className="text-xs font-semibold mb-3 uppercase tracking-wide" style={{ color: colors.textSecondary }}>
                      Módulos y Permisos Habilitados
                    </div>
                    {role.permisos && role.permisos.length > 0 ? (
                      <div className="flex flex-wrap gap-2">
                        {role.permisos.map(p => (
                          <div
                            key={p.id}
                            className="bg-card border rounded-lg px-3 py-1.5 text-xs font-medium flex items-center gap-2"
                            style={{ borderColor: colors.border, color: colors.textPrimary }}
                          >
                            <span className="w-1.5 h-1.5 rounded-full bg-green-500" />
                            <span>{p.modulo}</span>
                            {p.endpoints && (
                              <span className="text-[10px]" style={{ color: colors.textSecondary }}>({p.endpoints.length} endpoints)</span>
                            )}
                          </div>
                        ))}
                      </div>
                    ) : (
                      <p className="text-xs italic" style={{ color: colors.textSecondary }}>Ningún permiso específico asignado.</p>
                    )}
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
