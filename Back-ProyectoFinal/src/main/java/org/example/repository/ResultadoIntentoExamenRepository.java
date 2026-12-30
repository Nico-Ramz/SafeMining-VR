package org.example.repository;

import org.example.entity.ResultadoIntentoExamen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ResultadoIntentoExamenRepository extends JpaRepository<ResultadoIntentoExamen, Long> {
}
