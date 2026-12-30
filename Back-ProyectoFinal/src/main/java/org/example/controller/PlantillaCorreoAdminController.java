package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.dto.PlantillaCorreoDTO;
import org.example.enums.TipoCorreo;
import org.example.service.PlantillaCorreoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/plantillas-correo")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("@securityAccessService.hasAccess(authentication)")
public class PlantillaCorreoAdminController {

    private final PlantillaCorreoService plantillaCorreoService;

    @GetMapping
    public ResponseEntity<List<PlantillaCorreoDTO>> getPlantillasBase() {
        return ResponseEntity.ok(plantillaCorreoService.getPlantillasBase());
    }

    @GetMapping("/{tipo}")
    public ResponseEntity<PlantillaCorreoDTO> getPlantillaBase(@PathVariable TipoCorreo tipo) {
        return ResponseEntity.ok(plantillaCorreoService.getPlantillaBase(tipo));
    }

    @PutMapping("/{tipo}")
    public ResponseEntity<PlantillaCorreoDTO> updatePlantillaBase(
            @PathVariable TipoCorreo tipo,
            @RequestBody PlantillaCorreoDTO dto) {
        if (dto.getAsunto() == null || dto.getAsunto().trim().isEmpty() ||
            dto.getTituloEncabezado() == null || dto.getTituloEncabezado().trim().isEmpty() ||
            dto.getCuerpoHtml() == null || dto.getCuerpoHtml().trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(plantillaCorreoService.updatePlantillaBase(tipo, dto));
    }
}
