package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.security.entity.AppUser;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "programa_capacitacion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class ProgramaCapacitacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_programa_capacitacion")
    private Long idProgramaCapacitacion;

    @Column(name = "orden_pc")
    private Integer ordenPC;

    @Column(name = "max_intentos_pc")
    @Builder.Default
    private Integer maxIntentosPC = 3;

    @Column(name = "obligatoria_pc")
    @Builder.Default
    private Boolean obligatoriaPC = true;

    @Column(name = "ponderacion_capacitacion")
    private Float ponderacionCapacitacion;

    @Column(name = "umbral_capacitacion")
    @Builder.Default
    private Float umbralCapacitacion = 70.0f;

    @Column(name = "fecha_alta_pc")
    private LocalDateTime fechaAltaPC;

    @Column(name = "fecha_baja_pc")
    private LocalDateTime fechaBajaPC;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "programa_id", nullable = false)
    private Programa programa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "capacitacion_id", nullable = false)
    private Capacitacion capacitacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_alta_pc_id")
    private AppUser usuarioAltaPC;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_baja_pc_id")
    private AppUser usuarioBajaPC;

    @OneToMany(mappedBy = "programaCapacitacion", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<ObjetivosCapacitacionPrograma> objetivosCapacitacionPrograma = new ArrayList<>();
}
