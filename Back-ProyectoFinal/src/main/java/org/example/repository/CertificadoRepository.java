package org.example.repository;

import org.example.entity.Certificado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CertificadoRepository extends JpaRepository<Certificado, Long> {

    Optional<Certificado> findByCapacitadoProgramaIdCapacitadoPrograma(Long idCapacitadoPrograma);

    Optional<Certificado> findByCodigoValidacion(String codigoValidacion);

    Optional<Certificado> findByCodigoValidacionIgnoreCase(String codigoValidacion);

    Optional<Certificado> findByHashSha256(String hashSha256);
}
