package org.example.repository;

import org.example.entity.IntentoExamenCapacitado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IntentoExamenCapacitadoRepository extends JpaRepository<IntentoExamenCapacitado, Long> {

    // Validar si existen intentos activos asociados a una pregunta
    boolean existsByExamenExamenPreguntasPreguntaIdPreguntaAndFechaBajaIECIsNullAndExamenExamenPreguntasFechaBajaExamenPreguntaIsNull(Long idPregunta);

    // Buscar intento en curso para un examen y capacitado
    List<IntentoExamenCapacitado> findByExamenIdExamenAndCapacitadoIdCapacitadoAndEstadoIntentoExamenCodigoEstadoIntentoExamenAndFechaBajaIECIsNullOrderByNumeroIntentoExamenDesc(
            Long idExamen, Long idCapacitado, String codigoEstadoIntentoExamen
    );

    // Buscar intento en curso para un examen dentro de un programa y capacitado
    List<IntentoExamenCapacitado> findByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndEstadoIntentoExamenCodigoEstadoIntentoExamenAndFechaBajaIECIsNullOrderByNumeroIntentoExamenDesc(
            Long idProgramaExamen, Long idCapacitado, String codigoEstadoIntentoExamen
    );

    // Todos los intentos de un capacitado para un examen
    List<IntentoExamenCapacitado> findByExamenIdExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNullOrderByNumeroIntentoExamenDesc(
            Long idExamen, Long idCapacitado
    );

    // Todos los intentos de un capacitado para un examen dentro de un programa
    List<IntentoExamenCapacitado> findByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNullOrderByNumeroIntentoExamenDesc(
            Long idProgramaExamen, Long idCapacitado
    );

    // Cantidad de intentos de un capacitado para un examen
    long countByExamenIdExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNull(
            Long idExamen, Long idCapacitado
    );

    // Cantidad de intentos de un capacitado para un examen dentro de un programa
    long countByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNull(
            Long idProgramaExamen, Long idCapacitado
    );

    // Verificar si ya aprobó el examen
    boolean existsByExamenIdExamenAndCapacitadoIdCapacitadoAndEstadoIntentoExamenCodigoEstadoIntentoExamenAndFechaBajaIECIsNull(
            Long idExamen, Long idCapacitado, String codigoEstadoIntentoExamen
    );

    // Verificar si ya aprobó el examen dentro de un programa
    boolean existsByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndEstadoIntentoExamenCodigoEstadoIntentoExamenAndFechaBajaIECIsNull(
            Long idProgramaExamen, Long idCapacitado, String codigoEstadoIntentoExamen
    );

    // Verificar si el examen tiene intentos activos
    boolean existsByExamenIdExamenAndFechaBajaIECIsNull(Long idExamen);

    // Verificar si existen intentos de examen en un programa
    boolean existsByProgramaExamenProgramaIdProgramaAndFechaBajaIECIsNull(Long idPrograma);

    long countByFechaBajaIECIsNull();

    long countByEstadoIntentoExamenCodigoEstadoIntentoExamenIgnoreCaseAndFechaBajaIECIsNull(String codigo);

    long countByExamenIdExamenAndEstadoIntentoExamenCodigoEstadoIntentoExamenIgnoreCaseAndFechaBajaIECIsNull(
            Long idExamen, String codigo
    );

    long countByEmpresaIdEmpresaAndFechaBajaIECIsNull(Long empresaId);

    List<IntentoExamenCapacitado> findByFechaInicioIECBetweenAndFechaBajaIECIsNull(
            java.time.LocalDateTime start, java.time.LocalDateTime end
    );

    List<IntentoExamenCapacitado> findByProgramaExamenProgramaIdProgramaAndFechaBajaIECIsNull(Long idPrograma);

    List<IntentoExamenCapacitado> findByProgramaExamenProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaIECIsNull(
            Long idPrograma, Long idCapacitado
    );
}
