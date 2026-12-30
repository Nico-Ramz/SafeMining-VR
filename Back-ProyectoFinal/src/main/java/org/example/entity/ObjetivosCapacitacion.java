package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "objetivos_capacitacion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class ObjetivosCapacitacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_objetivo_capacitacion")
    private Long idObjetivoCapacitacion;

    @Column(name = "cod_obj_capacitacion")
    private String codObjCapacitacion;

    @Column(name = "enunciado_oc", nullable = false)
    private String enunciadoOC;

    @Column(name = "descripcion_oc", columnDefinition = "TEXT")
    private String descripcionOC;

    @Column(name = "peso_objetivo_default")
    @Builder.Default
    private Float pesoObjetivoDefault = 0.0f;

    @Column(name = "umbral_objetivo")
    @Builder.Default
    private Float umbralObjetivo = 75.0f;

    @Column(name = "fecha_inicio_oc")
    private LocalDateTime fechaInicioOC;

    @Column(name = "fecha_mod_oc")
    private LocalDateTime fechaModOC;

    @Column(name = "fecha_baja_oc")
    private LocalDateTime fechaBajaOC;
}
