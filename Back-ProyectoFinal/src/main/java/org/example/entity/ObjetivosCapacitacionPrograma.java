package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "objetivos_capacitacion_programa")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class ObjetivosCapacitacionPrograma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_obj_capacitacion_programa")
    private Long idObjCapacitacionPrograma;

    @Column(name = "peso_objetivo_capacitacion_programa")
    private Float pesoObjetivoCapacitacionPrograma;

    @Column(name = "es_obligatorio")
    @Builder.Default
    private Boolean esObligatorio = true;

    @Column(name = "fecha_alta_ocp")
    private LocalDateTime fechaAltaOCP;

    @Column(name = "fecha_baja_ocp")
    private LocalDateTime fechaBajaOCP;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "programa_capacitacion_id", nullable = false)
    private ProgramaCapacitacion programaCapacitacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "objetivo_capacitacion_id", nullable = false)
    private ObjetivosCapacitacion objetivosCapacitacion;
}
