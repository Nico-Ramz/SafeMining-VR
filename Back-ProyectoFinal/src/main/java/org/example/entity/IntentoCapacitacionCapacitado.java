package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.security.tenant.SingleTenant;
import org.example.security.tenant.SingleTenantEntityListener;
import org.hibernate.annotations.Filter;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "intento_capacitacion_capacitado")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Filter(name = "tenantColumnFilter", condition = "empresa_id = :tenantId")
@EntityListeners(SingleTenantEntityListener.class)
@Audited
public class IntentoCapacitacionCapacitado implements SingleTenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_intento_capacitacion")
    private Long idIntentoCapacitacion;

    @Column(name = "nro_de_intento")
    private Integer nroDeIntento;

    @Column(name = "contador_intento")
    private Integer contadorIntento;

    @Column(name = "nota_intento")
    private Float notaIntento;

    @Column(name = "fecha_inicio_intento_cc")
    private LocalDateTime fechaInicioIntentoCC;

    @Column(name = "fecha_fin_intento_cc")
    private LocalDateTime fechaFinIntentoCC;

    @Column(name = "fecha_baja_intento_cc")
    private LocalDateTime fechaBajaIntentoCC;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "capacitacion_id", nullable = false)
    private Capacitacion capacitacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "programa_capacitacion_id")
    private ProgramaCapacitacion programaCapacitacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "capacitado_id", nullable = false)
    private Capacitado capacitado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "estado_intento_capacitacion_capacitado_id")
    private EstadoIntentoCapacitacionCapacitado estadoIntentoCapacitacionCapacitado;

    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "resultado_intento_capacitacion_id")
    private ResultadoIntentoCapacitacion resultadoIntentoCapacitacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @OneToMany(mappedBy = "intentoCapacitacionCapacitado", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<EleccionOpcionCapacitacion> eleccionOpcionCapacitacion = new ArrayList<>();
}
