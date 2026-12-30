package org.example.repository;

import org.example.entity.PlantillaCertificadoBase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PlantillaCertificadoBaseRepository extends JpaRepository<PlantillaCertificadoBase, Long> {
}
