package org.example.repository;

import org.example.entity.CoordinadorPrograma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CoordinadorProgramaRepository extends JpaRepository<CoordinadorPrograma, Long> {
    List<CoordinadorPrograma> findByProgramaIdProgramaAndFechaBajaCPIsNull(Long idPrograma);
    List<CoordinadorPrograma> findByCoordinadorIdCoordinadorAndFechaBajaCPIsNull(Long idCoordinador);
    long countByCoordinadorIdCoordinadorAndFechaBajaCPIsNull(Long idCoordinador);
    List<CoordinadorPrograma> findByCoordinadorUsuarioUsernameAndFechaBajaCPIsNull(String username);
    List<CoordinadorPrograma> findByCoordinadorUsuarioIdAndFechaBajaCPIsNull(Long usuarioId);

    @Query("SELECT cp FROM CoordinadorPrograma cp " +
           "WHERE (cp.coordinador.usuario.id = :usuarioId OR (:coordinadorId IS NOT NULL AND cp.coordinador.idCoordinador = :coordinadorId)) " +
           "AND cp.fechaBajaCP IS NULL " +
           "AND cp.programa.fechaBajaPrograma IS NULL")
    List<CoordinadorPrograma> findActiveAssignments(@Param("usuarioId") Long usuarioId, @Param("coordinadorId") Long coordinadorId);

    @Query("SELECT COUNT(cp) > 0 FROM CoordinadorPrograma cp " +
           "WHERE (cp.coordinador.usuario.id = :usuarioId OR (:coordinadorId IS NOT NULL AND cp.coordinador.idCoordinador = :coordinadorId)) " +
           "AND cp.fechaBajaCP IS NULL " +
           "AND cp.programa.fechaBajaPrograma IS NULL")
    boolean existsActiveAssignments(@Param("usuarioId") Long usuarioId, @Param("coordinadorId") Long coordinadorId);
}
