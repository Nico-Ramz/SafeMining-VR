package org.example.repository;

import org.example.entity.Capacitacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CapacitacionRepository extends JpaRepository<Capacitacion, Long> {
    List<Capacitacion> findByFechaBajaCapacitacionIsNull();
    Optional<Capacitacion> findByIdCapacitacionAndFechaBajaCapacitacionIsNull(Long id);
    Optional<Capacitacion> findByCodCapacitacionIgnoreCaseAndFechaBajaCapacitacionIsNull(String codCapacitacion);
    boolean existsByNombreCapacitacionIgnoreCaseAndFechaBajaCapacitacionIsNull(String nombre);
}
