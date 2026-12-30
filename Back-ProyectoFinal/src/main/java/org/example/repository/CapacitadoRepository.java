package org.example.repository;

import org.example.entity.Capacitado;
import org.example.security.entity.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CapacitadoRepository extends JpaRepository<Capacitado, Long> {
    Optional<Capacitado> findByUsuario(AppUser usuario);
    Optional<Capacitado> findByUsuarioId(Long usuarioId);
    Optional<Capacitado> findByEmailCapacitado(String emailCapacitado);
    java.util.List<Capacitado> findByFechaBajaCapacitadoIsNull();
    long countByFechaBajaCapacitadoIsNull();
    long countByEmpresaIdEmpresaAndFechaBajaCapacitadoIsNull(Long empresaId);
    long countByFechaAltaCapacitadoBetweenAndFechaBajaCapacitadoIsNull(
            java.time.LocalDateTime start, java.time.LocalDateTime end
    );
}
