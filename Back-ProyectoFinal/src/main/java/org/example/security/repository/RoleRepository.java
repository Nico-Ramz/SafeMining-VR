package org.example.security.repository;

import org.example.security.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

// ⚡ IMPORTANTE: Debe ser una "interface" y extender de "JpaRepository"
public interface RoleRepository extends JpaRepository<Role, Long> {

    // Este método lo creamos nosotros para buscar por nombre de rol
    Optional<Role> findByName(String name);
    boolean existsByName(String name);
}