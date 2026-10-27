package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.dto.SimulacionCreacionDTO;
import org.example.dto.SimulacionDetalleDTO;
import org.example.dto.SimulacionResumenDTO;
import org.example.service.SimulacionService;
import org.example.service.SimulacionSyncService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/simulaciones")
@RequiredArgsConstructor
public class SimulacionController {

    private final SimulacionService simulacionService;
    private final SimulacionSyncService simulacionSyncService;

    @PostMapping(value = {"/sync", "/webhook"})
    @PreAuthorize("hasRole('ADMIN') or @securityAccessService.hasAccess(authentication)")
    public ResponseEntity<Map<String, Object>> sincronizarCatalogoVR(
            @RequestBody(required = false) org.example.dto.SimulacionGithubJsonDTO catalogoBody
    ) {
        Map<String, Object> resultado;
        if (catalogoBody != null && catalogoBody.getSimulations() != null && !catalogoBody.getSimulations().isEmpty()) {
            resultado = simulacionSyncService.procesarCatalogo(catalogoBody);
        } else {
            resultado = simulacionSyncService.sincronizarCatalogoDesdeGitHub();
        }
        return ResponseEntity.ok(resultado);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SimulacionDetalleDTO> crearSimulacion(
            @RequestBody SimulacionCreacionDTO dto,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        SimulacionDetalleDTO creada = simulacionService.crearSimulacion(dto, username);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<SimulacionResumenDTO>> obtenerTodasSimulaciones(Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        List<SimulacionResumenDTO> list = simulacionService.obtenerTodasSimulaciones(username);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<SimulacionDetalleDTO> obtenerSimulacionPorId(
            @PathVariable Long id,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        SimulacionDetalleDTO detalle = simulacionService.obtenerSimulacionPorId(id, username);
        return ResponseEntity.ok(detalle);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SimulacionDetalleDTO> actualizarSimulacion(
            @PathVariable Long id,
            @RequestBody SimulacionCreacionDTO dto,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        SimulacionDetalleDTO actualizada = simulacionService.actualizarSimulacion(id, dto, username);
        return ResponseEntity.ok(actualizada);
    }
}
