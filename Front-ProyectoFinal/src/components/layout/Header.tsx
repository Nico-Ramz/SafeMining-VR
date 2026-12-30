import { useState, useEffect, useCallback } from "react";
import { useNavigate } from "react-router-dom";
import { Bell, Moon, Sun, CheckCircle2, ChevronRight, Loader2 } from "lucide-react";
import { useAuth } from "../../contexts/AuthContext";
import { useThemeMode } from "../../contexts/ThemeContext";
import { colors, Avatar } from "../shared";
import { NotificacionesService, type NotificacionItem } from "../../services";
import { formatRelativeTime } from "../../shared/utils/timeAgo";

interface HeaderProps {
  title?: string;
}

export function Header({ title }: HeaderProps) {
  const { user, currentRole } = useAuth();
  const navigate = useNavigate();
  const { mode, toggleTheme } = useThemeMode();
  const [showNotif, setShowNotif] = useState(false);
  const [notifications, setNotifications] = useState<NotificacionItem[]>([]);
  const [loading, setLoading] = useState(false);
  const [, setTick] = useState(0);

  const fetchNotifications = useCallback(async () => {
    if (!user) return;
    try {
      setLoading(true);
      const data = await NotificacionesService.getMisNotificaciones();
      setNotifications(data || []);
    } catch (error) {
      console.warn("No se pudieron cargar las notificaciones desde el backend:", error);
    } finally {
      setLoading(false);
    }
  }, [user]);

  // Cargar notificaciones al montar o al cambiar de usuario / rol activo
  useEffect(() => {
    fetchNotifications();
  }, [fetchNotifications, currentRole]);

  // Polling automático cada 45 segundos para detectar nuevos eventos en tiempo real
  useEffect(() => {
    if (!user) return;
    const interval = setInterval(fetchNotifications, 45000);
    return () => clearInterval(interval);
  }, [user, fetchNotifications]);

  // Actualizar los textos de tiempo relativo cada 60 segundos
  useEffect(() => {
    const timer = setInterval(() => setTick(t => t + 1), 60000);
    return () => clearInterval(timer);
  }, []);

  const unread = notifications.filter(n => !n.leida).length;

  const handleNotificationClick = async (item: NotificacionItem) => {
    if (!item.leida) {
      try {
        await NotificacionesService.marcarComoLeida(item.id);
        setNotifications(prev =>
          prev.map(n => (n.id === item.id ? { ...n, leida: true } : n))
        );
      } catch (e) {
        console.warn("Error al marcar como leída:", e);
      }
    }
    setShowNotif(false);
    if (item.link) {
      navigate(item.link);
    }
  };

  const handleMarkAllAsRead = async (e: React.MouseEvent) => {
    e.stopPropagation();
    try {
      await NotificacionesService.marcarTodasComoLeidas();
      setNotifications(prev => prev.map(n => ({ ...n, leida: true })));
    } catch (err) {
      console.warn("Error al marcar todas como leídas:", err);
    }
  };

  if (!user) return null;

  return (
    <header
      className="flex items-center justify-between px-8 border-b"
      style={{ height: 64, backgroundColor: colors.white, borderColor: colors.border, flexShrink: 0 }}
    >
      {/* Left: Título de página */}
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
                <div className="px-4 py-3 border-b flex items-center justify-between bg-card" style={{ borderColor: colors.border }}>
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
                  <div className="flex items-center gap-2">
                    {loading && <Loader2 size={12} className="animate-spin text-gray-400" />}
                    {unread > 0 && (
                      <button
                        onClick={handleMarkAllAsRead}
                        className="text-xs text-blue-600 hover:text-blue-700 dark:text-blue-400 font-medium transition-colors"
                      >
                        Leídas
                      </button>
                    )}
                  </div>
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
                        style={{ backgroundColor: n.leida ? "transparent" : `color-mix(in srgb, ${colors.primary} 6%, transparent)` }}
                      >
                        <div className="mt-1 flex-shrink-0">
                          {!n.leida ? (
                            <div className="w-2 h-2 rounded-full" style={{ backgroundColor: colors.secondary }} />
                          ) : (
                            <CheckCircle2 size={12} className="text-gray-400" />
                          )}
                        </div>
                        <div className="flex-1 min-w-0">
                          <p className={`text-xs leading-relaxed ${!n.leida ? 'font-semibold text-gray-900 dark:text-gray-100' : 'text-gray-600 dark:text-gray-400'}`}>
                            {n.titulo}
                          </p>
                          {n.descripcion && (
                            <p className="text-[11px] text-gray-500 dark:text-gray-400 mt-0.5 line-clamp-2">
                              {n.descripcion}
                            </p>
                          )}
                          <div className="flex items-center justify-between mt-1.5">
                            <span className="text-[10px] text-gray-400 font-medium">
                              {formatRelativeTime(n.fechaNotificacion)}
                            </span>
                            {n.link && (
                              <span className="text-[11px] text-blue-600 dark:text-blue-400 opacity-0 group-hover:opacity-100 flex items-center transition-opacity">
                                Ir <ChevronRight size={12} />
                              </span>
                            )}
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
