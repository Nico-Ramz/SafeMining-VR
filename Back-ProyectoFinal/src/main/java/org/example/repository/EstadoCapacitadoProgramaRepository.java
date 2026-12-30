package org.example.repository;

import org.example.entity.EstadoCapacitadoPrograma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EstadoCapacitadoProgramaRepository extends JpaRepository<EstadoCapacitadoPrograma, Long> {
    Optional<EstadoCapacitadoPrograma> findByCodigoEstadoCP(String codigoEstadoCP);
}
