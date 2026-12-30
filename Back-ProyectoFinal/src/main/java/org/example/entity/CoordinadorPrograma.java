package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.security.entity.AppUser;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "coordinador_programa")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class CoordinadorPrograma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_coordinador_programa")
    private Long idCoordinadorPrograma;

    @Column(name = "fecha_inicio_cp")
    private LocalDateTime fechaInicioCP;

    @Column(name = "fecha_baja_cp")
    private LocalDateTime fechaBajaCP;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "programa_id", nullable = false)
    private Programa programa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coordinador_id", nullable = false)
    private Coordinador coordinador;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asignado_por_id")
    private AppUser asignadoPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "revocado_por_id")
    private AppUser revocadoPor;
}
