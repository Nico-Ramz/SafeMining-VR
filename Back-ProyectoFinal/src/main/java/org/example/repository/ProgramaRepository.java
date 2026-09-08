package org.example.repository;

import org.example.entity.Programa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProgramaRepository extends JpaRepository<Programa, Long> {

    Optional<Programa> findByNombreProgramaIgnoreCaseAndFechaBajaProgramaIsNull(String nombrePrograma);

    List<Programa> findByFechaBajaProgramaIsNull();

    @Query("SELECT DISTINCT p FROM Programa p " +
           "WHERE p.fechaBajaPrograma IS NULL " +
           "AND (:search IS NULL OR :search = '' OR LOWER(p.nombrePrograma) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:estadoCodigo IS NULL OR :estadoCodigo = '' OR LOWER(p.estadoPrograma.codigoEstadoPrograma) = LOWER(:estadoCodigo))")
    Page<Programa> findProgramasCompany(
            @Param("search") String search,
            @Param("estadoCodigo") String estadoCodigo,
            Pageable pageable
    );

    @Query("SELECT DISTINCT p FROM Programa p " +
           "LEFT JOIN p.coordinadorProgramas cp " +
           "WHERE p.fechaBajaPrograma IS NULL " +
           "AND (p.creadoPor.id = :userId OR (cp.coordinador.usuario.id = :userId AND cp.fechaBajaCP IS NULL)) " +
           "AND (:search IS NULL OR :search = '' OR LOWER(p.nombrePrograma) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:estadoCodigo IS NULL OR :estadoCodigo = '' OR LOWER(p.estadoPrograma.codigoEstadoPrograma) = LOWER(:estadoCodigo))")
    Page<Programa> findProgramasCoordinator(
            @Param("userId") Long userId,
            @Param("search") String search,
            @Param("estadoCodigo") String estadoCodigo,
            Pageable pageable
    );
}
