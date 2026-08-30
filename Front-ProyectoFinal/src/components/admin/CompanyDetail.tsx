// @ts-nocheck
import { useState, useEffect } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Loader2, UserPlus, X, ToggleLeft, ToggleRight, ChevronDown, UserCheck, Eye } from "lucide-react";
import { PageHeader, PrimaryBtn, OutlinedBtn, InputField, SectionLabel, Avatar, colors, Card, Breadcrumb, Toast, StatusBadge } from "../shared";
import { CompanyService, SecurityAdminService } from "../../services";
import type { IUser, IRole } from "../../types";
import { validateEmail, getPasswordErrorMessage } from "../../shared/utils/passwordPolicy";
import { formatCuit, validateCuit } from "../../shared/utils/cuitFormatter";
import { PasswordRequirements } from "../shared/PasswordRequirements";

export function CompanyDetail() {
  const { id } = useParams();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    razonSocialEmpresa: "",
    nombreComercial: "",
    cuitEmpresa: "",
    mailEmpresa: "",
    fechaAltaEmpresa: null,
    fechaBajaEmpresa: null,
    activo: true,
  });

  const [admins, setAdmins] = useState<IUser[]>([]);
  const [users, setUsers] = useState<IUser[]>([]);
  const [availableRoles, setAvailableRoles] = useState<IRole[]>([]);
  
  const [loading, setLoading] = useState(true);
  const [loadingAdmins, setLoadingAdmins] = useState(true);
  const [loadingUsers, setLoadingUsers] = useState(true);
  const [saving, setSaving] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [toast, setToast] = useState<{ message: string; type: 'success' | 'error' } | null>(null);

  // Modal Administrador de Empresa
  const [showAdminModal, setShowAdminModal] = useState(false);
  const [adminForm, setAdminForm] = useState({ userId: null as number | null, username: "", email: "", password: "" });
  const [selectedExistingUser, setSelectedExistingUser] = useState<IUser | null>(null);
  const [adminDropdownOpen, setAdminDropdownOpen] = useState(false);
  const [adminErrors, setAdminErrors] = useState<Record<string, string>>({});
  const [creatingAdmin, setCreatingAdmin] = useState(false);

  // Modal Usuario de Empresa
  const [showUserModal, setShowUserModal] = useState(false);
  const [userForm, setUserForm] = useState({ username: "", email: "", password: "", roles: ["ROLE_USER"] });
  const [userErrors, setUserErrors] = useState<Record<string, string>>({});
  const [creatingUser, setCreatingUser] = useState(false);

  const fetchCompany = async () => {
    try {
      setLoading(true);
      const data = await CompanyService.getById(id);
      setForm({
        razonSocialEmpresa: data.razonSocialEmpresa || "",
        nombreComercial: data.nombreComercial || "",
        cuitEmpresa: data.cuitEmpresa || "",
        mailEmpresa: data.mailEmpresa || "",
        fechaAltaEmpresa: data.fechaAltaEmpresa,
        fechaBajaEmpresa: data.fechaBajaEmpresa,
        activo: data.activo,
      });
    } catch (err: any) {
      console.error("Error al cargar detalle de empresa:", err);
      setToast({ message: "No se pudo cargar la información de la empresa", type: "error" });
    } finally {
      setLoading(false);
    }
  };

  const fetchAdmins = async () => {
    try {
      setLoadingAdmins(true);
      const data = await CompanyService.getCompanyAdmins(id);
      setAdmins(data);
    } catch (err: any) {
      console.error("Error al cargar administradores:", err);
    } finally {
      setLoadingAdmins(false);
    }
  };

  const fetchUsers = async () => {
    try {
      setLoadingUsers(true);
      const data = await CompanyService.getCompanyUsers(id);
      setUsers(data);
    } catch (err: any) {
      console.error("Error al cargar usuarios:", err);
    } finally {
      setLoadingUsers(false);
    }
  };

  const fetchRoles = async () => {
    try {
      const rData = await SecurityAdminService.getRoles();
      // Excluir ROLE_ADMIN y ROLE_COMPANY (ROLE_COMPANY se gestiona en la tarjeta de Administradores)
      setAvailableRoles(rData.filter(r => r.name !== "ROLE_ADMIN" && r.name !== "ROLE_COMPANY"));
    } catch (err: any) {
      console.error("Error al cargar roles:", err);
    }
  };

  useEffect(() => {
    if (id) {
      fetchCompany();
      fetchAdmins();
      fetchUsers();
      fetchRoles();
    }
  }, [id]);

  const validate = () => {
    const newErrors: Record<string, string> = {};
    if (!form.razonSocialEmpresa.trim()) newErrors.razonSocialEmpresa = "La Razón Social es obligatoria";
    if (!form.nombreComercial.trim()) newErrors.nombreComercial = "El Nombre Comercial es obligatorio";
    if (!form.cuitEmpresa.trim()) {
      newErrors.cuitEmpresa = "El CUIT es obligatorio";
    } else if (!validateCuit(form.cuitEmpresa)) {
      newErrors.cuitEmpresa = "El CUIT debe tener el formato XX-XXXXXXXX-X (11 dígitos)";
    }
    if (!form.mailEmpresa.trim()) {
      newErrors.mailEmpresa = "El Correo Electrónico es obligatorio";
    } else if (!/\S+@\S+\.\S+/.test(form.mailEmpresa.trim())) {
      newErrors.mailEmpresa = "El formato del correo electrónico es inválido";
    }

    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSave = async () => {
    if (!validate()) {
      setToast({ message: "Por favor corrija los errores en el formulario", type: 'error' });
      return;
    }

    try {
      setSaving(true);
      const updated = await CompanyService.update(id, {
        razonSocialEmpresa: form.razonSocialEmpresa.trim(),
        nombreComercial: form.nombreComercial.trim(),
        mailEmpresa: form.mailEmpresa.trim(),
        cuitEmpresa: form.cuitEmpresa.trim(),
      });

      setForm(p => ({
        ...p,
        razonSocialEmpresa: updated.razonSocialEmpresa,
        nombreComercial: updated.nombreComercial || "",
        mailEmpresa: updated.mailEmpresa,
        cuitEmpresa: updated.cuitEmpresa,
        activo: updated.activo,
      }));

      setToast({ message: "Cambios guardados exitosamente", type: 'success' });
      setTimeout(() => { navigate("/admin/companies"); }, 1500);
    } catch (err: any) {
      console.error("Error al actualizar empresa:", err);
      const errMsg = err?.message || "Error al guardar los cambios";
      setToast({ message: errMsg, type: 'error' });
    } finally {
      setSaving(false);
    }
  };

  const resetAdminModal = () => {
    setShowAdminModal(false);
    setAdminForm({ userId: null, username: "", email: "", password: "" });
    setSelectedExistingUser(null);
    setAdminDropdownOpen(false);
    setAdminErrors({});
  };

  // Crear / Asignar Administrador de Empresa
  const handleCreateAdmin = async () => {
    const errs: Record<string, string> = {};
    if (!adminForm.username.trim()) {
      errs.username = "El nombre de usuario es obligatorio";
    }

    if (!selectedExistingUser) {
      if (!adminForm.email.trim()) {
        errs.email = "El correo electrónico es obligatorio";
      } else if (!validateEmail(adminForm.email.trim())) {
        errs.email = "Formato de correo inválido (ej: admin@empresa.com)";
      }
      const passErr = getPasswordErrorMessage(adminForm.password);
      if (passErr) {
        errs.password = passErr;
      }
    }

    setAdminErrors(errs);
    if (Object.keys(errs).length > 0) return;

    try {
      setCreatingAdmin(true);
      await CompanyService.createCompanyAdmin(id, {
        userId: selectedExistingUser ? selectedExistingUser.id : undefined,
        username: adminForm.username.trim(),
        email: selectedExistingUser ? undefined : adminForm.email.trim(),
        password: selectedExistingUser ? undefined : adminForm.password,
      });

      setToast({
        message: selectedExistingUser
          ? `Rol Administrador asignado a ${selectedExistingUser.username} exitosamente`
          : "Administrador de empresa creado correctamente",
        type: "success"
      });
      resetAdminModal();
      fetchAdmins();
      fetchUsers();
    } catch (err: any) {
      console.error("Error al crear/asignar administrador:", err);
      const msg = err?.message || "Error al procesar la asignación de administrador";
      setToast({ message: msg, type: "error" });
    } finally {
      setCreatingAdmin(false);
    }
  };

  // Crear Usuario de Empresa
  const handleCreateUser = async () => {
    const errs: Record<string, string> = {};
    if (!userForm.username.trim()) errs.username = "El nombre de usuario es obligatorio";
    if (!userForm.email.trim()) errs.email = "El correo electrónico es obligatorio";
    else if (!validateEmail(userForm.email.trim())) errs.email = "Formato de correo inválido (ej: usuario@empresa.com)";
    
    const passErr = getPasswordErrorMessage(userForm.password);
    if (passErr) errs.password = passErr;
    
    if (!userForm.roles || userForm.roles.length === 0) errs.roles = "Debe seleccionar al menos un rol";

    setUserErrors(errs);
    if (Object.keys(errs).length > 0) return;

    try {
      setCreatingUser(true);
      await CompanyService.createCompanyUser(id, {
        username: userForm.username.trim(),
        email: userForm.email.trim(),
        password: userForm.password,
        roles: userForm.roles,
      });

      setToast({ message: "Usuario de empresa creado correctamente", type: "success" });
      setShowUserModal(false);
      setUserForm({ username: "", email: "", password: "", roles: ["ROLE_USER"] });
      setUserErrors({});
      fetchUsers();
      fetchAdmins();
    } catch (err: any) {
      console.error("Error al crear usuario:", err);
      const msg = err?.message || "Error al crear el usuario de la empresa";
      setToast({ message: msg, type: "error" });
    } finally {
      setCreatingUser(false);
    }
  };

  const toggleUserRole = (roleName: string) => {
    setUserForm(p => ({
      ...p,
      roles: p.roles.includes(roleName)
        ? p.roles.filter(r => r !== roleName)
        : [...p.roles, roleName]
    }));
  };

  const handleToggleAdminStatus = async (adminId: number) => {
    try {
      await CompanyService.toggleCompanyAdminStatus(id, adminId);
      setToast({ message: "Estado del administrador actualizado", type: "success" });
      fetchAdmins();
      fetchUsers();
    } catch (err: any) {
      console.error("Error al cambiar estado:", err);
      setToast({ message: "No se pudo cambiar el estado del administrador", type: "error" });
    }
  };

  const handleToggleUserStatus = async (userId: number) => {
    try {
      await CompanyService.toggleCompanyUserStatus(id, userId);
      setToast({ message: "Estado del usuario actualizado", type: "success" });
      fetchUsers();
      fetchAdmins();
    } catch (err: any) {
      console.error("Error al cambiar estado:", err);
      setToast({ message: "No se pudo cambiar el estado del usuario", type: "error" });
    }
  };

  if (loading) {
    return (
      <div className="flex flex-col items-center justify-center py-20 gap-3">
        <Loader2 className="animate-spin text-primary" size={36} style={{ color: colors.primary }} />
        <p className="text-sm font-medium" style={{ color: colors.textSecondary }}>Cargando datos de la empresa...</p>
      </div>
    );
  }

  return (
    <div>
      <Breadcrumb items={[
        { label: "Empresas", onClick: () => navigate("/admin/companies") },
        { label: form.razonSocialEmpresa || "Detalle de Empresa" }
      ]} />

      <PageHeader
        title={form.razonSocialEmpresa || "Detalle de Empresa"}
        subtitle="Editar detalles de la empresa, administradores y personal asignado"
        actions={
          <div className="flex items-center gap-3">
            <OutlinedBtn onClick={() => navigate(`/admin/companies/${id}/view`)} className="flex items-center gap-1.5" disabled={saving}>
              <Eye size={16} /> Ver Empresa
            </OutlinedBtn>
            <OutlinedBtn onClick={() => navigate("/admin/companies")} disabled={saving}>Cancelar</OutlinedBtn>
            <PrimaryBtn onClick={handleSave} disabled={saving}>
              {saving ? "Guardando..." : "Guardar Cambios"}
            </PrimaryBtn>
          </div>
        }
      />

      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        {/* Left: Form + Admins + Users */}
        <div className="md:col-span-2 space-y-6">
          {/* Formulario Principal de Empresa */}
          <Card>
            <SectionLabel>Información de la Empresa</SectionLabel>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-5 mt-4">
              <InputField 
                label="Razón Social" 
                value={form.razonSocialEmpresa} 
                onChange={v => {
                  setForm(p => ({ ...p, razonSocialEmpresa: v }));
                  if (errors.razonSocialEmpresa) setErrors(p => ({ ...p, razonSocialEmpresa: "" }));
                }} 
                required 
                error={errors.razonSocialEmpresa}
              />
              <InputField 
                label="Trade Name (Nombre Comercial)" 
                value={form.nombreComercial} 
                onChange={v => {
                  setForm(p => ({ ...p, nombreComercial: v }));
                  if (errors.nombreComercial) setErrors(p => ({ ...p, nombreComercial: "" }));
                }} 
                required 
                error={errors.nombreComercial}
              />
              <InputField 
                label="CUIT" 
                value={form.cuitEmpresa} 
                onChange={v => {
                  const formatted = formatCuit(v);
                  setForm(p => ({ ...p, cuitEmpresa: formatted }));
                  if (errors.cuitEmpresa) setErrors(p => ({ ...p, cuitEmpresa: "" }));
                }} 
                required 
                placeholder="XX-XXXXXXXX-X" 
                error={errors.cuitEmpresa}
              />
              <InputField 
                label="Correo Electrónico de Contacto" 
                type="email" 
                value={form.mailEmpresa} 
                onChange={v => {
                  setForm(p => ({ ...p, mailEmpresa: v }));
                  if (errors.mailEmpresa) setErrors(p => ({ ...p, mailEmpresa: "" }));
                }} 
                required 
                error={errors.mailEmpresa}
              />
            </div>
          </Card>

          {/* Tarjeta 1: Administradores de la Empresa */}
          <Card>
            <SectionLabel>Administradores de Empresa Asignados</SectionLabel>

            <div className="space-y-3 mb-4 mt-4">
              {loadingAdmins ? (
                <div className="py-8 flex justify-center items-center gap-2">
                  <Loader2 className="animate-spin text-primary" size={20} style={{ color: colors.primary }} />
                  <span className="text-xs" style={{ color: colors.textSecondary }}>Cargando administradores...</span>
                </div>
              ) : admins.length === 0 ? (
                <div className="flex flex-col items-center justify-center py-8 text-center border-2 border-dashed rounded-xl" style={{ borderColor: colors.border }}>
                  <p className="text-sm font-medium mb-1" style={{ color: colors.textSecondary }}>No hay administradores asignados aún</p>
                  <p className="text-xs" style={{ color: colors.textSecondary }}>Asigna un administrador para que pueda gestionar la empresa.</p>
                </div>
              ) : (
                admins.map(a => (
                  <div
                    key={a.id}
                    className="flex items-center justify-between p-3 rounded-lg border bg-white transition-colors hover:bg-slate-50"
                    style={{ borderColor: colors.border }}
                  >
                    <div className="flex items-center gap-3">
                      <Avatar name={a.username} size={36} />
                      <div>
                        <div className="text-sm font-medium flex items-center gap-2" style={{ color: colors.textPrimary }}>
                          {a.username}
                          <StatusBadge status={a.fechaHoraBaja ? "inactive" : "active"} />
                        </div>
                        <div className="text-xs" style={{ color: colors.textSecondary }}>{a.email}</div>
                      </div>
                    </div>
                    <button
                      onClick={() => handleToggleAdminStatus(a.id)}
                      className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors"
                      title={a.fechaHoraBaja ? "Reactivar Administrador" : "Dar de baja Administrador"}
                    >
                      {a.fechaHoraBaja ? (
                        <ToggleLeft size={20} style={{ color: colors.error }} />
                      ) : (
                        <ToggleRight size={20} style={{ color: colors.success }} />
                      )}
                    </button>
                  </div>
                ))
              )}
            </div>

            <button
              onClick={() => setShowAdminModal(true)}
              className="flex items-center gap-2 px-4 py-2 rounded-lg border text-sm font-medium transition-colors hover:bg-orange-50 cursor-pointer"
              style={{ borderColor: colors.secondary, color: colors.secondary }}
            >
              <UserPlus size={16} /> Asignar Administrador
            </button>
          </Card>

          {/* Tarjeta 2: Usuarios de la Empresa */}
          <Card>
            <SectionLabel>Usuarios de la Empresa Asignados</SectionLabel>

            <div className="space-y-3 mb-4 mt-4">
              {loadingUsers ? (
                <div className="py-8 flex justify-center items-center gap-2">
                  <Loader2 className="animate-spin text-primary" size={20} style={{ color: colors.primary }} />
                  <span className="text-xs" style={{ color: colors.textSecondary }}>Cargando usuarios...</span>
                </div>
              ) : users.length === 0 ? (
                <div className="flex flex-col items-center justify-center py-8 text-center border-2 border-dashed rounded-xl" style={{ borderColor: colors.border }}>
                  <p className="text-sm font-medium mb-1" style={{ color: colors.textSecondary }}>No hay usuarios asignados aún</p>
                  <p className="text-xs" style={{ color: colors.textSecondary }}>Crea usuarios y asígnales roles para que puedan operar en la plataforma.</p>
                </div>
              ) : (
                users.map(u => (
                  <div
                    key={u.id}
                    className="flex items-center justify-between p-3 rounded-lg border bg-white transition-colors hover:bg-slate-50"
                    style={{ borderColor: colors.border }}
                  >
                    <div className="flex items-center gap-3">
                      <Avatar name={u.username} size={36} />
                      <div>
                        <div className="text-sm font-medium flex items-center gap-2" style={{ color: colors.textPrimary }}>
                          {u.username}
                          <StatusBadge status={u.fechaHoraBaja ? "inactive" : "active"} />
                        </div>
                        <div className="text-xs" style={{ color: colors.textSecondary }}>{u.email}</div>
                        <div className="flex flex-wrap gap-1 mt-1">
                          {u.roles?.map(r => (
                            <span key={r} className="px-1.5 py-0.5 bg-blue-50 text-blue-700 text-[10px] font-medium rounded border border-blue-200">
                              {r}
                            </span>
                          ))}
                        </div>
                      </div>
                    </div>
                    <button
                      onClick={() => handleToggleUserStatus(u.id)}
                      className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors"
                      title={u.fechaHoraBaja ? "Reactivar Usuario" : "Dar de baja Usuario"}
                    >
                      {u.fechaHoraBaja ? (
                        <ToggleLeft size={20} style={{ color: colors.error }} />
                      ) : (
                        <ToggleRight size={20} style={{ color: colors.success }} />
                      )}
                    </button>
                  </div>
                ))
              )}
            </div>

            <button
              onClick={() => setShowUserModal(true)}
              className="flex items-center gap-2 px-4 py-2 rounded-lg border text-sm font-medium transition-colors hover:bg-orange-50 cursor-pointer"
              style={{ borderColor: colors.secondary, color: colors.secondary }}
            >
              <UserPlus size={16} /> Crear Usuario
            </button>
          </Card>
        </div>

        {/* Right: Summary & Status */}
        <div className="space-y-4">
          <Card>
            <h3 className="font-semibold text-sm mb-4" style={{ color: colors.textPrimary }}>Resumen de la Empresa</h3>
            <div className="space-y-3 text-sm">
              <div className="flex justify-between">
                <span style={{ color: colors.textSecondary }}>Identificador (ID)</span>
                <span className="font-mono font-medium" style={{ color: colors.textPrimary }}>#{id}</span>
              </div>
              <div className="flex justify-between">
                <span style={{ color: colors.textSecondary }}>Nombre Comercial</span>
                <span className="font-medium text-right truncate max-w-[160px]" style={{ color: colors.textPrimary }}>
                  {form.nombreComercial || "-"}
                </span>
              </div>
              <div className="flex justify-between">
                <span style={{ color: colors.textSecondary }}>Admins Registrados</span>
                <span className="font-semibold" style={{ color: colors.textPrimary }}>{admins.length}</span>
              </div>
              <div className="flex justify-between">
                <span style={{ color: colors.textSecondary }}>Usuarios Totales</span>
                <span className="font-semibold" style={{ color: colors.textPrimary }}>{users.length}</span>
              </div>
              <div className="flex justify-between">
                <span style={{ color: colors.textSecondary }}>Fecha de Alta</span>
                <span style={{ color: colors.textPrimary }}>
                  {form.fechaAltaEmpresa ? new Date(form.fechaAltaEmpresa).toLocaleDateString("es-ES", { year: "numeric", month: "short", day: "numeric" }) : "-"}
                </span>
              </div>
              {form.fechaBajaEmpresa && (
                <div className="flex justify-between">
                  <span style={{ color: colors.error }}>Fecha de Baja</span>
                  <span style={{ color: colors.error }}>
                    {new Date(form.fechaBajaEmpresa).toLocaleDateString("es-ES", { year: "numeric", month: "short", day: "numeric" })}
                  </span>
                </div>
              )}
            </div>
          </Card>

          <Card>
            <h3 className="font-semibold text-sm mb-3" style={{ color: colors.textPrimary }}>Estado del Registro</h3>
            <div className="flex items-center gap-2">
              <div className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: form.activo ? colors.success : colors.error }} />
              <span className="text-sm font-medium" style={{ color: form.activo ? colors.success : colors.error }}>
                {form.activo ? "Activo en el Sistema" : "Dado de Baja"}
              </span>
            </div>
          </Card>
        </div>
      </div>

      {/* Modal para Asignar/Crear Administrador de Empresa */}
      {showAdminModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-fade-in">
          <div className="bg-white rounded-2xl shadow-2xl max-w-md w-full p-6 space-y-5 border" style={{ borderColor: colors.border }}>
            <div className="flex items-center justify-between border-b pb-3" style={{ borderColor: colors.border }}>
              <div>
                <h3 className="font-bold text-base" style={{ color: colors.textPrimary }}>Asignar Administrador de Empresa</h3>
                <p className="text-xs" style={{ color: colors.textSecondary }}>
                  Asigna rol ROLE_COMPANY a un usuario existente o crea un nuevo administrador
                </p>
              </div>
              <button
                onClick={resetAdminModal}
                className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors"
              >
                <X size={18} style={{ color: colors.textSecondary }} />
              </button>
            </div>

            <div className="space-y-4">
              {/* Campo Nombre de Usuario con Autocomplete / Dropdown */}
              <div className="relative">
                <div className="flex items-center justify-between mb-1">
                  <label className="text-sm font-medium" style={{ color: colors.textPrimary }}>
                    Nombre de Usuario (Username) <span className="text-red-500">*</span>
                  </label>
                  {selectedExistingUser && (
                    <span className="inline-flex items-center gap-1 text-[11px] font-semibold px-2 py-0.5 rounded-full bg-blue-50 text-blue-700 border border-blue-200">
                      <UserCheck size={12} /> Usuario existente
                    </span>
                  )}
                </div>

                <div className="relative">
                  <input
                    type="text"
                    placeholder="Escribe o selecciona un usuario existente..."
                    value={adminForm.username}
                    onChange={e => {
                      const val = e.target.value;
                      setAdminForm(p => ({ ...p, username: val }));
                      if (adminErrors.username) setAdminErrors(p => ({ ...p, username: "" }));

                      const matched = users.find(u => u.username.toLowerCase() === val.trim().toLowerCase());
                      if (matched) {
                        setSelectedExistingUser(matched);
                        setAdminForm(p => ({ ...p, userId: matched.id, email: matched.email, password: "" }));
                      } else if (selectedExistingUser) {
                        setSelectedExistingUser(null);
                        setAdminForm(p => ({ ...p, userId: null, email: "", password: "" }));
                      }
                      setAdminDropdownOpen(true);
                    }}
                    onFocus={() => setAdminDropdownOpen(true)}
                    className="w-full px-3 py-2.5 rounded-lg border text-sm outline-none transition-all pr-16"
                    style={{
                      borderColor: adminErrors.username ? colors.error : colors.border,
                      backgroundColor: colors.white,
                      color: colors.textPrimary,
                    }}
                  />

                  <div className="absolute right-2 top-1/2 -translate-y-1/2 flex items-center gap-1">
                    {selectedExistingUser && (
                      <button
                        type="button"
                        onClick={() => {
                          setSelectedExistingUser(null);
                          setAdminForm({ userId: null, username: "", email: "", password: "" });
                        }}
                        className="p-1 rounded hover:bg-gray-100 text-gray-400 hover:text-gray-600"
                        title="Deseleccionar usuario"
                      >
                        <X size={14} />
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => setAdminDropdownOpen(!adminDropdownOpen)}
                      className="p-1 rounded hover:bg-gray-100 text-gray-400 hover:text-gray-600"
                      title="Ver usuarios disponibles"
                    >
                      <ChevronDown size={16} />
                    </button>
                  </div>
                </div>

                {adminErrors.username && (
                  <p className="text-xs mt-1 font-medium" style={{ color: colors.error }}>{adminErrors.username}</p>
                )}

                {/* Dropdown flotante con usuarios existentes */}
                {adminDropdownOpen && (
                  <div
                    className="absolute left-0 right-0 top-full mt-1 bg-white rounded-xl border shadow-xl z-20 max-h-48 overflow-y-auto"
                    style={{ borderColor: colors.border }}
                  >
                    <div className="p-1.5 text-[11px] font-semibold uppercase tracking-wider text-gray-400 border-b bg-gray-50 flex justify-between items-center" style={{ borderColor: colors.border }}>
                      <span>Usuarios de {form.nombreComercial || form.razonSocialEmpresa || "la empresa"}</span>
                      <button
                        type="button"
                        onClick={() => setAdminDropdownOpen(false)}
                        className="text-gray-400 hover:text-gray-600"
                      >
                        <X size={12} />
                      </button>
                    </div>

                    {users.length === 0 ? (
                      <div className="p-3 text-xs text-center text-gray-500 italic">
                        No hay otros usuarios registrados en esta empresa. Puedes escribir para registrar uno nuevo.
                      </div>
                    ) : (
                      (() => {
                        const filtered = users.filter(u =>
                          u.username.toLowerCase().includes(adminForm.username.toLowerCase()) ||
                          u.email.toLowerCase().includes(adminForm.username.toLowerCase())
                        );

                        if (filtered.length === 0) {
                          return (
                            <div className="p-3 text-xs text-center text-gray-500">
                              <span>No coincide con ningún usuario existente.</span>
                              <p className="text-[11px] text-blue-600 font-medium mt-0.5">Se creará una cuenta nueva como Administrador.</p>
                            </div>
                          );
                        }

                        return filtered.map(u => (
                          <div
                            key={u.id}
                            onClick={() => {
                              setSelectedExistingUser(u);
                              setAdminForm({
                                userId: u.id,
                                username: u.username,
                                email: u.email,
                                password: "",
                              });
                              setAdminDropdownOpen(false);
                              setAdminErrors({});
                            }}
                            className="flex items-center justify-between p-2.5 hover:bg-orange-50 cursor-pointer transition-colors border-b last:border-b-0 text-left"
                            style={{ borderColor: colors.border }}
                          >
                            <div className="flex items-center gap-2.5">
                              <Avatar name={u.username} size={28} />
                              <div>
                                <div className="text-xs font-semibold" style={{ color: colors.textPrimary }}>{u.username}</div>
                                <div className="text-[11px] text-gray-500">{u.email}</div>
                              </div>
                            </div>
                            <span className="text-[10px] font-medium text-orange-600 bg-orange-50 px-2 py-0.5 rounded border border-orange-200">
                              Seleccionar
                            </span>
                          </div>
                        ));
                      })()
                    )}
                  </div>
                )}
              </div>

              {/* Campo Correo Electrónico */}
              <InputField
                label="Correo Electrónico"
                type="email"
                value={adminForm.email}
                onChange={v => {
                  setAdminForm(p => ({ ...p, email: v }));
                  if (adminErrors.email) setAdminErrors(p => ({ ...p, email: "" }));
                }}
                required={!selectedExistingUser}
                readOnly={!!selectedExistingUser}
                placeholder="admin@empresa.com"
                error={adminErrors.email}
                hint={selectedExistingUser ? "Correo asociado a la cuenta existente (bloqueado)" : undefined}
              />

              {/* Campo Contraseña */}
              <div>
                <InputField
                  label="Contraseña Inicial"
                  type="password"
                  value={selectedExistingUser ? "••••••••" : adminForm.password}
                  onChange={v => {
                    if (!selectedExistingUser) {
                      setAdminForm(p => ({ ...p, password: v }));
                      if (adminErrors.password) setAdminErrors(p => ({ ...p, password: "" }));
                    }
                  }}
                  required={!selectedExistingUser}
                  readOnly={!!selectedExistingUser}
                  placeholder={selectedExistingUser ? "No requerida para usuario existente" : "Mínimo 8 caracteres, mayúscula, minúscula, número y especial"}
                  error={adminErrors.password}
                  hint={selectedExistingUser ? "El usuario ya posee credenciales de acceso activas (bloqueado)" : undefined}
                />
                {!selectedExistingUser && <PasswordRequirements password={adminForm.password} />}
              </div>
            </div>

            <div className="flex justify-end gap-3 pt-3 border-t" style={{ borderColor: colors.border }}>
              <OutlinedBtn
                onClick={resetAdminModal}
                disabled={creatingAdmin}
              >
                Cancelar
              </OutlinedBtn>
              <PrimaryBtn onClick={handleCreateAdmin} disabled={creatingAdmin}>
                {creatingAdmin
                  ? "Procesando..."
                  : selectedExistingUser
                    ? "Asignar Rol Administrador"
                    : "Crear Administrador"}
              </PrimaryBtn>
            </div>
          </div>
        </div>
      )}

      {/* Modal para Crear Usuario de Empresa */}
      {showUserModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-fade-in">
          <div className="bg-white rounded-2xl shadow-2xl max-w-md w-full p-6 space-y-5 border" style={{ borderColor: colors.border }}>
            <div className="flex items-center justify-between border-b pb-3" style={{ borderColor: colors.border }}>
              <div>
                <h3 className="font-bold text-base" style={{ color: colors.textPrimary }}>Crear Usuario de Empresa</h3>
                <p className="text-xs" style={{ color: colors.textSecondary }}>Vinculado a {form.razonSocialEmpresa}</p>
              </div>
              <button
                onClick={() => { setShowUserModal(false); setUserErrors({}); }}
                className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors"
              >
                <X size={18} style={{ color: colors.textSecondary }} />
              </button>
            </div>

            <div className="space-y-4">
              <InputField
                label="Nombre de Usuario (Username)"
                value={userForm.username}
                onChange={v => {
                  setUserForm(p => ({ ...p, username: v }));
                  if (userErrors.username) setUserErrors(p => ({ ...p, username: "" }));
                }}
                required
                placeholder="Ej: juan_operador"
                error={userErrors.username}
              />
              <InputField
                label="Correo Electrónico"
                type="email"
                value={userForm.email}
                onChange={v => {
                  setUserForm(p => ({ ...p, email: v }));
                  if (userErrors.email) setUserErrors(p => ({ ...p, email: "" }));
                }}
                required
                placeholder="juan@empresa.com"
                error={userErrors.email}
              />
              <div>
                <InputField
                  label="Contraseña Inicial"
                  type="password"
                  value={userForm.password}
                  onChange={v => {
                    setUserForm(p => ({ ...p, password: v }));
                    if (userErrors.password) setUserErrors(p => ({ ...p, password: "" }));
                  }}
                  required
                  placeholder="Mínimo 8 caracteres, mayúscula, minúscula, número y especial"
                  error={userErrors.password}
                />
                <PasswordRequirements password={userForm.password} />
              </div>

              <div>
                <label className="block text-sm font-medium mb-2" style={{ color: colors.textPrimary }}>
                  Roles Asignados <span className="text-red-500">*</span>
                </label>
                <div className="flex flex-col gap-2 max-h-40 overflow-y-auto p-1">
                  {availableRoles.map(role => (
                    <label key={role.id} className="flex items-center gap-3 p-2.5 border rounded-lg hover:bg-gray-50 cursor-pointer text-xs" style={{ borderColor: colors.border }}>
                      <input 
                        type="checkbox" 
                        className="rounded"
                        style={{ accentColor: colors.primary }}
                        checked={userForm.roles.includes(role.name)}
                        onChange={() => toggleUserRole(role.name)}
                      />
                      <div>
                        <div className="font-semibold" style={{ color: colors.textPrimary }}>{role.name}</div>
                        <div className="text-gray-500">{role.descripcion || "Sin descripción"}</div>
                      </div>
                    </label>
                  ))}
                  {availableRoles.length === 0 && (
                    <p className="text-xs text-gray-500 italic">No hay roles disponibles.</p>
                  )}
                </div>
                {userErrors.roles && <p className="text-xs text-red-500 mt-1">{userErrors.roles}</p>}
              </div>
            </div>

            <div className="flex justify-end gap-3 pt-3 border-t" style={{ borderColor: colors.border }}>
              <OutlinedBtn
                onClick={() => { setShowUserModal(false); setUserErrors({}); }}
                disabled={creatingUser}
              >
                Cancelar
              </OutlinedBtn>
              <PrimaryBtn onClick={handleCreateUser} disabled={creatingUser}>
                {creatingUser ? "Creando..." : "Crear Usuario"}
              </PrimaryBtn>
            </div>
          </div>
        </div>
      )}

      {toast && <Toast message={toast.message} type={toast.type} onClose={() => setToast(null)} />}
    </div>
  );
}
