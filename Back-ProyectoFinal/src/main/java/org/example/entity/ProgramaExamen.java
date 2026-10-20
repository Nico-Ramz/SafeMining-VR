package org.example.entity;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "programa_examen")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class ProgramaExamen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_programa_examen")
    private Long idProgramaExamen;

    @Column(name = "ponderacion_examen")
    private Float ponderacionExamen;

    @Column(name = "max_intentos_programa_examen")
    private Integer maxIntentosProgramaExamen;

    @Column(name = "nota_minima_programa_examen")
    private Float notaMinimaProgramaExamen;

    @Column(name = "obligatorio_programa_examen")
    private Boolean obligatorioProgramaExamen;

    @Column(name = "orden_programa_examen")
    private Integer ordenProgramaExamen;

    @Column(name = "politica_revision")
    @Builder.Default
    private String politicaRevision = "AL_FINALIZAR_INTENTOS";

    @Column(name = "preguntas_secuenciales")
    @Builder.Default
    private Boolean preguntasSecuenciales = false;

    @Column(name = "fecha_alta_pe")
    private LocalDateTime fechaAltaPE;

    @Column(name = "fecha_baja_pe")
    private LocalDateTime fechaBajaPE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "examen_id")
    private Examen examen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "programa_id")
    private Programa programa;
}