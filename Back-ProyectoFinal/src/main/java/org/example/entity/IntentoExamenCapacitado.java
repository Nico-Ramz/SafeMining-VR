package org.example.entity;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "intento_examen_capacitado")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class IntentoExamenCapacitado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_intento_examen")
    private Long idIntentoExamen;

    @Column(name = "numero_intento_examen")
    private Integer numeroIntentoExamen;

    @Column(name = "fecha_inicio_iec")
    private LocalDateTime fechaInicioIEC;

    @Column(name = "fecha_baja_iec")
    private LocalDateTime fechaBajaIEC;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "programa_examen_id")
    private ProgramaExamen programaExamen;
}
