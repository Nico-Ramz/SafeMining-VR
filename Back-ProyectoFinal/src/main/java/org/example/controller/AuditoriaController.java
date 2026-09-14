package org.example.controller;

import org.example.service.AuditoriaService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auditoria")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    public AuditoriaController(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    // Un único endpoint para todos. 
    // HibernateFilterAspect se encargará de interceptar y filtrar por la empresa actual
    // si el usuario NO es ROLE_ADMIN.
    @GetMapping
    @PreAuthorize("@securityAccessService.hasAccess(authentication)")
    public ResponseEntity<List<AuditoriaService.AuditRecordResponse>> getAudit(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String responsible) {
        return ResponseEntity.ok(auditoriaService.obtenerHistorial(from, to, eventType, entityType, responsible));
    }

    @GetMapping("/{recordId}/detalle")
    @PreAuthorize("@securityAccessService.hasAccess(authentication)")
    public ResponseEntity<AuditoriaService.AuditDetailResponse> getDetalleAuditoria(
            @org.springframework.web.bind.annotation.PathVariable String recordId) {
        return ResponseEntity.ok(auditoriaService.obtenerDetalleAuditoria(recordId));
    }
}
