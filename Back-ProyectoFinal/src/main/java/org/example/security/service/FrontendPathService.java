package org.example.security.service;

import lombok.RequiredArgsConstructor;
import org.example.security.dto.FrontendPathDto;
import org.example.security.entity.FrontendPath;
import org.example.security.entity.Role;
import org.example.security.repository.FrontendPathRepository;
import org.example.security.repository.RoleRepository;
import org.example.security.repository.RolPermisoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FrontendPathService {

    private final RoleRepository roleRepository;
    private final FrontendPathRepository frontendPathRepository;
    private final RolPermisoRepository rolPermisoRepository;

    @Transactional(readOnly = true)
    public List<FrontendPathDto> getPathsByRole(String roleName) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));

        List<org.example.security.entity.RolPermiso> rolPermisos = rolPermisoRepository.findByRoleIdAndFechaBajaRolPermisoIsNull(role.getId());

        return rolPermisos.stream()
                .map(org.example.security.entity.RolPermiso::getPermiso)
                .filter(p -> p != null && p.getFechaBajaPermiso() == null)
                .flatMap(p -> p.getFrontendPaths().stream())
                .distinct()
                .sorted(Comparator.comparingInt(FrontendPath::getOrden))
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FrontendPathDto> getAllPaths() {
        return frontendPathRepository.findAll().stream()
                .sorted(Comparator.comparingInt(FrontendPath::getOrden))
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public static class PathMetadata {
        public final String label;
        public final String iconName;
        public final int orden;

        public PathMetadata(String label, String iconName, int orden) {
            this.label = label;
            this.iconName = iconName;
            this.orden = orden;
        }
    }

    public static final java.util.Map<String, PathMetadata> KNOWN_PATHS = new java.util.LinkedHashMap<>();

    static {
        // ADMIN PATHS
        KNOWN_PATHS.put("/admin", new PathMetadata("Panel", "LayoutDashboard", 1));
        KNOWN_PATHS.put("/admin/companies", new PathMetadata("Empresas", "Building2", 2));
        KNOWN_PATHS.put("/admin/simulations", new PathMetadata("Simulaciones", "Play", 3));
        KNOWN_PATHS.put("/seguridad", new PathMetadata("Seguridad", "Shield", 4));
        KNOWN_PATHS.put("/admin/role-management", new PathMetadata("Gestión de Cuentas", "UsersRound", 5));
        KNOWN_PATHS.put("/admin/reports", new PathMetadata("Reportes", "BarChart2", 6));
        KNOWN_PATHS.put("/admin/audit", new PathMetadata("Auditoría", "FileText", 8));
        KNOWN_PATHS.put("/admin/global-config", new PathMetadata("Configuración Global", "Settings", 9));

        // COMPANY PATHS
        KNOWN_PATHS.put("/company", new PathMetadata("Panel Empresa", "LayoutDashboard", 1));
        KNOWN_PATHS.put("/company/users", new PathMetadata("Usuarios", "Users", 2));
        KNOWN_PATHS.put("/company/roles", new PathMetadata("Roles", "Shield", 3));
        KNOWN_PATHS.put("/company/simulations", new PathMetadata("Simulaciones", "Play", 3));
        KNOWN_PATHS.put("/company/programs", new PathMetadata("Programas", "Briefcase", 5));
        KNOWN_PATHS.put("/company/exams", new PathMetadata("Exámenes", "FileText", 6));
        KNOWN_PATHS.put("/company/reports", new PathMetadata("Reportes de Empresa", "BarChart2", 7));
        KNOWN_PATHS.put("/company/audit", new PathMetadata("Auditoría", "FileText", 8));
        KNOWN_PATHS.put("/company/config", new PathMetadata("Configuración", "Settings", 9));

        // COORDINATOR PATHS
        KNOWN_PATHS.put("/coordinator", new PathMetadata("Panel Coordinador", "LayoutDashboard", 1));
        KNOWN_PATHS.put("/coordinator/programs", new PathMetadata("Mis Programas", "Briefcase", 2));
        KNOWN_PATHS.put("/coordinator/employees", new PathMetadata("Empleados", "Users", 3));
        KNOWN_PATHS.put("/coordinator/exams", new PathMetadata("Exámenes", "FileText", 4));
        KNOWN_PATHS.put("/coordinator/reports", new PathMetadata("Reportes", "BarChart2", 6));

        // USER PATHS
        KNOWN_PATHS.put("/employee", new PathMetadata("Mi Entrenamiento", "GraduationCap", 1));
        KNOWN_PATHS.put("/employee/certificates", new PathMetadata("Mis Certificados", "Award", 2));

        // SHARED PATHS
        KNOWN_PATHS.put("/profile", new PathMetadata("Mi Perfil", "UserCircle", 98));
        KNOWN_PATHS.put("/help", new PathMetadata("Ayuda", "HelpCircle", 99));
    }

    public static String humanizeUrl(String url) {
        if (url == null || url.trim().isEmpty()) return "Inicio";
        String clean = url.replaceAll("^/+", "").replaceAll("[_-]+", " ");
        if (clean.isEmpty()) return "Inicio";
        String[] parts = clean.split("/");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty()) {
                if (sb.length() > 0) sb.append(" - ");
                sb.append(Character.toUpperCase(p.charAt(0)));
                if (p.length() > 1) sb.append(p.substring(1));
            }
        }
        return sb.toString();
    }

    @Transactional
    public void syncPaths(List<String> urls) {
        for (String url : urls) {
            PathMetadata meta = KNOWN_PATHS.get(url);
            // Solo sincronizamos las rutas legítimas del menú lateral. Las sub-rutas o no utilizadas se omiten.
            if (meta == null) {
                continue;
            }

            var existingOpt = frontendPathRepository.findByUrl(url);
            if (existingOpt.isEmpty()) {
                FrontendPath newPath = FrontendPath.builder()
                        .url(url)
                        .label(meta.label)
                        .iconName(meta.iconName)
                        .orden(meta.orden)
                        .build();
                frontendPathRepository.save(newPath);
            } else {
                FrontendPath existing = existingOpt.get();
                if ("Ruta Autogenerada".equalsIgnoreCase(existing.getLabel()) || "Circle".equalsIgnoreCase(existing.getIconName())) {
                    existing.setLabel(meta.label);
                    existing.setIconName(meta.iconName);
                    existing.setOrden(meta.orden);
                    frontendPathRepository.save(existing);
                }
            }
        }
    }

    private FrontendPathDto mapToDto(FrontendPath path) {
        return FrontendPathDto.builder()
                .id(path.getId())
                .label(path.getLabel())
                .url(path.getUrl())
                .iconName(path.getIconName())
                .orden(path.getOrden())
                .build();
    }
}
