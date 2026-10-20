import type { ElementType } from 'react';

// Importa aquí todas las páginas de tu sistema
import PrincipalPage from '../pages/PrincipalPage';
import { ProfilePage } from '../pages/ProfilePage';
import { SecurityPage } from '../pages/SecurityPage';
import { DelegatedAccessPage } from '../pages/DelegatedAccessPage';

// -- COMPONENTES DE ADMIN --
import { CompaniesScreen } from "../components/admin/CompaniesScreen";
import { CompanyDetail } from "../components/admin/CompanyDetail";
import { CompanyView } from "../components/admin/CompanyView";
import { CompanyCreate } from "../components/admin/CompanyCreate";
import { SimulationsCatalog } from "../components/admin/SimulationsCatalog";
import { SimulationDetail } from "../components/admin/SimulationDetail";
import { GlobalReports } from "../components/admin/GlobalReports";
import { GlobalConfig } from "../components/admin/GlobalConfig";
import { HelpManagement } from "../components/admin/HelpManagement";
import { AdminAuditTrail } from "../components/admin/AdminAuditTrail";

// -- COMPONENTES COMPARTIDOS --
import { HelpCenter } from "../components/shared/HelpCenter";
import { SimulationView } from "../components/shared/SimulationView";

// -- COMPONENTES DE COMPANY --
import { CompanyUsers } from "../components/company/CompanyUsers";
import { ProgramsList } from "../components/company/ProgramsList";
import { ProgramCreate } from "../components/company/ProgramCreate";
import { ProgramSummary } from "../components/company/ProgramSummary";
import { AssignProgram } from "../components/company/AssignProgram";
import { EmployeeProgress } from "../components/company/EmployeeProgress";
import { CompanyReports } from "../components/company/CompanyReports";
import { CompanyAuditTrail } from "../components/company/CompanyAuditTrail";
import { CompanyConfig } from "../components/company/CompanyConfig";

// -- COMPONENTES DE COORDINATOR --
import { ExamManagement } from "../components/coordinator/ExamManagement";
import { ExamCreate } from "../components/coordinator/ExamCreate";

// -- COMPONENTES DE EMPLOYEE --
import { ProgramDetail } from "../components/employee/ProgramDetail";
import { MyCertificates } from "../components/employee/MyCertificates";
import { MyProfile } from "../components/employee/MyProfile";
import { SimulationRunner } from "../components/employee/SimulationRunner";
import { SimulationResults } from "../components/employee/SimulationResults";

export interface AppRoute {
    path: string;
    component: ElementType;
    isProtected: boolean;
    roles?: string[]; // Si lo dejas vacío [], cualquier usuario logueado entra
}

export const RUTAS_SISTEMA: AppRoute[] = [
    // --- HOME (Rutea el dashboard segun rol) ---
    { path: '/', component: PrincipalPage, isProtected: true, roles: [] },
    { path: '/admin', component: PrincipalPage, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/company', component: PrincipalPage, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/coordinator', component: PrincipalPage, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/employee', component: PrincipalPage, isProtected: true, roles: ['ROLE_USER'] },

    // --- PERFIL Y SEGURIDAD (Genéricos) ---
    { path: '/profile', component: ProfilePage, isProtected: true, roles: [] },
    { path: '/seguridad', component: SecurityPage, isProtected: true, roles: ['ROLE_ADMIN'] },

    // --- RUTAS DE ADMIN ---
    { path: '/admin/companies', component: CompaniesScreen, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/companies/new', component: CompanyCreate, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/companies/:id', component: CompanyDetail, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/companies/:id/view', component: CompanyView, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/companies/:id/edit', component: CompanyDetail, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/simulations', component: SimulationsCatalog, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/simulations/new', component: SimulationDetail, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/simulations/:id/view', component: SimulationView, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/simulations/:id/edit', component: SimulationDetail, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/reports', component: GlobalReports, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/config', component: GlobalConfig, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/global-config', component: GlobalConfig, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/help', component: HelpManagement, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/audit', component: AdminAuditTrail, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/profile', component: MyProfile, isProtected: true, roles: ['ROLE_ADMIN'] },
    { path: '/admin/role-management', component: DelegatedAccessPage, isProtected: true, roles: ['ROLE_COMPANY'] },

    // --- RUTAS DE COMPANY ---
    { path: '/company/users', component: CompanyUsers, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/programs', component: ProgramsList, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/programs/new', component: ProgramCreate, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/programs/:id', component: ProgramCreate, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/programs/:id/detail', component: ProgramSummary, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/programs/:id/assign', component: AssignProgram, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/programs/:id/progress', component: EmployeeProgress, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/simulations', component: SimulationsCatalog, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/simulations/:id/view', component: SimulationView, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/simulations/:id/edit', component: SimulationDetail, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/exams', component: ExamManagement, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/exams/new', component: ExamCreate, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/exams/:id/edit', component: ExamCreate, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/reports', component: CompanyReports, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/audit', component: CompanyAuditTrail, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/config', component: CompanyConfig, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/profile', component: MyProfile, isProtected: true, roles: ['ROLE_COMPANY'] },
    { path: '/company/help', component: HelpCenter, isProtected: true, roles: ['ROLE_COMPANY'] },

    // --- RUTAS DE COORDINATOR ---
    { path: '/coordinator/programs', component: ProgramsList, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/coordinator/programs/new', component: ProgramCreate, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/coordinator/programs/:id', component: ProgramCreate, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/coordinator/programs/:id/detail', component: ProgramSummary, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/coordinator/programs/:id/assign', component: AssignProgram, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/coordinator/programs/:id/progress', component: EmployeeProgress, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/coordinator/simulations', component: SimulationsCatalog, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/coordinator/simulations/:id/view', component: SimulationView, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/coordinator/employees', component: EmployeeProgress, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/coordinator/exams', component: ExamManagement, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/coordinator/exams/new', component: ExamCreate, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/coordinator/exams/:id/edit', component: ExamCreate, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/coordinator/reports', component: CompanyReports, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/coordinator/profile', component: MyProfile, isProtected: true, roles: ['ROLE_COORDINATOR'] },
    { path: '/coordinator/help', component: HelpCenter, isProtected: true, roles: ['ROLE_COORDINATOR'] },

    // --- RUTAS DE EMPLOYEE ---
    { path: '/employee/programs/:id', component: ProgramDetail, isProtected: true, roles: ['ROLE_USER'] },
    { path: '/employee/simulations/:id/view', component: SimulationView, isProtected: true, roles: ['ROLE_USER'] },
    { path: '/employee/simulations/:id/run', component: SimulationRunner, isProtected: true, roles: ['ROLE_USER'] },
    { path: '/employee/simulations/results/:id', component: SimulationResults, isProtected: true, roles: ['ROLE_USER'] },
    { path: '/employee/certificates', component: MyCertificates, isProtected: true, roles: ['ROLE_USER'] },
    { path: '/employee/profile', component: MyProfile, isProtected: true, roles: ['ROLE_USER'] },
    { path: '/employee/help', component: HelpCenter, isProtected: true, roles: ['ROLE_USER'] },
];