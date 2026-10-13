package org.example.repository;

import org.example.entity.PlantillaCorreoEmpresa;
import org.example.enums.TipoCorreo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlantillaCorreoEmpresaRepository extends JpaRepository<PlantillaCorreoEmpresa, Long> {
    Optional<PlantillaCorreoEmpresa> findByEmpresaIdEmpresaAndTipoCorreo(Long empresaId, TipoCorreo tipoCorreo);
    List<PlantillaCorreoEmpresa> findByEmpresaIdEmpresa(Long empresaId);
    void deleteByEmpresaIdEmpresaAndTipoCorreo(Long empresaId, TipoCorreo tipoCorreo);
}
