package org.example.repository;

import org.example.entity.EstadoPrograma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EstadoProgramaRepository extends JpaRepository<EstadoPrograma, Long> {
    Optional<EstadoPrograma> findByCodigoEstadoPrograma(String codigoEstadoPrograma);
}
