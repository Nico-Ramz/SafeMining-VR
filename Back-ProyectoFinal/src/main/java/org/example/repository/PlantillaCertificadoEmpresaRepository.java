package org.example.repository;

import org.example.entity.PlantillaCertificadoEmpresa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PlantillaCertificadoEmpresaRepository extends JpaRepository<PlantillaCertificadoEmpresa, Long> {
    Optional<PlantillaCertificadoEmpresa> findFirstByOrderByIdAsc();
    Optional<PlantillaCertificadoEmpresa> findByEmpresaIdEmpresa(Long idEmpresa);
}
