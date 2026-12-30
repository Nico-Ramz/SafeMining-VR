package org.example.security.entity;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "rol_permisos")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class RolPermiso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Relaciones principales
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "permiso_id", nullable = false)
    private Permiso permiso;

    // Atributos de control
    @Column(name = "fecha_alta_rol_permiso")
    private LocalDateTime fechaAltaRolPermiso;

    @Column(name = "fecha_baja_rol_permiso")
    private LocalDateTime fechaBajaRolPermiso;
}
