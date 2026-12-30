package org.example.repository;

import org.example.entity.ObjetivosCapacitacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ObjetivosCapacitacionRepository extends JpaRepository<ObjetivosCapacitacion, Long> {
    List<ObjetivosCapacitacion> findByFechaBajaOCIsNull();
}
