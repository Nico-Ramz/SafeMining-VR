package org.example.security.service;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.example.security.entity.*;
import org.example.security.repository.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.util.AntPathMatcher;

import java.util.List;

@Service("securityAccessService")
@RequiredArgsConstructor
public class SecurityAccessService {

    private final HttpServletRequest request;
    private final UserRepository userRepository;
    private final RolPermisoRepository rolPermisoRepository;
    private final PermisoEndpointRepository permisoEndpointRepository;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public boolean hasAccess(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) return false;

        String requestPath = request.getRequestURI();
        String requestMethod = request.getMethod();

        AppUser user = userRepository.findByUsername(authentication.getName()).orElse(null);
        if (user == null) return false;

        // El acceso es completamente dinámico mediante los permisos de DB
        // Endpoints de notificaciones accesibles para cualquier usuario autenticado
        if (pathMatcher.match("/api/v1/notificaciones/**", requestPath)) {
            return true;
        }

        boolean isAdmin = user.getRoles().stream().anyMatch(r -> "ROLE_ADMIN".equalsIgnoreCase(r.getName()));
        if (isAdmin) {
            return true;
        }

        // Endpoints de configuración de empresa permitidos para ROLE_COMPANY
        boolean isCompany = user.getRoles().stream().anyMatch(r -> "ROLE_COMPANY".equalsIgnoreCase(r.getName()));
        if (isCompany) {
            if (pathMatcher.match("/api/v1/empresa/plantillas-correo/**", requestPath) ||
                pathMatcher.match("/api/v1/empresa/plantilla-certificado/**", requestPath)) {
                return true;
            }
        }

        // Obtener IDs de roles del usuario
        List<Long> roleIds = user.getRoles().stream().map(Role::getId).toList();
        if (roleIds.isEmpty()) return false;

        // Obtener permisos activos de esos roles
        List<RolPermiso> rolPermisos = rolPermisoRepository.findByRoleIdInAndFechaBajaRolPermisoIsNull(roleIds);
        if (rolPermisos.isEmpty()) return false;

        List<Long> permisoIds = rolPermisos.stream().map(rp -> rp.getPermiso().getId()).toList();

        // Obtener endpoints vinculados a esos permisos
        List<PermisoEndpoint> permisoEndpoints = permisoEndpointRepository.findByPermisoIdInAndFechaBajaIsNull(permisoIds);

        // Verificar si algún endpoint coincide con la petición actual
        for (PermisoEndpoint pe : permisoEndpoints) {
            Endpoint endpoint = pe.getEndpoint();
            if (endpoint.getMetodo().equalsIgnoreCase(requestMethod) || endpoint.getMetodo().equals("*")) {
                if (pathMatcher.match(endpoint.getPath(), requestPath)) {
                    return true;
                }
            }
        }

        return false;
    }
}
