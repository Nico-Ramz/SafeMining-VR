package org.example.repository;

import org.example.entity.PlantillaCorreoBase;
import org.example.enums.TipoCorreo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlantillaCorreoBaseRepository extends JpaRepository<PlantillaCorreoBase, Long> {
    Optional<PlantillaCorreoBase> findByTipoCorreo(TipoCorreo tipoCorreo);
    List<PlantillaCorreoBase> findAllByOrderByTipoCorreoAsc();
}
