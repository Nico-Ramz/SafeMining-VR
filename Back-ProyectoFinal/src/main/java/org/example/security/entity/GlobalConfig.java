package org.example.security.entity;

import jakarta.persistence.*;
import org.example.entity.BaseTenantEntity;
import org.hibernate.envers.Audited;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "global_config")
@Audited
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GlobalConfig extends BaseTenantEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer jwtDurationMinutes;

    @Column(nullable = false)
    private Integer maxLoginAttempts;

    @Column(nullable = false)
    private Integer lockDurationMinutes;

    @Column(name = "nombre_plataforma")
    private String nombrePlataforma;

    @Column(name = "razon_social_emisor")
    private String razonSocialEmisor;

    @Column(name = "correo_contacto")
    private String correoContacto;

    @Column(name = "mail_password")
    private String mailPassword;

    @Column(name = "logo_url", columnDefinition = "TEXT")
    private String logoUrl;

    public String getNombrePlataforma() {
        return (nombrePlataforma != null && !nombrePlataforma.isBlank()) ? nombrePlataforma : "SafeMining VR";
    }

    public String getRazonSocialEmisor() {
        return (razonSocialEmisor != null && !razonSocialEmisor.isBlank()) ? razonSocialEmisor : "SafeMining Corp.";
    }

    public String getCorreoContacto() {
        return (correoContacto != null && !correoContacto.isBlank()) ? correoContacto : "admin@safemining.com";
    }
}
