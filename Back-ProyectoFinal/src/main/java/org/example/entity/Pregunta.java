package org.example.entity;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;
import lombok.*;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;
import org.example.security.tenant.SingleTenant;
import org.example.security.tenant.SingleTenantEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "pregunta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Filter(name = "tenantColumnFilter", condition = "empresa_id = :tenantId")
@EntityListeners(SingleTenantEntityListener.class)
@Audited
public class Pregunta implements SingleTenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pregunta")
    private Long idPregunta;

    @Column(name = "enunciado_pregunta", nullable = false, columnDefinition = "TEXT")
    private String enunciadoPregunta;

    @Column(name = "categoria")
    private String categoria;

    @Column(name = "fecha_baja_pregunta")
    private LocalDateTime fechaBajaPregunta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @OneToMany(mappedBy = "pregunta", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private java.util.List<OpcionPregunta> opciones = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "pregunta", fetch = FetchType.LAZY)
    @Builder.Default
    private java.util.List<ExamenPregunta> examenPreguntas = new java.util.ArrayList<>();
}
