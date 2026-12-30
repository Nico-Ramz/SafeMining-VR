package org.example.security.entity;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;
import org.example.security.tenant.SingleTenant;
import org.example.security.tenant.SingleTenantEntityListener;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "users")
@Getter
@Setter
@ToString(exclude = {"usuarioRoles"})
@FilterDef(name = "tenantColumnFilter", parameters = @ParamDef(name = "tenantId", type = Long.class))
@Filter(name = "tenantColumnFilter", condition = "empresa_id = :tenantId")
@EntityListeners(SingleTenantEntityListener.class)
@Audited
public class AppUser implements SingleTenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String email;

    // Relación One-to-Many con la entidad intermedia UsuarioRol (tabla user_role)
    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private Set<UsuarioRol> usuarioRoles = new HashSet<>();

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "empresa_id")
    private org.example.entity.Empresa empresa;

    @Column(name = "fecha_hora_baja")
    private LocalDateTime fechaHoraBaja;

    @Column(name = "failed_login_attempts")
    private Integer failedLoginAttempts = 0;

    @Column(name = "lockout_time")
    private LocalDateTime lockoutTime;

    @Column(name = "fecha_modificacion")
    private LocalDateTime fechaModificacion;

    /**
     * Retorna el conjunto de roles activos (aquellos que no tienen fecha de baja).
     * Mantiene compatibilidad transparente con todo el flujo de autenticación y seguridad.
     */
    public Set<Role> getRoles() {
        if (usuarioRoles == null) {
            return Collections.emptySet();
        }
        return usuarioRoles.stream()
                .filter(ur -> ur.getFechaBaja() == null)
                .map(UsuarioRol::getRole)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    /**
     * Asigna un rol al usuario. Si ya existía pero estaba dado de baja, lo reactiva.
     */
    public void addRole(Role role, AppUser asignadoPor) {
        this.fechaModificacion = LocalDateTime.now();
        if (this.usuarioRoles == null) {
            this.usuarioRoles = new HashSet<>();
        }
        for (UsuarioRol ur : this.usuarioRoles) {
            if (ur.getRole() != null && ur.getRole().getId() != null && ur.getRole().getId().equals(role.getId())) {
                ur.setFechaBaja(null);
                ur.setFechaAsignacion(LocalDateTime.now());
                ur.setAsignadoPor(asignadoPor);
                return;
            }
        }
        UsuarioRol nuevoUsuarioRol = UsuarioRol.builder()
                .usuario(this)
                .role(role)
                .fechaAsignacion(LocalDateTime.now())
                .fechaBaja(null)
                .asignadoPor(asignadoPor)
                .build();
        this.usuarioRoles.add(nuevoUsuarioRol);
    }

    /**
     * Da de baja lógica un rol asignado al usuario.
     */
    public void removeRole(Role role) {
        this.fechaModificacion = LocalDateTime.now();
        if (this.usuarioRoles != null) {
            for (UsuarioRol ur : this.usuarioRoles) {
                if (ur.getRole() != null && ur.getRole().getId() != null && ur.getRole().getId().equals(role.getId())) {
                    ur.setFechaBaja(LocalDateTime.now());
                }
            }
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AppUser appUser = (AppUser) o;
        return Objects.equals(id, appUser.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}