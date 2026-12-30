package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "capacitacion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class Capacitacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_capacitacion")
    private Long idCapacitacion;

    @Column(name = "cod_capacitacion")
    private String codCapacitacion;

    @Column(name = "nombre_capacitacion", nullable = false)
    private String nombreCapacitacion;

    @Column(name = "descripcion_capacitacion", columnDefinition = "TEXT")
    private String descripcionCapacitacion;

    @Column(name = "dificultad_capacitacion")
    private String dificultadCapacitacion;

    @Column(name = "tiempo_limite_capacitacion")
    private Integer tiempoLimiteCapacitacion;

    @Column(name = "version_actual_capacitacion")
    @Builder.Default
    private Integer versionActualCapacitacion = 1;

    @Column(name = "version_texto")
    @Builder.Default
    private String versionTexto = "1.0";

    @Column(name = "umbral_aprobacion_capacitacion")
    @Builder.Default
    private Float umbralAprobacionCapacitacion = 75.0f;

    @Column(name = "repo_vr_url")
    @Builder.Default
    private String repoVrUrl = "https://github.com/AguExposito/SafeMiningVR";

    @Column(name = "es_jugable_vr")
    @Builder.Default
    private Boolean esJugableVr = true;

    @Column(name = "fecha_alta_capacitacion")
    private LocalDateTime fechaAltaCapacitacion;

    @Column(name = "fecha_mod_capacitacion")
    private LocalDateTime fechaModCapacitacion;

    @Column(name = "fecha_baja_capacitacion")
    private LocalDateTime fechaBajaCapacitacion;

    @OneToMany(mappedBy = "capacitacion", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<EntornoVR> entornovr = new ArrayList<>();

    @OneToMany(mappedBy = "capacitacion", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<CapacitacionObjetivos> capacitacionObjetivos = new ArrayList<>();

    @OneToMany(mappedBy = "capacitacion", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<CapacitacionEmpresa> capacitacionEmpresas = new ArrayList<>();
}
