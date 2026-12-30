import { useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../contexts/AuthContext";
import { Shield, Building2, Users, GraduationCap } from "lucide-react";

const ROLE_INFO: Record<string, { title: string; desc: string; icon: any; path: string }> = {
  ROLE_ADMIN: {
    title: "Administrador del Sistema",
    desc: "Gestiona empresas, usuarios y el catálogo global",
    icon: Shield,
    path: "/",
  },
  ROLE_COMPANY: {
    title: "Administrador de Empresa",
    desc: "Gestiona los roles y programas de tu empresa",
    icon: Building2,
    path: "/",
  },
  ROLE_COORDINATOR: {
    title: "Coordinador",
    desc: "Asigna entrenamientos y supervisa exámenes",
    icon: Users,
    path: "/",
  },
  ROLE_USER: {
    title: "Empleado / Pasante",
    desc: "Accede a tus entrenamientos y certificados",
    icon: GraduationCap,
    path: "/",
  }
};

const DEFAULT_ROLE_INFO = {
  title: "Usuario",
  desc: "Accede a tus herramientas de usuario",
  icon: GraduationCap,
  path: "/",
};

const colors = {
  primary: "var(--accent)", // In this page, primary was orange (#F97316) which is accent
  secondary: "var(--primary)", // In this page, secondary was dark blue (#1A365D) which is primary
  textPrimary: "var(--foreground)",
  textSecondary: "var(--muted-foreground)",
};

export default function RoleSelectionPage() {
  const { roles, currentRole, username, selectRole, logout } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    // Si ya tiene un rol seleccionado, se redirige al dashboard
    if (currentRole) {
      navigate("/");
    }
  }, [currentRole, navigate]);

  const handleSelect = (role: string) => {
    selectRole(role);
    navigate("/");
  };

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  return (
    <div
      className="min-h-screen flex items-center justify-center p-4"
      style={{
        background: "linear-gradient(135deg, #1A365D 0%, #334155 100%)",
      }}
    >
      <div className="w-full max-w-2xl">
        <div className="text-center mb-10">
          <div
            className="inline-flex items-center justify-center w-16 h-16 rounded-2xl mb-4"
            style={{ backgroundColor: colors.secondary }}
          >
            <span className="text-3xl">⛏</span>
          </div>
          <h1 className="text-3xl font-bold text-white">Selecciona tu Rol</h1>
          <p className="text-sm mt-2" style={{ color: "rgba(255,255,255,0.7)" }}>
            Bienvenido de nuevo, {username}. Por favor, selecciona un rol para continuar.
          </p>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {roles.map((role) => {
            const info = ROLE_INFO[role] || DEFAULT_ROLE_INFO;
            const Icon = info.icon;
            return (
              <button
                key={role}
                onClick={() => handleSelect(role)}
                className="bg-card rounded-xl p-6 text-left transition-all hover:-translate-y-1 hover:shadow-xl group"
                style={{
                  boxShadow: "0 10px 30px rgba(0,0,0,0.1)",
                  border: `2px solid transparent`,
                }}
                onMouseEnter={(e) => {
                  e.currentTarget.style.borderColor = colors.primary;
                }}
                onMouseLeave={(e) => {
                  e.currentTarget.style.borderColor = "transparent";
                }}
              >
                <div className="flex items-start gap-4">
                  <div
                    className="p-3 rounded-lg flex-shrink-0 transition-colors"
                    style={{
                      backgroundColor: `color-mix(in srgb, ${colors.primary} 8%, transparent)`,
                      color: colors.primary,
                    }}
                  >
                    <Icon size={24} />
                  </div>
                  <div>
                    <h3 className="font-semibold text-lg mb-1" style={{ color: colors.textPrimary }}>
                      {info.title}
                    </h3>
                    <p className="text-sm" style={{ color: colors.textSecondary }}>
                      {info.desc}
                    </p>
                  </div>
                </div>
              </button>
            );
          })}
        </div>

        <div className="text-center mt-8">
          <button
            onClick={handleLogout}
            className="text-sm text-white/60 hover:text-white transition-colors"
          >
            Cerrar sesión
          </button>
        </div>
      </div>
    </div>
  );
}
