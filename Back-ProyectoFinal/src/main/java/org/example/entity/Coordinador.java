package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.security.entity.AppUser;
import org.example.security.tenant.SingleTenant;
import org.example.security.tenant.SingleTenantEntityListener;
import org.hibernate.annotations.Filter;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "coordinador")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Filter(name = "tenantColumnFilter", condition = "empresa_id = :tenantId")
@EntityListeners(SingleTenantEntityListener.class)
@Audited
public class Coordinador implements SingleTenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_coordinador")
    private Long idCoordinador;

    @Column(name = "nombre_coordinador", nullable = false)
    private String nombreCoordinador;

    @Column(name = "apellido_coordinador", nullable = false)
    private String apellidoCoordinador;

    @Column(name = "email_coordinador")
    private String emailCoordinador;

    @Column(name = "fecha_alta_coordinador")
    private LocalDateTime fechaAltaCoordinador;

    @Column(name = "fecha_baja_coordinador")
    private LocalDateTime fechaBajaCoordinador;

    @Column(name = "fecha_mod_coordinador")
    private LocalDateTime fechaModCoordinador;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private AppUser usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @Column(name = "firma_digital", columnDefinition = "TEXT")
    private String firmaDigital;

    @Column(name = "cargo_firmante")
    private String cargoFirmante;
}
