package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "eleccion_examen")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class EleccionExamen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_eleccion_examen")
    private Long idEleccionExamen;

    @Column(name = "fecha_eleccion_examen")
    private LocalDateTime fechaEleccionExamen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "intento_examen_id", nullable = false)
    private IntentoExamenCapacitado intentoExamenCapacitado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pregunta_id", nullable = false)
    private Pregunta pregunta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "opcion_pregunta_id", nullable = false)
    private OpcionPregunta opcionPregunta;
}
