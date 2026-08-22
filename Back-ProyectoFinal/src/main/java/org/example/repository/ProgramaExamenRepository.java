package org.example.repository;

import org.example.entity.ProgramaExamen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProgramaExamenRepository extends JpaRepository<ProgramaExamen, Long> {
}