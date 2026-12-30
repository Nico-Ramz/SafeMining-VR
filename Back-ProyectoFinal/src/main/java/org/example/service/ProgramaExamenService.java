package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.entity.ProgramaExamen;
import org.example.repository.ProgramaExamenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProgramaExamenService {

    private final ProgramaExamenRepository repository;

    @Transactional(readOnly = true)
    public List<ProgramaExamen> findAll() {
        return repository.findAll();
    }
    
    @Transactional
    public ProgramaExamen create(ProgramaExamen programa) {
        return repository.save(programa);
    }
}