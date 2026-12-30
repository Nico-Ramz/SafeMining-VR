package org.example.security.repository;

import org.example.security.entity.PermisoEndpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PermisoEndpointRepository extends JpaRepository<PermisoEndpoint, Long> {

    Optional<PermisoEndpoint> findByPermisoIdAndEndpointId(Long permisoId, Long endpointId);

    List<PermisoEndpoint> findByPermisoIdAndFechaBajaIsNull(Long permisoId);

    List<PermisoEndpoint> findByPermisoIdInAndFechaBajaIsNull(List<Long> permisoIds);

    List<PermisoEndpoint> findByPermisoId(Long permisoId);

    List<PermisoEndpoint> findByEndpointIdAndFechaBajaIsNull(Long endpointId);

    List<PermisoEndpoint> findByEndpointId(Long endpointId);

    boolean existsByEndpointIdAndFechaBajaIsNull(Long endpointId);
}
