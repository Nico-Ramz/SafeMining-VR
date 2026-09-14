package org.example.security.repository;

import org.example.security.entity.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    Optional<AppUser> findByEmail(String email);
    List<AppUser> findByEmpresaIdEmpresa(Long idEmpresa);
    long countByFechaHoraBajaIsNull();
    long countByEmpresaIdEmpresaAndFechaHoraBajaIsNull(Long empresaId);
}
