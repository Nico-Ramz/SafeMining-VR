package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.entity.ProgramaExamen;
import org.example.service.ProgramaExamenService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/programa-examen")
@RequiredArgsConstructor
@org.springframework.security.access.prepost.PreAuthorize("@securityAccessService.hasAccess(authentication)")
public class ProgramaExamenController {

    private final ProgramaExamenService service;

    @GetMapping
    public ResponseEntity<List<ProgramaExamen>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @PostMapping
    public ResponseEntity<ProgramaExamen> create(@RequestBody ProgramaExamen programa) {
        return ResponseEntity.ok(service.create(programa));
    }
}