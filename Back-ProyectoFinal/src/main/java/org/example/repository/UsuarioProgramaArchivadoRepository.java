package org.example.repository;

import org.example.entity.UsuarioProgramaArchivado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioProgramaArchivadoRepository extends JpaRepository<UsuarioProgramaArchivado, Long> {

    boolean existsByUsuarioIdAndProgramaIdPrograma(Long usuarioId, Long programaId);

    Optional<UsuarioProgramaArchivado> findByUsuarioIdAndProgramaIdPrograma(Long usuarioId, Long programaId);

    void deleteByUsuarioIdAndProgramaIdPrograma(Long usuarioId, Long programaId);

    List<UsuarioProgramaArchivado> findByUsuarioId(Long usuarioId);
}
