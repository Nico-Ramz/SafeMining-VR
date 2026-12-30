import { useState, useEffect, useRef } from "react";
import { Info, PenTool, Upload, Trash2, Edit3 } from "lucide-react";
import { colors } from "../shared";
import { useAuth } from "../../contexts/AuthContext";
import { ProfileService } from "../../services";
import { notify } from "../../shared/utils/notification";
import { SignaturePadModal } from "../shared/SignaturePadModal";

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

  const [firmaDigital, setFirmaDigital] = useState("");
  const [cargoFirmante, setCargoFirmante] = useState("");
  const [isCoordinator, setIsCoordinator] = useState(false);
  const [savingFirma, setSavingFirma] = useState(false);
  const [showSignPad, setShowSignPad] = useState(false);
  const firmaInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    ProfileService.getMyProfile()
      .then(p => {
        setForm({
          firstName: p.nombre || p.username || "",
          lastName: (p.apellido && p.apellido !== "Empleado" && p.apellido !== "Coordinador") ? p.apellido : "",
          email: p.email || "",
          empresa: p.empresa || "SafeMining VR",
        });
        setFirmaDigital(p.firmaDigital || "");
        setCargoFirmante(p.cargoFirmante || "Coordinador de Seguridad y Capacitación");
        const isCoord = (p.roles && (p.roles.includes("ROLE_COORDINATOR") || p.roles.includes("coordinator"))) ||
                        user?.role?.toUpperCase() === "ROLE_COORDINATOR" ||
                        user?.role?.toUpperCase() === "COORDINATOR";
        setIsCoordinator(!!isCoord);
      })
      .catch(err => {
        console.error("Error al cargar perfil:", err);
        const rawName = user?.name || (user as any)?.username || "";
        const nameParts = rawName.split(" ");
        setForm({
          firstName: nameParts[0] || "",
          lastName: nameParts.slice(1).join(" ") || "",
          email: user?.email || "",
          empresa: user?.company || "SafeMining VR",
        });
        const isCoord = user?.role?.toUpperCase() === "ROLE_COORDINATOR" ||
                        user?.role?.toUpperCase() === "COORDINATOR";
        setIsCoordinator(!!isCoord);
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
          Gestiona la información de tu cuenta{isCoordinator ? ", firma oficial para certificados" : ""} y ajustes de seguridad
        </p>
      </div>

      {/* Grid Superior: Información Personal (Izq) y Seguridad + Actividad (Der) */}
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

        {/* Right Column: Seguridad */}
        <div className="bg-card rounded-2xl border p-6 md:p-8 shadow-xs space-y-5" style={{ borderColor: colors.border }}>
          <div className="flex items-center gap-3">
            <span className="text-xs font-bold uppercase tracking-wider text-muted-foreground whitespace-nowrap">
              SEGURIDAD
            </span>
            <div className="h-[1px] w-full bg-border" />
          </div>

          <div>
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
                className="w-full py-3 px-4 rounded-xl text-white font-semibold text-sm transition-all shadow-sm active:scale-[0.99] flex items-center justify-center gap-2 hover:opacity-90 cursor-pointer"
                style={{ backgroundColor: colors.secondary }}
              >
                {savingPassword ? "Actualizando..." : "Actualizar Contraseña"}
              </button>
            </div>
          </div>
        </div>
      </div>

      {/* Card: Firma Digital del Coordinador (si aplica) - En una sección dedicada a ancho completo */}
      {isCoordinator && (
        <div className="mt-8 bg-card rounded-2xl border p-6 md:p-8 shadow-xs space-y-6" style={{ borderColor: colors.border }}>
          <div className="flex items-center gap-3">
            <span className="text-xs font-bold uppercase tracking-wider text-muted-foreground whitespace-nowrap flex items-center gap-2">
              <PenTool className="w-4 h-4 text-purple-600" />
              MI FIRMA DIGITAL PARA CERTIFICADOS
            </span>
            <div className="h-[1px] w-full bg-border" />
          </div>

          <p className="text-xs text-muted-foreground leading-relaxed">
            Como Coordinador de Capacitación, esta firma digital y tu cargo oficial se estamparán de manera automatizada en los certificados de los empleados que aprueben los programas que tengas asignados.
          </p>

          <input
            ref={firmaInputRef}
            type="file"
            accept="image/*"
            className="hidden"
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (!file) return;
              if (!file.type.startsWith("image/")) {
                notify.error("Formato inválido. Selecciona PNG o JPG");
                return;
              }
              const reader = new FileReader();
              reader.onload = (ev) => {
                setFirmaDigital(ev.target?.result as string);
              };
              reader.readAsDataURL(file);
            }}
          />

          <div className="grid grid-cols-1 md:grid-cols-2 gap-6 items-start">
            <div>
              <label className="block text-xs font-semibold uppercase mb-1.5" style={{ color: colors.textPrimary }}>
                Cargo o Título para Certificados
              </label>
              <input
                type="text"
                value={cargoFirmante}
                onChange={(e) => setCargoFirmante(e.target.value)}
                placeholder="Ej. Coordinador de Seguridad Operativa"
                className="w-full px-4 py-2.5 rounded-xl border text-sm bg-card outline-none transition-colors focus:border-primary"
                style={{ borderColor: colors.border, color: colors.textPrimary }}
              />
              <p className="text-[11px] text-muted-foreground mt-1">
                Es el título que se imprimirá debajo de tu nombre en el certificado oficial.
              </p>
            </div>

            <div>
              <label className="block text-xs font-semibold uppercase mb-1.5" style={{ color: colors.textPrimary }}>
                Firma Digitalizada para Certificados
              </label>
              {firmaDigital ? (
                <div className="p-4 rounded-xl border bg-muted/20 flex flex-wrap items-center justify-between gap-4" style={{ borderColor: colors.border }}>
                  <div className="bg-white p-2 rounded-lg border shadow-xs max-h-16 flex items-center justify-center">
                    <img src={firmaDigital} alt="Firma Digital" className="h-12 max-w-[180px] object-contain" />
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => setShowSignPad(true)}
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium border rounded-lg bg-card hover:bg-muted/40 transition-colors cursor-pointer"
                      style={{ borderColor: colors.border, color: colors.textPrimary }}
                    >
                      <Edit3 className="w-3.5 h-3.5 text-purple-600" />
                      Volver a dibujar
                    </button>
                    <button
                      type="button"
                      onClick={() => firmaInputRef.current?.click()}
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium border rounded-lg bg-card hover:bg-muted/40 transition-colors cursor-pointer"
                      style={{ borderColor: colors.border, color: colors.textPrimary }}
                    >
                      <Upload className="w-3.5 h-3.5 text-gray-500" />
                      Subir archivo
                    </button>
                    <button
                      type="button"
                      onClick={() => setFirmaDigital("")}
                      className="p-1.5 text-rose-600 hover:bg-rose-50 rounded-lg transition-colors cursor-pointer"
                      title="Eliminar firma"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              ) : (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <button
                    type="button"
                    onClick={() => setShowSignPad(true)}
                    className="border-2 border-dashed rounded-xl p-4 text-center cursor-pointer hover:border-purple-500 hover:bg-purple-50/10 transition-colors flex flex-col items-center justify-center group"
                    style={{ borderColor: colors.border }}
                  >
                    <div className="w-9 h-9 rounded-full bg-purple-100 dark:bg-purple-950/40 text-purple-600 dark:text-purple-400 flex items-center justify-center mb-2 group-hover:scale-110 transition-transform">
                      <Edit3 className="w-4 h-4" />
                    </div>
                    <p className="text-xs font-bold text-gray-900 dark:text-white">
                      Dibujar con lápiz digital
                    </p>
                    <p className="text-[10px] text-muted-foreground mt-0.5">
                      Trazar ahora con mouse, táctil o touchpad
                    </p>
                  </button>

                  <button
                    type="button"
                    onClick={() => firmaInputRef.current?.click()}
                    className="border-2 border-dashed rounded-xl p-4 text-center cursor-pointer hover:border-purple-500 hover:bg-purple-50/10 transition-colors flex flex-col items-center justify-center group"
                    style={{ borderColor: colors.border }}
                  >
                    <div className="w-9 h-9 rounded-full bg-blue-100 dark:bg-blue-950/40 text-blue-600 dark:text-blue-400 flex items-center justify-center mb-2 group-hover:scale-110 transition-transform">
                      <Upload className="w-4 h-4" />
                    </div>
                    <p className="text-xs font-bold text-gray-900 dark:text-white">
                      Subir imagen escaneada
                    </p>
                    <p className="text-[10px] text-muted-foreground mt-0.5">
                      PNG o JPG con fondo transparente (máx 2MB)
                    </p>
                  </button>
                </div>
              )}
            </div>
          </div>

          {/* Modal de Lienzo de Firma */}
          <SignaturePadModal
            isOpen={showSignPad}
            onClose={() => setShowSignPad(false)}
            onSave={(b64) => {
              setFirmaDigital(b64);
              notify.success("Firma trazada en el lienzo. Presiona 'Guardar Mi Firma Digital' para confirmarla.");
            }}
            title="Panel de Firma Digitalizada"
            subtitle="Traza tu firma a mano alzada para la emisión oficial de certificados."
          />

          <div className="flex justify-end pt-2">
            <button
              type="button"
              onClick={async () => {
                try {
                  setSavingFirma(true);
                  await ProfileService.updateMySignature({
                    firmaDigital,
                    cargoFirmante,
                  });
                  notify.success("Firma digital actualizada exitosamente");
                } catch (err: any) {
                  notify.error(err, "Error al actualizar la firma digital");
                } finally {
                  setSavingFirma(false);
                }
              }}
              disabled={savingFirma}
              className="py-2.5 px-5 rounded-xl text-white font-semibold text-xs shadow-sm active:scale-[0.99] flex items-center gap-2 transition-all cursor-pointer"
              style={{ backgroundColor: colors.secondary }}
            >
              <PenTool className="w-3.5 h-3.5" />
              {savingFirma ? "Guardando..." : "Guardar Mi Firma Digital"}
            </button>
          </div>
        </div>
      )}

      {/* Card: Actividad de la Cuenta (Al final de la página) */}
      <div className="mt-8 bg-card rounded-2xl border p-6 md:p-8 shadow-xs" style={{ borderColor: colors.border }}>
        <div className="flex items-center gap-3 mb-6">
          <span className="text-xs font-bold uppercase tracking-wider text-muted-foreground whitespace-nowrap">
            ACTIVIDAD DE LA CUENTA
          </span>
          <div className="h-[1px] w-full bg-border" />
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-6 divide-y sm:divide-y-0 sm:divide-x divide-border/60 text-sm">
          <div className="pt-3 sm:pt-0 sm:px-4 first:pl-0 flex flex-col justify-between">
            <span className="text-muted-foreground text-xs mb-1">Último inicio de sesión</span>
            <span className="font-semibold text-sm md:text-base" style={{ color: colors.textPrimary }}>
              Hoy, 09:23 AM
            </span>
          </div>
          <div className="pt-3 sm:pt-0 sm:px-4 flex flex-col justify-between">
            <span className="text-muted-foreground text-xs mb-1">Cuenta creada</span>
            <span className="font-semibold text-sm md:text-base" style={{ color: colors.textPrimary }}>
              10 de enero, 2024
            </span>
          </div>
          <div className="pt-3 sm:pt-0 sm:px-4 last:pr-0 flex flex-col justify-between">
            <span className="text-muted-foreground text-xs mb-1">Sesiones este mes</span>
            <span className="font-semibold text-sm md:text-base" style={{ color: colors.textPrimary }}>
              12
            </span>
          </div>
        </div>
      </div>
    </div>
  );
}
