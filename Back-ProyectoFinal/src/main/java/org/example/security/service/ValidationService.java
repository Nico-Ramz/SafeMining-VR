package org.example.security.service;

import lombok.RequiredArgsConstructor;
import org.example.security.entity.AppUser;
import org.example.security.entity.Role;
import org.example.security.repository.RoleRepository;
import org.example.security.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ValidationService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    /**
     * Valida que el nombre de usuario y el correo no estén registrados por otro usuario.
     * @param username Nombre de usuario a validar.
     * @param email Correo electrónico a validar.
     * @param excludeUserId (Opcional) ID del usuario actual que se está editando para ignorarlo en la verificación. Null si es una creación.
     */
    public void validateUserUniqueness(String username, String email, Long excludeUserId) {
        // Validación de Username
        Optional<AppUser> existingByUsername = userRepository.findByUsername(username);
        if (existingByUsername.isPresent() && (excludeUserId == null || !existingByUsername.get().getId().equals(excludeUserId))) {
            throw new IllegalArgumentException("El nombre de usuario ya está en uso.");
        }

        // Validación de Email
        // Validación de Email usando búsqueda directa
        Optional<AppUser> existingByEmail = userRepository.findByEmail(email);
        if (existingByEmail.isPresent() && (excludeUserId == null || !existingByEmail.get().getId().equals(excludeUserId))) {
            throw new IllegalArgumentException("El correo electrónico ya está registrado en otra cuenta.");
        }
    }

    /**
     * Valida que el nombre del rol no exista ya (ignorando el rol actual si se está editando).
     * @param roleName Nombre del rol.
     * @param excludeRoleId ID del rol actual. Null si es una creación.
     */
    public void validateRoleUniqueness(String roleName, Long excludeRoleId) {
        Optional<Role> existingRole = roleRepository.findByName(roleName);
        if (existingRole.isPresent() && (excludeRoleId == null || !existingRole.get().getId().equals(excludeRoleId))) {
            throw new IllegalArgumentException("Ya existe un rol con el nombre " + roleName);
        }
    }
}
