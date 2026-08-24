package org.example.security.config;

import lombok.RequiredArgsConstructor;
import org.example.security.entity.FrontendPath;
import org.example.security.entity.Role;
import org.example.security.repository.FrontendPathRepository;
import org.example.security.repository.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final FrontendPathRepository frontendPathRepository;
    private final org.example.security.repository.PermisoRepository permisoRepository;
    private final org.example.security.repository.RolPermisoRepository rolPermisoRepository;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // Inicializar rutas y roles si la tabla está vacía o faltan los permisos base
        boolean needsInit = frontendPathRepository.count() == 0 || 
                            permisoRepository.findByModulo("ACCESOS_BASE_ROLE_ADMIN").isEmpty();
        if (needsInit) {
            initPathsAndRoles();
        }
    }

    private void initPathsAndRoles() {
        // ADMIN PATHS
        FrontendPath adminPanel = createPath("Panel", "/admin", "LayoutDashboard", 1);
        FrontendPath adminEmpresas = createPath("Empresas", "/admin/companies", "Building2", 2);
        FrontendPath adminSimulaciones = createPath("Simulaciones", "/admin/simulations", "Play", 3);
        FrontendPath adminSeguridad = createPath("Seguridad", "/seguridad", "Shield", 4);
        FrontendPath adminRoles = createPath("Gestión de Cuentas", "/admin/role-management", "UsersRound", 5);
        FrontendPath adminReportes = createPath("Reportes", "/admin/reports", "BarChart2", 6);

        // COMPANY PATHS
        FrontendPath compPanel = createPath("Panel Empresa", "/company", "LayoutDashboard", 1);
        FrontendPath compUsuarios = createPath("Usuarios", "/company/users", "Users", 2);
        FrontendPath compRoles = createPath("Roles", "/company/roles", "Shield", 3);
        FrontendPath compProgramas = createPath("Programas", "/company/programs", "Briefcase", 4);
        FrontendPath compExamenes = createPath("Exámenes", "/company/exams", "FileText", 5);

        // COORDINATOR PATHS
        FrontendPath coordPanel = createPath("Panel Coordinador", "/coordinator", "LayoutDashboard", 1);
        FrontendPath coordProgramas = createPath("Mis Programas", "/coordinator/programs", "Briefcase", 2);
        FrontendPath coordEmpleados = createPath("Empleados", "/coordinator/employees", "Users", 3);
        FrontendPath coordExamenes = createPath("Exámenes", "/coordinator/exams", "FileText", 4);

        // USER PATHS
        FrontendPath userEntrenamiento = createPath("Mi Entrenamiento", "/employee", "GraduationCap", 1);
        FrontendPath userCertificados = createPath("Mis Certificados", "/employee/certificates", "Award", 2);

        // SHARED PATHS
        FrontendPath profile = createPath("Mi Perfil", "/profile", "UserCircle", 98);
        FrontendPath help = createPath("Ayuda", "/help", "HelpCircle", 99);

        // Asignar a Roles
        assignPathsToRole("ROLE_ADMIN", Arrays.asList(adminPanel, adminEmpresas, adminSimulaciones, adminSeguridad, adminRoles, adminReportes, profile, help));
        assignPathsToRole("ROLE_COMPANY", Arrays.asList(compPanel, compUsuarios, compRoles, compProgramas, compExamenes, profile, help));
        assignPathsToRole("ROLE_COORDINATOR", Arrays.asList(coordPanel, coordProgramas, coordEmpleados, coordExamenes, profile, help));
        assignPathsToRole("ROLE_USER", Arrays.asList(userEntrenamiento, userCertificados, profile, help));
    }

    private FrontendPath createPath(String label, String url, String icon, int orden) {
        return frontendPathRepository.findByUrl(url)
                .orElseGet(() -> frontendPathRepository.save(FrontendPath.builder()
                        .label(label)
                        .url(url)
                        .iconName(icon)
                        .orden(orden)
                        .build()));
    }

    private void assignPathsToRole(String roleName, List<FrontendPath> paths) {
        boolean isAdmin = "ROLE_ADMIN".equals(roleName);
        
        Role role = roleRepository.findByName(roleName).orElse(null);
        if (role == null) {
            role = Role.builder()
                    .name(roleName)
                    .descripcion("Rol generado automáticamente: " + roleName)
                    .adminOnly(isAdmin)
                    .build();
            role = roleRepository.save(role);
        } else if (isAdmin && (role.getAdminOnly() == null || !role.getAdminOnly())) {
            role.setAdminOnly(true);
            role = roleRepository.save(role);
        }

        // Crear un permiso base para el rol
        org.example.security.entity.Permiso perm = permisoRepository.findByModulo("ACCESOS_BASE_" + roleName)
                .orElseGet(() -> permisoRepository.save(org.example.security.entity.Permiso.builder()
                        .modulo("ACCESOS_BASE_" + roleName)
                        .adminOnly(isAdmin)
                        .build()));

        if (isAdmin && (perm.getAdminOnly() == null || !perm.getAdminOnly())) {
            perm.setAdminOnly(true);
        }

        perm.getFrontendPaths().addAll(paths);
        permisoRepository.save(perm);

        boolean hasPermiso = rolPermisoRepository.findByRoleIdAndPermisoId(role.getId(), perm.getId()).isPresent();
        if (!hasPermiso) {
            org.example.security.entity.RolPermiso rp = org.example.security.entity.RolPermiso.builder()
                    .role(role)
                    .permiso(perm)
                    .fechaAltaRolPermiso(java.time.LocalDateTime.now())
                    .build();
            rolPermisoRepository.save(rp);
        }
    }
}
