package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.dto.NotificacionResponseDTO;
import org.example.service.NotificacionesService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notificaciones")
@RequiredArgsConstructor
public class NotificacionesController {

    private final NotificacionesService notificacionesService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<NotificacionResponseDTO>> getMisNotificaciones(Authentication authentication) {
        String username = authentication.getName();
        return ResponseEntity.ok(notificacionesService.obtenerMisNotificaciones(username));
    }

    @GetMapping("/no-leidas/count")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Long>> getUnreadCount(Authentication authentication) {
        String username = authentication.getName();
        long count = notificacionesService.contarNoLeidas(username);
        return ResponseEntity.ok(Map.of("unreadCount", count));
    }

    @PutMapping("/{id}/leer")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NotificacionResponseDTO> marcarComoLeida(
            @PathVariable Long id,
            Authentication authentication) {
        String username = authentication.getName();
        return ResponseEntity.ok(notificacionesService.marcarComoLeida(id, username));
    }

    @PutMapping("/leer-todas")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> marcarTodasComoLeidas(Authentication authentication) {
        String username = authentication.getName();
        notificacionesService.marcarTodasComoLeidas(username);
        return ResponseEntity.noContent().build();
    }
}

