package org.example.repository;

import org.example.entity.OpcionPregunta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OpcionPreguntaRepository extends JpaRepository<OpcionPregunta, Long> {
    List<OpcionPregunta> findByPreguntaIdPreguntaAndFechaBajaOpcionPreguntaIsNullOrderByOrdenOpcionPreguntaAsc(Long idPregunta);
}
