package org.example.security.service;

import lombok.RequiredArgsConstructor;
import org.example.security.entity.AppUser;
import org.example.security.entity.Role;
import org.example.security.repository.RoleRepository;
import org.example.security.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ValidationService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern UPPERCASE_PATTERN = Pattern.compile("[A-Z]");
    private static final Pattern LOWERCASE_PATTERN = Pattern.compile("[a-z]");
    private static final Pattern DIGIT_PATTERN = Pattern.compile("\\d");
    private static final Pattern SPECIAL_CHAR_PATTERN = Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?]");

    /**
     * Valida que el correo electrónico tenga un formato válido.
     */
    public void validateEmailFormat(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("El correo electrónico es obligatorio.");
        }
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("El formato del correo electrónico es inválido.");
        }
    }

    /**
     * Valida la política estricta de contraseñas:
     * - Mínimo 8 caracteres
     * - Al menos una mayúscula
     * - Al menos una minúscula
     * - Al menos un número
     * - Al menos un carácter especial
     */
    public void validatePasswordPolicy(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("La contraseña es obligatoria.");
        }
        if (password.length() < 8) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres.");
        }
        if (!UPPERCASE_PATTERN.matcher(password).find()) {
            throw new IllegalArgumentException("La contraseña debe contener al menos una letra mayúscula.");
        }
        if (!LOWERCASE_PATTERN.matcher(password).find()) {
            throw new IllegalArgumentException("La contraseña debe contener al menos una letra minúscula.");
        }
        if (!DIGIT_PATTERN.matcher(password).find()) {
            throw new IllegalArgumentException("La contraseña debe contener al menos un número.");
        }
        if (!SPECIAL_CHAR_PATTERN.matcher(password).find()) {
            throw new IllegalArgumentException("La contraseña debe contener al menos un carácter especial (!@#$%^&*...).");
        }
    }

    /**
     * Valida unicidad, formato de email y política de contraseña para la creación de usuarios.
     */
    public void validateUserCreation(String username, String email, String password) {
        validateEmailFormat(email);
        validatePasswordPolicy(password);
        validateUserUniqueness(username, email, null);
    }

    /**
     * Valida que el nombre de usuario y el correo no estén registrados por otro usuario.
     */
    public void validateUserUniqueness(String username, String email, Long excludeUserId) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de usuario es obligatorio.");
        }

        // Validación de Username
        Optional<AppUser> existingByUsername = userRepository.findByUsername(username.trim());
        if (existingByUsername.isPresent() && (excludeUserId == null || !existingByUsername.get().getId().equals(excludeUserId))) {
            throw new IllegalArgumentException("El nombre de usuario ya está en uso.");
        }

        // Validación de Email
        Optional<AppUser> existingByEmail = userRepository.findByEmail(email.trim());
        if (existingByEmail.isPresent() && (excludeUserId == null || !existingByEmail.get().getId().equals(excludeUserId))) {
            throw new IllegalArgumentException("El correo electrónico ya está registrado en otra cuenta.");
        }
    }

    /**
     * Valida que el nombre del rol no exista ya.
     */
    public void validateRoleUniqueness(String roleName, Long excludeRoleId) {
        if (roleName == null || roleName.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del rol es obligatorio.");
        }
        Optional<Role> existingRole = roleRepository.findByName(roleName.trim());
        if (existingRole.isPresent() && (excludeRoleId == null || !existingRole.get().getId().equals(excludeRoleId))) {
            throw new IllegalArgumentException("Ya existe un rol con el nombre " + roleName);
        }
    }
}
