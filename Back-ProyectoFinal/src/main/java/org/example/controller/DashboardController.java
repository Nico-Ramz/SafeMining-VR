package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.dashboard.CompanyDashboardDTO;
import org.example.dto.dashboard.CoordinatorDashboardDTO;
import org.example.dto.dashboard.SysAdminDashboardDTO;
import org.example.service.DashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping({"/api/v1/dashboard", "/api/dashboard"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("@securityAccessService.hasAccess(authentication)")
@Tag(name = "Dashboard", description = "Endpoints para paneles de KPIs y estadísticas por rol")
@Slf4j
public class DashboardController {

    private final DashboardService dashboardService;

    private void validarRangoFechas(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'");
        }
    }

    @GetMapping("/sistema")
    @Operation(summary = "Obtener KPIs y estadísticas globales del sistema (SysAdmin)")
    public ResponseEntity<SysAdminDashboardDTO> getSysAdminDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        validarRangoFechas(startDate, endDate);
        log.info("REST: Obteniendo dashboard de SysAdmin. Rango: {} - {}", startDate, endDate);
        return ResponseEntity.ok(dashboardService.getSysAdminDashboard(startDate, endDate));
    }

    @GetMapping("/empresa")
    @Operation(summary = "Obtener KPIs y estadísticas de la empresa (Company Admin)")
    public ResponseEntity<CompanyDashboardDTO> getCompanyDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long empresaId,
            Authentication authentication) {
        validarRangoFechas(startDate, endDate);
        log.info("REST: Obteniendo dashboard de Empresa. Usuario: {}", authentication != null ? authentication.getName() : "anónimo");
        return ResponseEntity.ok(dashboardService.getCompanyDashboard(startDate, endDate, empresaId, authentication));
    }

    @GetMapping("/coordinador")
    @Operation(summary = "Obtener KPIs y programas asignados del coordinador")
    public ResponseEntity<CoordinatorDashboardDTO> getCoordinatorDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Authentication authentication) {
        validarRangoFechas(startDate, endDate);
        log.info("REST: Obteniendo dashboard de Coordinador. Usuario: {}", authentication != null ? authentication.getName() : "anónimo");
        return ResponseEntity.ok(dashboardService.getCoordinatorDashboard(startDate, endDate, authentication));
    }
}
