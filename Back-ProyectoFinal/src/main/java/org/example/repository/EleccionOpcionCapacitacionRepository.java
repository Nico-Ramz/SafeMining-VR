package org.example.repository;

import org.example.entity.EleccionOpcionCapacitacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EleccionOpcionCapacitacionRepository extends JpaRepository<EleccionOpcionCapacitacion, Long> {
    List<EleccionOpcionCapacitacion> findByIntentoCapacitacionCapacitadoIdIntentoCapacitacion(Long idIntentoCapacitacion);
}
