package org.example.repository;

import org.example.entity.Coordinador;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CoordinadorRepository extends JpaRepository<Coordinador, Long> {
    Optional<Coordinador> findByUsuarioId(Long usuarioId);
    Optional<Coordinador> findByUsuarioUsername(String username);
    List<Coordinador> findByFechaBajaCoordinadorIsNull();
}
