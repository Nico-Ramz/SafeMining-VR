package org.example.security.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.security.dto.AssignPermisosToRoleRequest;
import org.example.security.dto.RolPermisoResponseDTO;
import org.example.security.service.RolPermisoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/security/rol-permisos")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("hasRole('ADMIN') or @securityAccessService.hasAccess(authentication)")
public class RolPermisoController {

    private final RolPermisoService rolPermisoService;

    @PostMapping("/assign")
    public ResponseEntity<?> assignPermisosToRole(@Valid @RequestBody AssignPermisosToRoleRequest request) {
        try {
            List<RolPermisoResponseDTO> result = rolPermisoService.assignPermisosToRole(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/role/{roleId}/permiso/{permisoId}")
    public ResponseEntity<?> removePermisoFromRole(@PathVariable Long roleId,
                                                   @PathVariable Long permisoId) {
        try {
            RolPermisoResponseDTO result = rolPermisoService.removePermisoFromRole(roleId, permisoId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/role/{roleId}")
    public ResponseEntity<?> getPermisosByRoleId(@PathVariable Long roleId) {
        try {
            List<RolPermisoResponseDTO> list = rolPermisoService.getPermisosByRoleId(roleId);
            return ResponseEntity.ok(list);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/permiso/{permisoId}")
    public ResponseEntity<?> getRolesByPermisoId(@PathVariable Long permisoId) {
        try {
            List<RolPermisoResponseDTO> list = rolPermisoService.getRolesByPermisoId(permisoId);
            return ResponseEntity.ok(list);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
        }
    }
}
