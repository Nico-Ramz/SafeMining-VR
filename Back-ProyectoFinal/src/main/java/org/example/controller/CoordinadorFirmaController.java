package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.CoordinadorFirmaDTO;
import org.example.service.CoordinadorFirmaService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/empresa/coordinadores-firmas")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Tag(name = "Firmas de Coordinadores", description = "Endpoints para que la empresa gestione las firmas y cargos de sus coordinadores")
public class CoordinadorFirmaController {

    private final CoordinadorFirmaService coordinadorFirmaService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_COMPANY', 'ROLE_ADMIN')")
    @Operation(summary = "Listar los coordinadores de la empresa con sus firmas digitales")
    public ResponseEntity<List<CoordinadorFirmaDTO>> listarCoordinadores(Authentication authentication) {
        return ResponseEntity.ok(coordinadorFirmaService.listarCoordinadoresEmpresa(authentication));
    }

    @PutMapping("/{idCoordinador}")
    @PreAuthorize("hasAnyRole('ROLE_COMPANY', 'ROLE_ADMIN')")
    @Operation(summary = "Actualizar la firma digital y cargo de un coordinador")
    public ResponseEntity<CoordinadorFirmaDTO> actualizarFirma(
            @PathVariable Long idCoordinador,
            @RequestBody CoordinadorFirmaDTO dto,
            Authentication authentication) {
        return ResponseEntity.ok(coordinadorFirmaService.actualizarFirmaCoordinador(idCoordinador, dto, authentication));
    }

    @DeleteMapping("/{idCoordinador}/firma")
    @PreAuthorize("hasAnyRole('ROLE_COMPANY', 'ROLE_ADMIN')")
    @Operation(summary = "Eliminar la firma digital de un coordinador")
    public ResponseEntity<Map<String, String>> eliminarFirma(
            @PathVariable Long idCoordinador,
            Authentication authentication) {
        coordinadorFirmaService.eliminarFirmaCoordinador(idCoordinador, authentication);
        return ResponseEntity.ok(Map.of("message", "Firma digital eliminada exitosamente"));
    }
}
