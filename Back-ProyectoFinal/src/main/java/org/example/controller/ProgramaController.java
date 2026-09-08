package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.dto.*;
import org.example.service.ProgramaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/programas")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("@securityAccessService.hasAccess(authentication)")
public class ProgramaController {

    private final ProgramaService programaService;

    @GetMapping
    public ResponseEntity<Page<ProgramaCardResponseDTO>> listarProgramas(
            @RequestParam(required = false) String statusFilter,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size,
            @RequestParam(defaultValue = "idPrograma") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            Authentication authentication
    ) {
        String filter = (statusFilter != null && !statusFilter.isBlank()) ? statusFilter : estado;
        Sort sort = sortDir.equalsIgnoreCase("ASC") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);
        return ResponseEntity.ok(programaService.listarProgramas(filter, search, pageable, authentication));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProgramaResponseDTO> obtenerProgramaPorId(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.obtenerProgramaPorId(id, authentication));
    }

    @PostMapping
    public ResponseEntity<ProgramaResponseDTO> crearPrograma(
            @Valid @RequestBody ProgramaCreateRequestDTO dto,
            Authentication authentication
    ) {
        ProgramaResponseDTO creado = programaService.crearPrograma(dto, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProgramaResponseDTO> actualizarPrograma(
            @PathVariable Long id,
            @RequestBody ProgramaUpdateRequestDTO dto,
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.actualizarPrograma(id, dto, authentication));
    }

    @RequestMapping(value = "/{id}/activar", method = {RequestMethod.POST, RequestMethod.PATCH})
    public ResponseEntity<ProgramaResponseDTO> activarPrograma(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.activarPrograma(id, authentication));
    }

    @RequestMapping(value = "/{id}/cerrar", method = {RequestMethod.POST, RequestMethod.PATCH})
    public ResponseEntity<ProgramaResponseDTO> cerrarPrograma(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.cerrarPrograma(id, authentication));
    }

    @PostMapping("/{id}/clonar")
    public ResponseEntity<ProgramaResponseDTO> clonarPrograma(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(programaService.clonarPrograma(id, authentication));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarPrograma(
            @PathVariable Long id,
            Authentication authentication
    ) {
        programaService.eliminarPrograma(id, authentication);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/progreso")
    public ResponseEntity<List<EmpleadoProgresoDTO>> obtenerProgresoPrograma(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.obtenerProgresoPrograma(id, authentication));
    }

    @GetMapping("/coordinadores-disponibles")
    public ResponseEntity<List<CoordinadorDisponibleDTO>> obtenerCoordinadoresDisponibles(
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.obtenerCoordinadoresDisponibles(authentication));
    }

    @GetMapping({"/catalogo-contenido", "/catalogo-contenidos"})
    public ResponseEntity<CatalogoContenidoResponseDTO> obtenerCatalogoContenido(
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.obtenerCatalogoContenido(authentication));
    }
}
