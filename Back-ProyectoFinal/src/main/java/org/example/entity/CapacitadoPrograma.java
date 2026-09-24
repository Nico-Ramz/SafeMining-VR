package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.security.entity.AppUser;
import org.hibernate.envers.Audited;
import org.hibernate.envers.RelationTargetAuditMode;

import java.time.LocalDateTime;

@Entity
@Table(name = "capacitado_programa")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class CapacitadoPrograma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_capacitado_programa")
    private Long idCapacitadoPrograma;

    @Column(name = "nota_final_capacitado_p")
    private Float notaFinalCapacitadoP;

    @Column(name = "nota_simulacion")
    private Float notaSimulacion;

    @Column(name = "nota_examen")
    private Float notaExamen;

    @Column(name = "fecha_inicio_capacitado_p")
    private LocalDateTime fechaInicioCapacitadoP;

    @Column(name = "fecha_fin_capacitado_p")
    private LocalDateTime fechaFinCapacitadoP;

    @Column(name = "fecha_baja_capacitado_p")
    private LocalDateTime fechaBajaCapacitadoP;

    @Column(name = "revision_habilitada")
    private Boolean revisionHabilitada;

    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "estado_capacitado_programa_id")
    private EstadoCapacitadoPrograma estadoCapacitadoPrograma;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "programa_id", nullable = false)
    private Programa programa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "capacitado_id", nullable = false)
    private Capacitado capacitado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asignado_por_id")
    private AppUser asignadoPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "revocado_por_id")
    private AppUser revocadoPor;
}
