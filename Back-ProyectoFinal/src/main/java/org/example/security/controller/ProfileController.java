package org.example.security.controller;

import lombok.RequiredArgsConstructor;
import org.example.security.repository.UserRepository;
import org.example.security.entity.AppUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.example.security.dto.ChangePasswordRequest;

import java.util.Map;

@RestController
@RequestMapping("api/v1/profile")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@org.springframework.security.access.prepost.PreAuthorize("@securityAccessService.hasAccess(authentication)")
public class ProfileController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestBody ChangePasswordRequest request, Authentication authentication) {
        // authentication.getName() obtiene el username/email extraído del JWT validado
        String username = authentication.getName();

        // Buscamos el usuario en la BD
        AppUser user = userRepository.findAll().stream()
                .filter(u -> u.getUsername().equals(username))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado en el sistema"));

        // Verificamos que la contraseña actual ingresada coincida con la encriptada
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            return ResponseEntity.badRequest().body(Map.of("message", "La contraseña actual es incorrecta."));
        }

        // Encriptamos y seteamos la nueva contraseña
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        return ResponseEntity.ok(Map.of("message", "Contraseña actualizada exitosamente."));
    }
}