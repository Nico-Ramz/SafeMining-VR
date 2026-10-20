import React, { useState, useEffect } from "react";
import { useNavigate, Link } from "react-router-dom";
import { Eye, EyeOff, Mail, KeyRound, ShieldCheck } from "lucide-react";
import { useAuth } from "../contexts/AuthContext";
import { useBranding } from "../contexts/BrandingContext";
import { colors } from "../components/shared";
import { LoginService } from "../services/index";
import { getPasswordErrorMessage } from "../shared/utils/passwordPolicy";
import { PasswordRequirements } from "../components/shared/PasswordRequirements";

export default function LoginPage() {
  const { login, user } = useAuth();
  const { branding } = useBranding();
  const navigate = useNavigate();

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPass, setShowPass] = useState(false);
  
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  const [isDbEmpty, setIsDbEmpty] = useState<boolean | null>(null);
  const [setupStep, setSetupStep] = useState<1 | 2>(1);
  const [setupCode, setSetupCode] = useState("");
  const [setupAdminUser, setSetupAdminUser] = useState("");

  useEffect(() => {
    const checkStatus = async () => {
      try {
        const response = await LoginService.checkSystemStatus();
        setIsDbEmpty(response.isDbEmpty);
      } catch (err) {
        console.error("No se pudo verificar el estado del sistema");
        setIsDbEmpty(false);
      }
    };
    checkStatus();
  }, []);

  useEffect(() => {
    if (user) {
      if (user.role) {
        // Redirigir al dashboard base, AppRoutes maneja el ruteo
        navigate("/");
      } else {
        navigate("/role-selection");
      }
    }
  }, [user, navigate]);

  const handleLoginSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    
    if (!email) {
      setError("El usuario o correo es obligatorio.");
      return;
    }

    if (!password) {
      setError("La contraseña es obligatoria.");
      return;
    }

    setError(null);
    setLoading(true);
    
    try {
      const tokenData = await LoginService.loginUser({ username: email, password: password });
      login(tokenData, email);
      navigate("/role-selection");
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Credenciales inválidas.');
    } finally {
      setLoading(false);
    }
  };

  const handleRequestCode = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!email) return setError("Ingrese un correo válido");
    
    setLoading(true); setError(null); setSuccessMsg(null);
    try {
      await LoginService.requestSetupCode(email);
      setSuccessMsg("Código enviado. Revise su bandeja (válido 5 min).");
      setSetupStep(2);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al solicitar el código.');
    } finally {
      setLoading(false);
    }
  };

  const handleRegisterAdmin = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!setupAdminUser || !password || !setupCode) {
      setError("Completá todos los campos.");
      return;
    }
    const passErr = getPasswordErrorMessage(password);
    if (passErr) {
      setError(passErr);
      return;
    }
    setLoading(true); setError(null);
    try {
      const tokenData = await LoginService.registerAdmin({
        username: setupAdminUser,
        password: password,
        email: email,
        code: setupCode
      });
      login(tokenData, setupAdminUser); 
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al registrar el administrador.');
    } finally {
      setLoading(false);
    }
  };

  if (isDbEmpty === null) {
    return (
      <div className="min-h-screen flex items-center justify-center p-4" style={{ background: "linear-gradient(135deg, #1A365D 0%, #334155 100%)" }}>
        <svg className="animate-spin h-8 w-8 text-white mx-auto mb-4" viewBox="0 0 24 24" fill="none">
          <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
          <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4z" />
        </svg>
      </div>
    );
  }

  return (
    <div
      className="min-h-screen flex items-center justify-center p-4"
      style={{ background: "linear-gradient(135deg, #1A365D 0%, #334155 100%)" }}
    >
      <div className="w-full max-w-md">
        {/* Logo area */}
        <div className="text-center mb-8">
          {branding.logoUrl ? (
            <div className="inline-flex items-center justify-center w-20 h-20 rounded-2xl mb-4 p-2 bg-white/10 border border-white/20 backdrop-blur-md shadow-xl overflow-hidden">
              <img
                src={branding.logoUrl}
                alt={branding.nombrePlataforma || "Logo"}
                className="w-full h-full object-contain drop-shadow"
              />
            </div>
          ) : (
            <div className="inline-flex items-center justify-center w-16 h-16 rounded-2xl mb-4 shadow-lg" style={{ backgroundColor: colors.secondary }}>
              <span className="text-3xl">⛏</span>
            </div>
          )}
          <h1 className="text-3xl font-bold text-white tracking-tight">
            {branding.nombrePlataforma || "SafeMining VR"}
          </h1>
          <p className="text-sm mt-1" style={{ color: "rgba(255,255,255,0.7)" }}>
            {isDbEmpty ? "Configuración Inicial del Sistema" : (branding.razonSocialEmisor ? `Plataforma de Entrenamiento Oficial • ${branding.razonSocialEmisor}` : "Plataforma de Entrenamiento de Seguridad Minera")}
          </p>
        </div>

        {/* Card */}
        <div
          className="bg-card rounded-2xl p-8 shadow-2xl"
          style={{ boxShadow: "0 0 40px rgba(249,115,22,0.2), 0 20px 60px rgba(0,0,0,0.3)" }}
        >
          <h2 className="text-xl font-semibold mb-6" style={{ color: colors.textPrimary }}>
            {isDbEmpty ? (setupStep === 1 ? "Solicitar Acceso Admin" : "Crear Administrador") : "Inicia sesión en tu cuenta"}
          </h2>

          {error && (
            <div className="mb-4 p-3 rounded-lg text-sm" style={{ backgroundColor: "#FEE2E2", color: colors.error, border: `1px solid #FCA5A5` }}>
              {error}
            </div>
          )}

          {successMsg && (
            <div className="mb-4 p-3 rounded-lg text-sm" style={{ backgroundColor: "#D1FAE5", color: colors.success, border: `1px solid #6EE7B7` }}>
              {successMsg}
            </div>
          )}

          {!isDbEmpty ? (
            <form onSubmit={handleLoginSubmit} className="space-y-4">
              {/* Email / Username */}
              <div>
                <label className="block text-sm font-medium mb-1" style={{ color: colors.textPrimary }}>Usuario / Correo electrónico</label>
                <input
                  type="text"
                  value={email}
                  onChange={e => setEmail(e.target.value)}
                  className="w-full px-4 py-3 rounded-lg border text-sm outline-none transition-all"
                  style={{ borderColor: colors.border, color: colors.textPrimary }}
                  onFocus={e => { e.currentTarget.style.borderColor = colors.primary; e.currentTarget.style.boxShadow = `0 0 0 2px color-mix(in srgb, ${colors.primary} 19%, transparent)`; }}
                  onBlur={e => { e.currentTarget.style.borderColor = colors.border; e.currentTarget.style.boxShadow = "none"; }}
                />
              </div>

              {/* Password */}
              <div>
                <label className="block text-sm font-medium mb-1" style={{ color: colors.textPrimary }}>Contraseña</label>
                <div className="relative">
                  <input
                    type={showPass ? "text" : "password"}
                    value={password}
                    onChange={e => setPassword(e.target.value)}
                    className="w-full px-4 py-3 pr-12 rounded-lg border text-sm outline-none transition-all"
                    style={{ borderColor: colors.border, color: colors.textPrimary }}
                    onFocus={e => { e.currentTarget.style.borderColor = colors.primary; e.currentTarget.style.boxShadow = `0 0 0 2px color-mix(in srgb, ${colors.primary} 19%, transparent)`; }}
                    onBlur={e => { e.currentTarget.style.borderColor = colors.border; e.currentTarget.style.boxShadow = "none"; }}
                  />
                  <button
                    type="button"
                    onClick={() => setShowPass(!showPass)}
                    className="absolute right-3 top-1/2 -translate-y-1/2"
                    style={{ color: colors.textSecondary }}
                  >
                    {showPass ? <EyeOff size={18} /> : <Eye size={18} />}
                  </button>
                </div>
              </div>

              {/* Sign In button */}
              <button
                type="submit"
                disabled={loading}
                className="w-full py-3 rounded-lg text-white font-semibold text-sm transition-all mt-2"
                style={{ backgroundColor: loading ? "#94A3B8" : colors.primary }}
              >
                {loading ? (
                  <span className="flex items-center justify-center gap-2">
                    <svg className="animate-spin h-4 w-4 text-white" viewBox="0 0 24 24" fill="none">
                      <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
                      <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4z" />
                    </svg>
                    Iniciando sesión...
                  </span>
                ) : "Iniciar Sesión"}
              </button>

              <div className="text-center mt-4 pt-2 flex flex-col gap-2.5">
                <button
                  type="button"
                  onClick={() => navigate("/recuperar-password")}
                  className="text-sm font-medium hover:underline"
                  style={{ color: colors.primary }}
                >
                  ¿Olvidaste tu contraseña?
                </button>
                <div className="pt-2 border-t" style={{ borderColor: colors.border }}>
                  <Link
                    to="/verificar-certificado"
                    className="inline-flex items-center justify-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-blue-600 transition-colors"
                  >
                    <ShieldCheck size={14} className="text-blue-600" />
                    Validador Oficial de Certificados y Firmas
                  </Link>
                </div>
              </div>
            </form>
          ) : (
            <form onSubmit={setupStep === 1 ? handleRequestCode : handleRegisterAdmin} className="space-y-4">
              {setupStep === 1 ? (
                <>
                  <p className="text-sm mb-4" style={{ color: colors.textSecondary }}>
                    El sistema no tiene usuarios. Ingrese su correo institucional para recibir el código maestro.
                  </p>
                  <div>
                    <label className="block text-sm font-medium mb-1" style={{ color: colors.textPrimary }}>Correo Electrónico</label>
                    <div className="relative">
                      <Mail className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" size={18} />
                      <input
                        type="email"
                        value={email}
                        onChange={e => setEmail(e.target.value)}
                        className="w-full pl-10 pr-4 py-3 rounded-lg border text-sm outline-none transition-all"
                        style={{ borderColor: colors.border, color: colors.textPrimary }}
                        onFocus={e => { e.currentTarget.style.borderColor = colors.primary; e.currentTarget.style.boxShadow = `0 0 0 2px color-mix(in srgb, ${colors.primary} 19%, transparent)`; }}
                        onBlur={e => { e.currentTarget.style.borderColor = colors.border; e.currentTarget.style.boxShadow = "none"; }}
                      />
                    </div>
                  </div>
                  <button
                    type="submit"
                    disabled={loading}
                    className="w-full py-3 rounded-lg text-white font-semibold text-sm transition-all mt-2"
                    style={{ backgroundColor: loading ? "#94A3B8" : colors.secondary }}
                  >
                    {loading ? "Procesando..." : "SOLICITAR CÓDIGO"}
                  </button>
                </>
              ) : (
                <>
                  <div>
                    <label className="block text-sm font-medium mb-1" style={{ color: colors.textPrimary }}>Usuario Admin</label>
                    <input
                      type="text"
                      value={setupAdminUser}
                      onChange={e => setSetupAdminUser(e.target.value)}
                      className="w-full px-4 py-3 rounded-lg border text-sm outline-none transition-all"
                      style={{ borderColor: colors.border, color: colors.textPrimary }}
                      onFocus={e => { e.currentTarget.style.borderColor = colors.primary; e.currentTarget.style.boxShadow = `0 0 0 2px color-mix(in srgb, ${colors.primary} 19%, transparent)`; }}
                      onBlur={e => { e.currentTarget.style.borderColor = colors.border; e.currentTarget.style.boxShadow = "none"; }}
                    />
                  </div>
                  <div>
                    <label className="block text-sm font-medium mb-1" style={{ color: colors.textPrimary }}>Contraseña</label>
                    <input
                      type="password"
                      value={password}
                      onChange={e => setPassword(e.target.value)}
                      className="w-full px-4 py-3 rounded-lg border text-sm outline-none transition-all"
                      style={{ borderColor: colors.border, color: colors.textPrimary }}
                      onFocus={e => { e.currentTarget.style.borderColor = colors.primary; e.currentTarget.style.boxShadow = `0 0 0 2px color-mix(in srgb, ${colors.primary} 19%, transparent)`; }}
                      onBlur={e => { e.currentTarget.style.borderColor = colors.border; e.currentTarget.style.boxShadow = "none"; }}
                    />
                    <PasswordRequirements password={password} />
                  </div>
                  <div>
                    <label className="block text-sm font-medium mb-1" style={{ color: colors.textPrimary }}>Código de 6 dígitos</label>
                    <div className="relative">
                      <KeyRound className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" size={18} />
                      <input
                        type="text"
                        value={setupCode}
                        onChange={e => setSetupCode(e.target.value)}
                        className="w-full pl-10 pr-4 py-3 rounded-lg border text-sm outline-none transition-all tracking-[0.2em] font-bold text-center"
                        style={{ borderColor: colors.border, color: colors.textPrimary }}
                        onFocus={e => { e.currentTarget.style.borderColor = colors.primary; e.currentTarget.style.boxShadow = `0 0 0 2px color-mix(in srgb, ${colors.primary} 19%, transparent)`; }}
                        onBlur={e => { e.currentTarget.style.borderColor = colors.border; e.currentTarget.style.boxShadow = "none"; }}
                      />
                    </div>
                  </div>
                  <button
                    type="submit"
                    disabled={loading}
                    className="w-full py-3 rounded-lg text-white font-semibold text-sm transition-all mt-2"
                    style={{ backgroundColor: loading ? "#94A3B8" : colors.primary }}
                  >
                    {loading ? "Procesando..." : "REGISTRAR Y ACCEDER"}
                  </button>
                </>
              )}
            </form>
          )}
        </div>

        <p className="text-center text-xs mt-6" style={{ color: "rgba(255,255,255,0.5)" }}>
          © {new Date().getFullYear()} {branding.razonSocialEmisor || branding.nombrePlataforma || "SafeMining VR"}. Todos los derechos reservados.
        </p>
      </div>
    </div>
  );
}