import { useNavigate, useLocation } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";
import { useBranding } from "../../contexts/BrandingContext";
import * as LucideIcons from "lucide-react";


const roleLabels: Record<string, string> = {
  ROLE_ADMIN: "Administrador del Sistema",
  ROLE_COMPANY: "Admin Empresa",
  ROLE_COORDINATOR: "Coordinador",
  ROLE_USER: "Empleado",
};

const DEFAULT_PATHS_BY_ROLE: Record<string, { label: string; url: string; iconName: string; orden: number }[]> = {
  ROLE_ADMIN: [
    { label: "Panel Principal", url: "/admin", iconName: "LayoutDashboard", orden: 1 },
    { label: "Empresas", url: "/admin/companies", iconName: "Building2", orden: 2 },
    { label: "Simulaciones", url: "/admin/simulations", iconName: "Play", orden: 3 },
    { label: "Seguridad & Accesos", url: "/seguridad", iconName: "Shield", orden: 4 },
    { label: "Reportes Globales", url: "/admin/reports", iconName: "BarChart2", orden: 6 },
    { label: "Configuración", url: "/admin/config", iconName: "Settings", orden: 7 },
    { label: "Auditoría", url: "/admin/audit", iconName: "FileText", orden: 8 },
    { label: "Gestión de Ayuda", url: "/admin/help", iconName: "HelpCircle", orden: 9 },
    { label: "Mi Perfil", url: "/profile", iconName: "UserCircle", orden: 98 },
  ],
  ROLE_COMPANY: [
    { label: "Panel Empresa", url: "/company", iconName: "LayoutDashboard", orden: 1 },
    { label: "Usuarios", url: "/company/users", iconName: "Users", orden: 2 },
    { label: "Programas", url: "/company/programs", iconName: "Briefcase", orden: 4 },
    { label: "Simulaciones", url: "/company/simulations", iconName: "Play", orden: 5 },
    { label: "Exámenes", url: "/company/exams", iconName: "FileText", orden: 6 },
    { label: "Reportes de Empresa", url: "/company/reports", iconName: "BarChart2", orden: 7 },
    { label: "Auditoría", url: "/company/audit", iconName: "FileText", orden: 8 },
    { label: "Configuración", url: "/company/config", iconName: "Settings", orden: 9 },
    { label: "Centro de Ayuda", url: "/company/help", iconName: "HelpCircle", orden: 10 },
    { label: "Mi Perfil", url: "/profile", iconName: "UserCircle", orden: 98 },
  ],
  ROLE_COORDINATOR: [
    { label: "Panel Coordinador", url: "/coordinator", iconName: "LayoutDashboard", orden: 1 },
    { label: "Mis Programas", url: "/coordinator/programs", iconName: "Briefcase", orden: 2 },
    { label: "Progreso Empleados", url: "/coordinator/employees", iconName: "Users", orden: 3 },
    { label: "Simulaciones", url: "/coordinator/simulations", iconName: "Play", orden: 4 },
    { label: "Exámenes", url: "/coordinator/exams", iconName: "FileText", orden: 5 },
    { label: "Reportes", url: "/coordinator/reports", iconName: "BarChart2", orden: 6 },
    { label: "Centro de Ayuda", url: "/coordinator/help", iconName: "HelpCircle", orden: 7 },
    { label: "Mi Perfil", url: "/profile", iconName: "UserCircle", orden: 98 },
  ],
  ROLE_USER: [
    { label: "Mi Entrenamiento", url: "/employee", iconName: "GraduationCap", orden: 1 },
    { label: "Mis Certificados", url: "/employee/certificates", iconName: "Award", orden: 2 },
    { label: "Centro de Ayuda", url: "/employee/help", iconName: "HelpCircle", orden: 3 },
    { label: "Mi Perfil", url: "/profile", iconName: "UserCircle", orden: 98 },
  ],
};

export function Sidebar() {
  const { user, currentRole, logout, clearRole, allowedPaths, pathsLoading } = useAuth();
  const { branding } = useBranding();
  const navigate = useNavigate();
  const location = useLocation();

  if (!user || !currentRole) return null;

  const formatRole = (roleStr: string | null) => {
    if (!roleStr) return "Usuario";
    if (roleLabels[roleStr]) return roleLabels[roleStr];
    const withoutPrefix = roleStr.replace('ROLE_', '');
    return withoutPrefix.charAt(0).toUpperCase() + withoutPrefix.slice(1).toLowerCase();
  };

  const displayRoleLabel = formatRole(currentRole);

  // Solo usar defaults si los paths ya terminaron de cargar y vinieron vacíos.
  // Mientras pathsLoading es true, NO caer al fallback para evitar el parpadeo.
  const effectivePaths = pathsLoading
    ? [] // no mostrar nada hasta que cargue
    : (allowedPaths && allowedPaths.length > 0)
      ? allowedPaths
      : (currentRole && DEFAULT_PATHS_BY_ROLE[currentRole] ? DEFAULT_PATHS_BY_ROLE[currentRole] : []);

  // Determina el path activo (el más largo que coincida con la ruta actual)
  const activePath = effectivePaths
    .map(p => p.url)
    .filter(url => location.pathname === url || location.pathname.startsWith(url + '/'))
    .sort((a, b) => b.length - a.length)[0] || null;

  const isActive = (path: string) => {
    return path === activePath;
  };

  const renderIcon = (iconName: string) => {
    // @ts-ignore - LucideIcons is a module object
    const IconComponent = LucideIcons[iconName];
    if (IconComponent) {
      return <IconComponent size={18} />;
    }
    return <LucideIcons.Circle size={18} />; // Default fallback
  };

  return (
    <div
      className="flex flex-col h-full"
      style={{ width: 240, backgroundColor: "var(--sidebar)", color: "var(--sidebar-foreground)", flexShrink: 0 }}
    >
      {/* Logo */}
      <div className="px-6 py-5 border-b" style={{ borderColor: "var(--sidebar-border)" }}>
        <div className="flex items-center gap-3">
          {branding.logoUrl ? (
            <div className="w-8 h-8 rounded-lg overflow-hidden bg-white/10 p-0.5 border border-white/20 flex items-center justify-center shrink-0">
              <img
                src={branding.logoUrl}
                alt={branding.nombrePlataforma}
                className="w-full h-full object-contain"
              />
            </div>
          ) : (
            <div className="w-8 h-8 rounded-lg flex items-center justify-center shrink-0" style={{ backgroundColor: "var(--sidebar-primary)" }}>
              <span className="font-bold text-sm" style={{ color: "var(--sidebar-primary-foreground)" }}>⛏</span>
            </div>
          )}
          <div className="min-w-0 flex-1 overflow-hidden">
            <div className="font-bold text-sm leading-tight truncate" title={branding.nombrePlataforma}>
              {branding.nombrePlataforma}
            </div>
            <div className="text-xs opacity-60 leading-tight truncate" title={branding.razonSocialEmisor}>
              {branding.razonSocialEmisor}
            </div>
          </div>
        </div>
      </div>

      {/* Nav items */}
      <nav className="flex-1 px-3 py-4 overflow-y-auto">
        <div className="space-y-1">
          {pathsLoading ? (
            // Skeleton mientras cargan los paths del backend
            Array.from({ length: 6 }).map((_, i) => (
              <div key={i} className="flex items-center gap-3 px-3 py-2.5 rounded-lg">
                <div className="w-[18px] h-[18px] rounded bg-current opacity-10 animate-pulse" />
                <div className="h-3.5 rounded bg-current opacity-10 animate-pulse" style={{ width: `${60 + (i % 3) * 25}px` }} />
              </div>
            ))
          ) : (
            effectivePaths.map(item => (
            <button
              key={item.url}
              onClick={() => navigate(item.url)}
              className="w-full flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium transition-all text-left"
              style={{
                backgroundColor: isActive(item.url) ? "var(--sidebar-accent)" : "transparent",
                color: isActive(item.url) ? "var(--sidebar-accent-foreground)" : "color-mix(in srgb, var(--sidebar-foreground) 70%, transparent)",
                borderLeft: isActive(item.url) ? "3px solid var(--sidebar-primary)" : "3px solid transparent",
              }}
              onMouseEnter={e => {
                if (!isActive(item.url)) (e.currentTarget as HTMLButtonElement).style.backgroundColor = "color-mix(in srgb, var(--sidebar-accent) 50%, transparent)";
              }}
              onMouseLeave={e => {
                if (!isActive(item.url)) (e.currentTarget as HTMLButtonElement).style.backgroundColor = "transparent";
              }}
            >
              {renderIcon(item.iconName)}
              <span>{item.label}</span>
            </button>
          ))
          )}
        </div>
      </nav>

      {/* User info + logout */}
      <div className="px-4 py-4 border-t" style={{ borderColor: "var(--sidebar-border)" }}>
        <div className="flex items-center gap-3 mb-3">
          <div
            className="w-8 h-8 rounded-full flex items-center justify-center text-xs font-bold flex-shrink-0"
            style={{ backgroundColor: "var(--sidebar-primary)", color: "var(--sidebar-primary-foreground)" }}
          >
            {user.name.split(" ").map(n => n[0]).join("").toUpperCase().slice(0, 2)}
          </div>
          <div className="min-w-0">
            <div className="text-sm font-medium truncate">{user.name}</div>
            <div className="text-xs opacity-60 truncate">{displayRoleLabel}</div>
          </div>
        </div>
        <div className="flex flex-col gap-1">
          {user.availableRoles.length > 1 && (
            <button
              onClick={() => { clearRole(); navigate("/role-selection"); }}
              className="w-full text-xs py-1.5 rounded-lg text-left px-2 transition-colors"
              style={{ color: "color-mix(in srgb, var(--sidebar-foreground) 70%, transparent)", backgroundColor: "transparent" }}
              onMouseEnter={e => {
                (e.currentTarget as HTMLButtonElement).style.color = "var(--sidebar-accent-foreground)";
                (e.currentTarget as HTMLButtonElement).style.backgroundColor = "var(--sidebar-accent)";
              }}
              onMouseLeave={e => {
                (e.currentTarget as HTMLButtonElement).style.color = "color-mix(in srgb, var(--sidebar-foreground) 70%, transparent)";
                (e.currentTarget as HTMLButtonElement).style.backgroundColor = "transparent";
              }}
            >
              ⟲ Cambiar rol
            </button>
          )}
          <button
            onClick={() => { logout(); navigate("/login"); }}
            className="w-full text-xs py-1.5 rounded-lg text-left px-2 transition-colors mt-1"
            style={{ color: "color-mix(in srgb, var(--sidebar-foreground) 50%, transparent)" }}
            onMouseEnter={e => (e.currentTarget as HTMLButtonElement).style.color = "var(--sidebar-foreground)"}
            onMouseLeave={e => (e.currentTarget as HTMLButtonElement).style.color = "color-mix(in srgb, var(--sidebar-foreground) 50%, transparent)"}
          >
            → Cerrar sesión
          </button>
        </div>
      </div>
    </div>
  );
}
