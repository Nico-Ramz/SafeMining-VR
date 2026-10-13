package org.example.repository;

import org.example.entity.EntornoVR;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EntornoVRRepository extends JpaRepository<EntornoVR, Long> {
    List<EntornoVR> findByCapacitacionIdCapacitacionAndFechaBajaIsNull(Long idCapacitacion);
    java.util.Optional<EntornoVR> findByEscenaUnityIgnoreCaseAndFechaBajaIsNull(String escenaUnity);
}
