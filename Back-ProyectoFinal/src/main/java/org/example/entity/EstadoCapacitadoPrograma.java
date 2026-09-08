package org.example.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "estado_capacitado_programa")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EstadoCapacitadoPrograma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_estado_cp")
    private Long idEstadoCP;

    @Column(name = "codigo_estado_cp", nullable = false, unique = true)
    private String codigoEstadoCP;

    @Column(name = "nombre_estado_cp", nullable = false)
    private String nombreEstadoCP;

    @Column(name = "fecha_baja_estado_cp")
    private LocalDateTime fechaBajaEstadoCP;
}
