package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.dto.SimulacionResultadoResponseDTO;
import org.example.dto.SimulacionVrNivelesSubmitDTO;
import org.example.service.SimulacionEjecucionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/result")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("@securityAccessService.hasAccess(authentication)")
public class ResultVrController {

    private final SimulacionEjecucionService simulacionEjecucionService;

    @PostMapping("/{idVr}")
    public ResponseEntity<SimulacionResultadoResponseDTO> registrarResultadoVr(
            @PathVariable("idVr") String idVr,
            @Valid @RequestBody SimulacionVrNivelesSubmitDTO dto,
            Authentication authentication
    ) {
        SimulacionResultadoResponseDTO resultado = simulacionEjecucionService.procesarResultadoVr(idVr, dto, authentication);
        return ResponseEntity.ok(resultado);
    }
}
