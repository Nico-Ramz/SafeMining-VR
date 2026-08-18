import { useNavigate, useLocation } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";
import * as LucideIcons from "lucide-react";

const roleLabels: Record<string, string> = {
  ROLE_ADMIN: "Administrador del Sistema",
  ROLE_COMPANY: "Admin Empresa",
  ROLE_COORDINATOR: "Coordinador",
  ROLE_USER: "Empleado",
};

export function Sidebar() {
  const { user, currentRole, logout, clearRole, allowedPaths } = useAuth();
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

  // Determina el path activo (el más largo que coincida con la ruta actual)
  const activePath = allowedPaths
    ? allowedPaths
        .map(p => p.url)
        .filter(url => location.pathname === url || location.pathname.startsWith(url + '/'))
        .sort((a, b) => b.length - a.length)[0]
    : null;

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
          <div className="w-8 h-8 rounded-lg flex items-center justify-center" style={{ backgroundColor: "var(--sidebar-primary)" }}>
            <span className="font-bold text-sm" style={{ color: "var(--sidebar-primary-foreground)" }}>⛏</span>
          </div>
          <div>
            <div className="font-bold text-sm leading-tight">SafeMining VR</div>
            <div className="text-xs opacity-60 leading-tight">Plataforma VR</div>
          </div>
        </div>
      </div>

      {/* Nav items */}
      <nav className="flex-1 px-3 py-4 overflow-y-auto">
        <div className="space-y-1">
          {allowedPaths && allowedPaths.map(item => (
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
          ))}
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
