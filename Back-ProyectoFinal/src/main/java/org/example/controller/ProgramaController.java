package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.dto.*;
import org.example.service.CapacitadoProgramaService;
import org.example.service.CertificadoService;
import org.example.service.ProgramaService;
import org.example.service.ProgresoProgramaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
    private final CapacitadoProgramaService capacitadoProgramaService;
    private final ProgresoProgramaService progresoProgramaService;
    private final CertificadoService certificadoService;
    private final org.example.service.ExamenService examenService;
    private final org.example.service.SimulacionEjecucionService simulacionEjecucionService;

    @GetMapping
    public ResponseEntity<Page<ProgramaCardResponseDTO>> listarProgramas(
            @RequestParam(required = false) String statusFilter,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size,
            @RequestParam(defaultValue = "idPrograma") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            @RequestHeader(value = "X-Current-Role", required = false) String currentRoleHeader,
            Authentication authentication
    ) {
        String filter = (statusFilter != null && !statusFilter.isBlank()) ? statusFilter : estado;
        Sort sort = sortDir.equalsIgnoreCase("ASC") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);
        return ResponseEntity.ok(programaService.listarProgramas(filter, search, pageable, authentication, currentRoleHeader));
    }

    // ==========================================
    // STATIC ENDPOINTS (MUST BE BEFORE /{id})
    // ==========================================

    @GetMapping({"/mi-dashboard", "/mis-programas/dashboard"})
    public ResponseEntity<EmpleadoDashboardDTO> obtenerDashboardEmpleado(
            Authentication authentication
    ) {
        return ResponseEntity.ok(progresoProgramaService.obtenerDashboardEmpleado(authentication));
    }

    @GetMapping("/mis-certificados")
    public ResponseEntity<List<EmpleadoCertificadoDTO>> obtenerMisCertificados(
            Authentication authentication
    ) {
        return ResponseEntity.ok(certificadoService.obtenerMisCertificados(authentication));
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

    @GetMapping({"/mis-programas/{id:[0-9]+}", "/empleado/{id:[0-9]+}"})
    public ResponseEntity<EmpleadoProgramaDetalleDTO> obtenerDetalleProgramaEmpleado(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(progresoProgramaService.obtenerDetalleProgramaEmpleado(id, authentication));
    }

    // ==========================================
    // RESOURCE CRUD ENDPOINTS WITH {id:[0-9]+}
    // ==========================================

    @GetMapping("/{id:[0-9]+}")
    public ResponseEntity<ProgramaResponseDTO> obtenerProgramaPorId(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.obtenerProgramaPorId(id, authentication));
    }

    @PostMapping
    public ResponseEntity<ProgramaResponseDTO> crearPrograma(
            @RequestParam(required = false) Boolean activar,
            @Valid @RequestBody ProgramaCreateRequestDTO dto,
            Authentication authentication
    ) {
        if (activar != null && dto.getActivar() == null) {
            dto.setActivar(activar);
        }
        ProgramaResponseDTO creado = programaService.crearPrograma(dto, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @PutMapping("/{id:[0-9]+}")
    public ResponseEntity<ProgramaResponseDTO> actualizarPrograma(
            @PathVariable Long id,
            @RequestParam(required = false) Boolean activar,
            @RequestBody ProgramaUpdateRequestDTO dto,
            Authentication authentication
    ) {
        if (activar != null && dto.getActivar() == null) {
            dto.setActivar(activar);
        }
        return ResponseEntity.ok(programaService.actualizarPrograma(id, dto, authentication));
    }

    @RequestMapping(value = {"/{id:[0-9]+}/coordinador", "/{id:[0-9]+}/coordinadores"}, method = {RequestMethod.PUT, RequestMethod.POST})
    public ResponseEntity<ProgramaResponseDTO> cambiarCoordinador(
            @PathVariable Long id,
            @Valid @RequestBody CambiarCoordinadorRequestDTO dto,
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.cambiarCoordinador(id, dto, authentication));
    }

    @RequestMapping(value = "/{id:[0-9]+}/activar", method = {RequestMethod.POST, RequestMethod.PATCH})
    public ResponseEntity<ProgramaResponseDTO> activarPrograma(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.activarPrograma(id, authentication));
    }

    @RequestMapping(value = "/{id:[0-9]+}/cerrar", method = {RequestMethod.POST, RequestMethod.PATCH})
    public ResponseEntity<ProgramaResponseDTO> cerrarPrograma(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.cerrarPrograma(id, authentication));
    }

    @RequestMapping(value = "/{id:[0-9]+}/archivar", method = {RequestMethod.POST, RequestMethod.PATCH})
    public ResponseEntity<ProgramaResponseDTO> archivarPrograma(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.archivarPrograma(id, authentication));
    }

    @RequestMapping(value = "/{id:[0-9]+}/desarchivar", method = {RequestMethod.POST, RequestMethod.PATCH})
    public ResponseEntity<ProgramaResponseDTO> desarchivarPrograma(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.desarchivarPrograma(id, authentication));
    }

    @RequestMapping(value = "/{id:[0-9]+}/extender-plazo", method = {RequestMethod.POST, RequestMethod.PATCH})
    public ResponseEntity<ProgramaResponseDTO> extenderPlazo(
            @PathVariable Long id,
            @RequestBody ProgramaFechasDTO dto,
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.extenderPlazo(id, dto, authentication));
    }


    @PostMapping("/{id:[0-9]+}/clonar")
    public ResponseEntity<ProgramaResponseDTO> clonarPrograma(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(programaService.clonarPrograma(id, authentication));
    }

    @DeleteMapping("/{id:[0-9]+}")
    public ResponseEntity<Void> eliminarPrograma(
            @PathVariable Long id,
            Authentication authentication
    ) {
        programaService.eliminarPrograma(id, authentication);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id:[0-9]+}/progreso")
    public ResponseEntity<List<EmpleadoProgresoDTO>> obtenerProgresoPrograma(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(progresoProgramaService.obtenerProgresoPrograma(id, authentication));
    }

    @PutMapping("/{id:[0-9]+}/empleados/{idCapacitado:[0-9]+}/habilitar-revision")
    public ResponseEntity<?> habilitarRevisionExamenEmpleado(
            @PathVariable Long id,
            @PathVariable Long idCapacitado,
            @RequestParam(defaultValue = "true") boolean habilitar,
            @RequestParam(required = false) Long idExamen,
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.habilitarRevisionExamenEmpleado(id, idCapacitado, habilitar, idExamen, authentication));
    }

    @PutMapping("/{id:[0-9]+}/habilitar-revision-todos")
    public ResponseEntity<?> habilitarRevisionExamenTodos(
            @PathVariable Long id,
            @RequestParam(defaultValue = "true") boolean habilitar,
            @RequestParam(required = false) Long idExamen,
            Authentication authentication
    ) {
        return ResponseEntity.ok(programaService.habilitarRevisionExamenTodos(id, habilitar, idExamen, authentication));
    }

    @GetMapping("/{id:[0-9]+}/empleados-asignacion")
    public ResponseEntity<List<EmpleadoAsignacionDTO>> obtenerEmpleadosParaAsignacion(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(capacitadoProgramaService.obtenerEmpleadosParaAsignacion(id, authentication));
    }

    @PostMapping({"/{id:[0-9]+}/asignar", "/{id:[0-9]+}/asignar-individual"})
    public ResponseEntity<AsignacionProgramaResponseDTO> asignarEmpleadosIndividual(
            @PathVariable Long id,
            @Valid @RequestBody AsignarProgramaRequestDTO request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(capacitadoProgramaService.asignarEmpleadosIndividual(id, request, authentication));
    }

    @PostMapping("/{id:[0-9]+}/asignar-masivo")
    public ResponseEntity<AsignacionProgramaResponseDTO> asignarEmpleadosMasivo(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(capacitadoProgramaService.asignarEmpleadosMasivo(id, authentication));
    }

    @PostMapping({"/{id:[0-9]+}/capacitados/{capacitadoId:[0-9]+}/revocar", "/{id:[0-9]+}/revocar/{capacitadoId:[0-9]+}"})
    public ResponseEntity<AsignacionProgramaResponseDTO> revocarAsignacionEmpleado(
            @PathVariable Long id,
            @PathVariable Long capacitadoId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(capacitadoProgramaService.revocarAsignacionEmpleado(id, capacitadoId, authentication));
    }

    @GetMapping(value = {"/{id:[0-9]+}/mi-certificado", "/{id:[0-9]+}/certificado"}, produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> descargarMiCertificado(
            @PathVariable Long id,
            Authentication authentication
    ) {
        byte[] pdf = certificadoService.generarMiCertificadoPDF(id, authentication);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"Certificado_Programa_" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping(value = "/{id:[0-9]+}/capacitados/{capacitadoId:[0-9]+}/certificado", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> descargarCertificado(
            @PathVariable Long id,
            @PathVariable Long capacitadoId,
            Authentication authentication
    ) {
        byte[] pdf = certificadoService.generarCertificadoPDF(id, capacitadoId, authentication);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"Certificado_Capacitacion_" + capacitadoId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping({"/{id:[0-9]+}/capacitados/{capacitadoId:[0-9]+}/habilitar-intentos", "/{id:[0-9]+}/habilitar-intentos/{capacitadoId:[0-9]+}"})
    public ResponseEntity<AsignacionProgramaResponseDTO> habilitarIntentosAdicionales(
            @PathVariable Long id,
            @PathVariable Long capacitadoId,
            @RequestParam(required = false) Long idExamen,
            @RequestParam(required = false) Long idCapacitacion,
            @RequestParam(required = false) Long programaExamenId,
            @RequestParam(required = false) Long programaCapacitacionId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(capacitadoProgramaService.habilitarIntentosAdicionales(
                id, capacitadoId, idExamen, idCapacitacion, programaExamenId, programaCapacitacionId, authentication));
    }

    @GetMapping("/{idPrograma}/capacitados/{idCapacitado}/examenes/{idExamen}/mejor-intento")
    public ResponseEntity<ExamenResultadoResponseDTO> obtenerRevisionMejorIntentoExamen(
            @PathVariable Long idPrograma,
            @PathVariable Long idCapacitado,
            @PathVariable Long idExamen,
            Authentication authentication
    ) {
        return ResponseEntity.ok(examenService.obtenerRevisionMejorIntento(idPrograma, idCapacitado, idExamen, authentication));
    }

    @GetMapping("/{idPrograma}/capacitados/{idCapacitado}/simulaciones/{idCapacitacion}/mejor-intento")
    public ResponseEntity<SimulacionResultadoResponseDTO> obtenerRevisionMejorIntentoSimulacion(
            @PathVariable Long idPrograma,
            @PathVariable Long idCapacitado,
            @PathVariable Long idCapacitacion,
            Authentication authentication
    ) {
        return ResponseEntity.ok(simulacionEjecucionService.obtenerRevisionMejorIntento(idPrograma, idCapacitado, idCapacitacion, authentication));
    }

    @GetMapping("/{idPrograma}/capacitados/{idCapacitado}/examenes/{idExamen}/intentos")
    public ResponseEntity<List<ExamenResultadoResponseDTO>> obtenerRevisionTodosLosIntentosExamen(
            @PathVariable Long idPrograma,
            @PathVariable Long idCapacitado,
            @PathVariable Long idExamen,
            Authentication authentication
    ) {
        return ResponseEntity.ok(examenService.obtenerRevisionTodosLosIntentos(idPrograma, idCapacitado, idExamen, authentication));
    }

    @GetMapping("/{idPrograma}/capacitados/{idCapacitado}/simulaciones/{idCapacitacion}/intentos")
    public ResponseEntity<List<SimulacionResultadoResponseDTO>> obtenerRevisionTodosLosIntentosSimulacion(
            @PathVariable Long idPrograma,
            @PathVariable Long idCapacitado,
            @PathVariable Long idCapacitacion,
            Authentication authentication
    ) {
        return ResponseEntity.ok(simulacionEjecucionService.obtenerRevisionTodosLosIntentos(idPrograma, idCapacitado, idCapacitacion, authentication));
    }
}
