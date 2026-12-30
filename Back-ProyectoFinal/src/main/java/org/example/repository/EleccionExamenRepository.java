package org.example.repository;

import org.example.entity.EleccionExamen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EleccionExamenRepository extends JpaRepository<EleccionExamen, Long> {
    List<EleccionExamen> findByIntentoExamenCapacitadoIdIntentoExamen(Long idIntentoExamen);
}
