package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "entorno_vr")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class EntornoVR {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_entorno_vr")
    private Long idEntornoVR;

    @Column(name = "codigo")
    private Integer codigo;

    @Column(name = "nombre")
    private String nombre;

    @Column(name = "escena_unity", nullable = false)
    private String escenaUnity;

    @Column(name = "url_bundle")
    private String urlBundle;

    @Column(name = "creado_en")
    private LocalDateTime creadoEn;

    @Column(name = "creado_por")
    private Long creadoPor;

    @Column(name = "modificado_en")
    private LocalDateTime modificadoEn;

    @Column(name = "modificado_por")
    private Long modificadoPor;

    @Column(name = "fecha_baja")
    private LocalDateTime fechaBaja;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "capacitacion_id")
    private Capacitacion capacitacion;
}
