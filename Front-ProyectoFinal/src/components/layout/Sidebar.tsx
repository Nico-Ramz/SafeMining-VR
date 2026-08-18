import { ReactNode } from "react";
import { useNavigate, useLocation } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";
import {
  LayoutDashboard, Building2, Users, Play, Shield, BarChart2, Settings,
  Briefcase, ClipboardList, UserCircle, GraduationCap, Award, HelpCircle, FileSearch
} from "lucide-react";

interface NavItem {
  label: string;
  icon: ReactNode;
  path: string;
}

const navByRole: Record<string, NavItem[]> = {
  ROLE_ADMIN: [
    { label: "Panel", icon: <LayoutDashboard size={18} />, path: "/admin" },
    { label: "Empresas", icon: <Building2 size={18} />, path: "/admin/companies" },
    { label: "Administradores", icon: <Users size={18} />, path: "/admin/users" },
    { label: "Simulaciones", icon: <Play size={18} />, path: "/admin/simulations" },
    { label: "Roles", icon: <Shield size={18} />, path: "/admin/roles" },
    { label: "Reportes", icon: <BarChart2 size={18} />, path: "/admin/reports" },
    { label: "Configuración", icon: <Settings size={18} />, path: "/admin/config" },
    { label: "Mi Perfil", icon: <UserCircle size={18} />, path: "/admin/profile" },
    { label: "Auditoría", icon: <FileSearch size={18} />, path: "/admin/audit" },
    { label: "Ayuda y Soporte", icon: <HelpCircle size={18} />, path: "/admin/help" },
    { label: "Endpoints", icon: <Settings size={18} />, path: "/admin/security/endpoints" },
    { label: "Permisos", icon: <Shield size={18} />, path: "/admin/security/permissions" },
  ],
  ROLE_COMPANY: [
    { label: "Panel", icon: <LayoutDashboard size={18} />, path: "/company" },
    { label: "Usuarios", icon: <Users size={18} />, path: "/company/users" },
    { label: "Roles", icon: <Shield size={18} />, path: "/company/roles" },
    { label: "Programas", icon: <Briefcase size={18} />, path: "/company/programs" },
    { label: "Simulaciones", icon: <Play size={18} />, path: "/company/simulations" },
    { label: "Exámenes", icon: <ClipboardList size={18} />, path: "/company/exams" },
    { label: "Reportes", icon: <BarChart2 size={18} />, path: "/company/reports" },
    { label: "Auditoría", icon: <FileSearch size={18} />, path: "/company/audit" },
    { label: "Mi Perfil", icon: <UserCircle size={18} />, path: "/company/profile" },
    { label: "Ayuda", icon: <HelpCircle size={18} />, path: "/company/help" },
  ],
  ROLE_COORDINATOR: [
    { label: "Panel", icon: <LayoutDashboard size={18} />, path: "/coordinator" },
    { label: "Mis Programas", icon: <Briefcase size={18} />, path: "/coordinator/programs" },
    { label: "Simulaciones", icon: <Play size={18} />, path: "/coordinator/simulations" },
    { label: "Empleados", icon: <Users size={18} />, path: "/coordinator/employees" },
    { label: "Exámenes", icon: <ClipboardList size={18} />, path: "/coordinator/exams" },
    { label: "Reportes", icon: <BarChart2 size={18} />, path: "/coordinator/reports" },
    { label: "Mi Perfil", icon: <UserCircle size={18} />, path: "/coordinator/profile" },
    { label: "Ayuda", icon: <HelpCircle size={18} />, path: "/coordinator/help" },
  ],
  ROLE_USER: [
    { label: "Mi Entrenamiento", icon: <GraduationCap size={18} />, path: "/employee" },
    { label: "Mis Certificados", icon: <Award size={18} />, path: "/employee/certificates" },
    { label: "Mi Perfil", icon: <UserCircle size={18} />, path: "/employee/profile" },
    { label: "Ayuda", icon: <HelpCircle size={18} />, path: "/employee/help" },
  ],
};

const roleLabels: Record<string, string> = {
  ROLE_ADMIN: "Administrador del Sistema",
  ROLE_COMPANY: "Admin Empresa",
  ROLE_COORDINATOR: "Coordinador",
  ROLE_USER: "Empleado",
};

export function Sidebar() {
  const { user, currentRole, logout, clearRole } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  if (!user || !currentRole) return null;

  const items = navByRole[currentRole] || navByRole.ROLE_USER;
  const displayRoleLabel = roleLabels[currentRole] || "Usuario";

  const isActive = (path: string) => {
    if (path === `/admin` || path === `/company` || path === `/coordinator` || path === `/employee`) {
      return location.pathname === path;
    }
    return location.pathname.startsWith(path);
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
          {items.map(item => (
            <button
              key={item.path}
              onClick={() => navigate(item.path)}
              className="w-full flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium transition-all text-left"
              style={{
                backgroundColor: isActive(item.path) ? "var(--sidebar-accent)" : "transparent",
                color: isActive(item.path) ? "var(--sidebar-accent-foreground)" : "color-mix(in srgb, var(--sidebar-foreground) 70%, transparent)",
                borderLeft: isActive(item.path) ? "3px solid var(--sidebar-primary)" : "3px solid transparent",
              }}
              onMouseEnter={e => {
                if (!isActive(item.path)) (e.currentTarget as HTMLButtonElement).style.backgroundColor = "color-mix(in srgb, var(--sidebar-accent) 50%, transparent)";
              }}
              onMouseLeave={e => {
                if (!isActive(item.path)) (e.currentTarget as HTMLButtonElement).style.backgroundColor = "transparent";
              }}
            >
              {item.icon}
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
