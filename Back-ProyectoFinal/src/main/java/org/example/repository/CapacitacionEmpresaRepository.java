package org.example.repository;

import org.example.entity.CapacitacionEmpresa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CapacitacionEmpresaRepository extends JpaRepository<CapacitacionEmpresa, Long> {
    List<CapacitacionEmpresa> findByCapacitacionIdCapacitacion(Long idCapacitacion);
    List<CapacitacionEmpresa> findByCapacitacionIdCapacitacionAndFechaBajaCEIsNull(Long idCapacitacion);
    List<CapacitacionEmpresa> findByEmpresaIdEmpresaAndFechaBajaCEIsNull(Long idEmpresa);
}
