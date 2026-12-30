package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.security.tenant.SingleTenant;
import org.example.security.tenant.SingleTenantEntityListener;
import org.hibernate.annotations.Filter;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "intento_examen_capacitado")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Filter(name = "tenantColumnFilter", condition = "empresa_id = :tenantId")
@EntityListeners(SingleTenantEntityListener.class)
@Audited
public class IntentoExamenCapacitado implements SingleTenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_intento_examen")
    private Long idIntentoExamen;

    @Column(name = "numero_intento_examen")
    private Integer numeroIntentoExamen;

    @Column(name = "fecha_inicio_iec")
    private LocalDateTime fechaInicioIEC;

    @Column(name = "fecha_fin_iec")
    private LocalDateTime fechaFinIEC;

    @Column(name = "fecha_baja_iec")
    private LocalDateTime fechaBajaIEC;

    @Column(name = "revision_habilitada")
    private Boolean revisionHabilitada;

    @Column(name = "preguntas_seleccionadas_ids", columnDefinition = "TEXT")
    private String preguntasSeleccionadasIds;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "examen_id", nullable = false)
    private Examen examen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "programa_examen_id")
    private ProgramaExamen programaExamen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "capacitado_id", nullable = false)
    private Capacitado capacitado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "estado_intento_examen_id")
    private EstadoIntentoExamen estadoIntentoExamen;

    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "resultado_intento_examen_id")
    private ResultadoIntentoExamen resultadoIntentoExamen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @OneToMany(mappedBy = "intentoExamenCapacitado", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<EleccionExamen> elecciones = new ArrayList<>();
}
