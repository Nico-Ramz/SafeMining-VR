package org.example.repository;

import org.example.entity.ProgramaCapacitacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProgramaCapacitacionRepository extends JpaRepository<ProgramaCapacitacion, Long> {
    List<ProgramaCapacitacion> findByProgramaIdProgramaAndFechaBajaPCIsNullOrderByOrdenPCAsc(Long idPrograma);
    List<ProgramaCapacitacion> findByCapacitacionIdCapacitacionAndFechaBajaPCIsNull(Long idCapacitacion);
}
