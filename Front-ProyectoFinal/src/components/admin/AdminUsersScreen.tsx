import { useState, useEffect } from "react";
import { Plus, Pencil, ToggleLeft, X, Search, Building2, Filter } from "lucide-react";
import { PrimaryBtn, StatusBadge, OutlinedBtn, InputField, Avatar, colors, EmptyState } from "../shared";
import { SecurityAdminService } from "../../services/SecurityAdminService";
import { CompanyService } from "../../services/CompanyService";
import type { IUser, IRole, IEmpresa } from "../../types";
import { notify } from "../../shared/utils/notification";
import { validateEmail, getPasswordErrorMessage } from "../../shared/utils/passwordPolicy";
import { PasswordRequirements } from "../shared/PasswordRequirements";

interface DrawerProps {
  user?: IUser | null;
  rolesDisponibles: IRole[];
  empresasDisponibles?: IEmpresa[];
  showCompanySelect?: boolean;
  onClose: () => void;
  onSave: (data: any) => void;
}

function UserDrawer({ user, rolesDisponibles, empresasDisponibles = [], showCompanySelect = false, onClose, onSave }: DrawerProps) {
  const isAdminRole = (role: IRole) => role.adminOnly === true || role.name === "ROLE_ADMIN";

  const [form, setForm] = useState({
    username: user?.username ?? "",
    email: user?.email ?? "",
    password: "",
    roles: user?.roles ?? (showCompanySelect && !user?.idEmpresa ? ["ROLE_ADMIN"] : []),
    idEmpresa: user?.idEmpresa ? String(user.idEmpresa) : "",
    status: !user?.fechaHoraBaja,
  });

  const [errors, setErrors] = useState<Record<string, string>>({});

  const validate = () => {
    const errs: Record<string, string> = {};
    if (!form.username.trim()) errs.username = "El nombre de usuario es obligatorio";
    if (!form.email.trim()) errs.email = "El correo electrónico es obligatorio";
    else if (!validateEmail(form.email.trim())) errs.email = "El formato de correo es inválido (ej: usuario@empresa.com)";
    
    if (!user) {
      const passErr = getPasswordErrorMessage(form.password);
      if (passErr) errs.password = passErr;
    }

    if (!form.roles || form.roles.length === 0) errs.roles = "Debe seleccionar al menos un rol";
    setErrors(errs);
    return Object.keys(errs).length === 0;
  };

  const handleEmpresaChange = (newEmpresaId: string) => {
    setForm(prev => {
      if (!newEmpresaId) {
        // Pasa a "Sin empresa" (Usuario del Sistema / Global)
        const validRoles = prev.roles.filter(rName => {
          const rObj = rolesDisponibles.find(r => r.name === rName);
          return rObj ? isAdminRole(rObj) : rName === "ROLE_ADMIN";
        });
        return {
          ...prev,
          idEmpresa: newEmpresaId,
          roles: validRoles.length > 0 ? validRoles : ["ROLE_ADMIN"]
        };
      } else {
        // Pasa a una Empresa seleccionada
        const validRoles = prev.roles.filter(rName => {
          const rObj = rolesDisponibles.find(r => r.name === rName);
          return rObj ? !isAdminRole(rObj) : rName !== "ROLE_ADMIN";
        });
        return {
          ...prev,
          idEmpresa: newEmpresaId,
          roles: validRoles
        };
      }
    });
  };

  const toggleRole = (roleName: string) => {
    setForm(prev => ({
      ...prev,
      roles: prev.roles.includes(roleName)
        ? prev.roles.filter(r => r !== roleName)
        : [...prev.roles, roleName]
    }));
  };

  const hasEmpresaSelected = Boolean(form.idEmpresa);

  return (
    <div className="fixed inset-0 z-50 flex">
      <div className="absolute inset-0 bg-black/40" onClick={onClose} />
      <div className="absolute right-0 top-0 bottom-0 w-[490px] bg-white shadow-2xl flex flex-col">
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
            autoComplete="off"
            onChange={(v) => {
              setForm((p) => ({ ...p, username: v }));
              if (errors.username) setErrors(p => ({ ...p, username: "" }));
            }}
            required
            error={errors.username}
          />
          <InputField
            label="Correo Electrónico"
            type="email"
            value={form.email}
            autoComplete="off"
            onChange={(v) => {
              setForm((p) => ({ ...p, email: v }));
              if (errors.email) setErrors(p => ({ ...p, email: "" }));
            }}
            required
            error={errors.email}
          />
          {!user && (
            <div>
              <InputField
                label="Contraseña Temporal"
                type="password"
                value={form.password}
                autoComplete="new-password"
                onChange={(v) => {
                  setForm((p) => ({ ...p, password: v }));
                  if (errors.password) setErrors(p => ({ ...p, password: "" }));
                }}
                required
                placeholder="Mínimo 8 caracteres, mayúscula, minúscula, número y especial"
                error={errors.password}
              />
              <PasswordRequirements password={form.password} />
            </div>
          )}

          {/* Selector de Empresa para Administrador del Sistema */}
          {showCompanySelect && (
            <div>
              <label className="block text-sm font-medium mb-1.5" style={{ color: colors.textPrimary }}>
                Empresa Asignada
              </label>
              <select
                value={form.idEmpresa}
                onChange={(e) => handleEmpresaChange(e.target.value)}
                className="w-full px-3 py-2.5 rounded-lg border text-sm outline-none bg-white transition-colors cursor-pointer"
                style={{ borderColor: colors.border, color: colors.textPrimary }}
              >
                <option value="">Sin empresa (Usuario Administrador Global / Sistema)</option>
                {empresasDisponibles.map((emp) => (
                  <option key={emp.idEmpresa} value={String(emp.idEmpresa)}>
                    {emp.razonSocialEmpresa} {emp.nombreComercial ? `(${emp.nombreComercial})` : ""}
                  </option>
                ))}
              </select>
              <p className="text-xs text-gray-500 mt-1">
                {hasEmpresaSelected
                  ? "El usuario pertenecerá exclusivamente a la empresa seleccionada y solo accederá a sus recursos."
                  : "El usuario será un Administrador del Sistema con acceso global."}
              </p>
            </div>
          )}

          <div>
            <div className="flex items-center justify-between mb-2">
              <label className="block text-sm font-medium" style={{ color: colors.textPrimary }}>
                Roles Asignados
              </label>
              <span className="text-xs text-gray-400">
                {showCompanySelect && !hasEmpresaSelected ? "Modo Administrador Global" : "Modo Empresa"}
              </span>
            </div>

            <div className="flex flex-col gap-2">
              {rolesDisponibles.map(role => {
                const isRoleAdmin = isAdminRole(role);
                const isBlocked = showCompanySelect
                  ? (hasEmpresaSelected ? isRoleAdmin : !isRoleAdmin)
                  : isRoleAdmin;
                const isChecked = form.roles.includes(role.name);

                return (
                  <label
                    key={role.id}
                    className={`flex items-start gap-3 p-3 border rounded-lg transition-all ${
                      isBlocked
                        ? "opacity-50 bg-gray-50/80 cursor-not-allowed border-gray-200"
                        : "hover:bg-gray-50 cursor-pointer"
                    }`}
                    style={{ borderColor: isBlocked ? "#E5E7EB" : colors.border }}
                  >
                    <input
                      type="checkbox"
                      className="mt-0.5 rounded disabled:cursor-not-allowed"
                      style={{ accentColor: colors.primary }}
                      checked={isChecked}
                      disabled={isBlocked}
                      onChange={() => !isBlocked && toggleRole(role.name)}
                    />
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center gap-2 flex-wrap">
                        <span className={`text-sm font-medium ${isBlocked ? "text-gray-400" : "text-gray-900"}`}>
                          {role.name}
                        </span>
                        {isRoleAdmin ? (
                          <span className="text-[10px] px-1.5 py-0.5 rounded font-semibold bg-amber-50 text-amber-700 border border-amber-200">
                            Admin Sistema
                          </span>
                        ) : (
                          <span className="text-[10px] px-1.5 py-0.5 rounded font-semibold bg-blue-50 text-blue-700 border border-blue-200">
                            Rol Empresa
                          </span>
                        )}
                        {isBlocked && (
                          <span className="text-[10px] text-gray-400 italic ml-auto">
                            {hasEmpresaSelected ? "Solo cuentas sin empresa" : "Requiere elegir empresa"}
                          </span>
                        )}
                      </div>
                      <div className={`text-xs mt-0.5 ${isBlocked ? "text-gray-400" : "text-gray-500"}`}>
                        {role.descripcion || "Sin descripción"}
                      </div>
                    </div>
                  </label>
                );
              })}
              {rolesDisponibles.length === 0 && (
                <div className="text-sm italic text-gray-500">No hay roles disponibles en el sistema.</div>
              )}
            </div>
          </div>
        </div>

        <div className="px-6 py-4 border-t flex justify-end gap-3" style={{ borderColor: colors.border }}>
          <OutlinedBtn onClick={onClose}>Cancelar</OutlinedBtn>
          <PrimaryBtn onClick={() => { if (validate()) onSave(form); }}>
            {user ? "Guardar Cambios" : "Crear Cuenta"}
          </PrimaryBtn>
        </div>
      </div>
    </div>
  );
}

interface AdminUsersScreenProps {
  showCompanyFilter?: boolean;
}

export function AdminUsersScreen({ showCompanyFilter = true }: AdminUsersScreenProps) {
  const [users, setUsers] = useState<IUser[]>([]);
  const [roles, setRoles] = useState<IRole[]>([]);
  const [empresas, setEmpresas] = useState<IEmpresa[]>([]);
  const [loading, setLoading] = useState(true);

  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("all");
  const [empresaFilter, setEmpresaFilter] = useState("all");
  const [showDrawer, setShowDrawer] = useState(false);
  const [editUser, setEditUser] = useState<IUser | null>(null);

  const loadData = async () => {
    setLoading(true);
    try {
      if (showCompanyFilter) {
        const [uData, rData, eData] = await Promise.all([
          SecurityAdminService.getUsers(),
          SecurityAdminService.getRoles(),
          CompanyService.getAll()
        ]);
        setUsers(uData);
        setRoles(rData);
        setEmpresas(eData);
      } else {
        const [uData, rData] = await Promise.all([
          SecurityAdminService.getUsers(),
          SecurityAdminService.getRoles()
        ]);
        setUsers(uData);
        setRoles(rData);
      }
    } catch (error: any) {
      notify.error(error, "Error al cargar datos");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [showCompanyFilter]);

  const filtered = users.filter((u) => {
    const term = search.toLowerCase();
    const matchSearch =
      (u.username || "").toLowerCase().includes(term) ||
      (u.email || "").toLowerCase().includes(term) ||
      (showCompanyFilter && (u.nombreEmpresa || "").toLowerCase().includes(term));

    const matchStatus =
      statusFilter === "all" || 
      (statusFilter === "active" && !u.fechaHoraBaja) ||
      (statusFilter === "inactive" && !!u.fechaHoraBaja);

    const matchEmpresa =
      !showCompanyFilter ||
      empresaFilter === "all" ||
      (empresaFilter === "none" && !u.idEmpresa) ||
      (String(u.idEmpresa) === empresaFilter);

    return matchSearch && matchStatus && matchEmpresa;
  });

  const toggleStatus = async (id: number) => {
    try {
      await SecurityAdminService.toggleUserStatus(id);
      notify.success("Estado cambiado correctamente");
      loadData();
    } catch (e: any) {
      notify.error(e, "Error al cambiar el estado");
    }
  };

  const handleSave = async (formData: any) => {
    try {
      const empresaId = formData.idEmpresa ? Number(formData.idEmpresa) : null;
      if (editUser) {
        await SecurityAdminService.updateUser(editUser.id, {
          username: formData.username,
          email: formData.email,
          roles: formData.roles,
          idEmpresa: empresaId
        });
        notify.success("Cuenta actualizada correctamente");
      } else {
        await SecurityAdminService.createUser({
          username: formData.username,
          email: formData.email,
          password: formData.password,
          roles: formData.roles,
          idEmpresa: empresaId
        });
        notify.success("Cuenta creada correctamente");
      }
      setShowDrawer(false);
      setEditUser(null);
      loadData();
    } catch (e: any) {
      notify.error(e, "Error al guardar la cuenta");
    }
  };

  const tableHeaders = showCompanyFilter
    ? ["Usuario", "Correo Electrónico", "Empresa", "Roles", "Estado", "Acciones"]
    : ["Usuario", "Correo Electrónico", "Roles", "Estado", "Acciones"];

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

      {/* Toolbar */}
      <div className="bg-white rounded-xl border p-4 mb-5 flex items-center gap-3 flex-wrap shadow-sm" style={{ borderColor: colors.border }}>
        {/* Search */}
        <div className="relative flex-1 min-w-[240px]">
          <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2" style={{ color: colors.textSecondary }} />
          <input
            placeholder={showCompanyFilter ? "Buscar por usuario, correo o empresa..." : "Buscar por username o correo..."}
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-full pl-9 pr-4 py-2 rounded-lg border text-sm outline-none transition-colors"
            style={{ borderColor: colors.border }}
          />
        </div>

        {/* Company Dropdown Filter (solo en Seguridad) */}
        {showCompanyFilter && (
          <div className="flex items-center gap-2">
            <Building2 size={15} style={{ color: colors.textSecondary }} />
            <select
              value={empresaFilter}
              onChange={(e) => setEmpresaFilter(e.target.value)}
              className="py-1.5 px-3 rounded-lg border text-sm font-medium outline-none bg-white transition-colors cursor-pointer"
              style={{ borderColor: colors.border, color: colors.textPrimary }}
            >
              <option value="all">Todas las empresas</option>
              {empresas.map((emp) => (
                <option key={emp.idEmpresa} value={String(emp.idEmpresa)}>
                  {emp.razonSocialEmpresa}
                </option>
              ))}
              <option value="none">Sin empresa asignada</option>
            </select>
          </div>
        )}

        {/* Status Filter */}
        <div className="flex items-center gap-2">
          <Filter size={14} style={{ color: colors.textSecondary }} />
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
      </div>

      {/* Table */}
      <div className="bg-white rounded-xl border overflow-hidden shadow-sm" style={{ borderColor: colors.border }}>
        {loading ? (
          <div className="p-8 text-center text-sm text-gray-500">Cargando cuentas...</div>
        ) : (
          <table className="w-full text-sm">
            <thead style={{ backgroundColor: colors.bg, borderBottom: `1px solid ${colors.border}` }}>
              <tr>
                {tableHeaders.map((h) => (
                  <th key={h} className="px-5 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.textSecondary }}>
                    {h}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {filtered.length === 0 ? (
                <tr><td colSpan={tableHeaders.length}><EmptyState title="No se encontraron cuentas" /></td></tr>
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
                    <td className="px-5 py-3.5 font-mono text-xs" style={{ color: colors.textSecondary }}>{u.email}</td>

                    {/* Columna Empresa (solo en Seguridad) */}
                    {showCompanyFilter && (
                      <td className="px-5 py-3.5">
                        {u.nombreEmpresa ? (
                          <div 
                            className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md border text-xs font-medium bg-muted/20 transition-colors"
                            style={{ borderColor: colors.border, color: colors.textPrimary }}
                          >
                            <Building2 size={13} style={{ color: colors.primary }} />
                            <span>{u.nombreEmpresa}</span>
                          </div>
                        ) : (
                          <span className="text-xs italic" style={{ color: colors.textSecondary }}>Sin empresa</span>
                        )}
                      </td>
                    )}

                    <td className="px-5 py-3.5">
                      <div className="flex flex-wrap gap-1">
                        {u.roles.map(r => (
                          <span 
                            key={r} 
                            className="px-2 py-0.5 text-xs rounded border font-medium bg-blue-500/10 text-blue-500 dark:text-blue-400 border-blue-500/20"
                          >
                            {r}
                          </span>
                        ))}
                        {u.roles.length === 0 && <span className="text-xs italic" style={{ color: colors.textSecondary }}>Sin roles</span>}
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
                          title="Editar cuenta"
                        >
                          <Pencil size={15} />
                        </button>
                        <button
                          onClick={() => toggleStatus(u.id)}
                          className={`p-1.5 rounded-lg hover:bg-gray-100 ${u.fechaHoraBaja ? "text-red-500" : "text-green-500"}`}
                          title={u.fechaHoraBaja ? "Reactivar cuenta" : "Dar de baja cuenta"}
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
          empresasDisponibles={empresas}
          showCompanySelect={showCompanyFilter}
          onClose={() => { setShowDrawer(false); setEditUser(null); }}
          onSave={handleSave}
        />
      )}
    </div>
  );
}