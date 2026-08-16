package org.example.security.service;

import lombok.RequiredArgsConstructor;

import org.example.security.entity.AppUser;
import org.example.security.entity.Role;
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
        if (userRepository.findAll().stream().anyMatch(u -> u.getEmail().equals(email) || u.getUsername().equals(username))) {
            throw new IllegalArgumentException("El usuario o correo ya existe en el sistema.");
        }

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
                .map(role -> RoleResponseDTO.builder()
                        .id(role.getId())
                        .name(role.getName())
                        .fechaHoraBaja(role.getFechaHoraBaja())
                        .build())
                .collect(Collectors.toList());
    }

    public void createRole(String roleName) {
        String formattedName = roleName.startsWith("ROLE_") ? roleName.toUpperCase() : "ROLE_" + roleName.toUpperCase();
        if (roleRepository.findByName(formattedName).isPresent()) {
            throw new IllegalArgumentException("El rol ya existe.");
        }
        Role newRole = new Role();
        newRole.setName(formattedName);
        roleRepository.save(newRole);
    }

    public void updateRole(Long roleId, String newName) {
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new RuntimeException("Rol no encontrado."));

        // REGLA: No se puede modificar si está en uso
        boolean isUsed = userRepository.findAll().stream().anyMatch(u -> u.getRoles().contains(role));
        if (isUsed) {
            throw new IllegalArgumentException("No se puede modificar este rol porque hay usuarios activos que lo poseen.");
        }

        String formattedName = newName.startsWith("ROLE_") ? newName.toUpperCase() : "ROLE_" + newName.toUpperCase();
        role.setName(formattedName);
        roleRepository.save(role);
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