package org.example.security.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.security.dto.CreatePermisoWithEndpointsRequest;
import org.example.security.dto.PermisoResponseDTO;
import org.example.security.service.PermisoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/security/permisos")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("hasRole('ADMIN') or @securityAccessService.hasAccess(authentication)")
public class PermisoController {

    private final PermisoService permisoService;

    @GetMapping
    public ResponseEntity<List<PermisoResponseDTO>> getAllPermisos() {
        return ResponseEntity.ok(permisoService.getAllPermisos());
    }

    @GetMapping("/active")
    public ResponseEntity<List<PermisoResponseDTO>> getActivePermisos() {
        return ResponseEntity.ok(permisoService.getActivePermisos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getPermisoById(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(permisoService.getPermisoById(id));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<?> createPermisoWithEndpoints(@Valid @RequestBody CreatePermisoWithEndpointsRequest request,
                                                        Authentication auth) {
        try {
            String currentUsername = (auth != null) ? auth.getName() : null;
            PermisoResponseDTO created = permisoService.createPermisoWithEndpoints(request, currentUsername);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updatePermiso(@PathVariable Long id, 
                                           @RequestBody Map<String, Object> request,
                                           Authentication auth) {
        try {
            String modulo = (String) request.get("modulo");
            if (modulo == null || modulo.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("message", "El campo modulo es obligatorio."));
            }
            List<Long> endpointIds = null;
            if (request.get("endpointIds") != null) {
                List<?> rawList = (List<?>) request.get("endpointIds");
                endpointIds = rawList.stream().map(o -> Long.valueOf(o.toString())).toList();
            }
            List<Long> frontendPathIds = null;
            if (request.get("frontendPathIds") != null) {
                List<?> rawList = (List<?>) request.get("frontendPathIds");
                frontendPathIds = rawList.stream().map(o -> Long.valueOf(o.toString())).toList();
            }
            Boolean adminOnly = request.get("adminOnly") != null ? (Boolean) request.get("adminOnly") : false;
            String currentUsername = (auth != null) ? auth.getName() : null;
            PermisoResponseDTO updated = permisoService.updatePermisoWithEndpoints(id, modulo, endpointIds, frontendPathIds, adminOnly, currentUsername);
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> togglePermisoStatus(@PathVariable Long id) {
        try {
            permisoService.togglePermisoStatus(id);
            return ResponseEntity.ok(Map.of("message", "Estado del permiso actualizado correctamente."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}
