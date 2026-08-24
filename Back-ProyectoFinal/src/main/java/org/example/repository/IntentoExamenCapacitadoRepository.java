package org.example.repository;

import org.example.entity.IntentoExamenCapacitado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface IntentoExamenCapacitadoRepository extends JpaRepository<IntentoExamenCapacitado, Long> {

    @Query("SELECT CASE WHEN COUNT(i) > 0 THEN true ELSE false END " +
           "FROM IntentoExamenCapacitado i " +
           "JOIN i.programaExamen pe " +
           "JOIN pe.examen e " +
           "JOIN e.examenPreguntas ep " +
           "WHERE ep.pregunta.idPregunta = :idPregunta " +
           "AND i.fechaBajaIEC IS NULL " +
           "AND ep.fechaBajaExamenPregunta IS NULL")
    boolean existsByPreguntaIdAndActive(@Param("idPregunta") Long idPregunta);
}
