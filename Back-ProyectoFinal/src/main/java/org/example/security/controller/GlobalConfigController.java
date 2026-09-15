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

    @GetMapping
    public ResponseEntity<GlobalConfigDto> getConfig() {
        GlobalConfig config = globalConfigService.getGlobalConfig();
        GlobalConfigDto dto = new GlobalConfigDto();
        dto.setId(config.getId());
        dto.setJwtDurationMinutes(config.getJwtDurationMinutes());
        dto.setMaxLoginAttempts(config.getMaxLoginAttempts());
        dto.setLockDurationMinutes(config.getLockDurationMinutes());
        return ResponseEntity.ok(dto);
    }

    @PutMapping
    public ResponseEntity<GlobalConfigDto> updateConfig(@RequestBody GlobalConfigDto dto) {
        if (dto.getJwtDurationMinutes() == null || dto.getJwtDurationMinutes() <= 0) {
            return ResponseEntity.badRequest().build();
        }
        if (dto.getMaxLoginAttempts() == null || dto.getMaxLoginAttempts() <= 0) {
            return ResponseEntity.badRequest().build();
        }
        if (dto.getLockDurationMinutes() == null || dto.getLockDurationMinutes() <= 0) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(globalConfigService.updateConfig(dto));
    }
}
