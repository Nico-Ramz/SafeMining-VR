import { useAuth } from "../contexts/AuthContext";
import { useLocation } from "react-router-dom";
import { AdminDashboard } from "../components/admin/AdminDashboard";
import { CompanyDashboard } from "../components/company/CompanyDashboard";
import { CoordinatorDashboard } from "../components/coordinator/CoordinatorDashboard";
import { EmployeeDashboard } from "../components/employee/EmployeeDashboard";

export default function PrincipalPage() {
  const { currentRole, allowedPaths, pathsLoading } = useAuth();
  const location = useLocation();

  // Si no hay un rol actualmente (caso borde, porque el enrutador fuerza a seleccionar),
  // mostramos un placeholder o retornamos null.
  if (!currentRole) return null;

  // Si estamos en '/' y los paths aún están cargando, mostrar loader para evitar
  // el parpadeo entre el dashboard de fallback y el dashboard final.
  if (location.pathname === '/' && pathsLoading) {
    return (
      <div className="flex items-center justify-center h-full min-h-[50vh]">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-[#1A365D]"></div>
      </div>
    );
  }

  // 1. Determinar por URL actual
  if (location.pathname === '/admin') return <AdminDashboard />;
  if (location.pathname === '/company') return <CompanyDashboard />;
  if (location.pathname === '/coordinator') return <CoordinatorDashboard />;
  if (location.pathname === '/employee') return <EmployeeDashboard />;

  // 2. Si estamos en '/' (o ruta genérica), inferir el dashboard basado en los allowedPaths
  if (allowedPaths && allowedPaths.length > 0) {
    if (allowedPaths.some(p => p.url === '/admin')) return <AdminDashboard />;
    if (allowedPaths.some(p => p.url === '/company')) return <CompanyDashboard />;
    if (allowedPaths.some(p => p.url === '/coordinator')) return <CoordinatorDashboard />;
    if (allowedPaths.some(p => p.url === '/employee')) return <EmployeeDashboard />;
  }

  // 3. Fallback a los roles por defecto
  if (currentRole === "ROLE_ADMIN") return <AdminDashboard />;
  if (currentRole === "ROLE_COMPANY") return <CompanyDashboard />;
  if (currentRole === "ROLE_COORDINATOR") return <CoordinatorDashboard />;

  // Fallback final a Empleado
  return <EmployeeDashboard />;
}