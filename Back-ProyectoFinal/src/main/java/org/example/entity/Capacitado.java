package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.security.entity.AppUser;
import org.example.security.tenant.SingleTenant;
import org.example.security.tenant.SingleTenantEntityListener;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "capacitado")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Filter(name = "tenantColumnFilter", condition = "empresa_id = :tenantId")
@EntityListeners(SingleTenantEntityListener.class)
@Audited
public class Capacitado implements SingleTenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_capacitado")
    private Long idCapacitado;

    @Column(name = "nombre_capacitado", nullable = false)
    private String nombreCapacitado;

    @Column(name = "apellido_capacitado", nullable = false)
    private String apellidoCapacitado;

    @Column(name = "email_capacitado")
    private String emailCapacitado;

    @Column(name = "fecha_alta_capacitado")
    private LocalDateTime fechaAltaCapacitado;

    @Column(name = "fecha_baja_capacitado")
    private LocalDateTime fechaBajaCapacitado;

    @Column(name = "fecha_mod_capacitado")
    private LocalDateTime fechaModCapacitado;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private AppUser usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;
}
