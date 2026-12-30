package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "capacitacion_objetivos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class CapacitacionObjetivos {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_capacitacion_objetivo")
    private Long idCapacitacionObjetivo;

    @Column(name = "orden_capacitacion_objetivo")
    private Integer ordenCapacitacionObjetivo;

    @Column(name = "fecha_inicio_capacitacion_o")
    private LocalDateTime fechaInicioCapacitacionO;

    @Column(name = "fecha_baja_capacitacion_o")
    private LocalDateTime fechaBajaCapacitacionO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "capacitacion_id", nullable = false)
    private Capacitacion capacitacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "objetivos_capacitacion_id", nullable = false)
    private ObjetivosCapacitacion objetivoscapacitacion;
}
