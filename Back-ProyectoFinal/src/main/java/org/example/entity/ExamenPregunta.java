package org.example.entity;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "examen_pregunta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class ExamenPregunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_examen_pregunta")
    private Long idExamenPregunta;

    @Column(name = "ponderacion_examen_pregunta")
    private Float ponderacionExamenPregunta;

    @Column(name = "orden_examen_pregunta")
    private Integer ordenExamenPregunta;

    @Column(name = "es_fija")
    @Builder.Default
    private Boolean esFija = false;

    @Column(name = "fecha_inicio_examen_pregunta")
    private LocalDateTime fechaInicioExamenPregunta;

    @Column(name = "fecha_baja_examen_pregunta")
    private LocalDateTime fechaBajaExamenPregunta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "examen_id", nullable = false)
    private Examen examen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pregunta_id", nullable = false)
    private Pregunta pregunta;
}
