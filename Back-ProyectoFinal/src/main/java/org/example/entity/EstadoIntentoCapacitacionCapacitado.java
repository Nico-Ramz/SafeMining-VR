package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "estado_intento_capacitacion_capacitado")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class EstadoIntentoCapacitacionCapacitado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_estado_intento_cc")
    private Long idEstadoIntentoCC;

    @Column(name = "codigo_estado_intento_cc", nullable = false, unique = true)
    private String codigoEstadoIntentoCC;

    @Column(name = "nombre_estado_intento_cc", nullable = false)
    private String nombreEstadoIntentoCC;

    @Column(name = "fecha_baja_estado_cc")
    private LocalDateTime fechaBajaEstadoCC;
}
