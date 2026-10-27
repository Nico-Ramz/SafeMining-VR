package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.reportes.ReporteEmpleadoDTO;
import org.example.dto.reportes.ReporteGlobalDTO;
import org.example.dto.reportes.ReporteProgramaDTO;
import org.example.service.ReportesService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping({"/api/v1/reportes", "/api/reportes"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("@securityAccessService.hasAccess(authentication)")
@Tag(name = "Reportes", description = "Endpoints para visualización y exportación de reportes tabulares y globales")
@Slf4j
public class ReportesController {

    private final ReportesService reportesService;

    // =========================================================================
    // 1. REPORTE EMPLEADOS (RF01 & RF03)
    // =========================================================================

    @GetMapping("/empleados")
    @Operation(summary = "Obtener reporte de desempeño por empleado")
    public ResponseEntity<List<ReporteEmpleadoDTO>> obtenerReporteEmpleados(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            Authentication authentication) {
        validarRangoFechas(fechaInicio, fechaFin);
        log.info("REST: Obteniendo reporte de empleados. Filtros: search={}, estado={}, fechaInicio={}, fechaFin={}",
                search, estado, fechaInicio, fechaFin);
        return ResponseEntity.ok(reportesService.obtenerReporteEmpleados(search, estado, fechaInicio, fechaFin, authentication));
    }

    @GetMapping("/empleados/export")
    @Operation(summary = "Exportar reporte de desempeño por empleado (CSV o PDF)")
    public ResponseEntity<byte[]> exportarReporteEmpleados(
            @RequestParam(defaultValue = "pdf") String format,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            Authentication authentication) {
        validarRangoFechas(fechaInicio, fechaFin);
        log.info("REST: Exportando reporte de empleados en formato: {}. Filtros: search={}, estado={}, fechaInicio={}, fechaFin={}",
                format, search, estado, fechaInicio, fechaFin);
        byte[] fileBytes = reportesService.exportarReporteEmpleados(format, search, estado, fechaInicio, fechaFin, authentication);
        return buildFileResponse(fileBytes, "reporte_empleados", format);
    }

    // =========================================================================
    // 2. REPORTE PROGRAMAS (RF02 & RF03)
    // =========================================================================

    @GetMapping("/programas")
    @Operation(summary = "Obtener reporte consolidado por programa de capacitación")
    public ResponseEntity<List<ReporteProgramaDTO>> obtenerReporteProgramas(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            Authentication authentication) {
        validarRangoFechas(fechaInicio, fechaFin);
        log.info("REST: Obteniendo reporte consolidado de programas. Filtros: search={}, estado={}, fechaInicio={}, fechaFin={}",
                search, estado, fechaInicio, fechaFin);
        return ResponseEntity.ok(reportesService.obtenerReporteProgramas(search, estado, fechaInicio, fechaFin, authentication));
    }

    @GetMapping("/programas/export")
    @Operation(summary = "Exportar reporte consolidado por programa (CSV o PDF)")
    public ResponseEntity<byte[]> exportarReporteProgramas(
            @RequestParam(defaultValue = "pdf") String format,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            Authentication authentication) {
        validarRangoFechas(fechaInicio, fechaFin);
        log.info("REST: Exportando reporte de programas en formato: {}. Filtros: search={}, estado={}, fechaInicio={}, fechaFin={}",
                format, search, estado, fechaInicio, fechaFin);
        byte[] fileBytes = reportesService.exportarReporteProgramas(format, search, estado, fechaInicio, fechaFin, authentication);
        return buildFileResponse(fileBytes, "reporte_programas", format);
    }

    // =========================================================================
    // 3. REPORTE GLOBAL SYSADMIN (RF04 & RF05 & RF03)
    // =========================================================================

    private void validarRangoFechas(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'");
        }
    }

    @GetMapping("/global")
    @Operation(summary = "Obtener reporte global de uso de la plataforma (SysAdmin)")
    public ResponseEntity<ReporteGlobalDTO> obtenerReporteGlobal(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) Long empresaId,
            @RequestParam(required = false) String categoria) {
        validarRangoFechas(fechaInicio, fechaFin);
        log.info("REST: Obteniendo reporte global. Filtros: inicio={}, fin={}, empresaId={}, categoria={}",
                fechaInicio, fechaFin, empresaId, categoria);
        return ResponseEntity.ok(reportesService.obtenerReporteGlobal(fechaInicio, fechaFin, empresaId, categoria));
    }

    @GetMapping("/global/export")
    @Operation(summary = "Exportar reporte global de uso (CSV o PDF)")
    public ResponseEntity<byte[]> exportarReporteGlobal(
            @RequestParam(defaultValue = "pdf") String format,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) Long empresaId,
            @RequestParam(required = false) String categoria) {
        validarRangoFechas(fechaInicio, fechaFin);
        log.info("REST: Exportando reporte global en formato: {}", format);
        byte[] fileBytes = reportesService.exportarReporteGlobal(format, fechaInicio, fechaFin, empresaId, categoria);
        return buildFileResponse(fileBytes, "reporte_global", format);
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================

    private ResponseEntity<byte[]> buildFileResponse(byte[] content, String filenamePrefix, String format) {
        boolean isCsv = "csv".equalsIgnoreCase(format);
        MediaType mediaType = isCsv
                ? MediaType.parseMediaType("text/csv; charset=UTF-8")
                : MediaType.APPLICATION_PDF;
        String extension = isCsv ? ".csv" : ".pdf";
        String filename = filenamePrefix + extension;

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(mediaType)
                .body(content);
    }
}
