package org.example.security.entity;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "permisos")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class Permiso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "modulo", nullable = false)
    private String modulo;

    @Column(name = "fecha_baja_permiso")
    private LocalDateTime fechaBajaPermiso;

    @Column(name = "admin_only")
    @Builder.Default
    private Boolean adminOnly = false;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "permisos_frontend_paths",
        joinColumns = @JoinColumn(name = "permiso_id"),
        inverseJoinColumns = @JoinColumn(name = "path_id")
    )
    @Builder.Default
    private Set<FrontendPath> frontendPaths = new HashSet<>();
}
