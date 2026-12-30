package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.security.tenant.SingleTenant;
import org.example.security.tenant.SingleTenantEntityListener;
import org.hibernate.annotations.Filter;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "plantilla_certificado_empresa")
@Filter(name = "tenantColumnFilter", condition = "empresa_id = :tenantId")
@EntityListeners(SingleTenantEntityListener.class)
@Audited
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlantillaCertificadoEmpresa implements SingleTenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(name = "titulo", nullable = false)
    private String titulo;

    @Column(name = "subtitulo", columnDefinition = "TEXT")
    private String subtitulo;

    @Column(name = "texto_acreditacion", columnDefinition = "TEXT")
    private String textoAcreditacion;

    @Column(name = "pie_pagina", columnDefinition = "TEXT")
    private String piePagina;

    @Column(name = "logo_url", columnDefinition = "TEXT")
    private String logoUrl;

    @Column(name = "firma1_nombre")
    private String firma1Nombre;

    @Column(name = "firma1_cargo")
    private String firma1Cargo;

    @Column(name = "firma1_imagen", columnDefinition = "TEXT")
    private String firma1Imagen;

    @Column(name = "firma2_nombre")
    private String firma2Nombre;

    @Column(name = "firma2_cargo")
    private String firma2Cargo;

    @Column(name = "firma2_imagen", columnDefinition = "TEXT")
    private String firma2Imagen;

    @Column(name = "sello_texto")
    private String selloTexto;

    @Column(name = "mostrar_nota")
    @Builder.Default
    private Boolean mostrarNota = true;

    @Column(name = "mostrar_fecha")
    @Builder.Default
    private Boolean mostrarFecha = true;

    @Column(name = "mostrar_codigo_validacion")
    @Builder.Default
    private Boolean mostrarCodigoValidacion = true;

    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;
}
