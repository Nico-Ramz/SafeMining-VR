package org.example.security.service;

import lombok.RequiredArgsConstructor;
import org.example.security.dto.GlobalConfigDto;
import org.example.security.entity.GlobalConfig;
import org.example.security.repository.GlobalConfigRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GlobalConfigService {

    private final GlobalConfigRepository globalConfigRepository;

    @Cacheable(value = "globalConfig")
    public GlobalConfig getGlobalConfig() {
        return globalConfigRepository.findAll().stream()
                .findFirst()
                .orElseThrow(() -> new RuntimeException("GlobalConfig no ha sido inicializada en el DataInitializer"));
    }

    @Transactional
    @CacheEvict(value = "globalConfig", allEntries = true)
    public GlobalConfigDto updateConfig(GlobalConfigDto dto) {
        GlobalConfig config = getGlobalConfig();
        
        config.setJwtDurationMinutes(dto.getJwtDurationMinutes());
        config.setMaxLoginAttempts(dto.getMaxLoginAttempts());
        config.setLockDurationMinutes(dto.getLockDurationMinutes());
        
        GlobalConfig saved = globalConfigRepository.save(config);
        
        GlobalConfigDto result = new GlobalConfigDto();
        result.setId(saved.getId());
        result.setJwtDurationMinutes(saved.getJwtDurationMinutes());
        result.setMaxLoginAttempts(saved.getMaxLoginAttempts());
        result.setLockDurationMinutes(saved.getLockDurationMinutes());
        return result;
    }
}
