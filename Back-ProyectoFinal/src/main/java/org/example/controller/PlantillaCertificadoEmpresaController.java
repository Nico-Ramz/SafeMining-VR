package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.dto.PlantillaCertificadoDTO;
import org.example.service.PlantillaCertificadoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/empresa/plantilla-certificado")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("@securityAccessService.hasAccess(authentication)")
public class PlantillaCertificadoEmpresaController {

    private final PlantillaCertificadoService plantillaCertificadoService;

    @GetMapping
    public ResponseEntity<PlantillaCertificadoDTO> getPlantillaEmpresa(Authentication authentication) {
        return ResponseEntity.ok(plantillaCertificadoService.getPlantillaEmpresa(authentication));
    }

    @PutMapping
    public ResponseEntity<PlantillaCertificadoDTO> updatePlantillaEmpresa(
            @RequestBody PlantillaCertificadoDTO dto,
            Authentication authentication) {
        if (dto.getTitulo() == null || dto.getTitulo().trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(plantillaCertificadoService.updatePlantillaEmpresa(dto, authentication));
    }

    @PostMapping("/restaurar-base")
    public ResponseEntity<PlantillaCertificadoDTO> restaurarPlantillaBase(Authentication authentication) {
        return ResponseEntity.ok(plantillaCertificadoService.restaurarPlantillaEmpresa(authentication));
    }
}
