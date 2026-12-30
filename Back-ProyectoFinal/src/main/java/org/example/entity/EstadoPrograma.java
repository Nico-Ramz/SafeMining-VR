package org.example.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "estado_programa")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EstadoPrograma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_estado_programa")
    private Long idEstadoPrograma;

    @Column(name = "codigo_estado_programa", nullable = false, unique = true)
    private String codigoEstadoPrograma;

    @Column(name = "nombre_estado_programa", nullable = false)
    private String nombreEstadoPrograma;

    @Column(name = "fecha_baja_estado_programa")
    private LocalDateTime fechaBajaEstadoPrograma;
}
