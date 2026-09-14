package org.example.repository;

import org.example.entity.CoordinadorPrograma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CoordinadorProgramaRepository extends JpaRepository<CoordinadorPrograma, Long> {
    List<CoordinadorPrograma> findByProgramaIdProgramaAndFechaBajaCPIsNull(Long idPrograma);
    List<CoordinadorPrograma> findByCoordinadorIdCoordinadorAndFechaBajaCPIsNull(Long idCoordinador);
    long countByCoordinadorIdCoordinadorAndFechaBajaCPIsNull(Long idCoordinador);
    List<CoordinadorPrograma> findByCoordinadorUsuarioUsernameAndFechaBajaCPIsNull(String username);
    List<CoordinadorPrograma> findByCoordinadorUsuarioIdAndFechaBajaCPIsNull(Long usuarioId);
}
