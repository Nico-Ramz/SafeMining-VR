package org.example.security.service;

import lombok.RequiredArgsConstructor;
import org.example.security.dto.AssignPermisosToRoleRequest;
import org.example.security.dto.RolPermisoResponseDTO;
import org.example.security.entity.Permiso;
import org.example.security.entity.RolPermiso;
import org.example.security.entity.Role;
import org.example.security.repository.PermisoRepository;
import org.example.security.repository.RolPermisoRepository;
import org.example.security.repository.RoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RolPermisoService {

    private final RoleRepository roleRepository;
    private final PermisoRepository permisoRepository;
    private final RolPermisoRepository rolPermisoRepository;

    @Transactional
    public List<RolPermisoResponseDTO> assignPermisosToRole(AssignPermisosToRoleRequest request) {
        Role role = roleRepository.findById(request.getRoleId())
                .orElseThrow(() -> new RuntimeException("Rol no encontrado con ID: " + request.getRoleId()));

        List<RolPermisoResponseDTO> result = new ArrayList<>();

        for (Long permisoId : request.getPermisoIds()) {
            Permiso permiso = permisoRepository.findById(permisoId)
                    .orElseThrow(() -> new RuntimeException("Permiso no encontrado con ID: " + permisoId));

            Optional<RolPermiso> existingOpt = rolPermisoRepository.findByRoleIdAndPermisoId(role.getId(), permiso.getId());

            RolPermiso relation;
            if (existingOpt.isPresent()) {
                relation = existingOpt.get();
                relation.setFechaBajaRolPermiso(null);
                relation.setFechaAltaRolPermiso(LocalDateTime.now());
            } else {
                relation = RolPermiso.builder()
                        .role(role)
                        .permiso(permiso)
                        .fechaAltaRolPermiso(LocalDateTime.now())
                        .fechaBajaRolPermiso(null)
                        .build();
            }

            RolPermiso saved = rolPermisoRepository.save(relation);
            result.add(mapToDTO(saved));
        }

        return result;
    }

    @Transactional
    public RolPermisoResponseDTO removePermisoFromRole(Long roleId, Long permisoId) {
        RolPermiso relation = rolPermisoRepository.findByRoleIdAndPermisoId(roleId, permisoId)
                .orElseThrow(() -> new RuntimeException("No existe asignación entre el rol ID " + roleId + " y el permiso ID " + permisoId));

        if (relation.getFechaBajaRolPermiso() != null) {
            throw new IllegalStateException("El permiso ya se encuentra dado de baja para este rol.");
        }

        relation.setFechaBajaRolPermiso(LocalDateTime.now());
        RolPermiso updated = rolPermisoRepository.save(relation);
        return mapToDTO(updated);
    }

    @Transactional(readOnly = true)
    public List<RolPermisoResponseDTO> getPermisosByRoleId(Long roleId) {
        if (!roleRepository.existsById(roleId)) {
            throw new RuntimeException("Rol no encontrado con ID: " + roleId);
        }

        return rolPermisoRepository.findByRoleIdAndFechaBajaRolPermisoIsNull(roleId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<RolPermisoResponseDTO> getRolesByPermisoId(Long permisoId) {
        if (!permisoRepository.existsById(permisoId)) {
            throw new RuntimeException("Permiso no encontrado con ID: " + permisoId);
        }

        return rolPermisoRepository.findByPermisoIdAndFechaBajaRolPermisoIsNull(permisoId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public RolPermisoResponseDTO mapToDTO(RolPermiso entity) {
        if (entity == null) return null;
        return RolPermisoResponseDTO.builder()
                .id(entity.getId())
                .roleId(entity.getRole().getId())
                .roleName(entity.getRole().getName())
                .permisoId(entity.getPermiso().getId())
                .permisoModulo(entity.getPermiso().getModulo())
                .fechaAltaRolPermiso(entity.getFechaAltaRolPermiso())
                .fechaBajaRolPermiso(entity.getFechaBajaRolPermiso())
                .build();
    }
}
