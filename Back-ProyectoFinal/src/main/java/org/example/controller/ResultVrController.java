package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.SimulacionResultadoResponseDTO;
import org.example.dto.SimulacionVrNivelesSubmitDTO;
import org.example.dto.SimulacionVrStatusDTO;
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
@Slf4j
public class ResultVrController {

    private final SimulacionEjecucionService simulacionEjecucionService;

    @GetMapping(value = {"/{idVr}/status", "/{idVr}"})
    public ResponseEntity<SimulacionVrStatusDTO> consultarStatusVr(
            @PathVariable("idVr") String idVr,
            Authentication authentication
    ) {
        log.info("VR Status: Consultando disponibilidad de simulación '{}' para usuario: {}",
                idVr, authentication != null ? authentication.getName() : "anónimo");
        SimulacionVrStatusDTO status = simulacionEjecucionService.consultarStatusVr(idVr, authentication);
        return ResponseEntity.ok(status);
    }

    @PostMapping("/{idVr}")
    public ResponseEntity<SimulacionResultadoResponseDTO> registrarResultadoVr(
            @PathVariable("idVr") String idVr,
            @Valid @RequestBody SimulacionVrNivelesSubmitDTO dto,
            Authentication authentication
    ) {
        log.info("VR Reception: Recibiendo score de visor para simulación '{}' (Usuario: {}) - EPP: {}, Limpieza: {}, LOTO: {}, Duración: {}s",
                idVr, authentication != null ? authentication.getName() : "anónimo",
                dto.getEpp(), dto.getLimpieza(), dto.getLoto(), dto.getDuracionTotal());

        SimulacionResultadoResponseDTO resultado = simulacionEjecucionService.procesarResultadoVr(idVr, dto, authentication);

        log.info("VR Reception: Score procesado con éxito para simulación '{}' - Intento #{}, Nota Final: {}, Estado: {}",
                idVr, resultado.getIdIntentoCapacitacion(), resultado.getPuntajeObtenido(), resultado.getEstado());

        return ResponseEntity.ok(resultado);
    }
}
