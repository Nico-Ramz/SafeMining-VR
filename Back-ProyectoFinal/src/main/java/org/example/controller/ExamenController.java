package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.dto.ExamenCreateRequestDTO;
import org.example.dto.ExamenResponseDTO;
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
}
