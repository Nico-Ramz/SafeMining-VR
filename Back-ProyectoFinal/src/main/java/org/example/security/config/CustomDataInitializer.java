package org.example.security.config;

import lombok.RequiredArgsConstructor;
import org.example.security.entity.*;
import org.example.security.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Component
@Order(3) // Se ejecuta después del DataInitializer principal
@RequiredArgsConstructor
public class CustomDataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final PermisoRepository permisoRepository;
    private final RolPermisoRepository rolPermisoRepository;
    private final EndpointRepository endpointRepository;
    private final PermisoEndpointRepository permisoEndpointRepository;
    private final FrontendPathRepository frontendPathRepository;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // 1. Asegurar el permiso personalizado "GESTION DE CUENTA"
        Permiso permisoGestion = setupPermisoGestionDeCuenta();
        
        // 2. Asegurar los roles personalizados (GENIO y TIPAZO)
        setupCustomRole("ROLE_GENIO", "La tenes re clara", new String[]{
                "ACCESOS_BASE_ROLE_COMPANY",
                "ACCESOS_BASE_ROLE_COORDINATOR",
                "ACCESOS_BASE_ROLE_USER",
                "GESTION DE CUENTA"
        });

        setupCustomRole("ROLE_TIPAZO", "Rol personalizado: Tipazo", new String[]{
                "ACCESOS_BASE_ROLE_COMPANY",
                "ACCESOS_BASE_ROLE_COORDINATOR",
                "ACCESOS_BASE_ROLE_USER"
        });
    }

    private Permiso setupPermisoGestionDeCuenta() {
        // Buscar el permiso
        Permiso permiso = permisoRepository.findByModulo("GESTION DE CUENTA").orElse(null);
        if (permiso == null) {
            permiso = Permiso.builder()
                    .modulo("GESTION DE CUENTA")
                    .adminOnly(false)
                    .build();
            permiso = permisoRepository.save(permiso);
            
            // Asignar el path de frontend
            FrontendPath path = frontendPathRepository.findByUrl("/admin/role-management").orElse(null);
            if (path != null) {
                permiso.getFrontendPaths().add(path);
                permisoRepository.save(permiso);
            }
        }

        // Obtener todos los endpoints de seguridad/administración de cuentas
        List<Endpoint> adminSecurityEndpoints = endpointRepository.findAll().stream()
                .filter(e -> e.getPath().startsWith("/api/v1/admin/security"))
                .collect(Collectors.toList());

        // Asignarlos al permiso GESTION DE CUENTA si no los tiene
        for (Endpoint endpoint : adminSecurityEndpoints) {
            boolean hasEndpoint = permisoEndpointRepository
                    .findByPermisoIdAndEndpointId(permiso.getId(), endpoint.getId()).isPresent();
            if (!hasEndpoint) {
                PermisoEndpoint pe = PermisoEndpoint.builder()
                        .permiso(permiso)
                        .endpoint(endpoint)
                        .fechaAsignacion(java.time.LocalDateTime.now())
                        .build();
                permisoEndpointRepository.save(pe);
            }
        }
        
        return permiso;
    }

    private void setupCustomRole(String roleName, String descripcion, String[] permisosModulos) {
        Role role = roleRepository.findByName(roleName).orElse(null);
        if (role == null) {
            role = Role.builder()
                    .name(roleName)
                    .descripcion(descripcion)
                    .adminOnly(false)
                    .build();
            role = roleRepository.save(role);
        }

        for (String modulo : permisosModulos) {
            Permiso p = permisoRepository.findByModulo(modulo).orElse(null);
            if (p != null) {
                boolean hasPermiso = rolPermisoRepository
                        .findByRoleIdAndPermisoId(role.getId(), p.getId()).isPresent();
                if (!hasPermiso) {
                    RolPermiso rp = RolPermiso.builder()
                            .role(role)
                            .permiso(p)
                            .fechaAltaRolPermiso(java.time.LocalDateTime.now())
                            .build();
                    rolPermisoRepository.save(rp);
                }
            }
        }
    }
}
