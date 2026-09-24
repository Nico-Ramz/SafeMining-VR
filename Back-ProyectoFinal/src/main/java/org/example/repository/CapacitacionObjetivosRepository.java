package org.example.repository;

import org.example.entity.CapacitacionObjetivos;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CapacitacionObjetivosRepository extends JpaRepository<CapacitacionObjetivos, Long> {
    List<CapacitacionObjetivos> findByCapacitacionIdCapacitacionAndFechaBajaCapacitacionOIsNull(Long idCapacitacion);
    List<CapacitacionObjetivos> findByCapacitacionIdCapacitacion(Long idCapacitacion);
}
