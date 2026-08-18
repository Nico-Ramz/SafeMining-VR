package org.example.security.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.security.dto.AssignEndpointsToPermisoRequest;
import org.example.security.dto.PermisoEndpointResponseDTO;
import org.example.security.service.PermisoEndpointService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/security/permiso-endpoints")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("hasRole('ADMIN') or @securityAccessService.hasAccess(authentication)")
public class PermisoEndpointController {

    private final PermisoEndpointService permisoEndpointService;

    @PostMapping("/assign")
    public ResponseEntity<?> assignEndpointsToPermiso(@Valid @RequestBody AssignEndpointsToPermisoRequest request,
                                                      Authentication auth) {
        try {
            String currentUsername = (auth != null) ? auth.getName() : null;
            List<PermisoEndpointResponseDTO> result = permisoEndpointService.assignEndpointsToPermiso(request, currentUsername);
            return ResponseEntity.status(HttpStatus.CREATED).body(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/permiso/{permisoId}/endpoint/{endpointId}")
    public ResponseEntity<?> removeEndpointFromPermiso(@PathVariable Long permisoId,
                                                       @PathVariable Long endpointId,
                                                       Authentication auth) {
        try {
            String currentUsername = (auth != null) ? auth.getName() : null;
            PermisoEndpointResponseDTO result = permisoEndpointService.removeEndpointFromPermiso(permisoId, endpointId, currentUsername);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/permiso/{permisoId}")
    public ResponseEntity<?> getEndpointsByPermisoId(@PathVariable Long permisoId) {
        try {
            List<PermisoEndpointResponseDTO> list = permisoEndpointService.getEndpointsByPermisoId(permisoId);
            return ResponseEntity.ok(list);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/endpoint/{endpointId}")
    public ResponseEntity<?> getPermisosByEndpointId(@PathVariable Long endpointId) {
        try {
            List<PermisoEndpointResponseDTO> list = permisoEndpointService.getPermisosByEndpointId(endpointId);
            return ResponseEntity.ok(list);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
        }
    }
}
