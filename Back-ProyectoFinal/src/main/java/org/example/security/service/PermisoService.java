package org.example.security.service;

import lombok.RequiredArgsConstructor;
import org.example.security.dto.CreatePermisoWithEndpointsRequest;
import org.example.security.dto.EndpointResponseDTO;
import org.example.security.dto.PermisoResponseDTO;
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
public class PermisoService {

    private final PermisoRepository permisoRepository;
    private final EndpointRepository endpointRepository;
    private final PermisoEndpointRepository permisoEndpointRepository;
    private final UserRepository userRepository;

    @Transactional
    public PermisoResponseDTO createPermisoWithEndpoints(CreatePermisoWithEndpointsRequest request, String currentUsername) {
        String modulo = request.getModulo().trim().toUpperCase();

        if (permisoRepository.existsByModulo(modulo)) {
            throw new IllegalArgumentException("Ya existe un permiso registrado para el módulo: " + modulo);
        }

        Permiso permiso = Permiso.builder()
                .modulo(modulo)
                .fechaBajaPermiso(null)
                .build();
        Permiso savedPermiso = permisoRepository.save(permiso);

        AppUser currentUser = null;
        if (currentUsername != null && !currentUsername.isBlank()) {
            currentUser = userRepository.findByUsername(currentUsername).orElse(null);
        }

        List<EndpointResponseDTO> attachedEndpoints = new ArrayList<>();

        if (request.getEndpointIds() != null && !request.getEndpointIds().isEmpty()) {
            for (Long endpointId : request.getEndpointIds()) {
                Endpoint endpoint = endpointRepository.findById(endpointId)
                        .orElseThrow(() -> new RuntimeException("Endpoint no encontrado con ID: " + endpointId));

                PermisoEndpoint permisoEndpoint = PermisoEndpoint.builder()
                        .permiso(savedPermiso)
                        .endpoint(endpoint)
                        .fechaAsignacion(LocalDateTime.now())
                        .fechaBaja(null)
                        .asignadoPor(currentUser)
                        .build();

                permisoEndpointRepository.save(permisoEndpoint);

                attachedEndpoints.add(EndpointResponseDTO.builder()
                        .id(endpoint.getId())
                        .metodo(endpoint.getMetodo())
                        .path(endpoint.getPath())
                        .adminOnly(endpoint.getAdminOnly())
                        .descripcion(endpoint.getDescripcion())
                        .build());
            }
        }

        return PermisoResponseDTO.builder()
                .id(savedPermiso.getId())
                .modulo(savedPermiso.getModulo())
                .fechaBajaPermiso(savedPermiso.getFechaBajaPermiso())
                .endpoints(attachedEndpoints)
                .build();
    }

    @Transactional(readOnly = true)
    public List<PermisoResponseDTO> getAllPermisos() {
        return permisoRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PermisoResponseDTO> getActivePermisos() {
        return permisoRepository.findByFechaBajaPermisoIsNull().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PermisoResponseDTO getPermisoById(Long id) {
        Permiso permiso = permisoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Permiso no encontrado con ID: " + id));
        return mapToDTO(permiso);
    }

    @Transactional
    public PermisoResponseDTO updatePermiso(Long id, String newModulo) {
        return updatePermisoWithEndpoints(id, newModulo, null, null);
    }

    @Transactional
    public PermisoResponseDTO updatePermisoWithEndpoints(Long id, String newModulo, List<Long> endpointIds, String currentUsername) {
        Permiso permiso = permisoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Permiso no encontrado con ID: " + id));

        String formattedModulo = newModulo.trim().toUpperCase();
        permisoRepository.findByModulo(formattedModulo).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new IllegalArgumentException("Ya existe otro permiso con el módulo: " + formattedModulo);
            }
        });

        permiso.setModulo(formattedModulo);
        Permiso updated = permisoRepository.save(permiso);

        if (endpointIds != null) {
            AppUser currentUser = null;
            if (currentUsername != null && !currentUsername.isBlank()) {
                currentUser = userRepository.findByUsername(currentUsername).orElse(null);
            }

            List<PermisoEndpoint> currentActive = permisoEndpointRepository.findByPermisoIdAndFechaBajaIsNull(id);
            for (PermisoEndpoint pe : currentActive) {
                if (!endpointIds.contains(pe.getEndpoint().getId())) {
                    pe.setFechaBaja(LocalDateTime.now());
                    pe.setRevocadoPor(currentUser);
                    permisoEndpointRepository.save(pe);
                }
            }

            for (Long epId : endpointIds) {
                Endpoint endpoint = endpointRepository.findById(epId)
                        .orElseThrow(() -> new RuntimeException("Endpoint no encontrado con ID: " + epId));

                Optional<PermisoEndpoint> opt = permisoEndpointRepository.findByPermisoIdAndEndpointId(id, epId);
                if (opt.isPresent()) {
                    PermisoEndpoint pe = opt.get();
                    if (pe.getFechaBaja() != null) {
                        pe.setFechaBaja(null);
                        pe.setFechaAsignacion(LocalDateTime.now());
                        pe.setAsignadoPor(currentUser);
                        pe.setRevocadoPor(null);
                        permisoEndpointRepository.save(pe);
                    }
                } else {
                    PermisoEndpoint newPe = PermisoEndpoint.builder()
                            .permiso(updated)
                            .endpoint(endpoint)
                            .fechaAsignacion(LocalDateTime.now())
                            .fechaBaja(null)
                            .asignadoPor(currentUser)
                            .build();
                    permisoEndpointRepository.save(newPe);
                }
            }
        }

        return mapToDTO(updated);
    }

    @Transactional
    public void togglePermisoStatus(Long id) {
        Permiso permiso = permisoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Permiso no encontrado con ID: " + id));

        permiso.setFechaBajaPermiso(permiso.getFechaBajaPermiso() == null ? LocalDateTime.now() : null);
        permisoRepository.save(permiso);
    }

    public PermisoResponseDTO mapToDTO(Permiso permiso) {
        if (permiso == null) return null;

        List<EndpointResponseDTO> endpoints = permisoEndpointRepository.findByPermisoIdAndFechaBajaIsNull(permiso.getId()).stream()
                .map(pe -> EndpointResponseDTO.builder()
                        .id(pe.getEndpoint().getId())
                        .metodo(pe.getEndpoint().getMetodo())
                        .path(pe.getEndpoint().getPath())
                        .adminOnly(pe.getEndpoint().getAdminOnly())
                        .descripcion(pe.getEndpoint().getDescripcion())
                        .build())
                .collect(Collectors.toList());

        return PermisoResponseDTO.builder()
                .id(permiso.getId())
                .modulo(permiso.getModulo())
                .fechaBajaPermiso(permiso.getFechaBajaPermiso())
                .endpoints(endpoints)
                .build();
    }
}
