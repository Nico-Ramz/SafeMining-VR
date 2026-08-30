package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.dto.SimulacionCreacionDTO;
import org.example.dto.SimulacionDetalleDTO;
import org.example.dto.SimulacionResumenDTO;
import org.example.service.SimulacionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/simulaciones")
@RequiredArgsConstructor
public class SimulacionController {

    private final SimulacionService simulacionService;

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
    public ResponseEntity<List<SimulacionResumenDTO>> obtenerTodasSimulaciones() {
        List<SimulacionResumenDTO> list = simulacionService.obtenerTodasSimulaciones();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<SimulacionDetalleDTO> obtenerSimulacionPorId(@PathVariable Long id) {
        SimulacionDetalleDTO detalle = simulacionService.obtenerSimulacionPorId(id);
        return ResponseEntity.ok(detalle);
    }
}
