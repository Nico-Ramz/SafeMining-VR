package org.example.security.controller;

import lombok.RequiredArgsConstructor;
import org.example.security.dto.FrontendPathDto;
import org.example.security.service.FrontendPathService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/paths")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class FrontendPathController {

    private final FrontendPathService frontendPathService;

    @GetMapping("/my-paths")
    public ResponseEntity<?> getMyPaths(@RequestParam String role, Authentication auth) {
        if (auth == null) {
            return ResponseEntity.status(401).body("No autenticado");
        }

        // Verificar que el usuario tenga realmente el rol solicitado
        boolean hasRole = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> a.equals(role));

        if (!hasRole) {
            return ResponseEntity.status(403).body("No tienes permiso para acceder a este rol");
        }

        List<FrontendPathDto> paths = frontendPathService.getPathsByRole(role);
        return ResponseEntity.ok(paths);
    }

    @GetMapping
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN') or @securityAccessService.hasAccess(authentication)")
    public ResponseEntity<List<FrontendPathDto>> getAllPaths() {
        return ResponseEntity.ok(frontendPathService.getAllPaths());
    }

    @PostMapping("/sync")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN') or @securityAccessService.hasAccess(authentication)")
    public ResponseEntity<?> syncPaths(@RequestBody List<String> paths) {
        frontendPathService.syncPaths(paths);
        return ResponseEntity.ok("Paths sincronizados correctamente");
    }
}
