package org.example.repository;

import org.example.entity.EstadoIntentoCapacitacionCapacitado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EstadoIntentoCapacitacionCapacitadoRepository extends JpaRepository<EstadoIntentoCapacitacionCapacitado, Long> {

    Optional<EstadoIntentoCapacitacionCapacitado> findByCodigoEstadoIntentoCCIgnoreCaseAndFechaBajaEstadoCCIsNull(String codigo);
}
