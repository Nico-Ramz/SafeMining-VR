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
  const { isAuthenticated, hasAnyRole, allowedPaths, currentRole, pathsLoading } = useAuth();
  const location = useLocation();

  // Si no está autenticado, redirigir al login
  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  // REQUISITO: El administrador del sistema siempre tiene acceso a todo el frontend para poder configurar
  if (currentRole === 'ROLE_ADMIN') {
    return <>{children}</>;
  }

  const currentPath = location.pathname;

  // Rutas genéricas comunes siempre permitidas
  if (currentPath === '/' || currentPath === '/profile' || currentPath === '/help') {
    return <>{children}</>;
  }

  // Si todavía está cargando los paths desde el backend, mostramos un spinner temporal para evitar
  // denegar el acceso prematuramente (esto causa un parpadeo a /unauthorized temporal si no se frena)
  if (pathsLoading) {
    return (
      <div className="flex items-center justify-center h-full min-h-[50vh]">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-[#1A365D]"></div>
      </div>
    );
  }

  // Si tenemos rutas dinámicas cargadas desde la BD, verificamos si permiten el acceso
  if (allowedPaths.length > 0) {
    const isAllowedDynamically = allowedPaths.some(ap => currentPath === ap.url || currentPath.startsWith(ap.url + '/'));
    if (isAllowedDynamically) {
      return <>{children}</>;
    }
  }

  // Si la BD no autorizó la ruta explícitamente, aplicamos el fallback de los roles duros de route.config.ts
  if (requiredRoles.length > 0 && hasAnyRole(requiredRoles)) {
    return <>{children}</>;
  }

  // Si no pasó ninguna validación, denegamos el acceso
  return <Navigate to="/unauthorized" replace />;
};

export default ProtectedRoute;
