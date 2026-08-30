package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.security.entity.AppUser;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "capacitacion_empresa")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class CapacitacionEmpresa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_capacitacion_empresa")
    private Long idCapacitacionEmpresa;

    @Column(name = "fecha_inicio_ce")
    private LocalDateTime fechaInicioCE;

    @Column(name = "fecha_baja_ce")
    private LocalDateTime fechaBajaCE;

    @Column(name = "contador_capacitacion_e")
    @Builder.Default
    private Integer contadorCapacitacionE = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "capacitacion_id", nullable = false)
    private Capacitacion capacitacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_alta_id")
    private AppUser usuarioAlta;
}
