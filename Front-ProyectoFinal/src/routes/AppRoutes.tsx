// src/routes/AppRoutes.tsx
import { useState, useEffect, useCallback } from 'react';
import { Routes, Route, Navigate, useLocation } from 'react-router-dom';
import { useQueryClient } from '@tanstack/react-query';

import { Header } from '../components/layout/Header';
import { Sidebar } from '../components/layout/Sidebar';
import LoginPage from '../pages/LoginPage';
import UnauthorizedPage from '../pages/UnauthorizedPage';
import ProtectedRoute from '../components/ProtectedRoute';

import { useAuth } from '../contexts/AuthContext';
import { RUTAS_SISTEMA } from './route.config';
import ForgotPasswordPage from '../pages/ForgotPasswordPage';
import RoleSelectionPage from '../pages/RoleSelectionPage';

import { ExamInterface } from "../components/employee/ExamInterface";
import { ExamResults } from "../components/employee/ExamResults";
import { SimulationRunner } from "../components/employee/SimulationRunner";
import { SimulationResults } from "../components/employee/SimulationResults";
import { CertificadoVerificacionPage } from "../pages/CertificadoVerificacionPage";

function AppRoutes() {
  const { isAuthenticated, currentRole, loading } = useAuth();
  const queryClient = useQueryClient();
  const location = useLocation();

  const [refreshKey, setRefreshKey] = useState(0);

  const handleRefresh = useCallback(() => {
    queryClient.invalidateQueries();
    setRefreshKey((prev) => prev + 1);
  }, [queryClient]);

  useEffect(() => {
    window.addEventListener('app:refresh-data', handleRefresh);
    return () => window.removeEventListener('app:refresh-data', handleRefresh);
  }, [handleRefresh]);

  useEffect(() => {
    setRefreshKey(0);
  }, [location.pathname]);

  // Rutas públicas de verificación de certificados (accesibles sin login o con login)
  if (location.pathname === '/verificar-certificado' || location.pathname === '/verify') {
    return (
      <Routes>
        <Route path="/verificar-certificado" element={<CertificadoVerificacionPage />} />
        <Route path="/verify" element={<CertificadoVerificacionPage />} />
      </Routes>
    );
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center h-screen bg-background">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-primary"></div>
      </div>
    );
  }

  if (!isAuthenticated) {
    return (
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/recuperar-password" element={<ForgotPasswordPage />} />
        <Route path="/verificar-certificado" element={<CertificadoVerificacionPage />} />
        <Route path="/verify" element={<CertificadoVerificacionPage />} />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    );
  }

  // Si está autenticado pero no tiene rol seleccionado (y no está ya en esa ruta),
  // se fuerza a pasar por la selección de rol.
  if (!currentRole && location.pathname !== '/role-selection') {
    return <Navigate to="/role-selection" replace />;
  }

  // Si no hay currentRole, devolvemos las rutas de setup (fuera del layout principal)
  if (!currentRole) {
    return (
      <Routes>
        <Route path="/role-selection" element={<RoleSelectionPage />} />
        <Route path="*" element={<Navigate to="/role-selection" replace />} />
      </Routes>
    );
  }

  // Rutas a pantalla completa (sin Sidebar ni Header)
  if (location.pathname.includes('/employee/exam/')) {
    return (
      <Routes>
        <Route path="/employee/exam/:id" element={<ExamInterface />} />
        <Route path="/employee/exam/:id/results" element={<ExamResults />} />
      </Routes>
    );
  }

  if (location.pathname.includes('/employee/simulations/') && (location.pathname.includes('/run') || location.pathname.includes('/results'))) {
    return (
      <Routes>
        <Route path="/employee/simulations/:id/run" element={<SimulationRunner />} />
        <Route path="/employee/simulations/results/:id" element={<SimulationResults />} />
        <Route path="/employee/simulations/:id/results" element={<SimulationResults />} />
      </Routes>
    );
  }

  return (
    <div className="flex h-screen overflow-hidden" style={{ backgroundColor: "var(--background)", color: "var(--foreground)" }}>
      <Sidebar />
      <div className="flex flex-col flex-1 min-w-0" style={{ backgroundColor: "var(--background)" }}>
        <Header />
        <main className="flex-1 overflow-y-auto p-8" style={{ backgroundColor: "var(--background)" }}>
          <Routes>
            {RUTAS_SISTEMA.map((ruta) => {
              const Componente = ruta.component;
              return (
                <Route
                  key={ruta.path}
                  path={ruta.path}
                  element={
                    ruta.isProtected ? (
                      <ProtectedRoute requiredRoles={ruta.roles}>
                        <Componente key={`${ruta.path}-${refreshKey}`} />
                      </ProtectedRoute>
                    ) : (
                      <Componente key={`${ruta.path}-${refreshKey}`} />
                    )
                  }
                />
              );
            })}
            <Route path="/unauthorized" element={<UnauthorizedPage />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </main>
      </div>
    </div>
  );
}

export default AppRoutes;