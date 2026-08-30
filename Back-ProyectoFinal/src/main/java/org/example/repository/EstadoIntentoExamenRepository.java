package org.example.repository;

import org.example.entity.EstadoIntentoExamen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EstadoIntentoExamenRepository extends JpaRepository<EstadoIntentoExamen, Long> {
    Optional<EstadoIntentoExamen> findByCodigoEstadoIntentoExamen(String codigo);
}
