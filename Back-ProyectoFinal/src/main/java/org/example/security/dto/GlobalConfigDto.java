package org.example.security.dto;

import lombok.Data;

@Data
public class GlobalConfigDto {
    private Long id;
    private Integer jwtDurationMinutes;
    private Integer maxLoginAttempts;
    private Integer lockDurationMinutes;
    private String nombrePlataforma;
    private String razonSocialEmisor;
    private String correoContacto;
    private String mailPassword;
    private Boolean hasMailPassword;
    private String logoUrl;
}
