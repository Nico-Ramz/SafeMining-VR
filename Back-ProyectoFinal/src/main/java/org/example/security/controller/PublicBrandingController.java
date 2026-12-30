package org.example.security.controller;

import lombok.RequiredArgsConstructor;
import org.example.security.dto.PublicBrandingDto;
import org.example.security.service.GlobalConfigService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/branding")
@RequiredArgsConstructor
public class PublicBrandingController {

    private final GlobalConfigService globalConfigService;

    @GetMapping
    public ResponseEntity<PublicBrandingDto> getBranding() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().mustRevalidate())
                .body(globalConfigService.getPublicBranding());
    }
}
