package org.example.security.controller;

import lombok.RequiredArgsConstructor;

import org.example.security.dto.CreateUserRequest;
import org.example.security.dto.UpdateUserRequest;
import org.example.security.service.AdminSecurityService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/security")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AdminSecurityController {

    private final AdminSecurityService adminSecurityService;

    // --- ENDPOINTS DE USUARIOS ---

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN') or hasRole('COMPANY') or @securityAccessService.hasAccess(authentication)")
    public ResponseEntity<?> getAllUsers() {
        return ResponseEntity.ok(adminSecurityService.getAllUsers());
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN') or hasRole('COMPANY') or @securityAccessService.hasAccess(authentication)")
    public ResponseEntity<?> createUser(@RequestBody CreateUserRequest request, Authentication auth) {
        try {
            adminSecurityService.createNewUser(request.getUsername(), request.getEmail(), request.getPassword(), request.getRoles(), request.getIdEmpresa(), auth != null ? auth.getName() : null);
            return ResponseEntity.ok(Map.of("message", "Usuario creado correctamente."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('COMPANY') or @securityAccessService.hasAccess(authentication)")
    public ResponseEntity<?> updateUser(@PathVariable Long id, @RequestBody UpdateUserRequest request, Authentication auth) {
        try {
            // Pasamos el username del que ejecuta la acción (auth.getName())
            adminSecurityService.updateUser(id, request.getUsername(), request.getEmail(), request.getRoles(), request.getIdEmpresa(), auth != null ? auth.getName() : null);
            return ResponseEntity.ok(Map.of("message", "Usuario actualizado correctamente."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('COMPANY') or @securityAccessService.hasAccess(authentication)")
    public ResponseEntity<?> toggleUserStatus(@PathVariable Long id, Authentication auth) {
        try {
            adminSecurityService.logicallyDeleteUser(id, auth.getName());
            return ResponseEntity.ok(Map.of("message", "Estado del usuario actualizado."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // --- ENDPOINTS DE ROLES ---

    @GetMapping("/roles")
    @PreAuthorize("hasRole('ADMIN') or @securityAccessService.hasAccess(authentication) or isAuthenticated()")
    public ResponseEntity<?> getAllRoles() {
        return ResponseEntity.ok(adminSecurityService.getAllRoles());
    }

    @PostMapping("/roles")
    @PreAuthorize("hasRole('ADMIN') or @securityAccessService.hasAccess(authentication)")
    public ResponseEntity<?> createRole(@RequestBody Map<String, Object> request) {
        try {
            String name = (String) request.get("name");
            String descripcion = (String) request.get("descripcion");
            Boolean adminOnly = request.get("adminOnly") != null ? (Boolean) request.get("adminOnly") : false;
            List<Long> permisoIds = null;
            if (request.get("permisoIds") != null) {
                List<?> rawList = (List<?>) request.get("permisoIds");
                permisoIds = rawList.stream().map(o -> Long.valueOf(o.toString())).toList();
            }
            adminSecurityService.createRole(name, descripcion, adminOnly, permisoIds);
            return ResponseEntity.ok(Map.of("message", "Rol creado correctamente."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PutMapping("/roles/{id}")
    @PreAuthorize("hasRole('ADMIN') or @securityAccessService.hasAccess(authentication)")
    public ResponseEntity<?> updateRole(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        try {
            String name = (String) request.get("name");
            String descripcion = (String) request.get("descripcion");
            Boolean adminOnly = request.get("adminOnly") != null ? (Boolean) request.get("adminOnly") : false;
            List<Long> permisoIds = null;
            if (request.get("permisoIds") != null) {
                List<?> rawList = (List<?>) request.get("permisoIds");
                permisoIds = rawList.stream().map(o -> Long.valueOf(o.toString())).toList();
            }
            adminSecurityService.updateRole(id, name, descripcion, adminOnly, permisoIds);
            return ResponseEntity.ok(Map.of("message", "Rol actualizado correctamente."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/roles/{id}")
    @PreAuthorize("hasRole('ADMIN') or @securityAccessService.hasAccess(authentication)")
    public ResponseEntity<?> toggleRoleStatus(@PathVariable Long id) {
        try {
            adminSecurityService.logicallyDeleteRole(id);
            return ResponseEntity.ok(Map.of("message", "Estado del rol actualizado."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

}