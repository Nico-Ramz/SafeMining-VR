package org.example.security.repository;

import org.example.security.entity.Endpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EndpointRepository extends JpaRepository<Endpoint, Long> {

    Optional<Endpoint> findByMetodoAndPath(String metodo, String path);

    boolean existsByMetodoAndPath(String metodo, String path);

    List<Endpoint> findByAdminOnly(Boolean adminOnly);
}
