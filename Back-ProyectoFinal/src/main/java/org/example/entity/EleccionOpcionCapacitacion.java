package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "eleccion_opcion_capacitacion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class EleccionOpcionCapacitacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_eleccion_oc")
    private Long idEleccionOC;

    @Column(name = "fecha_ingreso_eleccion_oc")
    private LocalDateTime fechaIngresoEleccionOC;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "opcion_capacitacion_id")
    private OpcionCapacitacion opcionCapacitacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resultado_intento_c_id")
    private ResultadoIntentoCapacitacion resultadoIntentoCapacitacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "intento_capacitacion_id")
    private IntentoCapacitacionCapacitado intentoCapacitacionCapacitado;
}
