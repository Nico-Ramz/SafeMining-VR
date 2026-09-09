package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "opcion_capacitacion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class OpcionCapacitacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_opcion_c")
    private Long idOpcionC;

    @Column(name = "texto_opcion_c", nullable = false)
    private String textoOpcionC;

    @Column(name = "es_correcta_oc")
    @Builder.Default
    private Boolean esCorrectaOC = false;

    @Column(name = "orden_opcion_c")
    private Integer ordenOpcionC;

    @Column(name = "fecha_baja_op_c")
    private LocalDateTime fechaBajaOpC;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "objetivo_capacitacion_id")
    private ObjetivosCapacitacion objetivosCapacitacion;
}
