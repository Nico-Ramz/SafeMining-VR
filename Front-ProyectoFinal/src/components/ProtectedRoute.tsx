import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';

interface ProtectedRouteProps {
  children: React.ReactNode;
  requiredRoles?: string[];
}

const ProtectedRoute: React.FC<ProtectedRouteProps> = ({
  children,
  requiredRoles = []
}) => {
  const { isAuthenticated, hasAnyRole, allowedPaths, currentRole } = useAuth();
  const location = useLocation();

  // Si no está autenticado, redirigir al login
  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  // Si se requieren roles específicos y el usuario no los tiene
  if (requiredRoles.length > 0 && !hasAnyRole(requiredRoles)) {
    return <Navigate to="/unauthorized" replace />;
  }

  // Verificación dinámica de rutas (si la ruta base está en los allowedPaths)
  // Ignoramos rutas base como "/", o rutas comunes que no están en el sidebar pero son compartidas.
  const isDynamicPathAllowed = () => {
    // REQUISITO: El administrador del sistema siempre tiene acceso a todo el frontend para poder configurar
    if (currentRole === 'ROLE_ADMIN') return true;

    if (allowedPaths.length === 0) return true; // Si aún no cargó, dejamos pasar (o podríamos bloquear)
    
    const currentPath = location.pathname;
    
    // Si es exactamente la raíz o rutas genéricas, permitimos
    if (currentPath === '/' || currentPath === '/profile' || currentPath === '/help') return true;

    // Buscamos si alguna ruta permitida es prefijo de la ruta actual
    return allowedPaths.some(ap => currentPath === ap.url || currentPath.startsWith(ap.url + '/'));
  };

  if (!isDynamicPathAllowed()) {
    return <Navigate to="/unauthorized" replace />;
  }

  return <>{children}</>;
};

export default ProtectedRoute;
