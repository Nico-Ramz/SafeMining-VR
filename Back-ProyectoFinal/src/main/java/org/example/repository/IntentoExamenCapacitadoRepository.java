package org.example.repository;

import org.example.entity.IntentoExamenCapacitado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IntentoExamenCapacitadoRepository extends JpaRepository<IntentoExamenCapacitado, Long> {

    @Query("SELECT CASE WHEN COUNT(i) > 0 THEN true ELSE false END " +
           "FROM IntentoExamenCapacitado i " +
           "JOIN i.examen e " +
           "JOIN e.examenPreguntas ep " +
           "WHERE ep.pregunta.idPregunta = :idPregunta " +
           "AND i.fechaBajaIEC IS NULL " +
           "AND ep.fechaBajaExamenPregunta IS NULL")
    boolean existsByPreguntaIdAndActive(@Param("idPregunta") Long idPregunta);

    // Buscar intento en curso para un examen y capacitado
    @Query("SELECT i FROM IntentoExamenCapacitado i " +
           "WHERE i.examen.idExamen = :idExamen " +
           "AND i.capacitado.idCapacitado = :idCapacitado " +
           "AND i.estadoIntentoExamen.codigoEstadoIntentoExamen = 'EN_CURSO' " +
           "AND i.fechaBajaIEC IS NULL " +
           "ORDER BY i.numeroIntentoExamen DESC")
    List<IntentoExamenCapacitado> findEnCursoByExamenAndCapacitado(@Param("idExamen") Long idExamen, @Param("idCapacitado") Long idCapacitado);

    // Todos los intentos de un capacitado para un examen
    @Query("SELECT i FROM IntentoExamenCapacitado i " +
           "WHERE i.examen.idExamen = :idExamen " +
           "AND i.capacitado.idCapacitado = :idCapacitado " +
           "AND i.fechaBajaIEC IS NULL " +
           "ORDER BY i.numeroIntentoExamen DESC")
    List<IntentoExamenCapacitado> findAllByExamenAndCapacitado(@Param("idExamen") Long idExamen, @Param("idCapacitado") Long idCapacitado);

    // Cantidad de intentos de un capacitado para un examen
    @Query("SELECT COUNT(i) FROM IntentoExamenCapacitado i " +
           "WHERE i.examen.idExamen = :idExamen " +
           "AND i.capacitado.idCapacitado = :idCapacitado " +
           "AND i.fechaBajaIEC IS NULL")
    long countByExamenAndCapacitado(@Param("idExamen") Long idExamen, @Param("idCapacitado") Long idCapacitado);

    // Verificar si ya aprobó el examen
    @Query("SELECT CASE WHEN COUNT(i) > 0 THEN true ELSE false END " +
           "FROM IntentoExamenCapacitado i " +
           "WHERE i.examen.idExamen = :idExamen " +
           "AND i.capacitado.idCapacitado = :idCapacitado " +
           "AND i.estadoIntentoExamen.codigoEstadoIntentoExamen = 'APROBADO' " +
           "AND i.fechaBajaIEC IS NULL")
    boolean existsAprobadoByExamenAndCapacitado(@Param("idExamen") Long idExamen, @Param("idCapacitado") Long idCapacitado);
}
