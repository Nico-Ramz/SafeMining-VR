package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.dto.PlantillaCertificadoDTO;
import org.example.service.PlantillaCertificadoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/plantilla-certificado")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("@securityAccessService.hasAccess(authentication)")
public class PlantillaCertificadoAdminController {

    private final PlantillaCertificadoService plantillaCertificadoService;

    @GetMapping
    public ResponseEntity<PlantillaCertificadoDTO> getPlantillaBase() {
        return ResponseEntity.ok(plantillaCertificadoService.getPlantillaBase());
    }

    @PutMapping
    public ResponseEntity<PlantillaCertificadoDTO> updatePlantillaBase(@RequestBody PlantillaCertificadoDTO dto) {
        if (dto.getTitulo() == null || dto.getTitulo().trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(plantillaCertificadoService.updatePlantillaBase(dto));
    }
}
