package org.example.entity;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "opcion_pregunta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class OpcionPregunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_opcion_pregunta")
    private Long idOpcionPregunta;

    @Column(name = "texto_opcion_pregunta", nullable = false, columnDefinition = "TEXT")
    private String textoOpcionPregunta;

    @Column(name = "es_correcta", nullable = false)
    @Builder.Default
    private Boolean esCorrecta = false;

    @Column(name = "orden_opcion_pregunta")
    private Integer ordenOpcionPregunta;

    @Column(name = "fecha_baja_opcion_pregunta")
    private LocalDateTime fechaBajaOpcionPregunta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pregunta_id", nullable = false)
    private Pregunta pregunta;
}
