package org.example.repository;

import org.example.entity.CapacitadoPrograma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CapacitadoProgramaRepository extends JpaRepository<CapacitadoPrograma, Long> {

    List<CapacitadoPrograma> findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(Long idPrograma);

    List<CapacitadoPrograma> findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNullOrderByIdCapacitadoProgramaAsc(Long idPrograma);

    long countByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(Long idPrograma);

    long countByProgramaIdProgramaAndEstadoCapacitadoProgramaCodigoEstadoCPAndFechaBajaCapacitadoPIsNull(
            Long idPrograma, String codigoEstadoCP
    );

    Optional<CapacitadoPrograma> findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(
            Long idPrograma, Long idCapacitado
    );

    boolean existsByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(
            Long idPrograma, Long idCapacitado
    );

    Optional<CapacitadoPrograma> findByProgramaIdProgramaAndCapacitadoIdCapacitado(
            Long idPrograma, Long idCapacitado
    );

    List<CapacitadoPrograma> findByCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(Long idCapacitado);

    List<CapacitadoPrograma> findByCapacitadoIdCapacitado(Long idCapacitado);

    List<CapacitadoPrograma> findByProgramaIdProgramaInAndFechaBajaCapacitadoPIsNull(List<Long> programaIds);

    long countByProgramaIdProgramaInAndFechaBajaCapacitadoPIsNull(List<Long> programaIds);

    long countByProgramaIdProgramaInAndEstadoCapacitadoProgramaCodigoEstadoCPAndFechaBajaCapacitadoPIsNull(
            List<Long> programaIds, String codigoEstadoCP
    );

    long countByProgramaIdProgramaInAndFechaInicioCapacitadoPBetweenAndFechaBajaCapacitadoPIsNull(
            List<Long> programaIds, java.time.LocalDateTime start, java.time.LocalDateTime end
    );

    long countByProgramaIdProgramaInAndEstadoCapacitadoProgramaCodigoEstadoCPAndFechaFinCapacitadoPBetweenAndFechaBajaCapacitadoPIsNull(
            List<Long> programaIds, String codigoEstadoCP, java.time.LocalDateTime start, java.time.LocalDateTime end
    );

    List<CapacitadoPrograma> findTop10ByProgramaFechaBajaProgramaIsNullAndFechaBajaCapacitadoPIsNullOrderByFechaInicioCapacitadoPDesc();
}

