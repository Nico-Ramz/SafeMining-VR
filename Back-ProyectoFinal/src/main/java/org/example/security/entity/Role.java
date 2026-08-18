package org.example.security.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "roles")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Se recomienda guardar el rol con el prefijo "ROLE_", ej: "ROLE_ADMIN"
    @Column(unique = true, nullable = false)
    private String name;

    @Column(name = "descripcion")
    private String descripcion;

    @Column(name = "fecha_hora_baja")
    private LocalDateTime fechaHoraBaja;

    // Relación con Empresa (Descomentar cuando exista la entidad Empresa)
    // @ManyToOne(fetch = FetchType.LAZY)
    // @JoinColumn(name = "empresa_id")
    // private Empresa empresa;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "roles_frontend_paths",
        joinColumns = @JoinColumn(name = "role_id"),
        inverseJoinColumns = @JoinColumn(name = "path_id")
    )
    @Builder.Default
    private Set<FrontendPath> frontendPaths = new HashSet<>();
}