import { useAuth } from "../contexts/AuthContext";
import { AdminDashboard } from "../components/admin/AdminDashboard";
import { CompanyDashboard } from "../components/company/CompanyDashboard";
import { CoordinatorDashboard } from "../components/coordinator/CoordinatorDashboard";
import { EmployeeDashboard } from "../components/employee/EmployeeDashboard";

export default function PrincipalPage() {
  const { currentRole } = useAuth();

  // Si no hay un rol actualmente (caso borde, porque el enrutador fuerza a seleccionar),
  // mostramos un placeholder o retornamos null.
  if (!currentRole) return null;

  // Renderizar el Dashboard correspondiente según el rol
  if (currentRole === "ROLE_ADMIN") {
    return <AdminDashboard />;
  }

  if (currentRole === "ROLE_COMPANY") {
    return <CompanyDashboard />;
  }

  if (currentRole === "ROLE_COORDINATOR") {
    return <CoordinatorDashboard />;
  }

  // Fallback a Empleado para usuarios normales o roles desconocidos
  return <EmployeeDashboard />;
}