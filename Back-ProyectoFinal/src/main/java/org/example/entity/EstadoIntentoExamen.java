package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "estado_intento_examen")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class EstadoIntentoExamen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_estado_intento_examen")
    private Long idEstadoIntentoExamen;

    @Column(name = "codigo_estado_intento_examen", nullable = false, unique = true)
    private String codigoEstadoIntentoExamen;

    @Column(name = "nombre_estado_intento_examen", nullable = false)
    private String nombreEstadoIntentoExamen;

    @Column(name = "fecha_baja_estado_intento_examen")
    private LocalDateTime fechaBajaEstadoIntentoExamen;
}
