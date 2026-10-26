import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { Bell, Moon, Sun, CheckCircle2, ChevronRight } from "lucide-react";
import { useAuth } from "../../contexts/AuthContext";
import { useThemeMode } from "../../contexts/ThemeContext";
import { colors, Avatar } from "../shared";

export interface NotificationItem {
  id: string;
  text: string;
  time: string;
  read: boolean;
  link: string;
}

const NOTIFICATIONS_BY_ROLE: Record<string, NotificationItem[]> = {
  ROLE_ADMIN: [
    { id: "adm-1", text: "Alerta de seguridad: intentos fallidos de acceso registrados", time: "Hace 10 min", read: false, link: "/admin/audit" },
    { id: "adm-2", text: "Nueva empresa cliente dada de alta en el sistema", time: "Hace 1 hora", read: false, link: "/admin/companies" },
    { id: "adm-3", text: "Catálogo de simulaciones VR actualizado con nuevos escenarios", time: "Hace 3 horas", read: true, link: "/admin/simulations" },
    { id: "adm-4", text: "Parámetros globales y servidor SMTP verificados con éxito", time: "Ayer", read: true, link: "/admin/global-config" },
  ],
  ROLE_COMPANY: [
    { id: "cmp-1", text: "El programa 'Seguridad Minera' vence en 5 días para 4 capacitados", time: "Hace 15 min", read: false, link: "/company/programs" },
    { id: "cmp-2", text: "Nuevo empleado registrado: pendiente de asignación formativa", time: "Hace 45 min", read: false, link: "/company/users" },
    { id: "cmp-3", text: "Juan Pérez completó el 100% del programa 'Inducción Minera'", time: "Hace 2 horas", read: true, link: "/company/reports" },
    { id: "cmp-4", text: "Plantilla de certificados de empresa lista para emisión oficial", time: "Ayer", read: true, link: "/company/config" },
  ],
  ROLE_COORDINATOR: [
    { id: "crd-1", text: "Examen final completado: rendiciones listas para revisar", time: "Hace 20 min", read: false, link: "/coordinator/exams" },
    { id: "crd-2", text: "Se asignaron 8 capacitados al programa de 'Emergencias Químicas'", time: "Hace 1 hora", read: false, link: "/coordinator/programs" },
    { id: "crd-3", text: "Resultados y métricas de simulación VR disponibles", time: "Hace 3 horas", read: true, link: "/coordinator/reports" },
    { id: "crd-4", text: "Preguntas del módulo de evaluación validadas", time: "Ayer", read: true, link: "/coordinator/exams" },
  ],
  ROLE_USER: [
    { id: "emp-1", text: "Nuevo programa asignado: 'Prevención de Riesgos 2026'", time: "Hace 30 min", read: false, link: "/" },
    { id: "emp-2", text: "¡Felicitaciones! Tu certificado oficial ya está disponible para descargar", time: "Hace 2 horas", read: false, link: "/employee/certificates" },
    { id: "emp-3", text: "Examen y simulación VR habilitados para rendir", time: "Ayer", read: true, link: "/" },
    { id: "emp-4", text: "Módulo completado satisfactoriamente", time: "Hace 2 días", read: true, link: "/" },
  ],
};

interface HeaderProps {
  title?: string;
}

export function Header({ title }: HeaderProps) {
  const { user, currentRole } = useAuth();
  const navigate = useNavigate();
  const { mode, toggleTheme } = useThemeMode();
  const [showNotif, setShowNotif] = useState(false);

  // Inicializar notificaciones según el rol activo
  const roleKey = currentRole || user?.role || "ROLE_USER";
  const [notifications, setNotifications] = useState<NotificationItem[]>(() => {
    return NOTIFICATIONS_BY_ROLE[roleKey] || NOTIFICATIONS_BY_ROLE["ROLE_USER"];
  });

  useEffect(() => {
    if (roleKey && NOTIFICATIONS_BY_ROLE[roleKey]) {
      setNotifications(NOTIFICATIONS_BY_ROLE[roleKey]);
    }
  }, [roleKey]);

  const unread = notifications.filter(n => !n.read).length;

  const handleNotificationClick = (item: NotificationItem) => {
    setNotifications(prev =>
      prev.map(n => (n.id === item.id ? { ...n, read: true } : n))
    );
    setShowNotif(false);
    if (item.link) {
      navigate(item.link);
    }
  };

  const handleMarkAllAsRead = (e: React.MouseEvent) => {
    e.stopPropagation();
    setNotifications(prev => prev.map(n => ({ ...n, read: true })));
  };

  if (!user) return null;

  return (
    <header
      className="flex items-center justify-between px-8 border-b"
      style={{ height: 64, backgroundColor: colors.white, borderColor: colors.border, flexShrink: 0 }}
    >
      {/* Left: Título de página (buscador eliminado) */}
      <div className="flex items-center gap-4">
        {title && <h2 className="font-semibold text-base" style={{ color: colors.textPrimary }}>{title}</h2>}
      </div>

      {/* Right: Acciones y Usuario */}
      <div className="flex items-center gap-4">
        {/* Theme Toggle */}
        <button
          onClick={toggleTheme}
          className="p-2 rounded-lg hover:bg-gray-100 transition-colors dark:hover:bg-gray-800"
          aria-label="Toggle dark mode"
        >
          {mode === "dark" ? (
            <Sun size={20} style={{ color: colors.textSecondary }} />
          ) : (
            <Moon size={20} style={{ color: colors.textSecondary }} />
          )}
        </button>

        {/* Campanita de Notificaciones */}
        <div className="relative">
          <button
            onClick={() => setShowNotif(!showNotif)}
            className="relative p-2 rounded-lg hover:bg-muted transition-colors"
            aria-label="Abrir notificaciones"
          >
            <Bell size={20} style={{ color: colors.textSecondary }} />
            {unread > 0 && (
              <span
                className="absolute -top-0.5 -right-0.5 w-4 h-4 rounded-full flex items-center justify-center text-white font-bold"
                style={{ backgroundColor: colors.secondary, fontSize: 9 }}
              >
                {unread}
              </span>
            )}
          </button>

          {showNotif && (
            <>
              <div className="fixed inset-0 z-40" onClick={() => setShowNotif(false)} />
              <div
                className="absolute right-0 top-12 z-50 w-88 bg-card rounded-xl shadow-2xl border overflow-hidden animate-in fade-in zoom-in-95 duration-150"
                style={{ borderColor: colors.border, width: 340 }}
              >
                <div className="px-4 py-3 border-b flex items-center justify-between" style={{ borderColor: colors.border }}>
                  <div className="flex items-center gap-2">
                    <span className="font-semibold text-sm" style={{ color: colors.textPrimary }}>Notificaciones</span>
                    {unread > 0 && (
                      <span
                        className="text-[10px] font-bold px-1.5 py-0.5 rounded-full text-white"
                        style={{ backgroundColor: colors.secondary }}
                      >
                        {unread} nuevas
                      </span>
                    )}
                  </div>
                  {unread > 0 && (
                    <button
                      onClick={handleMarkAllAsRead}
                      className="text-xs text-blue-600 hover:text-blue-700 dark:text-blue-400 font-medium transition-colors"
                    >
                      Leídas
                    </button>
                  )}
                </div>

                <div className="divide-y max-h-80 overflow-y-auto" style={{ borderColor: colors.border }}>
                  {notifications.length === 0 ? (
                    <div className="p-6 text-center text-xs text-gray-500">
                      No tienes notificaciones por el momento
                    </div>
                  ) : (
                    notifications.map(n => (
                      <div
                        key={n.id}
                        onClick={() => handleNotificationClick(n)}
                        className="px-4 py-3 hover:bg-muted/70 transition-colors cursor-pointer group flex items-start gap-3"
                        style={{ backgroundColor: n.read ? "transparent" : `color-mix(in srgb, ${colors.primary} 6%, transparent)` }}
                      >
                        <div className="mt-1 flex-shrink-0">
                          {!n.read ? (
                            <div className="w-2 h-2 rounded-full" style={{ backgroundColor: colors.secondary }} />
                          ) : (
                            <CheckCircle2 size={12} className="text-gray-400" />
                          )}
                        </div>
                        <div className="flex-1 min-w-0">
                          <p className={`text-xs leading-relaxed ${!n.read ? 'font-medium text-gray-900 dark:text-gray-100' : 'text-gray-600 dark:text-gray-400'}`}>
                            {n.text}
                          </p>
                          <div className="flex items-center justify-between mt-1">
                            <span className="text-[11px] text-gray-400">{n.time}</span>
                            <span className="text-[11px] text-blue-600 dark:text-blue-400 opacity-0 group-hover:opacity-100 flex items-center transition-opacity">
                              Ir <ChevronRight size={12} />
                            </span>
                          </div>
                        </div>
                      </div>
                    ))
                  )}
                </div>

                <div className="px-4 py-2 text-center border-t bg-gray-50/50 dark:bg-gray-800/20" style={{ borderColor: colors.border }}>
                  <span className="text-[11px] text-gray-500">
                    Haz clic en una notificación para ir al apartado correspondiente
                  </span>
                </div>
              </div>
            </>
          )}
        </div>

        {/* User Profile */}
        <div className="flex items-center gap-2">
          <Avatar name={user.name} size={32} />
          <div className="hidden md:block">
            <div className="text-sm font-medium leading-tight" style={{ color: colors.textPrimary }}>{user.name}</div>
            {user.company && <div className="text-xs leading-tight" style={{ color: colors.textSecondary }}>{user.company}</div>}
          </div>
        </div>
      </div>
    </header>
  );
}
