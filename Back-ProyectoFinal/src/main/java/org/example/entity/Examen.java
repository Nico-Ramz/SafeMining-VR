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
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "examen")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Filter(name = "tenantColumnFilter", condition = "empresa_id = :tenantId")
@EntityListeners(SingleTenantEntityListener.class)
@Audited
public class Examen implements SingleTenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_examen")
    private Long idExamen;

    @Column(name = "nombre_examen", nullable = false)
    private String nombreExamen;

    @Column(name = "descripcion_examen", columnDefinition = "TEXT")
    private String descripcionExamen;

    @Column(name = "categoria_examen")
    private String categoriaExamen;

    @Column(name = "activo_examen")
    @Builder.Default
    private Boolean activoExamen = true;

    @Column(name = "version_examen")
    @Builder.Default
    private Integer versionExamen = 1;

    @Column(name = "tiempo_limite_examen")
    private Integer tiempoLimiteExamen;

    @Column(name = "orden_aleatorio")
    @Builder.Default
    private Boolean ordenAleatorio = false;

    @Column(name = "cantidad_preguntas")
    private Integer cantidadPreguntas;

    @Column(name = "fecha_baja_examen")
    private LocalDateTime fechaBajaExamen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @OneToMany(mappedBy = "examen", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<ExamenPregunta> examenPreguntas = new ArrayList<>();

    @OneToMany(mappedBy = "examen", fetch = FetchType.LAZY)
    @Builder.Default
    private List<ProgramaExamen> programaExamenes = new ArrayList<>();
}
