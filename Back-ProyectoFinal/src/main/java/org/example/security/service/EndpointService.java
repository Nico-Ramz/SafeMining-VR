package org.example.security.service;

import lombok.RequiredArgsConstructor;
import org.example.security.dto.EndpointRequestDTO;
import org.example.security.dto.EndpointResponseDTO;
import org.example.security.entity.Endpoint;
import org.example.security.repository.EndpointRepository;
import org.example.security.repository.PermisoEndpointRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EndpointService {

    private final EndpointRepository endpointRepository;
    private final PermisoEndpointRepository permisoEndpointRepository;

    @Transactional
    public EndpointResponseDTO createEndpoint(EndpointRequestDTO request) {
        String metodo = request.getMetodo().trim().toUpperCase();
        String path = request.getPath().trim();

        if (endpointRepository.existsByMetodoAndPath(metodo, path)) {
            throw new IllegalArgumentException("Ya existe un endpoint registrado con el método " + metodo + " y la ruta " + path);
        }

        Endpoint endpoint = Endpoint.builder()
                .metodo(metodo)
                .path(path)
                .adminOnly(request.getAdminOnly() != null ? request.getAdminOnly() : false)
                .descripcion(request.getDescripcion())
                .build();

        Endpoint saved = endpointRepository.save(endpoint);
        return mapToDTO(saved);
    }

    @Transactional
    public List<EndpointResponseDTO> createEndpointsBatch(List<EndpointRequestDTO> requests) {
        List<EndpointResponseDTO> createdList = new ArrayList<>();
        for (EndpointRequestDTO req : requests) {
            String metodo = req.getMetodo().trim().toUpperCase();
            String path = req.getPath().trim();

            if (!endpointRepository.existsByMetodoAndPath(metodo, path)) {
                Endpoint endpoint = Endpoint.builder()
                        .metodo(metodo)
                        .path(path)
                        .adminOnly(req.getAdminOnly() != null ? req.getAdminOnly() : false)
                        .descripcion(req.getDescripcion())
                        .build();
                createdList.add(mapToDTO(endpointRepository.save(endpoint)));
            }
        }
        return createdList;
    }

    @Transactional(readOnly = true)
    public List<EndpointResponseDTO> getAllEndpoints() {
        return endpointRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EndpointResponseDTO getEndpointById(Long id) {
        Endpoint endpoint = endpointRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Endpoint no encontrado con ID: " + id));
        return mapToDTO(endpoint);
    }

    @Transactional
    public EndpointResponseDTO updateEndpoint(Long id, EndpointRequestDTO request) {
        Endpoint endpoint = endpointRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Endpoint no encontrado con ID: " + id));

        String metodo = request.getMetodo().trim().toUpperCase();
        String path = request.getPath().trim();

        endpointRepository.findByMetodoAndPath(metodo, path).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new IllegalArgumentException("Ya existe otro endpoint registrado con el método " + metodo + " y la ruta " + path);
            }
        });

        endpoint.setMetodo(metodo);
        endpoint.setPath(path);
        endpoint.setAdminOnly(request.getAdminOnly() != null ? request.getAdminOnly() : endpoint.getAdminOnly());
        endpoint.setDescripcion(request.getDescripcion());

        Endpoint updated = endpointRepository.save(endpoint);
        return mapToDTO(updated);
    }

    @Transactional
    public void deleteEndpoint(Long id) {
        if (!endpointRepository.existsById(id)) {
            throw new RuntimeException("Endpoint no encontrado con ID: " + id);
        }

        boolean isAssigned = permisoEndpointRepository.existsByEndpointIdAndFechaBajaIsNull(id);
        if (isAssigned) {
            throw new IllegalStateException("No se puede eliminar el endpoint porque está asignado a permisos activos.");
        }

        endpointRepository.deleteById(id);
    }

    public EndpointResponseDTO mapToDTO(Endpoint endpoint) {
        if (endpoint == null) return null;
        return EndpointResponseDTO.builder()
                .id(endpoint.getId())
                .metodo(endpoint.getMetodo())
                .path(endpoint.getPath())
                .adminOnly(endpoint.getAdminOnly())
                .descripcion(endpoint.getDescripcion())
                .build();
    }
}
