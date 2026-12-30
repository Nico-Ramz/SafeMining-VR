package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.dto.*;
import org.example.service.SimulacionEjecucionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/simulaciones")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("@securityAccessService.hasAccess(authentication)")
public class SimulacionEjecucionController {

    private final SimulacionEjecucionService simulacionEjecucionService;

    @PostMapping("/{id:[0-9]+}/iniciar")
    public ResponseEntity<SimulacionRendirResponseDTO> iniciarIntento(
            @PathVariable Long id,
            @RequestParam(required = false) Long programaCapacitacionId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(simulacionEjecucionService.iniciarIntento(id, programaCapacitacionId, authentication));
    }

    @PostMapping("/finalizar")
    public ResponseEntity<SimulacionResultadoResponseDTO> finalizarIntento(
            @Valid @RequestBody SimulacionResultadoSubmitDTO dto,
            Authentication authentication
    ) {
        return ResponseEntity.ok(simulacionEjecucionService.finalizarIntento(dto, authentication));
    }

    @PostMapping("/sincronizar-offline")
    public ResponseEntity<List<SimulacionResultadoResponseDTO>> sincronizarOffline(
            @RequestBody List<SimulacionResultadoSubmitDTO> list,
            Authentication authentication
    ) {
        return ResponseEntity.ok(simulacionEjecucionService.sincronizarOffline(list, authentication));
    }

    @GetMapping("/intentos/{id:[0-9]+}")
    public ResponseEntity<SimulacionResultadoResponseDTO> obtenerResultadoIntento(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(simulacionEjecucionService.obtenerResultadoIntento(id, authentication));
    }

    @GetMapping("/{id:[0-9]+}/ultimo-resultado")
    public ResponseEntity<SimulacionResultadoResponseDTO> obtenerUltimoResultado(
            @PathVariable Long id,
            @RequestParam(required = false) Long programaCapacitacionId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(simulacionEjecucionService.obtenerUltimoResultado(id, programaCapacitacionId, authentication));
    }
}
