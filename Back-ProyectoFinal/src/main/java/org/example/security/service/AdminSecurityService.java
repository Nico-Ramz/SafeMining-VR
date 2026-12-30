package org.example.security.service;

import lombok.RequiredArgsConstructor;

import org.example.entity.Empresa;
import org.example.repository.CapacitadoRepository;
import org.example.repository.CoordinadorRepository;
import org.example.repository.EmpresaRepository;
import org.example.security.entity.AppUser;
import org.example.security.entity.Role;
import org.example.security.repository.PermisoRepository;
import org.example.security.repository.RolPermisoRepository;
import org.example.security.repository.RoleRepository;
import org.example.security.repository.UserRepository;
import org.example.security.repository.UsuarioRolRepository;
import org.example.security.dto.RoleResponseDTO;
import org.example.security.dto.UserResponseDTO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminSecurityService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final EmpresaRepository empresaRepository;
    private final PasswordEncoder passwordEncoder;
    private final RolPermisoRepository rolPermisoRepository;
    private final PermisoRepository permisoRepository;
    private final PermisoService permisoService;
    private final ValidationService validationService;
    private final UsuarioRolRepository usuarioRolRepository;
    private final org.example.security.repository.FrontendPathRepository frontendPathRepository;
    private final CapacitadoRepository capacitadoRepository;
    private final CoordinadorRepository coordinadorRepository;

    // ==========================================
    // USUARIOS
    // ==========================================

    @Transactional(readOnly = true)
    public List<UserResponseDTO> getAllUsers() {
        return userRepository.findAll().stream()
                .map(user -> UserResponseDTO.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .email(user.getEmail())
                        .roles(user.getRoles().stream().map(Role::getName).collect(Collectors.toList()))
                        .fechaHoraBaja(user.getFechaHoraBaja())
                        .idEmpresa(user.getEmpresa() != null ? user.getEmpresa().getIdEmpresa() : null)
                        .nombreEmpresa(user.getEmpresa() != null ? user.getEmpresa().getRazonSocialEmpresa() : null)
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public void createNewUser(String username, String email, String rawPassword, List<String> roleNames) {
        createNewUser(username, email, rawPassword, roleNames, null, null);
    }

    @Transactional
    public void createNewUser(String username, String email, String rawPassword, List<String> roleNames, Long idEmpresa, String currentUsername) {
        validationService.validateUserCreation(username, email, rawPassword);

        AppUser currentUser = currentUsername != null ? userRepository.findByUsername(currentUsername).orElse(null) : null;
        boolean isCreatorAdmin = currentUser != null && currentUser.getRoles().stream().anyMatch(r -> "ROLE_ADMIN".equals(r.getName()));

        AppUser newUser = new AppUser();
        newUser.setUsername(username);
        newUser.setEmail(email);
        newUser.setPassword(passwordEncoder.encode(rawPassword));

        // Asignación de empresa según el rol del creador
        if (isCreatorAdmin) {
            if (idEmpresa != null) {
                Empresa empresa = empresaRepository.findById(idEmpresa)
                        .orElseThrow(() -> new RuntimeException("Empresa no encontrada con ID: " + idEmpresa));
                newUser.setEmpresa(empresa);
            } else {
                newUser.setEmpresa(null); // Sin empresa para Administradores Globales
            }
        } else {
            // Si el creador no es admin (ej: ROLE_COMPANY), asigna forzosamente su propia empresa
            if (currentUser != null && currentUser.getEmpresa() != null) {
                newUser.setEmpresa(currentUser.getEmpresa());
            }
        }

        if (roleNames != null) {
            for (String name : roleNames) {
                Role role = roleRepository.findByName(name)
                        .orElseThrow(() -> new RuntimeException("Rol no encontrado: " + name));
                if (!isCreatorAdmin && Boolean.TRUE.equals(role.getAdminOnly())) {
                    throw new IllegalArgumentException("No tienes permisos para asignar el rol exclusivo de administrador: " + name);
                }
                newUser.addRole(role, currentUser);
            }
        }

        userRepository.save(newUser);
    }

    @Transactional
    public void updateUser(Long userId, String username, String email, List<String> roleNames, Long idEmpresa, String currentUsername) {
        AppUser user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("Usuario no encontrado."));

        AppUser currentUser = currentUsername != null ? userRepository.findByUsername(currentUsername).orElse(null) : null;
        boolean isCreatorAdmin = currentUser != null && currentUser.getRoles().stream().anyMatch(r -> "ROLE_ADMIN".equals(r.getName()));

        if (!isCreatorAdmin && currentUser != null && currentUser.getEmpresa() != null) {
            if (user.getEmpresa() == null || !user.getEmpresa().getIdEmpresa().equals(currentUser.getEmpresa().getIdEmpresa())) {
                throw new IllegalArgumentException("No puedes editar un usuario de otra empresa.");
            }
        }

        // Si es ADMIN, permitir actualizar o remover la empresa asignada
        if (isCreatorAdmin) {
            if (idEmpresa != null) {
                Empresa empresa = empresaRepository.findById(idEmpresa)
                        .orElseThrow(() -> new RuntimeException("Empresa no encontrada con ID: " + idEmpresa));
                user.setEmpresa(empresa);
            } else {
                user.setEmpresa(null);
            }
        }

        // REGLA: El admin no puede quitarse su propio rol ROLE_ADMIN
        if (user.getUsername().equals(currentUsername) && (roleNames == null || !roleNames.contains("ROLE_ADMIN"))) {
            throw new IllegalArgumentException("Seguridad: No puedes quitarte a ti mismo el privilegio de Administrador.");
        }

        // REGLA: Validar que el nuevo correo o usuario no pertenezca a otra cuenta
        validationService.validateUserUniqueness(username, email, userId);

        user.setUsername(username);
        user.setEmail(email);

        if (roleNames != null) {
            // Desasignar roles que ya no estén en la lista
            Set<Role> currentActiveRoles = user.getRoles();
            for (Role r : currentActiveRoles) {
                if (!roleNames.contains(r.getName())) {
                    user.removeRole(r);
                }
            }

            // Asignar nuevos roles o reactivarlos
            for (String rName : roleNames) {
                Role role = roleRepository.findByName(rName)
                        .orElseThrow(() -> new RuntimeException("Rol no encontrado: " + rName));
                if (!isCreatorAdmin && Boolean.TRUE.equals(role.getAdminOnly())) {
                    throw new IllegalArgumentException("No tienes permisos para asignar el rol exclusivo de administrador: " + rName);
                }
                user.addRole(role, currentUser);
            }
        }

        user.setFechaModificacion(LocalDateTime.now());
        userRepository.save(user);
    }

    @Transactional
    public void logicallyDeleteUser(Long userId, String currentUsername) {
        AppUser user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("Usuario no encontrado."));
        AppUser currentUser = currentUsername != null ? userRepository.findByUsername(currentUsername).orElse(null) : null;
        boolean isCreatorAdmin = currentUser != null && currentUser.getRoles().stream().anyMatch(r -> "ROLE_ADMIN".equals(r.getName()));

        if (!isCreatorAdmin && currentUser != null && currentUser.getEmpresa() != null) {
            if (user.getEmpresa() == null || !user.getEmpresa().getIdEmpresa().equals(currentUser.getEmpresa().getIdEmpresa())) {
                throw new IllegalArgumentException("No puedes modificar un usuario de otra empresa.");
            }
        }

        // REGLA: El usuario no puede darse de baja a sí mismo
        if (user.getUsername().equals(currentUsername) && user.getFechaHoraBaja() == null) {
            throw new IllegalArgumentException("Seguridad: No puedes dar de baja tu propia cuenta.");
        }

        // REGLA: No se puede dar de baja a un usuario coordinador si tiene un programa asignado
        validationService.validateUserDeactivation(user);

        user.setFechaHoraBaja(user.getFechaHoraBaja() == null ? LocalDateTime.now() : null);
        AppUser saved = userRepository.save(user);

        // Sincronizar estado de baja en la entidad Capacitado si existe
        capacitadoRepository.findByUsuario(saved).ifPresent(cap -> {
            cap.setFechaBajaCapacitado(saved.getFechaHoraBaja());
            capacitadoRepository.save(cap);
        });

        // Sincronizar estado de baja en la entidad Coordinador si existe
        coordinadorRepository.findByUsuarioId(saved.getId()).ifPresent(coord -> {
            coord.setFechaBajaCoordinador(saved.getFechaHoraBaja());
            coordinadorRepository.save(coord);
        });
    }

    // ==========================================
    // ROLES
    // ==========================================

    @Transactional(readOnly = true)
    public List<RoleResponseDTO> getAllRoles() {
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        return roleRepository.findAll().stream()
                .filter(r -> isAdmin || r.getAdminOnly() == null || !r.getAdminOnly())
                .map(role -> {
                    List<org.example.security.dto.PermisoResponseDTO> permisos = rolPermisoRepository.findByRoleIdAndFechaBajaRolPermisoIsNull(role.getId())
                            .stream()
                            .map(rp -> permisoService.mapToDTO(rp.getPermiso()))
                            .collect(Collectors.toList());

                    return RoleResponseDTO.builder()
                            .id(role.getId())
                            .name(role.getName())
                            .descripcion(role.getDescripcion())
                            .fechaHoraBaja(role.getFechaHoraBaja())
                            .adminOnly(role.getAdminOnly())
                            .permisos(permisos)
                            .build();
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public void createRole(String roleName) {
        createRole(roleName, null, false, null);
    }

    @Transactional
    public void createRole(String roleName, String descripcion, Boolean adminOnly, List<Long> permisoIds) {
        String formattedName = roleName.startsWith("ROLE_") ? roleName.toUpperCase() : "ROLE_" + roleName.toUpperCase();
        validationService.validateRoleUniqueness(formattedName, null);

        Role newRole = new Role();
        newRole.setName(formattedName);
        newRole.setDescripcion(descripcion);
        newRole.setAdminOnly(adminOnly != null ? adminOnly : false);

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

    @Transactional
    public void updateRole(Long roleId, String newName) {
        updateRole(roleId, newName, null, false, null);
    }

    @Transactional
    public void updateRole(Long roleId, String newName, String descripcion, Boolean adminOnly, List<Long> permisoIds) {
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new RuntimeException("Rol no encontrado."));

        String formattedName = newName.startsWith("ROLE_") ? newName.toUpperCase() : "ROLE_" + newName.toUpperCase();
        if (!role.getName().equalsIgnoreCase(formattedName)) {
            validationService.validateRoleUniqueness(formattedName, roleId);
            role.setName(formattedName);
        }

        if (descripcion != null) {
            role.setDescripcion(descripcion);
        }
        
        if (adminOnly != null) {
            role.setAdminOnly(adminOnly);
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

    @Transactional
    public void logicallyDeleteRole(Long roleId) {
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new RuntimeException("Rol no encontrado."));

        // REGLA: No se puede dar de baja si está en uso por usuarios activos
        boolean isUsed = usuarioRolRepository.existsByRoleIdAndFechaBajaIsNull(roleId);
        if (isUsed && role.getFechaHoraBaja() == null) {
            throw new IllegalArgumentException("No se puede dar de baja este rol porque hay usuarios activos que lo poseen.");
        }

        role.setFechaHoraBaja(role.getFechaHoraBaja() == null ? LocalDateTime.now() : null);
        roleRepository.save(role);
    }
}