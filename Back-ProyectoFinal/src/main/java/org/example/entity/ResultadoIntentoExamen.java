package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "resultado_intento_examen")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class ResultadoIntentoExamen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resultado_intento_examen")
    private Long idResultadoIntentoExamen;

    @Column(name = "puntaje_resultado_intento_examen")
    private Float puntajeResultadoIntentoExamen;
}
