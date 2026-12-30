package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "resultado_intento_capacitacion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class ResultadoIntentoCapacitacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resultado_intento_c")
    private Long idResultadoIntentoC;

    @Column(name = "puntaje_resultado_intento_c")
    private Float puntajeResultadoIntentoC;

    @OneToMany(mappedBy = "resultadoIntentoCapacitacion", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<EleccionOpcionCapacitacion> eleccionOpcionCapacitacion = new ArrayList<>();
}
