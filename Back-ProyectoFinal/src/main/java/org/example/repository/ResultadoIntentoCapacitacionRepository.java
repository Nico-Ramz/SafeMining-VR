package org.example.repository;

import org.example.entity.ResultadoIntentoCapacitacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ResultadoIntentoCapacitacionRepository extends JpaRepository<ResultadoIntentoCapacitacion, Long> {
}
