package org.example.repository;

import org.example.entity.IntentoCapacitacionCapacitado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IntentoCapacitacionCapacitadoRepository extends JpaRepository<IntentoCapacitacionCapacitado, Long> {

    // Buscar intento en curso para una capacitación y capacitado
    List<IntentoCapacitacionCapacitado> findByCapacitacionIdCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(
            Long idCapacitacion, Long idCapacitado, String codigoEstadoIntentoCC
    );

    // Buscar intento en curso para una capacitación dentro de un programa y capacitado
    List<IntentoCapacitacionCapacitado> findByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(
            Long idProgramaCapacitacion, Long idCapacitado, String codigoEstadoIntentoCC
    );

    // Todos los intentos de un capacitado para una capacitación
    List<IntentoCapacitacionCapacitado> findByCapacitacionIdCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(
            Long idCapacitacion, Long idCapacitado
    );

    // Todos los intentos de un capacitado para una capacitación dentro de un programa
    List<IntentoCapacitacionCapacitado> findByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(
            Long idProgramaCapacitacion, Long idCapacitado
    );

    // Cantidad de intentos de un capacitado para una capacitación
    long countByCapacitacionIdCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNull(
            Long idCapacitacion, Long idCapacitado
    );

    // Cantidad de intentos de un capacitado para una capacitación dentro de un programa
    long countByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNull(
            Long idProgramaCapacitacion, Long idCapacitado
    );

    // Verificar si ya aprobó la capacitación
    boolean existsByCapacitacionIdCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNull(
            Long idCapacitacion, Long idCapacitado, String codigoEstadoIntentoCC
    );

    // Verificar si ya aprobó la capacitación dentro de un programa
    boolean existsByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNull(
            Long idProgramaCapacitacion, Long idCapacitado, String codigoEstadoIntentoCC
    );

    // Verificar si existen intentos de capacitación en un programa
    boolean existsByProgramaCapacitacionProgramaIdProgramaAndFechaBajaIntentoCCIsNull(Long idPrograma);

    List<IntentoCapacitacionCapacitado> findByProgramaCapacitacionProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNull(
            Long idPrograma, Long idCapacitado
    );

    long countByFechaBajaIntentoCCIsNull();

    long countByEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCIgnoreCaseAndFechaBajaIntentoCCIsNull(String codigo);

    long countByCapacitacionIdCapacitacionAndFechaBajaIntentoCCIsNull(Long idCapacitacion);

    long countByCapacitacionIdCapacitacionAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCIgnoreCaseAndFechaBajaIntentoCCIsNull(
            Long idCapacitacion, String codigo
    );

    long countByEmpresaIdEmpresaAndFechaBajaIntentoCCIsNull(Long empresaId);

    List<IntentoCapacitacionCapacitado> findByFechaInicioIntentoCCBetweenAndFechaBajaIntentoCCIsNull(
            java.time.LocalDateTime start, java.time.LocalDateTime end
    );

    List<IntentoCapacitacionCapacitado> findTop10ByFechaBajaIntentoCCIsNullOrderByFechaInicioIntentoCCDesc();
}
