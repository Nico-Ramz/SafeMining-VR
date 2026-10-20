package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.security.entity.AppUser;
import org.example.security.tenant.SingleTenant;
import org.example.security.tenant.SingleTenantEntityListener;
import org.hibernate.annotations.Filter;
import org.hibernate.envers.Audited;
import org.hibernate.envers.RelationTargetAuditMode;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "programa")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Filter(name = "tenantColumnFilter", condition = "empresa_id = :tenantId")
@EntityListeners(SingleTenantEntityListener.class)
@Audited
public class Programa implements SingleTenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_programa")
    private Long idPrograma;

    @Column(name = "nombre_programa", nullable = false)
    private String nombrePrograma;

    @Column(name = "descripcion_programa", columnDefinition = "TEXT")
    private String descripcionPrograma;

    @Column(name = "fecha_inicio_programa")
    private LocalDate fechaInicioPrograma;

    @Column(name = "fecha_fin_estimada_programa")
    private LocalDate fechaFinEstimadaPrograma;

    @Column(name = "fecha_alta_programa")
    private LocalDateTime fechaAltaPrograma;

    @Column(name = "fecha_mod_programa")
    private LocalDateTime fechaModPrograma;

    @Column(name = "fecha_baja_programa")
    private LocalDateTime fechaBajaPrograma;

    @Column(name = "fecha_cierre_programa")
    private LocalDateTime fechaCierrePrograma;

    @Column(name = "asignar_todos")
    @Builder.Default
    private Boolean asignarTodos = false;

    @Column(name = "notificar_al_asignar")
    @Builder.Default
    private Boolean notificarAlAsignar = true;

    @Column(name = "rendicion_secuencial")
    @Builder.Default
    private Boolean rendicionSecuencial = true;

    @Column(name = "permitir_reintentar_aprobados")
    @Builder.Default
    private Boolean permitirReintentarAprobados = true;

    @Column(name = "politica_revision")
    @Builder.Default
    private String politicaRevision = "AL_FINALIZAR_INTENTOS";

    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "estado_programa_id", nullable = false)
    private EstadoPrograma estadoPrograma;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creado_por_id")
    private AppUser creadoPor;

    @OneToMany(mappedBy = "programa", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<ProgramaCapacitacion> programaCapacitaciones = new ArrayList<>();

    @OneToMany(mappedBy = "programa", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<ProgramaExamen> programaExamenes = new ArrayList<>();

    @OneToMany(mappedBy = "programa", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<CoordinadorPrograma> coordinadorProgramas = new ArrayList<>();

    @OneToMany(mappedBy = "programa", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<CapacitadoPrograma> capacitadoProgramas = new ArrayList<>();
}
