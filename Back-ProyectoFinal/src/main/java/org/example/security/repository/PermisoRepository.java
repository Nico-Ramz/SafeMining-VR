package org.example.security.repository;

import org.example.security.entity.Permiso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PermisoRepository extends JpaRepository<Permiso, Long> {

    Optional<Permiso> findByModulo(String modulo);

    boolean existsByModulo(String modulo);

    List<Permiso> findByFechaBajaPermisoIsNull();
}
