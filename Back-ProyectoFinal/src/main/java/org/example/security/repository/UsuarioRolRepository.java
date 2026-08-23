package org.example.security.repository;

import org.example.security.entity.UsuarioRol;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRolRepository extends JpaRepository<UsuarioRol, Long> {

    List<UsuarioRol> findByUsuarioId(Long userId);

    List<UsuarioRol> findByUsuarioIdAndFechaBajaIsNull(Long userId);

    List<UsuarioRol> findByRoleIdAndFechaBajaIsNull(Long roleId);

    Optional<UsuarioRol> findByUsuarioIdAndRoleId(Long userId, Long roleId);

    boolean existsByRoleIdAndFechaBajaIsNull(Long roleId);
}
