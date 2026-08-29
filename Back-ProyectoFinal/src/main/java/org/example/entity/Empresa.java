package org.example.entity;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import java.time.LocalDateTime;

@Entity
@Table(name = "empresa")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FilterDef(name = "empresaFilter", parameters = @ParamDef(name = "tenantId", type = Long.class))
@Filter(name = "empresaFilter", condition = "id_empresa = :tenantId")
@Audited
public class Empresa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_empresa")
    private Long idEmpresa;

    @Column(name = "razon_social_empresa", nullable = false)
    private String razonSocialEmpresa;

    @Column(name = "nombre_comercial")
    private String nombreComercial;

    @Column(name = "mail_empresa", nullable = false)
    private String mailEmpresa;

    @Column(name = "cuit_empresa", nullable = false, unique = true)
    private String cuitEmpresa;

    @Column(name = "fecha_alta_empresa")
    private LocalDateTime fechaAltaEmpresa;

    @Column(name = "fecha_baja_empresa")
    private LocalDateTime fechaBajaEmpresa;
}