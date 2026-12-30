package org.example.security.repository;

import org.example.security.entity.FrontendPath;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FrontendPathRepository extends JpaRepository<FrontendPath, Long> {
    Optional<FrontendPath> findByUrl(String url);
}
