package org.example.security.service;

import lombok.RequiredArgsConstructor;

import org.example.security.entity.AppUser;
import org.example.security.entity.Role;
import org.example.security.repository.PermisoRepository;
import org.example.security.repository.RolPermisoRepository;
import org.example.security.repository.RoleRepository;
import org.example.security.repository.UserRepository;
import org.example.security.dto.RoleResponseDTO;
import org.example.security.dto.UserResponseDTO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminSecurityService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final RolPermisoRepository rolPermisoRepository;
    private final PermisoRepository permisoRepository;
    private final PermisoService permisoService;
    private final ValidationService validationService;
    private final org.example.security.repository.FrontendPathRepository frontendPathRepository;

    // ==========================================
    // USUARIOS
    // ==========================================

    public List<UserResponseDTO> getAllUsers() {
        return userRepository.findAll().stream()
                .map(user -> UserResponseDTO.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .email(user.getEmail())
                        .roles(user.getRoles().stream().map(Role::getName).collect(Collectors.toList()))
                        .fechaHoraBaja(user.getFechaHoraBaja())
                        .build())
                .collect(Collectors.toList());
    }

    public void createNewUser(String username, String email, String rawPassword, List<String> roleNames) {
        validationService.validateUserUniqueness(username, email, null);

        Set<Role> assignedRoles = roleNames.stream()
                .map(name -> roleRepository.findByName(name).orElseThrow(() -> new RuntimeException("Rol no encontrado: " + name)))
                .collect(Collectors.toSet());

        AppUser newUser = new AppUser();
        newUser.setUsername(username);
        newUser.setEmail(email);
        newUser.setPassword(passwordEncoder.encode(rawPassword));
        newUser.setRoles(assignedRoles);
        userRepository.save(newUser);
    }

    public void updateUser(Long userId, String username, String email, List<String> roleNames, String currentUsername) {
        AppUser user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("Usuario no encontrado."));

        // REGLA: El admin no puede quitarse su propio rol ROLE_ADMIN
        if (user.getUsername().equals(currentUsername) && !roleNames.contains("ROLE_ADMIN")) {
            throw new IllegalArgumentException("Seguridad: No puedes quitarte a ti mismo el privilegio de Administrador.");
        }

        // REGLA: Validar que el nuevo correo o usuario no pertenezca a otra cuenta
        validationService.validateUserUniqueness(username, email, userId);

        user.setUsername(username);
        user.setEmail(email);

        Set<Role> assignedRoles = roleNames.stream()
                .map(name -> roleRepository.findByName(name).orElseThrow(() -> new RuntimeException("Rol no encontrado: " + name)))
                .collect(Collectors.toSet());

        user.setRoles(assignedRoles);
        userRepository.save(user);
    }

    public void logicallyDeleteUser(Long userId, String currentUsername) {
        AppUser user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("Usuario no encontrado."));

        // REGLA: El admin no puede darse de baja a sí mismo
        if (user.getUsername().equals(currentUsername) && user.getFechaHoraBaja() == null) {
            throw new IllegalArgumentException("Seguridad: No puedes dar de baja tu propia cuenta.");
        }

        user.setFechaHoraBaja(user.getFechaHoraBaja() == null ? LocalDateTime.now() : null);
        userRepository.save(user);
    }

    // ==========================================
    // ROLES
    // ==========================================

    public List<RoleResponseDTO> getAllRoles() {
        return roleRepository.findAll().stream()
                .map(role -> {
                    List<org.example.security.dto.PermisoResponseDTO> permisos = rolPermisoRepository.findByRoleIdAndFechaBajaRolPermisoIsNull(role.getId())
                            .stream()
                            .map(rp -> permisoService.mapToDTO(rp.getPermiso()))
                            .collect(Collectors.toList());

                    List<org.example.security.dto.FrontendPathDto> paths = role.getFrontendPaths().stream()
                            .map(p -> org.example.security.dto.FrontendPathDto.builder()
                                    .id(p.getId()).label(p.getLabel()).url(p.getUrl()).iconName(p.getIconName()).orden(p.getOrden())
                                    .build())
                            .collect(Collectors.toList());

                    return RoleResponseDTO.builder()
                            .id(role.getId())
                            .name(role.getName())
                            .descripcion(role.getDescripcion())
                            .fechaHoraBaja(role.getFechaHoraBaja())
                            .permisos(permisos)
                            .frontendPaths(paths)
                            .build();
                })
                .collect(Collectors.toList());
    }

    public void createRole(String roleName) {
        createRole(roleName, null, null, null);
    }

    public void createRole(String roleName, String descripcion, List<Long> permisoIds, List<Long> frontendPathIds) {
        String formattedName = roleName.startsWith("ROLE_") ? roleName.toUpperCase() : "ROLE_" + roleName.toUpperCase();
        validationService.validateRoleUniqueness(formattedName, null);

        Role newRole = new Role();
        newRole.setName(formattedName);
        newRole.setDescripcion(descripcion);

        if (frontendPathIds != null && !frontendPathIds.isEmpty()) {
            List<org.example.security.entity.FrontendPath> paths = frontendPathRepository.findAllById(frontendPathIds);
            newRole.setFrontendPaths(new java.util.HashSet<>(paths));
        }

        Role saved = roleRepository.save(newRole);

        if (permisoIds != null && !permisoIds.isEmpty()) {
            for (Long pId : permisoIds) {
                org.example.security.entity.Permiso perm = permisoRepository.findById(pId)
                        .orElseThrow(() -> new RuntimeException("Permiso no encontrado con ID: " + pId));
                org.example.security.entity.RolPermiso rp = org.example.security.entity.RolPermiso.builder()
                        .role(saved)
                        .permiso(perm)
                        .fechaAltaRolPermiso(LocalDateTime.now())
                        .fechaBajaRolPermiso(null)
                        .build();
                rolPermisoRepository.save(rp);
            }
        }
    }

    public void updateRole(Long roleId, String newName) {
        updateRole(roleId, newName, null, null, null);
    }

    public void updateRole(Long roleId, String newName, String descripcion, List<Long> permisoIds, List<Long> frontendPathIds) {
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new RuntimeException("Rol no encontrado."));

        String formattedName = newName.startsWith("ROLE_") ? newName.toUpperCase() : "ROLE_" + newName.toUpperCase();
        if (!role.getName().equalsIgnoreCase(formattedName)) {
            validationService.validateRoleUniqueness(formattedName, roleId);
            role.setName(formattedName);
        }

        if (descripcion != null) {
            role.setDescripcion(descripcion);
        }

        if (frontendPathIds != null) {
            List<org.example.security.entity.FrontendPath> paths = frontendPathRepository.findAllById(frontendPathIds);
            role.setFrontendPaths(new java.util.HashSet<>(paths));
        }

        roleRepository.save(role);

        if (permisoIds != null) {
            List<org.example.security.entity.RolPermiso> currentActive = rolPermisoRepository.findByRoleIdAndFechaBajaRolPermisoIsNull(roleId);
            for (org.example.security.entity.RolPermiso rp : currentActive) {
                if (!permisoIds.contains(rp.getPermiso().getId())) {
                    rp.setFechaBajaRolPermiso(LocalDateTime.now());
                    rolPermisoRepository.save(rp);
                }
            }

            for (Long pId : permisoIds) {
                org.example.security.entity.Permiso perm = permisoRepository.findById(pId)
                        .orElseThrow(() -> new RuntimeException("Permiso no encontrado con ID: " + pId));

                java.util.Optional<org.example.security.entity.RolPermiso> opt = rolPermisoRepository.findByRoleIdAndPermisoId(roleId, pId);
                if (opt.isPresent()) {
                    org.example.security.entity.RolPermiso rp = opt.get();
                    if (rp.getFechaBajaRolPermiso() != null) {
                        rp.setFechaBajaRolPermiso(null);
                        rp.setFechaAltaRolPermiso(LocalDateTime.now());
                        rolPermisoRepository.save(rp);
                    }
                } else {
                    org.example.security.entity.RolPermiso rp = org.example.security.entity.RolPermiso.builder()
                            .role(role)
                            .permiso(perm)
                            .fechaAltaRolPermiso(LocalDateTime.now())
                            .fechaBajaRolPermiso(null)
                            .build();
                    rolPermisoRepository.save(rp);
                }
            }
        }
    }

    public void logicallyDeleteRole(Long roleId) {
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new RuntimeException("Rol no encontrado."));

        // REGLA: No se puede dar de baja si está en uso
        boolean isUsed = userRepository.findAll().stream().anyMatch(u -> u.getRoles().contains(role));
        if (isUsed && role.getFechaHoraBaja() == null) {
            throw new IllegalArgumentException("No se puede dar de baja este rol porque hay usuarios activos que lo poseen.");
        }

        role.setFechaHoraBaja(role.getFechaHoraBaja() == null ? LocalDateTime.now() : null);
        roleRepository.save(role);
    }

}