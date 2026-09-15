import { useState, useEffect, useCallback } from "react";
import { Plus, ToggleLeft, ToggleRight, X, Search, Loader2 } from "lucide-react";
import { PageHeader, PrimaryBtn, StatusBadge, OutlinedBtn, InputField, Avatar, colors, EmptyState } from "../shared";
import { CompanyService } from "../../services/CompanyService";
import { SecurityAdminService } from "../../services/SecurityAdminService";
import type { IUser, IRole } from "../../types";
import { notify } from "../../shared/utils/notification";
import { validateEmail, getPasswordErrorMessage } from "../../shared/utils/passwordPolicy";
import { PasswordRequirements } from "../shared/PasswordRequirements";

const ROLE_COLORS: Record<string, string> = {
  ROLE_USER: "#3B82F6",
  Empleado: "#3B82F6",
  Employee: "#3B82F6",
  ROLE_COORDINATOR: "#8B5CF6",
  Coordinador: "#8B5CF6",
  Coordinator: "#8B5CF6",
  ROLE_COMPANY: "#F97316",
  "Admin Empresa": "#F97316",
  "Company Admin": "#F97316",
};

function formatRoleName(rName: string): string {
  if (rName === "ROLE_USER") return "Empleado";
  if (rName === "ROLE_COORDINATOR") return "Coordinador";
  if (rName === "ROLE_COMPANY") return "Admin Empresa";
  if (rName === "ROLE_ADMIN") return "Admin";
  return rName.replace(/^ROLE_/, "");
}

interface UserDrawerProps {
  rolesDisponibles: IRole[];
  onClose: () => void;
  onSuccess: () => void;
}

function UserDrawer({ rolesDisponibles, onClose, onSuccess }: UserDrawerProps) {
  const [form, setForm] = useState({
    username: "",
    email: "",
    password: "",
    roles: ["ROLE_USER"],
  });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [saving, setSaving] = useState(false);

  const toggleRole = (roleName: string) => {
    setForm(p => ({
      ...p,
      roles: p.roles.includes(roleName)
        ? p.roles.filter(r => r !== roleName)
        : [...p.roles, roleName]
    }));
  };

  const validate = () => {
    const errs: Record<string, string> = {};
    if (!form.username.trim()) errs.username = "El nombre de usuario es obligatorio";
    if (!form.email.trim()) errs.email = "El correo electrónico es obligatorio";
    else if (!validateEmail(form.email.trim())) errs.email = "El formato de correo es inválido (ej: usuario@empresa.com)";
    
    const passError = getPasswordErrorMessage(form.password);
    if (passError) errs.password = passError;

    if (!form.roles || form.roles.length === 0) errs.roles = "Debe seleccionar al menos un rol";
    setErrors(errs);
    return Object.keys(errs).length === 0;
  };

  const handleSubmit = async () => {
    if (!validate()) return;
    try {
      setSaving(true);
      await CompanyService.createMyCompanyUser({
        username: form.username.trim(),
        email: form.email.trim(),
        password: form.password,
        roles: form.roles,
      });
      notify.success("Usuario creado exitosamente");
      onSuccess();
      onClose();
    } catch (err: any) {
      console.error("Error al crear usuario:", err);
      notify.error(err, "Error al crear el usuario en la empresa");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex">
      <div className="absolute inset-0 bg-black/40" onClick={onClose} />
      <div className="absolute right-0 top-0 bottom-0 w-[480px] bg-white shadow-2xl flex flex-col z-10">
        <div className="flex items-center justify-between px-6 py-5 border-b" style={{ borderColor: colors.border }}>
          <h3 className="font-semibold text-base" style={{ color: colors.textPrimary }}>Nuevo Usuario</h3>
          <button onClick={onClose} className="p-1.5 rounded-lg hover:bg-gray-100"><X size={18} /></button>
        </div>
        <div className="flex-1 overflow-y-auto p-6 space-y-4">
          <InputField
            label="Nombre de Usuario (Username)"
            value={form.username}
            autoComplete="off"
            onChange={v => {
              setForm(p => ({ ...p, username: v }));
              if (errors.username) setErrors(p => ({ ...p, username: "" }));
            }}
            required
            placeholder="Ej: jperez"
            error={errors.username}
          />
          <InputField
            label="Correo Electrónico"
            type="email"
            value={form.email}
            autoComplete="off"
            onChange={v => {
              setForm(p => ({ ...p, email: v }));
              if (errors.email) setErrors(p => ({ ...p, email: "" }));
            }}
            required
            placeholder="usuario@empresa.com"
            error={errors.email}
          />
          <div>
            <InputField
              label="Contraseña Inicial"
              type="password"
              value={form.password}
              autoComplete="new-password"
              onChange={v => {
                setForm(p => ({ ...p, password: v }));
                if (errors.password) setErrors(p => ({ ...p, password: "" }));
              }}
              required
              placeholder="Mínimo 8 caracteres, mayúscula, minúscula, número y especial"
              error={errors.password}
            />
            <PasswordRequirements password={form.password} />
          </div>

          <div>
            <label className="block text-sm font-medium mb-2" style={{ color: colors.textPrimary }}>
              Roles Asignados <span className="text-red-500">*</span>
            </label>
            <div className="flex flex-col gap-2 max-h-48 overflow-y-auto p-1">
              {rolesDisponibles.map(role => (
                <label
                  key={role.id}
                  className={`flex items-center gap-3 p-3 border rounded-lg hover:bg-gray-50 cursor-pointer transition-colors ${
                    form.roles.includes(role.name) ? "bg-blue-50/50 border-blue-200" : ""
                  }`}
                  style={{ borderColor: form.roles.includes(role.name) ? colors.primary : colors.border }}
                >
                  <input
                    type="checkbox"
                    className="rounded"
                    style={{ accentColor: colors.primary }}
                    checked={form.roles.includes(role.name)}
                    onChange={() => toggleRole(role.name)}
                  />
                  <div>
                    <div className="text-sm font-semibold" style={{ color: colors.textPrimary }}>
                      {formatRoleName(role.name)} ({role.name})
                    </div>
                    <div className="text-xs text-gray-500">{role.descripcion || "Sin descripción"}</div>
                  </div>
                </label>
              ))}
              {rolesDisponibles.length === 0 && (
                <p className="text-xs text-gray-500 italic">No hay roles disponibles.</p>
              )}
            </div>
            {errors.roles && <p className="text-xs text-red-500 mt-1">{errors.roles}</p>}
          </div>

          <div className="p-3 rounded-lg text-xs" style={{ backgroundColor: "#EFF6FF", color: "#1D4ED8" }}>
            ✉ El usuario quedará vinculado a tu empresa y podrá iniciar sesión inmediatamente con estas credenciales.
          </div>
        </div>
        <div className="px-6 py-4 border-t flex justify-end gap-3" style={{ borderColor: colors.border }}>
          <OutlinedBtn onClick={onClose} disabled={saving}>Cancelar</OutlinedBtn>
          <PrimaryBtn onClick={handleSubmit} disabled={saving}>
            {saving ? "Creando..." : "Crear Usuario"}
          </PrimaryBtn>
        </div>
      </div>
    </div>
  );
}

export function CompanyUsers() {
  const [users, setUsers] = useState<IUser[]>([]);
  const [availableRoles, setAvailableRoles] = useState<IRole[]>([]);
  const [loading, setLoading] = useState(true);
  const [activeTab, setActiveTab] = useState<"all" | "coordinators" | "employees">("all");
  const [search, setSearch] = useState("");
  const [showDrawer, setShowDrawer] = useState(false);

  const loadData = useCallback(async () => {
    try {
      setLoading(true);
      const [usersData, rolesData] = await Promise.all([
        CompanyService.getMyCompanyUsers(),
        SecurityAdminService.getRoles()
      ]);
      setUsers(usersData || []);
      // Excluir ROLE_ADMIN y ROLE_COMPANY de la selección para empleados de empresa
      setAvailableRoles((rolesData || []).filter(r => r.name !== "ROLE_ADMIN" && r.name !== "ROLE_COMPANY"));
    } catch (err: any) {
      console.error("Error al cargar usuarios de la empresa:", err);
      notify.error(err, "No se pudieron cargar los usuarios de la empresa");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const filtered = users.filter(u => {
    const term = search.toLowerCase();
    const matchSearch =
      (u.username || "").toLowerCase().includes(term) ||
      (u.email || "").toLowerCase().includes(term);

    const isCoord = (u.roles || []).some(r => r === "ROLE_COORDINATOR" || r === "Coordinador");
    const isEmp = (u.roles || []).some(r => r === "ROLE_USER" || r === "Empleado");

    const matchTab =
      activeTab === "all" ||
      (activeTab === "coordinators" && isCoord) ||
      (activeTab === "employees" && isEmp);

    return matchSearch && matchTab;
  });

  const toggleStatus = async (userId: number) => {
    try {
      await CompanyService.toggleMyCompanyUserStatus(userId);
      notify.success("Estado del usuario actualizado");
      loadData();
    } catch (err: any) {
      console.error("Error al cambiar estado:", err);
      notify.error(err, "Error al cambiar el estado del usuario");
    }
  };

  return (
    <div>
      <PageHeader
        title="Usuarios de la Empresa"
        subtitle={`${users.length} usuarios registrados en tu organización`}
        actions={
          <PrimaryBtn onClick={() => setShowDrawer(true)}>
            <Plus size={16} /> Nuevo Usuario
          </PrimaryBtn>
        }
      />

      {/* Tabs */}
      <div className="flex gap-1 mb-5 p-1 bg-white rounded-xl border w-fit" style={{ borderColor: colors.border }}>
        {[
          { key: "all", label: "Todos" },
          { key: "coordinators", label: "Coordinadores" },
          { key: "employees", label: "Empleados" }
        ].map(tab => (
          <button
            key={tab.key}
            onClick={() => setActiveTab(tab.key as any)}
            className="px-4 py-2 rounded-lg text-sm font-medium transition-colors"
            style={{
              backgroundColor: activeTab === tab.key ? colors.primary : "transparent",
              color: activeTab === tab.key ? "white" : colors.textSecondary
            }}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {/* Search */}
      <div className="bg-white rounded-xl border p-4 mb-5 shadow-sm" style={{ borderColor: colors.border }}>
        <div className="relative">
          <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2" style={{ color: colors.textSecondary }} />
          <input
            placeholder="Buscar por usuario o email..."
            value={search}
            onChange={e => setSearch(e.target.value)}
            className="w-full pl-9 pr-4 py-2 rounded-lg border text-sm outline-none transition-colors"
            style={{ borderColor: colors.border }}
          />
        </div>
      </div>

      {/* Tabla de Usuarios */}
      <div className="bg-white rounded-xl border overflow-hidden shadow-sm" style={{ borderColor: colors.border }}>
        {loading ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-500">
            <Loader2 className="animate-spin mb-3" size={32} style={{ color: colors.primary }} />
            <p className="text-sm">Cargando usuarios de la empresa...</p>
          </div>
        ) : (
          <table className="w-full text-sm">
            <thead style={{ backgroundColor: colors.bg, borderBottom: `1px solid ${colors.border}` }}>
              <tr>
                {["Usuario", "Email", "Roles", "Estado", "Acciones"].map(h => (
                  <th key={h} className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>
                    {h}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {filtered.length === 0 ? (
                <tr>
                  <td colSpan={5}>
                    <EmptyState
                      title="No se encontraron usuarios"
                      subtitle="Crea tu primer usuario haciendo clic en Nuevo Usuario"
                      action={
                        <PrimaryBtn onClick={() => setShowDrawer(true)}>
                          <Plus size={16} /> Nuevo Usuario
                        </PrimaryBtn>
                      }
                    />
                  </td>
                </tr>
              ) : (
                filtered.map((u, i) => (
                  <tr
                    key={u.id}
                    className="transition-colors hover:bg-gray-50"
                    style={{ borderBottom: i < filtered.length - 1 ? `1px solid ${colors.border}` : "none" }}
                  >
                    <td className="px-5 py-3.5">
                      <div className="flex items-center gap-3">
                        <Avatar name={u.username} size={32} />
                        <span className="font-medium" style={{ color: colors.textPrimary }}>{u.username}</span>
                      </div>
                    </td>
                    <td className="px-5 py-3.5 text-gray-600">{u.email}</td>
                    <td className="px-5 py-3.5">
                      <div className="flex flex-wrap gap-1">
                        {(u.roles || []).map(r => {
                          const formatted = formatRoleName(r);
                          const color = ROLE_COLORS[r] || ROLE_COLORS[formatted] || "#3B82F6";
                          return (
                            <span
                              key={r}
                              className="text-xs font-medium px-2.5 py-1 rounded-full border"
                              style={{ backgroundColor: `${color}15`, color: color, borderColor: `${color}30` }}
                            >
                              {formatted}
                            </span>
                          );
                        })}
                      </div>
                    </td>
                    <td className="px-5 py-3.5">
                      <StatusBadge status={u.fechaHoraBaja ? "inactive" : "active"} />
                    </td>
                    <td className="px-5 py-3.5">
                      <div className="flex items-center gap-2">
                        <button
                          onClick={() => toggleStatus(u.id)}
                          className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors"
                          title={u.fechaHoraBaja ? "Reactivar usuario" : "Dar de baja usuario"}
                        >
                          {u.fechaHoraBaja ? (
                            <ToggleLeft size={20} style={{ color: colors.error }} />
                          ) : (
                            <ToggleRight size={20} style={{ color: colors.success }} />
                          )}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        )}
      </div>

      {showDrawer && (
        <UserDrawer
          rolesDisponibles={availableRoles}
          onClose={() => setShowDrawer(false)}
          onSuccess={loadData}
        />
      )}
    </div>
  );
}
