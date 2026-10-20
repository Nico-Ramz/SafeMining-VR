import React, { createContext, useContext, useState, useEffect } from 'react';
import type { ReactNode } from 'react';
import type { Token } from '../types/Token';
import { PathService, FrontendPath } from '../services/PathService';

interface AuthContextType {
  isAuthenticated: boolean;
  token: string | null;
  roles: string[];
  currentRole: string | null;
  username: string | null;
  user: { name: string; email: string; role: string | null; availableRoles: string[]; company?: string } | null;
  loading: boolean;
  allowedPaths: FrontendPath[];
  login: (tokenData: Token, username: string) => void;
  logout: (callApi?: boolean) => void;
  selectRole: (role: string) => void;
  clearRole: () => void;
  hasRole: (role: string) => boolean;
  hasAnyRole: (roles: string[]) => boolean;
  pathsLoading: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};

interface AuthProviderProps {
  children: ReactNode;
}

export const AuthProvider: React.FC<AuthProviderProps> = ({ children }) => {
  const [isAuthenticated, setIsAuthenticated] = useState<boolean>(false);
  const [token, setToken] = useState<string | null>(null);
  const [roles, setRoles] = useState<string[]>([]);
  const [currentRole, setCurrentRole] = useState<string | null>(null);
  const [username, setUsername] = useState<string | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [pathsLoading, setPathsLoading] = useState<boolean>(true);
  const [allowedPaths, setAllowedPaths] = useState<FrontendPath[]>([]);

  const decodeJwt = (token: string): any => {
    try {
      const payload = token.split('.')[1];
      return JSON.parse(atob(payload));
    } catch (e) {
      return null;
    }
  };

  useEffect(() => {
    const savedCurrentRole = localStorage.getItem('currentRole');

    // Recuperamos estado inicial desde cookie llamando a /me
    import('../services/ApiService').then(({ apiService }) => {
      apiService.get<{username: string, roles: string[]}>('/auth/me')
        .then((userData) => {
          setUsername(userData.username);
          setRoles(userData.roles);
          setToken("cookie-session"); // Mock token para mantener retrocompatibilidad con componentes que validan (token != null)
          
          if (savedCurrentRole && userData.roles.includes(savedCurrentRole)) {
            setCurrentRole(savedCurrentRole);
          } else if (userData.roles.length > 0) {
            setCurrentRole(userData.roles[0]);
          }
          
          setIsAuthenticated(true);
          
          localStorage.setItem('roles', JSON.stringify(userData.roles));
          localStorage.setItem('username', userData.username);
        })
        .catch(() => {
          // Si no hay sesión válida, limpiamos estado
          logout(false); // Llamada interna sin req al backend
        })
        .finally(() => {
          setLoading(false);
        });
    });
  }, []);

  // Fetch paths whenever currentRole changes
  useEffect(() => {
    if (isAuthenticated && currentRole) {
      setPathsLoading(true);
      PathService.getMyPaths(currentRole)
        .then(paths => {
            setAllowedPaths(paths);
            setPathsLoading(false);
        })
        .catch(err => {
          console.error("Error fetching paths:", err);
          setAllowedPaths([]);
          setPathsLoading(false);
        });
    } else {
      setAllowedPaths([]);
      setPathsLoading(false);
    }
  }, [currentRole, isAuthenticated]);

  const login = (tokenData: Token, username: string) => {
    setToken(tokenData.token);
    setRoles(tokenData.roles);
    setUsername(username);
    setIsAuthenticated(true);
    
    let initialRole = null;
    if (tokenData.roles.length === 1) {
      initialRole = tokenData.roles[0];
      setCurrentRole(initialRole);
      localStorage.setItem('currentRole', initialRole);
    } else {
      setCurrentRole(null);
      localStorage.removeItem('currentRole');
    }

    // Ya no guardamos el token en localStorage, la cookie hace el trabajo
    localStorage.removeItem('token');
    localStorage.setItem('roles', JSON.stringify(tokenData.roles));
    localStorage.setItem('username', username);

    const decoded = decodeJwt(tokenData.token);
    if (decoded && decoded.exp) {
      const now = Date.now() / 1000;
      const timeout = (decoded.exp - now) * 1000;
      setTimeout(() => {
        logout();
      }, timeout);
    }
  };

  const selectRole = (role: string) => {
    if (roles.includes(role)) {
      setCurrentRole(role);
      localStorage.setItem('currentRole', role);
    }
  };

  const clearRole = () => {
    setCurrentRole(null);
    localStorage.removeItem('currentRole');
  };

  const logout = (callApi = true) => {
    if (callApi) {
      import('../services/ApiService').then(({ apiService }) => {
        apiService.post('/auth/logout', {}).catch(() => {});
      });
    }
    setToken(null);
    setRoles([]);
    setCurrentRole(null);
    setUsername(null);
    setIsAuthenticated(false);
    localStorage.removeItem('token');
    localStorage.removeItem('roles');
    localStorage.removeItem('currentRole');
    localStorage.removeItem('username');
    try {
      const keysToRemove: string[] = [];
      for (let i = 0; i < localStorage.length; i++) {
        const key = localStorage.key(i);
        if (key && (key.startsWith('safemining_cert_logo_history_company') || key === 'safemining_cert_logo_history_company')) {
          keysToRemove.push(key);
        }
      }
      keysToRemove.forEach((k) => localStorage.removeItem(k));
    } catch (e) {}
  };

  const hasRole = (role: string): boolean => {
    return roles.includes(role);
  };

  const hasAnyRole = (requiredRoles: string[]): boolean => {
    return requiredRoles.some(role => roles.includes(role));
  };

  const [profile, setProfile] = useState<{ name: string; email: string; company: string } | null>(null);

  useEffect(() => {
    if (isAuthenticated && token) {
      import('../services/ProfileService').then(({ ProfileService }) => {
        ProfileService.getMyProfile()
          .then(p => {
            setProfile({
              name: p.nombreCompleto || p.nombre || username || '',
              email: p.email || username || '',
              company: p.empresa || 'SafeMining VR'
            });
          })
          .catch(err => {
            console.error("Error fetching profile in AuthContext:", err);
          });
      });
    } else {
      setProfile(null);
    }
  }, [isAuthenticated, token, username]);

  const user = isAuthenticated && username ? {
    name: profile?.name || username,
    email: profile?.email || username,
    role: currentRole,
    availableRoles: roles,
    company: profile?.company || "SafeMining VR"
  } : null;

  const value: AuthContextType = {
    isAuthenticated,
    token,
    roles,
    currentRole,
    username,
    user,
    loading,
    login,
    logout,
    selectRole,
    clearRole,
    hasRole,
    hasAnyRole,
    allowedPaths,
    pathsLoading,
  };

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  );
};