// @ts-nocheck
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { UserPlus, Trash2, X } from "lucide-react";
import { 
  PageHeader, 
  PrimaryBtn, 
  OutlinedBtn, 
  InputField, 
  SectionLabel, 
  Card, 
  Breadcrumb, 
  Toast, 
  Toggle, 
  Avatar, 
  StatusBadge, 
  colors 
} from "../shared";
import { CompanyService } from "../../services";
import { validateEmail, getPasswordErrorMessage } from "../../shared/utils/passwordPolicy";
import { formatCuit, validateCuit } from "../../shared/utils/cuitFormatter";
import { PasswordRequirements } from "../shared/PasswordRequirements";

interface PendingAdmin {
  id: string;
  username: string;
  email: string;
  password: string;
}

export function CompanyCreate() {
  const navigate = useNavigate();

  const [form, setForm] = useState({
    razonSocialEmpresa: "",
    nombreComercial: "",
    cuitEmpresa: "",
    mailEmpresa: "",
    activo: true,
  });

  const [pendingAdmins, setPendingAdmins] = useState<PendingAdmin[]>([]);
  const [showAdminModal, setShowAdminModal] = useState(false);
  const [adminForm, setAdminForm] = useState({ username: "", email: "", password: "" });
  const [adminErrors, setAdminErrors] = useState<Record<string, string>>({});

  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [toast, setToast] = useState<{ message: string; type: 'success' | 'error' } | null>(null);

  const validate = () => {
    const newErrors: Record<string, string> = {};

    if (!form.razonSocialEmpresa.trim()) {
      newErrors.razonSocialEmpresa = "La Razón Social es obligatoria";
    }

    if (!form.nombreComercial.trim()) {
      newErrors.nombreComercial = "El Nombre Comercial es obligatorio";
    }

    if (!form.cuitEmpresa.trim()) {
      newErrors.cuitEmpresa = "El CUIT es obligatorio";
    } else if (!validateCuit(form.cuitEmpresa)) {
      newErrors.cuitEmpresa = "El CUIT debe tener el formato XX-XXXXXXXX-X (11 dígitos)";
    }

    if (!form.mailEmpresa.trim()) {
      newErrors.mailEmpresa = "El Correo Electrónico de Contacto es obligatorio";
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.mailEmpresa.trim())) {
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
      setLoading(true);
      
      // 1. Crear la empresa
      const createdCompany = await CompanyService.create({
        razonSocialEmpresa: form.razonSocialEmpresa.trim(),
        nombreComercial: form.nombreComercial.trim(),
        mailEmpresa: form.mailEmpresa.trim(),
        cuitEmpresa: form.cuitEmpresa.trim(),
        activo: form.activo,
      });

      // 2. Crear los administradores asignados si existen
      if (pendingAdmins.length > 0 && createdCompany?.idEmpresa) {
        for (const admin of pendingAdmins) {
          try {
            await CompanyService.createCompanyAdmin(createdCompany.idEmpresa, {
              username: admin.username.trim(),
              email: admin.email.trim(),
              password: admin.password,
            });
          } catch (adminErr) {
            console.error("Error al crear administrador asignado:", adminErr);
          }
        }
      }

      setToast({ 
        message: "Empresa creada exitosamente", 
        type: 'success' 
      });
      
      setTimeout(() => { 
        navigate("/admin/companies"); 
      }, 1500);
    } catch (err: any) {
      console.error("Error al crear empresa:", err);
      const errMsg = err?.message || "Error al crear la empresa. Verifique que el CUIT no esté duplicado.";
      
      if (errMsg.toLowerCase().includes("cuit")) {
        setErrors(prev => ({ ...prev, cuitEmpresa: errMsg }));
      }
      
      setToast({ message: errMsg, type: 'error' });
    } finally {
      setLoading(false);
    }
  };

  const handleAddAdmin = () => {
    const errs: Record<string, string> = {};
    if (!adminForm.username.trim()) {
      errs.username = "El nombre de usuario es obligatorio";
    }
    if (!adminForm.email.trim()) {
      errs.email = "El correo electrónico es obligatorio";
    } else if (!validateEmail(adminForm.email.trim())) {
      errs.email = "El formato del correo electrónico es inválido (ej: admin@empresa.com)";
    }
    const passErr = getPasswordErrorMessage(adminForm.password);
    if (passErr) {
      errs.password = passErr;
    }

    setAdminErrors(errs);
    if (Object.keys(errs).length > 0) return;

    const newAdmin: PendingAdmin = {
      id: Date.now().toString(),
      username: adminForm.username.trim(),
      email: adminForm.email.trim(),
      password: adminForm.password,
    };

    setPendingAdmins(prev => [...prev, newAdmin]);
    setShowAdminModal(false);
    setAdminForm({ username: "", email: "", password: "" });
    setAdminErrors({});
  };

  const handleRemoveAdmin = (adminId: string) => {
    setPendingAdmins(prev => prev.filter(a => a.id !== adminId));
  };

  return (
    <div>
      <Breadcrumb items={[
        { label: "Empresas", onClick: () => navigate("/admin/companies") },
        { label: "Nueva Empresa" }
      ]} />

      <PageHeader
        title="Nueva Empresa"
        subtitle="Registrar una nueva empresa en la plataforma"
        actions={
          <>
            <OutlinedBtn onClick={() => navigate("/admin/companies")} disabled={loading}>
              Cancelar
            </OutlinedBtn>
            <PrimaryBtn onClick={handleSave} disabled={loading}>
              {loading ? "Creando..." : "Crear Empresa"}
            </PrimaryBtn>
          </>
        }
      />

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: Forms */}
        <div className="lg:col-span-2 space-y-6">
          {/* Card 1: Información de la Empresa */}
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
                placeholder="Ej: Minera Andina S.A."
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
                placeholder="Ej: Minera Andina"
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
                placeholder="contacto@empresa.com"
                error={errors.mailEmpresa}
              />

              <div className="md:col-span-2 pt-2">
                <Toggle 
                  label="Empresa activa" 
                  checked={form.activo} 
                  onChange={v => setForm(p => ({ ...p, activo: v }))} 
                />
              </div>
            </div>
          </Card>

          {/* Card 2: Administradores de Empresa Asignados */}
          <Card>
            <SectionLabel>Administradores de Empresa Asignados</SectionLabel>

            <div className="space-y-3 mb-4 mt-4">
              {pendingAdmins.length === 0 ? (
                <div 
                  className="flex flex-col items-center justify-center py-8 text-center border-2 border-dashed rounded-xl" 
                  style={{ borderColor: colors.border }}
                >
                  <p className="text-sm font-medium mb-1" style={{ color: colors.textSecondary }}>
                    No hay administradores asignados aún
                  </p>
                  <p className="text-xs" style={{ color: colors.textSecondary }}>
                    Asigna un administrador para que pueda gestionar la empresa una vez creada.
                  </p>
                </div>
              ) : (
                pendingAdmins.map(admin => (
                  <div
                    key={admin.id}
                    className="flex items-center justify-between p-3 rounded-lg border bg-white transition-colors hover:bg-slate-50"
                    style={{ borderColor: colors.border }}
                  >
                    <div className="flex items-center gap-3">
                      <Avatar name={admin.username} size={36} />
                      <div>
                        <div className="text-sm font-medium flex items-center gap-2" style={{ color: colors.textPrimary }}>
                          {admin.username}
                          <StatusBadge status="active" />
                        </div>
                        <div className="text-xs" style={{ color: colors.textSecondary }}>{admin.email}</div>
                      </div>
                    </div>
                    <button
                      onClick={() => handleRemoveAdmin(admin.id)}
                      className="p-1.5 rounded-lg hover:bg-red-50 text-red-500 transition-colors"
                      title="Eliminar de la lista"
                    >
                      <Trash2 size={18} />
                    </button>
                  </div>
                ))
              )}
            </div>

            <button
              type="button"
              onClick={() => setShowAdminModal(true)}
              className="flex items-center gap-2 px-4 py-2 rounded-lg border text-sm font-medium transition-colors hover:bg-orange-50 cursor-pointer"
              style={{ borderColor: colors.secondary, color: colors.secondary }}
            >
              <UserPlus size={16} /> Asignar Administrador
            </button>
          </Card>
        </div>

        {/* Right Column: Preview / Summary */}
        <div className="space-y-4">
          <Card>
            <h3 className="font-semibold text-sm mb-4" style={{ color: colors.textPrimary }}>
              Resumen de Alta
            </h3>
            <div className="space-y-3 text-sm">
              <div className="flex justify-between">
                <span style={{ color: colors.textSecondary }}>Razón Social</span>
                <span className="font-medium text-right truncate max-w-[160px]" style={{ color: colors.textPrimary }}>
                  {form.razonSocialEmpresa || "-"}
                </span>
              </div>
              <div className="flex justify-between">
                <span style={{ color: colors.textSecondary }}>Nombre Comercial</span>
                <span className="font-medium text-right truncate max-w-[160px]" style={{ color: colors.textPrimary }}>
                  {form.nombreComercial || "-"}
                </span>
              </div>
              <div className="flex justify-between">
                <span style={{ color: colors.textSecondary }}>CUIT</span>
                <span className="font-mono" style={{ color: colors.textPrimary }}>
                  {form.cuitEmpresa || "-"}
                </span>
              </div>
              <div className="flex justify-between">
                <span style={{ color: colors.textSecondary }}>Admins Asignados</span>
                <span className="font-semibold" style={{ color: colors.textPrimary }}>
                  {pendingAdmins.length}
                </span>
              </div>
              <div className="flex justify-between">
                <span style={{ color: colors.textSecondary }}>Estado Inicial</span>
                <span className="font-medium" style={{ color: form.activo ? colors.success : colors.error }}>
                  {form.activo ? "Activa" : "Inactiva"}
                </span>
              </div>
            </div>
          </Card>
        </div>
      </div>

      {/* Modal para Crear/Asignar Administrador de Empresa */}
      {showAdminModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-fade-in">
          <div className="bg-white rounded-2xl shadow-2xl max-w-md w-full p-6 space-y-5 border" style={{ borderColor: colors.border }}>
            <div className="flex items-center justify-between border-b pb-3" style={{ borderColor: colors.border }}>
              <div>
                <h3 className="font-bold text-base" style={{ color: colors.textPrimary }}>
                  Asignar Administrador de Empresa
                </h3>
                <p className="text-xs" style={{ color: colors.textSecondary }}>
                  Crear cuenta con rol ROLE_COMPANY para {form.nombreComercial || form.razonSocialEmpresa || "la nueva empresa"}
                </p>
              </div>
              <button
                onClick={() => { setShowAdminModal(false); setAdminErrors({}); }}
                className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors"
              >
                <X size={18} style={{ color: colors.textSecondary }} />
              </button>
            </div>

            <div className="space-y-4">
              <InputField
                label="Nombre de Usuario (Username)"
                value={adminForm.username}
                onChange={v => {
                  setAdminForm(p => ({ ...p, username: v }));
                  if (adminErrors.username) setAdminErrors(p => ({ ...p, username: "" }));
                }}
                required
                placeholder="Ej: admin_andina"
                error={adminErrors.username}
              />
              <InputField
                label="Correo Electrónico"
                type="email"
                value={adminForm.email}
                onChange={v => {
                  setAdminForm(p => ({ ...p, email: v }));
                  if (adminErrors.email) setAdminErrors(p => ({ ...p, email: "" }));
                }}
                required
                placeholder="admin@empresa.com"
                error={adminErrors.email}
              />
              <div>
                <InputField
                  label="Contraseña Inicial"
                  type="password"
                  value={adminForm.password}
                  onChange={v => {
                    setAdminForm(p => ({ ...p, password: v }));
                    if (adminErrors.password) setAdminErrors(p => ({ ...p, password: "" }));
                  }}
                  required
                  placeholder="Mínimo 8 caracteres, mayúscula, minúscula, número y especial"
                  error={adminErrors.password}
                />
                <PasswordRequirements password={adminForm.password} />
              </div>
            </div>

            <div className="flex justify-end gap-3 pt-3 border-t" style={{ borderColor: colors.border }}>
              <OutlinedBtn
                onClick={() => { setShowAdminModal(false); setAdminErrors({}); }}
              >
                Cancelar
              </OutlinedBtn>
              <PrimaryBtn onClick={handleAddAdmin}>
                Asignar Administrador
              </PrimaryBtn>
            </div>
          </div>
        </div>
      )}

      {toast && <Toast message={toast.message} type={toast.type} onClose={() => setToast(null)} />}
    </div>
  );
}
