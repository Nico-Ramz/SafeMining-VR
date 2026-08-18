package org.example.security.service;

import lombok.RequiredArgsConstructor;
import org.example.security.dto.AssignEndpointsToPermisoRequest;
import org.example.security.dto.PermisoEndpointResponseDTO;
import org.example.security.entity.AppUser;
import org.example.security.entity.Endpoint;
import org.example.security.entity.Permiso;
import org.example.security.entity.PermisoEndpoint;
import org.example.security.repository.EndpointRepository;
import org.example.security.repository.PermisoEndpointRepository;
import org.example.security.repository.PermisoRepository;
import org.example.security.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PermisoEndpointService {

    private final PermisoRepository permisoRepository;
    private final EndpointRepository endpointRepository;
    private final PermisoEndpointRepository permisoEndpointRepository;
    private final UserRepository userRepository;

    @Transactional
    public List<PermisoEndpointResponseDTO> assignEndpointsToPermiso(AssignEndpointsToPermisoRequest request, String currentUsername) {
        Permiso permiso = permisoRepository.findById(request.getPermisoId())
                .orElseThrow(() -> new RuntimeException("Permiso no encontrado con ID: " + request.getPermisoId()));

        AppUser currentUser = null;
        if (currentUsername != null && !currentUsername.isBlank()) {
            currentUser = userRepository.findByUsername(currentUsername).orElse(null);
        }

        List<PermisoEndpointResponseDTO> result = new ArrayList<>();

        for (Long endpointId : request.getEndpointIds()) {
            Endpoint endpoint = endpointRepository.findById(endpointId)
                    .orElseThrow(() -> new RuntimeException("Endpoint no encontrado con ID: " + endpointId));

            Optional<PermisoEndpoint> existingOpt = permisoEndpointRepository.findByPermisoIdAndEndpointId(permiso.getId(), endpoint.getId());

            PermisoEndpoint relation;
            if (existingOpt.isPresent()) {
                relation = existingOpt.get();
                // Si estaba dado de baja o activo, actualizamos auditoría y restauramos
                relation.setFechaBaja(null);
                relation.setFechaAsignacion(LocalDateTime.now());
                relation.setAsignadoPor(currentUser);
                relation.setRevocadoPor(null);
            } else {
                relation = PermisoEndpoint.builder()
                        .permiso(permiso)
                        .endpoint(endpoint)
                        .fechaAsignacion(LocalDateTime.now())
                        .fechaBaja(null)
                        .asignadoPor(currentUser)
                        .build();
            }

            PermisoEndpoint saved = permisoEndpointRepository.save(relation);
            result.add(mapToDTO(saved));
        }

        return result;
    }

    @Transactional
    public PermisoEndpointResponseDTO removeEndpointFromPermiso(Long permisoId, Long endpointId, String currentUsername) {
        PermisoEndpoint relation = permisoEndpointRepository.findByPermisoIdAndEndpointId(permisoId, endpointId)
                .orElseThrow(() -> new RuntimeException("No existe asignación entre el permiso ID " + permisoId + " y el endpoint ID " + endpointId));

        if (relation.getFechaBaja() != null) {
            throw new IllegalStateException("El endpoint ya se encuentra dado de baja para este permiso.");
        }

        AppUser currentUser = null;
        if (currentUsername != null && !currentUsername.isBlank()) {
            currentUser = userRepository.findByUsername(currentUsername).orElse(null);
        }

        relation.setFechaBaja(LocalDateTime.now());
        relation.setRevocadoPor(currentUser);

        PermisoEndpoint updated = permisoEndpointRepository.save(relation);
        return mapToDTO(updated);
    }

    @Transactional(readOnly = true)
    public List<PermisoEndpointResponseDTO> getEndpointsByPermisoId(Long permisoId) {
        if (!permisoRepository.existsById(permisoId)) {
            throw new RuntimeException("Permiso no encontrado con ID: " + permisoId);
        }

        return permisoEndpointRepository.findByPermisoIdAndFechaBajaIsNull(permisoId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PermisoEndpointResponseDTO> getPermisosByEndpointId(Long endpointId) {
        if (!endpointRepository.existsById(endpointId)) {
            throw new RuntimeException("Endpoint no encontrado con ID: " + endpointId);
        }

        return permisoEndpointRepository.findByEndpointIdAndFechaBajaIsNull(endpointId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public PermisoEndpointResponseDTO mapToDTO(PermisoEndpoint entity) {
        if (entity == null) return null;
        return PermisoEndpointResponseDTO.builder()
                .id(entity.getId())
                .permisoId(entity.getPermiso().getId())
                .modulo(entity.getPermiso().getModulo())
                .endpointId(entity.getEndpoint().getId())
                .metodo(entity.getEndpoint().getMetodo())
                .path(entity.getEndpoint().getPath())
                .fechaAsignacion(entity.getFechaAsignacion())
                .fechaBaja(entity.getFechaBaja())
                .asignadoPorUsername(entity.getAsignadoPor() != null ? entity.getAsignadoPor().getUsername() : null)
                .revocadoPorUsername(entity.getRevocadoPor() != null ? entity.getRevocadoPor().getUsername() : null)
                .build();
    }
}
