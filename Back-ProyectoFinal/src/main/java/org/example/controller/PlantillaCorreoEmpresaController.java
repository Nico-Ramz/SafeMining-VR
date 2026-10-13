package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.dto.PlantillaCorreoDTO;
import org.example.enums.TipoCorreo;
import org.example.service.PlantillaCorreoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/empresa/plantillas-correo")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("@securityAccessService.hasAccess(authentication)")
public class PlantillaCorreoEmpresaController {

    private final PlantillaCorreoService plantillaCorreoService;

    @GetMapping
    public ResponseEntity<List<PlantillaCorreoDTO>> getPlantillasEmpresa(Authentication authentication) {
        return ResponseEntity.ok(plantillaCorreoService.getPlantillasEmpresa(authentication));
    }

    @GetMapping("/{tipo}")
    public ResponseEntity<PlantillaCorreoDTO> getPlantillaEmpresa(
            @PathVariable TipoCorreo tipo,
            Authentication authentication) {
        return ResponseEntity.ok(plantillaCorreoService.getPlantillaEmpresa(tipo, authentication));
    }

    @PutMapping("/{tipo}")
    public ResponseEntity<PlantillaCorreoDTO> updatePlantillaEmpresa(
            @PathVariable TipoCorreo tipo,
            @RequestBody PlantillaCorreoDTO dto,
            Authentication authentication) {
        if (dto.getAsunto() == null || dto.getAsunto().trim().isEmpty() ||
            dto.getTituloEncabezado() == null || dto.getTituloEncabezado().trim().isEmpty() ||
            dto.getCuerpoHtml() == null || dto.getCuerpoHtml().trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(plantillaCorreoService.updatePlantillaEmpresa(tipo, dto, authentication));
    }

    @PostMapping("/{tipo}/restaurar-base")
    public ResponseEntity<PlantillaCorreoDTO> restaurarPlantillaBase(
            @PathVariable TipoCorreo tipo,
            Authentication authentication) {
        return ResponseEntity.ok(plantillaCorreoService.restaurarPlantillaEmpresa(tipo, authentication));
    }
}
