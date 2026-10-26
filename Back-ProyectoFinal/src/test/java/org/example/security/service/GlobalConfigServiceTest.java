package org.example.security.service;

import org.example.security.dto.GlobalConfigDto;
import org.example.security.dto.PublicBrandingDto;
import org.example.security.entity.GlobalConfig;
import org.example.security.repository.GlobalConfigRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GlobalConfigServiceTest {

    @Mock
    private GlobalConfigRepository globalConfigRepository;

    @InjectMocks
    private GlobalConfigService globalConfigService;

    private GlobalConfig sampleConfig;

    @BeforeEach
    void setUp() {
        sampleConfig = GlobalConfig.builder()
                .id(1L)
                .jwtDurationMinutes(1440)
                .maxLoginAttempts(5)
                .lockDurationMinutes(15)
                .nombrePlataforma("SafeMining VR")
                .razonSocialEmisor("SafeMining Corp.")
                .correoContacto("admin@safemining.com")
                .logoUrl("https://example.com/logo.png")
                .build();
    }

    @Test
    @DisplayName("getGlobalConfig retorna la configuración persistida")
    void getGlobalConfig_retornaConfiguracion() {
        when(globalConfigRepository.findAll()).thenReturn(List.of(sampleConfig));

        GlobalConfig result = globalConfigService.getGlobalConfig();

        assertThat(result).isNotNull();
        assertThat(result.getNombrePlataforma()).isEqualTo("SafeMining VR");
        assertThat(result.getRazonSocialEmisor()).isEqualTo("SafeMining Corp.");
        assertThat(result.getCorreoContacto()).isEqualTo("admin@safemining.com");
    }

    @Test
    @DisplayName("getPublicBranding expone los datos institucionales y de marca")
    void getPublicBranding_retornaDatosInstitucionales() {
        when(globalConfigRepository.findAll()).thenReturn(List.of(sampleConfig));

        PublicBrandingDto branding = globalConfigService.getPublicBranding();

        assertThat(branding).isNotNull();
        assertThat(branding.getNombrePlataforma()).isEqualTo("SafeMining VR");
        assertThat(branding.getRazonSocialEmisor()).isEqualTo("SafeMining Corp.");
        assertThat(branding.getCorreoContacto()).isEqualTo("admin@safemining.com");
        assertThat(branding.getLogoUrl()).isEqualTo("https://example.com/logo.png");
    }

    @Test
    @DisplayName("updateConfig actualiza tanto ajustes de seguridad como datos institucionales")
    void updateConfig_actualizaCorrectamente() {
        when(globalConfigRepository.findAll()).thenReturn(List.of(sampleConfig));
        when(globalConfigRepository.saveAndFlush(any(GlobalConfig.class))).thenAnswer(invocation -> invocation.getArgument(0));

        GlobalConfigDto updateDto = new GlobalConfigDto();
        updateDto.setNombrePlataforma("GeoTraining VR");
        updateDto.setRazonSocialEmisor("GeoMining Systems S.A.");
        updateDto.setCorreoContacto("soporte@geomining.com");
        updateDto.setLogoUrl("data:image/png;base64,iVBORw0KGgoAAAANSUhEUg==");
        updateDto.setJwtDurationMinutes(720);
        updateDto.setMaxLoginAttempts(3);
        updateDto.setLockDurationMinutes(20);

        GlobalConfigDto result = globalConfigService.updateConfig(updateDto);

        assertThat(result.getNombrePlataforma()).isEqualTo("GeoTraining VR");
        assertThat(result.getRazonSocialEmisor()).isEqualTo("GeoMining Systems S.A.");
        assertThat(result.getCorreoContacto()).isEqualTo("soporte@geomining.com");
        assertThat(result.getLogoUrl()).isEqualTo("data:image/png;base64,iVBORw0KGgoAAAANSUhEUg==");
        assertThat(result.getJwtDurationMinutes()).isEqualTo(720);
        verify(globalConfigRepository).saveAndFlush(any(GlobalConfig.class));
    }
}
