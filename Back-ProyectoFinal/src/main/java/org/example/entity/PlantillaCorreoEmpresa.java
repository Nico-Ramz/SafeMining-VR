package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.enums.TipoCorreo;
import org.example.security.tenant.SingleTenant;
import org.example.security.tenant.SingleTenantEntityListener;
import org.hibernate.annotations.Filter;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "plantilla_correo_empresa", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"empresa_id", "tipo_correo"})
})
@Filter(name = "tenantColumnFilter", condition = "empresa_id = :tenantId")
@EntityListeners(SingleTenantEntityListener.class)
@Audited
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlantillaCorreoEmpresa implements SingleTenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_correo", nullable = false, length = 60)
    private TipoCorreo tipoCorreo;

    @Column(name = "asunto", nullable = false, columnDefinition = "TEXT")
    private String asunto;

    @Column(name = "titulo_encabezado", nullable = false, columnDefinition = "TEXT")
    private String tituloEncabezado;

    @Column(name = "cuerpo_html", nullable = false, columnDefinition = "TEXT")
    private String cuerpoHtml;

    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;
}
