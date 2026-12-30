package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.security.tenant.SingleTenant;
import org.example.security.tenant.SingleTenantEntityListener;
import org.hibernate.annotations.Filter;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "certificado")
@Filter(name = "tenantColumnFilter", condition = "empresa_id = :tenantId")
@EntityListeners(SingleTenantEntityListener.class)
@Audited
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Certificado implements SingleTenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_certificado")
    private Long idCertificado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_capacitado_programa", nullable = false, unique = true)
    private CapacitadoPrograma capacitadoPrograma;

    @Column(name = "codigo_validacion", nullable = false, unique = true)
    private String codigoValidacion;

    @Column(name = "ruta_archivo_pdf", nullable = false, length = 500)
    private String rutaArchivoPdf;

    @Column(name = "hash_sha256", length = 64)
    private String hashSha256;

    @Column(name = "nota_final")
    private Float notaFinal;

    @Column(name = "fecha_emision", nullable = false)
    private LocalDateTime fechaEmision;

    @Column(name = "nombre_empleado")
    private String nombreEmpleado;

    @Column(name = "nombre_programa")
    private String nombrePrograma;
}
