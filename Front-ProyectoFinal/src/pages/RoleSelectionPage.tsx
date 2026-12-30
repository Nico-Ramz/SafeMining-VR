import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../contexts/AuthContext";
import { useBranding } from "../contexts/BrandingContext";
import { Shield, Building2, Users, GraduationCap } from "lucide-react";
import { apiService } from "../services/ApiService";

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
  const { branding } = useBranding();
  const navigate = useNavigate();
  const [roleDetails, setRoleDetails] = useState<Record<string, {name: string, descripcion: string}>>({});
  const [loading, setLoading] = useState(true);
  const [fetchError, setFetchError] = useState<string | null>(null);

  useEffect(() => {
    // Si ya tiene un rol seleccionado, se redirige al dashboard
    if (currentRole) {
      navigate("/");
    }
  }, [currentRole, navigate]);

  useEffect(() => {
    const fetchRoleDetails = async () => {
      try {
        const data = await apiService.get<any>('/auth/my-roles');
        const detailsMap: Record<string, {name: string, descripcion: string}> = {};
        
        // Handle both direct array and nested data object
        const rolesArray = Array.isArray(data) ? data : (data.data || []);
        
        rolesArray.forEach((r: any) => {
          if (r && r.name) {
            detailsMap[r.name] = r;
          }
        });
        setRoleDetails(detailsMap);
      } catch (error: any) {
        console.error("Error fetching role details", error);
        setFetchError(error.message || String(error));
      } finally {
        setLoading(false);
      }
    };
    
    fetchRoleDetails();
  }, []);

  const handleSelect = (role: string) => {
    selectRole(role);
    navigate("/");
  };

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  const formatFallbackTitle = (r: string) => {
    const without = r.replace('ROLE_', '');
    return without.charAt(0).toUpperCase() + without.slice(1).toLowerCase();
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
          {branding.logoUrl ? (
            <div className="inline-flex items-center justify-center w-20 h-20 rounded-2xl mb-4 p-2 bg-white/10 border border-white/20 backdrop-blur-md shadow-xl overflow-hidden">
              <img
                src={branding.logoUrl}
                alt={branding.nombrePlataforma || "Logo"}
                className="w-full h-full object-contain drop-shadow"
              />
            </div>
          ) : (
            <div
              className="inline-flex items-center justify-center w-16 h-16 rounded-2xl mb-4 shadow-lg"
              style={{ backgroundColor: colors.secondary }}
            >
              <span className="text-3xl">⛏</span>
            </div>
          )}
          <h1 className="text-3xl font-bold text-white tracking-tight">
            {branding.nombrePlataforma ? `${branding.nombrePlataforma} • Roles` : "Selecciona tu Rol"}
          </h1>
          <p className="text-sm mt-2" style={{ color: "rgba(255,255,255,0.7)" }}>
            Bienvenido de nuevo, {username}. Por favor, selecciona un rol para continuar.
          </p>
          {fetchError && (
             <p className="text-sm mt-2 text-red-400 bg-red-900/50 p-2 rounded">
               Debug Error: {fetchError}
             </p>
          )}
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {loading ? (
            <div className="col-span-full text-center text-white/70 py-8">
              Cargando tus roles...
            </div>
          ) : (
            roles.map((role) => {
              const info = ROLE_INFO[role] || DEFAULT_ROLE_INFO;
              const backendInfo = roleDetails[role];
              
              let title = info.title;
              if (backendInfo?.name) {
                title = backendInfo.name.replace('ROLE_', '');
              } else if (title === "Usuario") {
                title = formatFallbackTitle(role);
              }
              
              const desc = backendInfo?.descripcion || info.desc;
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
                        {title}
                      </h3>
                      <p className="text-sm" style={{ color: colors.textSecondary }}>
                        {desc}
                      </p>
                    </div>
                  </div>
                </button>
              );
            })
          )}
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
