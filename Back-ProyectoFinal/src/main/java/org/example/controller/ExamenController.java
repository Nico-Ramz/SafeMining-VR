package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.dto.*;
import org.example.service.ExamenService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/examenes")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@org.springframework.security.access.prepost.PreAuthorize("@securityAccessService.hasAccess(authentication)")
public class ExamenController {

    private final ExamenService examenService;

    // ==========================================
    // ENDPOINTS ADMINISTRATIVOS (COORDINADOR/ADMIN)
    // ==========================================

    @GetMapping
    public ResponseEntity<List<ExamenResponseDTO>> findAll() {
        return ResponseEntity.ok(examenService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExamenResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(examenService.findById(id));
    }

    @PostMapping
    public ResponseEntity<ExamenResponseDTO> create(@Valid @RequestBody ExamenCreateRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(examenService.createExamen(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ExamenResponseDTO> update(@PathVariable Long id, @Valid @RequestBody ExamenCreateRequestDTO dto) {
        return ResponseEntity.ok(examenService.updateExamen(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ExamenResponseDTO> deleteExamen(@PathVariable Long id) {
        return ResponseEntity.ok(examenService.deleteExamen(id));
    }

    @PostMapping(value = {"/{id}/duplicar", "/{id}/clonar"})
    public ResponseEntity<ExamenResponseDTO> duplicarExamen(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(examenService.clonarExamen(id));
    }

    @PostMapping(value = {"/{id}/desactivar", "/{id}/inactivar"})
    public ResponseEntity<ExamenResponseDTO> desactivarExamen(@PathVariable Long id) {
        return ResponseEntity.ok(examenService.desactivarExamen(id));
    }

    @PostMapping(value = {"/{id}/activar", "/{id}/reactivar"})
    public ResponseEntity<ExamenResponseDTO> activarExamen(@PathVariable Long id) {
        return ResponseEntity.ok(examenService.activarExamen(id));
    }


    // ==========================================
    // ENDPOINTS DE RENDICIÓN DE EXAMEN (ALUMNO)
    // ==========================================

    @PostMapping("/{id}/iniciar-intento")
    public ResponseEntity<ExamenRendirResponseDTO> iniciarIntento(
            @PathVariable Long id,
            @RequestParam(required = false) Long programaExamenId
    ) {
        return ResponseEntity.ok(examenService.iniciarIntento(id, programaExamenId));
    }

    @PostMapping("/{id}/finalizar-intento")
    public ResponseEntity<ExamenResultadoResponseDTO> finalizarIntento(
            @PathVariable Long id,
            @RequestParam(required = false) Long idIntento,
            @Valid @RequestBody ExamenEntregaRequestDTO request
    ) {
        Long intentoId = request.getIdIntento() != null ? request.getIdIntento() : idIntento;
        if (intentoId == null) {
            intentoId = id;
        }
        return ResponseEntity.ok(examenService.finalizarIntento(intentoId, request));
    }

    @GetMapping("/{id}/resultados/{idIntento}")
    public ResponseEntity<ExamenResultadoResponseDTO> obtenerResultado(
            @PathVariable Long id,
            @PathVariable Long idIntento
    ) {
        return ResponseEntity.ok(examenService.obtenerResultado(idIntento));
    }

    @GetMapping("/{id}/ultimo-resultado")
    public ResponseEntity<ExamenResultadoResponseDTO> obtenerUltimoResultado(
            @PathVariable Long id,
            @RequestParam(required = false) Long programaExamenId
    ) {
        return ResponseEntity.ok(examenService.obtenerUltimoResultado(id, programaExamenId));
    }
}
