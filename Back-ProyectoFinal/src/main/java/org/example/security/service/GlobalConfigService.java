package org.example.security.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.security.dto.GlobalConfigDto;
import org.example.security.entity.GlobalConfig;
import org.example.security.repository.GlobalConfigRepository;
import org.example.security.dto.PublicBrandingDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class GlobalConfigService {

    private final GlobalConfigRepository globalConfigRepository;

    @Autowired(required = false)
    private CacheManager cacheManager;

    @Transactional
    @Cacheable(value = "globalConfig")
    public GlobalConfig getGlobalConfig() {
        try {
            return globalConfigRepository.findTopByOrderByIdAsc()
                    .or(() -> globalConfigRepository.findAll().stream().findFirst())
                    .orElseGet(() -> {
                        GlobalConfig defaultConfig = GlobalConfig.builder()
                                .jwtDurationMinutes(1440)
                                .maxLoginAttempts(5)
                                .lockDurationMinutes(15)
                                .nombrePlataforma("SafeMining VR")
                                .razonSocialEmisor("SafeMining Corp.")
                                .correoContacto("admin@safemining.com")
                                .build();
                        return globalConfigRepository.saveAndFlush(defaultConfig);
                    });
        } catch (Exception e) {
            log.error("Error al recuperar la configuracion global desde la base de datos: {}", e.getMessage(), e);
            return GlobalConfig.builder()
                    .jwtDurationMinutes(1440)
                    .maxLoginAttempts(5)
                    .lockDurationMinutes(15)
                    .nombrePlataforma("SafeMining VR")
                    .razonSocialEmisor("SafeMining Corp.")
                    .correoContacto("admin@safemining.com")
                    .build();
        }
    }

    public PublicBrandingDto getPublicBranding() {
        GlobalConfig config = getGlobalConfig();
        return PublicBrandingDto.builder()
                .nombrePlataforma(config.getNombrePlataforma())
                .razonSocialEmisor(config.getRazonSocialEmisor())
                .correoContacto(config.getCorreoContacto())
                .logoUrl(config.getLogoUrl())
                .build();
    }

    public GlobalConfigDto toDto(GlobalConfig config) {
        GlobalConfigDto dto = new GlobalConfigDto();
        dto.setId(config.getId());
        dto.setJwtDurationMinutes(config.getJwtDurationMinutes());
        dto.setMaxLoginAttempts(config.getMaxLoginAttempts());
        dto.setLockDurationMinutes(config.getLockDurationMinutes());
        dto.setNombrePlataforma(config.getNombrePlataforma());
        dto.setRazonSocialEmisor(config.getRazonSocialEmisor());
        dto.setCorreoContacto(config.getCorreoContacto());
        boolean hasPw = config.getMailPassword() != null && !config.getMailPassword().isBlank();
        dto.setHasMailPassword(hasPw);
        dto.setMailPassword(hasPw ? "••••••••" : "");
        dto.setLogoUrl(config.getLogoUrl());
        return dto;
    }

    @Transactional
    @CacheEvict(value = "globalConfig", allEntries = true)
    public GlobalConfigDto updateConfig(GlobalConfigDto dto) {
        GlobalConfig config = getGlobalConfig();
        
        if (dto.getJwtDurationMinutes() != null && dto.getJwtDurationMinutes() > 0) {
            config.setJwtDurationMinutes(dto.getJwtDurationMinutes());
        }
        if (dto.getMaxLoginAttempts() != null && dto.getMaxLoginAttempts() > 0) {
            config.setMaxLoginAttempts(dto.getMaxLoginAttempts());
        }
        if (dto.getLockDurationMinutes() != null && dto.getLockDurationMinutes() > 0) {
            config.setLockDurationMinutes(dto.getLockDurationMinutes());
        }
        if (dto.getNombrePlataforma() != null && !dto.getNombrePlataforma().isBlank()) {
            config.setNombrePlataforma(dto.getNombrePlataforma().trim());
        }
        if (dto.getRazonSocialEmisor() != null && !dto.getRazonSocialEmisor().isBlank()) {
            config.setRazonSocialEmisor(dto.getRazonSocialEmisor().trim());
        }
        if (dto.getCorreoContacto() != null && !dto.getCorreoContacto().isBlank()) {
            config.setCorreoContacto(dto.getCorreoContacto().trim());
        }
        if (dto.getMailPassword() != null) {
            String trimmedPw = dto.getMailPassword().trim();
            if (!trimmedPw.isEmpty() && !trimmedPw.equals("••••••••")) {
                config.setMailPassword(trimmedPw);
            }
        }
        if (dto.getLogoUrl() != null) {
            config.setLogoUrl(dto.getLogoUrl().trim());
        }
        
        GlobalConfig saved = globalConfigRepository.saveAndFlush(config);
        
        if (cacheManager != null && cacheManager.getCache("globalConfig") != null) {
            try {
                cacheManager.getCache("globalConfig").clear();
            } catch (Exception e) {
                log.warn("No se pudo limpiar la cache globalConfig explicitamente: {}", e.getMessage());
            }
        }

        return toDto(saved);
    }
}
