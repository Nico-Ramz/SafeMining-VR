package org.example.security.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublicBrandingDto {
    private String nombrePlataforma;
    private String razonSocialEmisor;
    private String correoContacto;
    private String logoUrl;
}
