package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.dto.PreguntaRequestDTO;
import org.example.dto.PreguntaResponseDTO;
import org.example.service.PreguntaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/preguntas")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@org.springframework.security.access.prepost.PreAuthorize("@securityAccessService.hasAccess(authentication)")
public class PreguntaController {

    private final PreguntaService preguntaService;

    @GetMapping
    public ResponseEntity<List<PreguntaResponseDTO>> findAllActive() {
        return ResponseEntity.ok(preguntaService.findAllActive());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PreguntaResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(preguntaService.findById(id));
    }

    @PostMapping
    public ResponseEntity<PreguntaResponseDTO> create(@Valid @RequestBody PreguntaRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(preguntaService.createPregunta(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PreguntaResponseDTO> update(@PathVariable Long id, @Valid @RequestBody PreguntaRequestDTO dto) {
        return ResponseEntity.ok(preguntaService.updatePregunta(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<PreguntaResponseDTO> delete(@PathVariable Long id) {
        return ResponseEntity.ok(preguntaService.deletePregunta(id));
    }
}
