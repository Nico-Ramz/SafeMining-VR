package org.example.security.controller;

import lombok.RequiredArgsConstructor;
import org.example.security.dto.GlobalConfigDto;
import org.example.security.entity.GlobalConfig;
import org.example.security.service.GlobalConfigService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/global-config")
@RequiredArgsConstructor
@PreAuthorize("@securityAccessService.hasAccess(authentication)")
public class GlobalConfigController {

    private final GlobalConfigService globalConfigService;
    private final org.example.security.service.EmailService emailService;

    @GetMapping
    public ResponseEntity<GlobalConfigDto> getConfig() {
        return ResponseEntity.ok(globalConfigService.toDto(globalConfigService.getGlobalConfig()));
    }

    @PutMapping
    public ResponseEntity<GlobalConfigDto> updateConfig(@RequestBody GlobalConfigDto dto) {
        if (dto.getJwtDurationMinutes() != null && dto.getJwtDurationMinutes() <= 0) {
            return ResponseEntity.badRequest().build();
        }
        if (dto.getMaxLoginAttempts() != null && dto.getMaxLoginAttempts() <= 0) {
            return ResponseEntity.badRequest().build();
        }
        if (dto.getLockDurationMinutes() != null && dto.getLockDurationMinutes() <= 0) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(globalConfigService.updateConfig(dto));
    }

    @PostMapping("/test-email")
    public ResponseEntity<?> testEmailConfig(@RequestBody(required = false) java.util.Map<String, String> body) {
        String testTarget = body != null ? body.get("email") : null;
        String senderEmail = body != null ? body.get("senderEmail") : null;
        String mailPassword = body != null ? body.get("mailPassword") : null;
        String platformName = body != null ? (body.get("nombrePlataforma") != null ? body.get("nombrePlataforma") : body.get("platformName")) : null;
        String issuerName = body != null ? (body.get("razonSocialEmisor") != null ? body.get("razonSocialEmisor") : body.get("issuerName")) : null;
        String logoUrl = body != null ? body.get("logoUrl") : null;
        try {
            emailService.sendTestEmail(testTarget, senderEmail, mailPassword, platformName, issuerName, logoUrl);
            return ResponseEntity.ok(java.util.Map.of("message", "Correo de prueba enviado exitosamente."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", e.getMessage() != null ? e.getMessage() : "Error al conectar o enviar con el servidor SMTP."));
        }
    }
}
