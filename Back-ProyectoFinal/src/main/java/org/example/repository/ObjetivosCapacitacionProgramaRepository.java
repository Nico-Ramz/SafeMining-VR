package org.example.repository;

import org.example.entity.ObjetivosCapacitacionPrograma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ObjetivosCapacitacionProgramaRepository extends JpaRepository<ObjetivosCapacitacionPrograma, Long> {
    List<ObjetivosCapacitacionPrograma> findByProgramaCapacitacionIdProgramaCapacitacionAndFechaBajaOCPIsNull(Long idProgramaCapacitacion);
}
