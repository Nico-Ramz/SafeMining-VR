package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.entity.ProgramaExamen;
import org.example.repository.ProgramaExamenRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProgramaExamenService {

    private final ProgramaExamenRepository repository;

    public List<ProgramaExamen> findAll() {
        return repository.findAll(); // Filtro automático aplicado por AOP
    }
    
    public ProgramaExamen create(ProgramaExamen programa) {
        return repository.save(programa); // IDs inyectados por @PrePersist
    }
}