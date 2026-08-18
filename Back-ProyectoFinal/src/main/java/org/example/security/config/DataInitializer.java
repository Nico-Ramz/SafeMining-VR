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

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // Inicializar rutas si la tabla está vacía
        if (frontendPathRepository.count() == 0) {
            initPathsAndRoles();
        }
    }

    private void initPathsAndRoles() {
        // ADMIN PATHS
        FrontendPath adminPanel = createPath("Panel", "/admin", "LayoutDashboard", 1);
        FrontendPath adminEmpresas = createPath("Empresas", "/admin/companies", "Building2", 2);
        FrontendPath adminSimulaciones = createPath("Simulaciones", "/admin/simulations", "Play", 3);
        FrontendPath adminSeguridad = createPath("Seguridad", "/seguridad", "Shield", 4);
        FrontendPath adminReportes = createPath("Reportes", "/admin/reports", "BarChart2", 5);

        // COMPANY PATHS
        FrontendPath compPanel = createPath("Panel Empresa", "/company", "LayoutDashboard", 1);
        FrontendPath compUsuarios = createPath("Usuarios", "/company/users", "Users", 2);
        FrontendPath compRoles = createPath("Roles", "/company/roles", "Shield", 3);
        FrontendPath compProgramas = createPath("Programas", "/company/programs", "Briefcase", 4);

        // COORDINATOR PATHS
        FrontendPath coordPanel = createPath("Panel Coordinador", "/coordinator", "LayoutDashboard", 1);
        FrontendPath coordProgramas = createPath("Mis Programas", "/coordinator/programs", "Briefcase", 2);
        FrontendPath coordEmpleados = createPath("Empleados", "/coordinator/employees", "Users", 3);

        // USER PATHS
        FrontendPath userEntrenamiento = createPath("Mi Entrenamiento", "/employee", "GraduationCap", 1);
        FrontendPath userCertificados = createPath("Mis Certificados", "/employee/certificates", "Award", 2);

        // SHARED PATHS
        FrontendPath profile = createPath("Mi Perfil", "/profile", "UserCircle", 98);
        FrontendPath help = createPath("Ayuda", "/help", "HelpCircle", 99);

        // Asignar a Roles
        assignPathsToRole("ROLE_ADMIN", Arrays.asList(adminPanel, adminEmpresas, adminSimulaciones, adminSeguridad, adminReportes, profile, help));
        assignPathsToRole("ROLE_COMPANY", Arrays.asList(compPanel, compUsuarios, compRoles, compProgramas, profile, help));
        assignPathsToRole("ROLE_COORDINATOR", Arrays.asList(coordPanel, coordProgramas, coordEmpleados, profile, help));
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
        Role role = roleRepository.findByName(roleName).orElse(null);
        if (role == null) {
            role = Role.builder()
                    .name(roleName)
                    .descripcion("Rol generado automáticamente: " + roleName)
                    .build();
            role = roleRepository.save(role);
        }

        role.getFrontendPaths().addAll(paths);
        roleRepository.save(role);
    }
}
