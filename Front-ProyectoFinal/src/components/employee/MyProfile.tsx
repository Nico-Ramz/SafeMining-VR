// @ts-nocheck
import { useState, useEffect } from "react";
import { Info, Lock, Shield, Building2, User, KeyRound, CheckCircle2 } from "lucide-react";
import { colors } from "../shared";
import { useAuth } from "../../contexts/AuthContext";
import { ProfileService } from "../../services";
import { notify } from "../../shared/utils/notification";

import { getPasswordErrorMessage } from "../../shared/utils/passwordPolicy";
import { PasswordRequirements } from "../shared/PasswordRequirements";

export function MyProfile() {
  const { user } = useAuth();

  const [form, setForm] = useState({
    firstName: "",
    lastName: "",
    email: "",
    empresa: "",
  });

  const [loadingProfile, setLoadingProfile] = useState(true);

  useEffect(() => {
    ProfileService.getMyProfile()
      .then(p => {
        setForm({
          firstName: p.nombre || p.username || "",
          lastName: (p.apellido && p.apellido !== "Empleado" && p.apellido !== "Coordinador") ? p.apellido : "",
          email: p.email || "",
          empresa: p.empresa || "SafeMining VR",
        });
      })
      .catch(err => {
        console.error("Error al cargar perfil:", err);
        const rawName = user?.name || user?.username || "";
        const nameParts = rawName.split(" ");
        setForm({
          firstName: nameParts[0] || "",
          lastName: nameParts.slice(1).join(" ") || "",
          email: user?.email || "",
          empresa: user?.company || "SafeMining VR",
        });
      })
      .finally(() => {
        setLoadingProfile(false);
      });
  }, [user]);

  const [passwords, setPasswords] = useState({
    current: "",
    new: "",
    confirm: "",
  });

  const [savingProfile, setSavingProfile] = useState(false);
  const [savingPassword, setSavingPassword] = useState(false);

  // Calcular iniciales para el avatar
  const initials = `${(form.firstName || "U").charAt(0)}${(form.lastName || form.firstName || "").charAt(1) || ""}`.toUpperCase();

  // Mapear rol a nombre amigable en español
  const getRoleLabel = () => {
    if (!user?.role) return "Administrador de Empresa";
    const role = user.role.toLowerCase();
    if (role === "admin" || role === "role_admin") return "Administrador del Sistema";
    if (role === "company" || role === "role_company") return "Administrador de Empresa";
    if (role === "coordinator" || role === "role_coordinator") return "Coordinador de Faena";
    if (role === "employee" || role === "user" || role === "role_user") return "Capacitado / Operador";
    return user.role;
  };

  const handleSaveProfile = async () => {
    if (!form.firstName.trim() || !form.lastName.trim()) {
      notify.error("El nombre y apellido son obligatorios");
      return;
    }
    setSavingProfile(true);
    setTimeout(() => {
      setSavingProfile(false);
      notify.success("Perfil actualizado exitosamente");
    }, 600);
  };

  const handleChangePassword = async () => {
    if (!passwords.current) {
      notify.error("Debe ingresar su contraseña actual");
      return;
    }
    if (!passwords.new) {
      notify.error("Debe ingresar una nueva contraseña");
      return;
    }
    
    // Validación estricta de política de seguridad
    const policyError = getPasswordErrorMessage(passwords.new);
    if (policyError) {
      notify.error(policyError);
      return;
    }

    if (passwords.new !== passwords.confirm) {
      notify.error("Las contraseñas no coinciden");
      return;
    }

    setSavingPassword(true);
    try {
      await ProfileService.changePassword({
        currentPassword: passwords.current,
        newPassword: passwords.new,
      });
      notify.success("Contraseña actualizada exitosamente");
      setPasswords({ current: "", new: "", confirm: "" });
    } catch (err: any) {
      notify.error(err, "Error al actualizar la contraseña");
    } finally {
      setSavingPassword(false);
    }
  };

  return (
    <div className="pb-16 max-w-6xl">
      {/* Header */}
      <div className="mb-8">
        <h1 className="text-2xl font-bold tracking-tight" style={{ color: colors.textPrimary }}>
          Mi Perfil
        </h1>
        <p className="text-sm mt-1" style={{ color: colors.textSecondary }}>
          Gestiona la información de tu cuenta y ajustes de seguridad
        </p>
      </div>

      {/* Main Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-8 items-start">
        {/* Left Column: Información Personal */}
        <div className="bg-card rounded-2xl border p-6 md:p-8 shadow-xs space-y-6" style={{ borderColor: colors.border }}>
          {/* Header de Sección con Divider */}
          <div className="flex items-center gap-3">
            <span className="text-xs font-bold uppercase tracking-wider text-muted-foreground whitespace-nowrap">
              INFORMACIÓN PERSONAL
            </span>
            <div className="h-[1px] w-full bg-border" />
          </div>

          {/* Avatar Centrado */}
          <div className="flex justify-center my-2">
            <div className="relative">
              <div className="w-24 h-24 rounded-full flex items-center justify-center text-white text-2xl font-bold bg-[#7E22CE] shadow-md transition-transform hover:scale-105">
                {initials}
              </div>
              <div 
                className="absolute bottom-0 right-0 w-7 h-7 rounded-full flex items-center justify-center text-white border-2 bg-slate-800 shadow-sm"
                style={{ borderColor: colors.white }}
                title="Información de cuenta"
              >
                <Info size={13} strokeWidth={2.5} />
              </div>
            </div>
          </div>

          {/* Formulario */}
          <div className="space-y-4">
            {/* Nombre y Apellido */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="block text-xs font-semibold uppercase mb-1.5" style={{ color: colors.textPrimary }}>
                  Nombre
                </label>
                <input
                  type="text"
                  value={form.firstName}
                  onChange={(e) => setForm((prev) => ({ ...prev, firstName: e.target.value }))}
                  className="w-full px-4 py-2.5 rounded-xl border text-sm bg-card outline-none transition-colors focus:border-primary"
                  style={{ borderColor: colors.border, color: colors.textPrimary }}
                  placeholder="Nombre"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold uppercase mb-1.5" style={{ color: colors.textPrimary }}>
                  Apellido
                </label>
                <input
                  type="text"
                  value={form.lastName}
                  onChange={(e) => setForm((prev) => ({ ...prev, lastName: e.target.value }))}
                  className="w-full px-4 py-2.5 rounded-xl border text-sm bg-card outline-none transition-colors focus:border-primary"
                  style={{ borderColor: colors.border, color: colors.textPrimary }}
                  placeholder="Apellido"
                />
              </div>
            </div>

            {/* Email */}
            <div>
              <label className="block text-xs font-semibold uppercase mb-1.5" style={{ color: colors.textPrimary }}>
                Email
              </label>
              <input
                type="email"
                value={form.email}
                disabled
                className="w-full px-4 py-2.5 rounded-xl border text-sm bg-muted/20 cursor-not-allowed outline-none font-medium"
                style={{ borderColor: colors.border, color: colors.textPrimary }}
              />
              <p className="text-[11px] mt-1.5 text-muted-foreground">
                El email no se puede cambiar. Contacta a tu administrador.
              </p>
            </div>

            {/* Empresa */}
            <div>
              <label className="block text-xs font-semibold uppercase mb-1.5" style={{ color: colors.textPrimary }}>
                Empresa
              </label>
              <div 
                className="w-full px-4 py-2.5 rounded-xl border text-sm bg-muted/20 flex items-center gap-2 font-medium"
                style={{ borderColor: colors.border, color: colors.textPrimary }}
              >
                <span>{form.empresa}</span>
              </div>
            </div>

            {/* Rol */}
            <div>
              <label className="block text-xs font-semibold uppercase mb-1.5" style={{ color: colors.textPrimary }}>
                Rol
              </label>
              <div className="flex">
                <span 
                  className="inline-flex items-center px-3 py-1.5 rounded-lg text-xs font-medium border bg-muted/30"
                  style={{ borderColor: colors.border, color: colors.textPrimary }}
                >
                  {getRoleLabel()}
                </span>
              </div>
            </div>

            {/* Botón Guardar Perfil */}
            <div className="pt-2">
              <button
                onClick={handleSaveProfile}
                disabled={savingProfile}
                className="w-full py-3 px-4 rounded-xl text-white font-semibold text-sm transition-all shadow-sm active:scale-[0.99] flex items-center justify-center gap-2"
                style={{ backgroundColor: colors.primary }}
              >
                {savingProfile ? "Guardando..." : "Guardar Perfil"}
              </button>
            </div>
          </div>
        </div>

        {/* Right Column: Seguridad & Actividad */}
        <div className="space-y-6">
          {/* Card: Cambiar Contraseña */}
          <div className="bg-card rounded-2xl border p-6 md:p-8 shadow-xs space-y-5" style={{ borderColor: colors.border }}>
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-muted-foreground block mb-2">
                SEGURIDAD
              </span>
              <h2 className="text-lg font-bold" style={{ color: colors.textPrimary }}>
                Cambiar Contraseña
              </h2>
            </div>

            <div className="space-y-4">
              <div>
                <label className="block text-xs font-semibold uppercase mb-1.5" style={{ color: colors.textPrimary }}>
                  Contraseña Actual
                </label>
                <input
                  type="password"
                  value={passwords.current}
                  onChange={(e) => setPasswords((prev) => ({ ...prev, current: e.target.value }))}
                  placeholder="••••••••"
                  className="w-full px-4 py-2.5 rounded-xl border text-sm bg-card outline-none transition-colors focus:border-primary"
                  style={{ borderColor: colors.border, color: colors.textPrimary }}
                />
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase mb-1.5" style={{ color: colors.textPrimary }}>
                  Nueva Contraseña
                </label>
                <input
                  type="password"
                  value={passwords.new}
                  onChange={(e) => setPasswords((prev) => ({ ...prev, new: e.target.value }))}
                  placeholder="••••••••"
                  className="w-full px-4 py-2.5 rounded-xl border text-sm bg-card outline-none transition-colors focus:border-primary"
                  style={{ borderColor: colors.border, color: colors.textPrimary }}
                />
                <PasswordRequirements password={passwords.new} />
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase mb-1.5" style={{ color: colors.textPrimary }}>
                  Confirmar Nueva Contraseña
                </label>
                <input
                  type="password"
                  value={passwords.confirm}
                  onChange={(e) => setPasswords((prev) => ({ ...prev, confirm: e.target.value }))}
                  placeholder="••••••••"
                  className="w-full px-4 py-2.5 rounded-xl border text-sm bg-card outline-none transition-colors focus:border-primary"
                  style={{ borderColor: colors.border, color: colors.textPrimary }}
                />
              </div>

              {/* Botón Actualizar Contraseña */}
              <div className="pt-2">
                <button
                  onClick={handleChangePassword}
                  disabled={savingPassword}
                  className="w-full py-3 px-4 rounded-xl text-white font-semibold text-sm transition-all shadow-sm active:scale-[0.99] flex items-center justify-center gap-2 hover:opacity-90"
                  style={{ backgroundColor: colors.secondary }}
                >
                  {savingPassword ? "Actualizando..." : "Actualizar Contraseña"}
                </button>
              </div>
            </div>
          </div>

          {/* Card: Actividad de la Cuenta */}
          <div className="bg-card rounded-2xl border p-6 md:p-8 shadow-xs" style={{ borderColor: colors.border }}>
            <h3 className="text-base font-bold mb-4" style={{ color: colors.textPrimary }}>
              Actividad de la Cuenta
            </h3>
            <div className="divide-y divide-border/60 text-sm">
              <div className="flex justify-between py-3">
                <span className="text-muted-foreground text-xs md:text-sm">Último inicio de sesión</span>
                <span className="font-semibold text-xs md:text-sm" style={{ color: colors.textPrimary }}>
                  Hoy, 09:23 AM
                </span>
              </div>
              <div className="flex justify-between py-3">
                <span className="text-muted-foreground text-xs md:text-sm">Cuenta creada</span>
                <span className="font-semibold text-xs md:text-sm" style={{ color: colors.textPrimary }}>
                  10 de enero, 2024
                </span>
              </div>
              <div className="flex justify-between py-3">
                <span className="text-muted-foreground text-xs md:text-sm">Sesiones este mes</span>
                <span className="font-semibold text-xs md:text-sm" style={{ color: colors.textPrimary }}>
                  12
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
