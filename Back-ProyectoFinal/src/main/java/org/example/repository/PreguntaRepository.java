package org.example.repository;

import org.example.entity.Pregunta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PreguntaRepository extends JpaRepository<Pregunta, Long> {
    List<Pregunta> findByFechaBajaPreguntaIsNullOrderByEnunciadoPreguntaAsc();
    List<Pregunta> findAllByIdPreguntaInAndFechaBajaPreguntaIsNull(List<Long> ids);
}
