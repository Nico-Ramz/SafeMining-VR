import { useState, useEffect } from "react";
import { Plus, Pencil, ToggleLeft, X, Search } from "lucide-react";
import { PageHeader, PrimaryBtn, StatusBadge, OutlinedBtn, InputField, Toggle, Avatar, colors, EmptyState } from "../shared";
import { SecurityAdminService } from "../../services/SecurityAdminService";
import type { IUser, IRole } from "../../types";
import { toast } from "sonner";

interface DrawerProps {
  user?: IUser | null;
  rolesDisponibles: IRole[];
  onClose: () => void;
  onSave: (data: any) => void;
}

function UserDrawer({ user, rolesDisponibles, onClose, onSave }: DrawerProps) {
  const [form, setForm] = useState({
    username: user?.username ?? "",
    email: user?.email ?? "",
    password: "",
    roles: user?.roles ?? [],
    status: !user?.fechaHoraBaja,
  });

  const toggleRole = (roleName: string) => {
    setForm(prev => ({
      ...prev,
      roles: prev.roles.includes(roleName)
        ? prev.roles.filter(r => r !== roleName)
        : [...prev.roles, roleName]
    }));
  };

  return (
    <div className="fixed inset-0 z-50 flex">
      <div className="absolute inset-0 bg-black/40" onClick={onClose} />
      <div className="absolute right-0 top-0 bottom-0 w-[480px] bg-white shadow-2xl flex flex-col">
        <div className="flex items-center justify-between px-6 py-5 border-b" style={{ borderColor: colors.border }}>
          <h3 className="font-semibold text-base" style={{ color: colors.textPrimary }}>
            {user ? "Editar Cuenta" : "Nueva Cuenta"}
          </h3>
          <button onClick={onClose} className="p-1.5 rounded-lg hover:bg-gray-100">
            <X size={18} />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto p-6 space-y-5">
          <InputField
            label="Nombre de Usuario (Username)"
            value={form.username}
            onChange={(v) => setForm((p) => ({ ...p, username: v }))}
            required
          />
          <InputField
            label="Correo Electrónico"
            type="email"
            value={form.email}
            onChange={(v) => setForm((p) => ({ ...p, email: v }))}
            required
          />
          {!user && (
            <InputField
              label="Contraseña Temporal"
              type="password"
              value={form.password}
              onChange={(v) => setForm((p) => ({ ...p, password: v }))}
              required
            />
          )}

          <div>
            <label className="block text-sm font-medium mb-3" style={{ color: colors.textPrimary }}>Roles Asignados</label>
            <div className="flex flex-col gap-2">
              {rolesDisponibles.map(role => (
                <label key={role.id} className="flex items-center gap-3 p-3 border rounded-lg hover:bg-gray-50 cursor-pointer" style={{ borderColor: colors.border }}>
                  <input 
                    type="checkbox" 
                    className="rounded"
                    style={{ accentColor: colors.primary }}
                    checked={form.roles.includes(role.name)}
                    onChange={() => toggleRole(role.name)}
                  />
                  <div>
                    <div className="text-sm font-medium">{role.name}</div>
                    <div className="text-xs text-gray-500">{role.descripcion || "Sin descripción"}</div>
                  </div>
                </label>
              ))}
              {rolesDisponibles.length === 0 && (
                <div className="text-sm italic text-gray-500">No hay roles disponibles en el sistema.</div>
              )}
            </div>
          </div>
        </div>

        <div className="px-6 py-4 border-t flex justify-end gap-3" style={{ borderColor: colors.border }}>
          <OutlinedBtn onClick={onClose}>Cancelar</OutlinedBtn>
          <PrimaryBtn onClick={() => onSave(form)}>
            {user ? "Guardar Cambios" : "Crear Cuenta"}
          </PrimaryBtn>
        </div>
      </div>
    </div>
  );
}

export function AdminUsersScreen() {
  const [users, setUsers] = useState<IUser[]>([]);
  const [roles, setRoles] = useState<IRole[]>([]);
  const [loading, setLoading] = useState(true);

  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("all");
  const [showDrawer, setShowDrawer] = useState(false);
  const [editUser, setEditUser] = useState<IUser | null>(null);

  const loadData = async () => {
    setLoading(true);
    try {
      const [uData, rData] = await Promise.all([
        SecurityAdminService.getUsers(),
        SecurityAdminService.getRoles()
      ]);
      setUsers(uData);
      setRoles(rData);
    } catch (error) {
      toast.error("Error al cargar datos");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const filtered = users.filter((u) => {
    const matchSearch =
      u.username.toLowerCase().includes(search.toLowerCase()) ||
      u.email.toLowerCase().includes(search.toLowerCase());
    const matchStatus =
      statusFilter === "all" || 
      (statusFilter === "active" && !u.fechaHoraBaja) ||
      (statusFilter === "inactive" && !!u.fechaHoraBaja);
    return matchSearch && matchStatus;
  });

  const toggleStatus = async (id: number) => {
    try {
      await SecurityAdminService.toggleUserStatus(id);
      toast.success("Estado cambiado correctamente");
      loadData();
    } catch (e) {
      toast.error("Error al cambiar el estado");
    }
  };

  const handleSave = async (formData: any) => {
    try {
      if (editUser) {
        await SecurityAdminService.updateUser(editUser.id, {
          username: formData.username,
          email: formData.email,
          roles: formData.roles
        });
        toast.success("Cuenta actualizada correctamente");
      } else {
        await SecurityAdminService.createUser({
          username: formData.username,
          email: formData.email,
          password: formData.password,
          roles: formData.roles
        });
        toast.success("Cuenta creada correctamente");
      }
      setShowDrawer(false);
      setEditUser(null);
      loadData();
    } catch (e: any) {
      toast.error(e.message || "Error al guardar la cuenta");
    }
  };

  return (
    <div>
      <div className="flex justify-between items-center mb-6">
        <div>
          <h2 className="text-xl font-bold text-gray-900">Directorio de Cuentas</h2>
          <p className="text-sm text-gray-500">{users.length} cuentas registradas en el sistema</p>
        </div>
        <PrimaryBtn
          onClick={() => {
            setEditUser(null);
            setShowDrawer(true);
          }}
        >
          <Plus size={16} /> Nueva Cuenta
        </PrimaryBtn>
      </div>

      <div className="bg-white rounded-xl border p-4 mb-5 flex items-center gap-3 shadow-sm" style={{ borderColor: colors.border }}>
        <div className="relative flex-1">
          <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2" style={{ color: colors.textSecondary }} />
          <input
            placeholder="Buscar por username o correo..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-full pl-9 pr-4 py-2 rounded-lg border text-sm outline-none transition-colors"
            style={{ borderColor: colors.border }}
          />
        </div>
        {["todos", "activos", "inactivos"].map((s) => {
          const statusMap: Record<string, string> = { todos: "all", activos: "active", inactivos: "inactive" };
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

      <div className="bg-white rounded-xl border overflow-hidden shadow-sm" style={{ borderColor: colors.border }}>
        {loading ? (
          <div className="p-8 text-center text-sm text-gray-500">Cargando cuentas...</div>
        ) : (
          <table className="w-full text-sm">
            <thead style={{ backgroundColor: colors.bg, borderBottom: `1px solid ${colors.border}` }}>
              <tr>
                {["Usuario", "Correo Electrónico", "Roles", "Estado", "Acciones"].map((h) => (
                  <th key={h} className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>
                    {h}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {filtered.length === 0 ? (
                <tr><td colSpan={5}><EmptyState title="No se encontraron cuentas" /></td></tr>
              ) : (
                filtered.map((u, i) => (
                  <tr
                    key={u.id}
                    className="transition-colors hover:bg-gray-50"
                    style={{ borderBottom: i < filtered.length - 1 ? `1px solid ${colors.border}` : "none" }}
                  >
                    <td className="px-5 py-3.5">
                      <div className="flex items-center gap-3">
                        <Avatar name={u.username} size={34} />
                        <span className="font-medium" style={{ color: colors.textPrimary }}>{u.username}</span>
                      </div>
                    </td>
                    <td className="px-5 py-3.5 text-gray-600">{u.email}</td>
                    <td className="px-5 py-3.5">
                      <div className="flex flex-wrap gap-1">
                        {u.roles.map(r => (
                          <span key={r} className="px-2 py-0.5 bg-blue-50 text-blue-700 text-xs rounded border border-blue-200">
                            {r}
                          </span>
                        ))}
                        {u.roles.length === 0 && <span className="text-gray-400 text-xs italic">Sin roles</span>}
                      </div>
                    </td>
                    <td className="px-5 py-3.5">
                      <StatusBadge status={u.fechaHoraBaja ? "inactivo" : "activo"} />
                    </td>
                    <td className="px-5 py-3.5">
                      <div className="flex items-center gap-2">
                        <button
                          onClick={() => { setEditUser(u); setShowDrawer(true); }}
                          className="p-1.5 rounded-lg hover:bg-gray-100 text-gray-500"
                        >
                          <Pencil size={15} />
                        </button>
                        <button
                          onClick={() => toggleStatus(u.id)}
                          className={`p-1.5 rounded-lg hover:bg-gray-100 ${u.fechaHoraBaja ? "text-red-500" : "text-green-500"}`}
                        >
                          <ToggleLeft size={15} />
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
          user={editUser}
          rolesDisponibles={roles}
          onClose={() => { setShowDrawer(false); setEditUser(null); }}
          onSave={handleSave}
        />
      )}
    </div>
  );
}