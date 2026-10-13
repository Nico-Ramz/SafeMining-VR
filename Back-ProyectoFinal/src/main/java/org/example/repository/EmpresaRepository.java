package org.example.repository;

import org.example.entity.Empresa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

    Optional<Empresa> findByRazonSocialEmpresa(String razonSocialEmpresa);

    Optional<Empresa> findByCuitEmpresa(String cuitEmpresa);

    boolean existsByCuitEmpresa(String cuitEmpresa);

    Optional<Empresa> findByMailEmpresa(String mailEmpresa);

    List<Empresa> findByFechaBajaEmpresaIsNull();

    long countByFechaBajaEmpresaIsNull();

    long countByFechaAltaEmpresaBetweenAndFechaBajaEmpresaIsNull(
            java.time.LocalDateTime start, java.time.LocalDateTime end
    );
}
