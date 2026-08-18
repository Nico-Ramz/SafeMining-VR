package org.example.security.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.security.dto.EndpointRequestDTO;
import org.example.security.dto.EndpointResponseDTO;
import org.example.security.service.EndpointService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/security/endpoints")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("hasRole('ADMIN') or @securityAccessService.hasAccess(authentication)")
public class EndpointController {

    private final EndpointService endpointService;

    @GetMapping
    public ResponseEntity<List<EndpointResponseDTO>> getAllEndpoints() {
        return ResponseEntity.ok(endpointService.getAllEndpoints());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getEndpointById(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(endpointService.getEndpointById(id));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<?> createEndpoint(@Valid @RequestBody EndpointRequestDTO request) {
        try {
            EndpointResponseDTO created = endpointService.createEndpoint(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/batch")
    public ResponseEntity<?> createEndpointsBatch(@RequestBody List<EndpointRequestDTO> requests) {
        try {
            List<EndpointResponseDTO> createdList = endpointService.createEndpointsBatch(requests);
            return ResponseEntity.status(HttpStatus.CREATED).body(createdList);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateEndpoint(@PathVariable Long id, @Valid @RequestBody EndpointRequestDTO request) {
        try {
            EndpointResponseDTO updated = endpointService.updateEndpoint(id, request);
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteEndpoint(@PathVariable Long id) {
        try {
            endpointService.deleteEndpoint(id);
            return ResponseEntity.ok(Map.of("message", "Endpoint eliminado correctamente."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}
