import { useState } from "react";
import { Bell, Search, Moon, Sun, RefreshCw } from "lucide-react";
import { useAuth } from "./contexts/AuthContext";
import { useThemeMode } from "./contexts/ThemeContext";
import { colors, Avatar } from "./components/shared";

interface HeaderProps {
  title?: string;
}

export default function Header({ title }: HeaderProps) {
  const { username, roles } = useAuth();
  const { mode, toggleTheme } = useThemeMode();
  const [showNotif, setShowNotif] = useState(false);
  const unread = 0; // Mock

  if (!username) return null;

  return (
    <header
      className="flex items-center justify-between px-8 border-b"
      style={{ height: 64, backgroundColor: colors.white, borderColor: colors.border, flexShrink: 0 }}
    >
      {/* Left */}
      <div className="flex items-center gap-4">
        {title && <h2 className="font-semibold text-base" style={{ color: colors.textPrimary }}>{title}</h2>}
        <div className="relative hidden md:flex items-center">
          <Search size={14} className="absolute left-3" style={{ color: colors.textSecondary }} />
          <input
            placeholder="Buscar..."
            className="pl-9 pr-4 py-1.5 rounded-lg text-sm border outline-none w-56"
            style={{ borderColor: colors.border, backgroundColor: colors.bg, color: colors.textPrimary }}
          />
        </div>
      </div>

      {/* Right */}
      <div className="flex items-center gap-4">
        {/* Refresh & Theme */}
        <button
          onClick={() => window.dispatchEvent(new CustomEvent('app:refresh-data'))}
          className="p-2 rounded-lg hover:bg-gray-100 transition-colors"
          title="Recargar datos"
        >
          <RefreshCw size={18} style={{ color: colors.textSecondary }} />
        </button>
        <button
          onClick={toggleTheme}
          className="p-2 rounded-lg hover:bg-gray-100 transition-colors"
        >
          {mode === "dark" ? <Sun size={18} style={{ color: colors.textSecondary }} /> : <Moon size={18} style={{ color: colors.textSecondary }} />}
        </button>

        {/* Notifications */}
        <div className="relative">
          <button
            onClick={() => setShowNotif(!showNotif)}
            className="relative p-2 rounded-lg hover:bg-gray-100 transition-colors"
          >
            <Bell size={18} style={{ color: colors.textSecondary }} />
            {unread > 0 && (
              <span
                className="absolute -top-0.5 -right-0.5 w-4 h-4 rounded-full flex items-center justify-center text-white"
                style={{ backgroundColor: colors.secondary, fontSize: 9 }}
              >
                {unread}
              </span>
            )}
          </button>
        </div>

        {/* User */}
        <div className="flex items-center gap-2">
          <Avatar name={username} size={32} />
          <div className="hidden md:block">
            <div className="text-sm font-medium leading-tight" style={{ color: colors.textPrimary }}>{username}</div>
            <div className="text-xs leading-tight" style={{ color: colors.textSecondary }}>
              {roles.length > 0 ? roles[0].replace('ROLE_', '') : 'Usuario'}
            </div>
          </div>
        </div>
      </div>
    </header>
  );
}