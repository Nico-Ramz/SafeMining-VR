import React, { useState } from "react";
import { useNavigate } from "react-router-dom";
import { ArrowLeft, Eye, EyeOff } from "lucide-react";
import { colors } from "../components/shared";
import { LoginService } from "../services/index";

export default function ForgotPasswordPage() {
  const navigate = useNavigate();
  const [step, setStep] = useState<1 | 2>(1);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  
  // Step 1
  const [email, setEmail] = useState("");
  
  // Step 2
  const [code, setCode] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showPass1, setShowPass1] = useState(false);
  const [showPass2, setShowPass2] = useState(false);
  const [success, setSuccess] = useState(false);

  const handleRequestCode = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!email) return setError("Ingrese su correo electrónico");
    
    setLoading(true); setError(null);
    try {
      await LoginService.requestPasswordReset(email);
      setStep(2);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al solicitar recuperación.');
    } finally {
      setLoading(false);
    }
  };

  const handleResetPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    if (newPassword !== confirmPassword) {
      return setError("Las contraseñas no coinciden.");
    }

    setLoading(true); setError(null);
    try {
      await LoginService.resetPassword({
        email: email,
        code: code,
        newPassword: newPassword
      });
      setSuccess(true);
      setTimeout(() => navigate('/login'), 3000);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Código inválido o error de sistema.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div
      className="min-h-screen flex items-center justify-center p-4"
      style={{ background: "linear-gradient(135deg, #1A365D 0%, #334155 100%)" }}
    >
      <div className="w-full max-w-md">
        <div className="bg-card rounded-2xl p-8 shadow-2xl">
          <button
            onClick={() => navigate("/login")}
            className="flex items-center gap-2 text-sm font-medium mb-6 hover:opacity-70 transition-opacity"
            style={{ color: colors.textSecondary }}
          >
            <ArrowLeft size={16} /> Volver al inicio de sesión
          </button>

          {success ? (
            <div className="text-center py-6">
              <div className="w-16 h-16 rounded-full flex items-center justify-center mx-auto mb-4" style={{ backgroundColor: "#D1FAE5", color: colors.success }}>
                <span className="text-2xl">✓</span>
              </div>
              <h3 className="font-semibold text-lg" style={{ color: colors.textPrimary }}>Contraseña actualizada</h3>
              <p className="text-sm mt-2" style={{ color: colors.textSecondary }}>Tu contraseña ha sido restablecida exitosamente. Redirigiendo al inicio de sesión...</p>
            </div>
          ) : step === 1 ? (
            <>
              <h2 className="text-xl font-semibold mb-2" style={{ color: colors.textPrimary }}>Restablecer Contraseña</h2>
              <p className="text-sm mb-6" style={{ color: colors.textSecondary }}>
                Ingresa tu correo electrónico y te enviaremos un código para restablecer tu contraseña.
              </p>

              <form onSubmit={handleRequestCode} className="space-y-4">
                {error && (
                  <div className="p-3 rounded-lg text-sm mb-4" style={{ backgroundColor: "#FEE2E2", color: colors.error, border: `1px solid #FCA5A5` }}>
                    {error}
                  </div>
                )}
                <div>
                  <label className="block text-sm font-medium mb-1" style={{ color: colors.textPrimary }}>Correo electrónico</label>
                  <input
                    type="email"
                    value={email}
                    onChange={e => setEmail(e.target.value)}
                    placeholder="tu@empresa.com"
                    required
                    className="w-full px-4 py-3 rounded-lg border text-sm outline-none transition-all"
                    style={{ borderColor: colors.border, color: colors.textPrimary }}
                    onFocus={e => { e.currentTarget.style.borderColor = colors.primary; e.currentTarget.style.boxShadow = `0 0 0 2px color-mix(in srgb, ${colors.primary} 19%, transparent)`; }}
                    onBlur={e => { e.currentTarget.style.borderColor = colors.border; e.currentTarget.style.boxShadow = "none"; }}
                  />
                </div>
                <button
                  type="submit"
                  disabled={loading || !email}
                  className="w-full py-3 rounded-lg text-white font-semibold text-sm transition-all"
                  style={{ backgroundColor: loading || !email ? "#94A3B8" : colors.primary }}
                >
                  {loading ? "Enviando..." : "Enviar código"}
                </button>
              </form>
            </>
          ) : (
            <>
              <h2 className="text-xl font-semibold mb-2" style={{ color: colors.textPrimary }}>Ingresa tu nueva contraseña</h2>
              <p className="text-sm mb-6" style={{ color: colors.textSecondary }}>
                Se ha enviado un código a <strong>{email}</strong>. Ingrésalo junto con tu nueva contraseña.
              </p>

              <form onSubmit={handleResetPassword} className="space-y-4">
                {error && (
                  <div className="p-3 rounded-lg text-sm mb-4" style={{ backgroundColor: "#FEE2E2", color: colors.error, border: `1px solid #FCA5A5` }}>
                    {error}
                  </div>
                )}

                <div>
                  <label className="block text-sm font-medium mb-1" style={{ color: colors.textPrimary }}>Código de 6 dígitos</label>
                  <input
                    type="text"
                    value={code}
                    onChange={e => setCode(e.target.value)}
                    placeholder="123456"
                    required
                    className="w-full px-4 py-3 rounded-lg border text-sm outline-none transition-all text-center tracking-[0.5em] font-bold"
                    style={{ borderColor: colors.border, color: colors.textPrimary }}
                    onFocus={e => { e.currentTarget.style.borderColor = colors.primary; e.currentTarget.style.boxShadow = `0 0 0 2px color-mix(in srgb, ${colors.primary} 19%, transparent)`; }}
                    onBlur={e => { e.currentTarget.style.borderColor = colors.border; e.currentTarget.style.boxShadow = "none"; }}
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium mb-1" style={{ color: colors.textPrimary }}>Nueva Contraseña</label>
                  <div className="relative">
                    <input
                      type={showPass1 ? "text" : "password"}
                      value={newPassword}
                      onChange={e => setNewPassword(e.target.value)}
                      required
                      className="w-full px-4 py-3 pr-12 rounded-lg border text-sm outline-none transition-all"
                      style={{ borderColor: colors.border, color: colors.textPrimary }}
                      onFocus={e => { e.currentTarget.style.borderColor = colors.primary; e.currentTarget.style.boxShadow = `0 0 0 2px color-mix(in srgb, ${colors.primary} 19%, transparent)`; }}
                      onBlur={e => { e.currentTarget.style.borderColor = colors.border; e.currentTarget.style.boxShadow = "none"; }}
                    />
                    <button
                      type="button"
                      onClick={() => setShowPass1(!showPass1)}
                      className="absolute right-3 top-1/2 -translate-y-1/2"
                      style={{ color: colors.textSecondary }}
                    >
                      {showPass1 ? <EyeOff size={18} /> : <Eye size={18} />}
                    </button>
                  </div>
                  <ul className="text-xs mt-2 space-y-1" style={{ color: colors.textSecondary }}>
                    <li className={newPassword.length >= 8 ? "text-green-600" : ""}>• Mínimo 8 caracteres</li>
                    <li className={/[A-Z]/.test(newPassword) ? "text-green-600" : ""}>• Al menos una mayúscula</li>
                    <li className={/[a-z]/.test(newPassword) ? "text-green-600" : ""}>• Al menos una minúscula</li>
                    <li className={/\d/.test(newPassword) ? "text-green-600" : ""}>• Al menos un número</li>
                    <li className={/[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]/.test(newPassword) ? "text-green-600" : ""}>• Al menos un carácter especial</li>
                  </ul>
                </div>

                <div>
                  <label className="block text-sm font-medium mb-1" style={{ color: colors.textPrimary }}>Confirmar Contraseña</label>
                  <div className="relative">
                    <input
                      type={showPass2 ? "text" : "password"}
                      value={confirmPassword}
                      onChange={e => setConfirmPassword(e.target.value)}
                      required
                      className="w-full px-4 py-3 pr-12 rounded-lg border text-sm outline-none transition-all"
                      style={{ borderColor: colors.border, color: colors.textPrimary }}
                      onFocus={e => { e.currentTarget.style.borderColor = colors.primary; e.currentTarget.style.boxShadow = `0 0 0 2px color-mix(in srgb, ${colors.primary} 19%, transparent)`; }}
                      onBlur={e => { e.currentTarget.style.borderColor = colors.border; e.currentTarget.style.boxShadow = "none"; }}
                    />
                    <button
                      type="button"
                      onClick={() => setShowPass2(!showPass2)}
                      className="absolute right-3 top-1/2 -translate-y-1/2"
                      style={{ color: colors.textSecondary }}
                    >
                      {showPass2 ? <EyeOff size={18} /> : <Eye size={18} />}
                    </button>
                  </div>
                </div>

                <button
                  type="submit"
                  disabled={loading || !code || !newPassword || !confirmPassword}
                  className="w-full py-3 rounded-lg text-white font-semibold text-sm transition-all mt-4"
                  style={{ backgroundColor: (loading || !code || !newPassword || !confirmPassword) ? "#94A3B8" : colors.primary }}
                >
                  {loading ? "Actualizando..." : "Restablecer Contraseña"}
                </button>
              </form>
            </>
          )}
        </div>
      </div>
    </div>
  );
}