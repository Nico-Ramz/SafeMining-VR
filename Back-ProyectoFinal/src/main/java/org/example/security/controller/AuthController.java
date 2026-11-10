package org.example.security.controller;

import lombok.RequiredArgsConstructor;
import org.example.security.dto.AuthRequest;
import org.example.security.dto.AuthResponse;
import org.example.security.dto.ResetPasswordRequest;
import org.example.security.entity.AppUser;
import org.example.security.entity.Role;
import org.example.security.repository.RoleRepository;
import org.example.security.repository.UserRepository;
import org.example.security.service.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("api/v1/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final AdminSetupService adminSetupService;
    private final PasswordResetService passwordResetService;
    private final ValidationService validationService;
    private final GlobalConfigService globalConfigService;

    // ==========================================
    // ENDPOINTS DE CONFIGURACIÓN INICIAL (SETUP)
    // ==========================================

    @GetMapping("/status")
    public ResponseEntity<?> checkSystemStatus() {
        boolean isEmpty = userRepository.count() == 0;
        return ResponseEntity.ok(Map.of("isDbEmpty", isEmpty));
    }

    @PostMapping("/request-setup-code")
    public ResponseEntity<?> requestSetupCode(@RequestBody Map<String, String> request) {
        if (userRepository.count() > 0) {
            return ResponseEntity.badRequest().body("El sistema ya fue inicializado.");
        }

        String email = request.get("email");
        String code = adminSetupService.generateAndSaveCode(email);

        emailService.sendFirstUserEmail(email, code);

        return ResponseEntity.ok(Map.of("message", "Código enviado con éxito"));
    }

    private void setJwtCookie(HttpServletResponse response, String token) {
        Cookie cookie = new Cookie("jwt", token);
        cookie.setHttpOnly(true);
        cookie.setSecure(false); // Cambiar a true en producción si usas HTTPS
        cookie.setPath("/");
        int maxAgeSeconds = globalConfigService.getGlobalConfig().getJwtDurationMinutes() * 60;
        cookie.setMaxAge(maxAgeSeconds); // debe coincidir con la expiración del JWT
        response.addCookie(cookie);
    }

    @PostMapping("/register-admin")
    public ResponseEntity<?> registerAdmin(@RequestBody AuthRequest request, HttpServletResponse response) {
        if (userRepository.count() > 0) {
            return ResponseEntity.badRequest().body("Registro denegado. El sistema ya tiene un administrador.");
        }

        if (!adminSetupService.validateCode(request.getEmail(), request.getCode())) {
            return ResponseEntity.badRequest().body("Código inválido o expirado.");
        }

        validationService.validateUserCreation(request.getUsername(), request.getEmail(), request.getPassword());

        AppUser user = new AppUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(request.getEmail());

        Role adminRole = roleRepository.findByName("ROLE_ADMIN")
                .orElseGet(() -> {
                    Role newRole = new Role();
                    newRole.setName("ROLE_ADMIN");
                    return roleRepository.save(newRole);
                });

        user.addRole(adminRole, null);
        userRepository.save(user);

        UserDetails ud = userDetailsService.loadUserByUsername(user.getUsername());
        String token = jwtService.generateToken(ud);
        List<String> roles = ud.getAuthorities().stream().map(auth -> auth.getAuthority()).toList();
        
        setJwtCookie(response, token);

        return ResponseEntity.ok(new AuthResponse(token, roles));
    }

    // ==========================================
    // ENDPOINT DE LOGIN
    // ==========================================

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request, HttpServletResponse response) {
        if (request.getUsername() == null || request.getPassword() == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Usuario y contraseña requeridos"));
        }

        String identifier = request.getUsername().trim();
        AppUser user = userRepository.findByUsernameOrEmailIgnoreCase(identifier).orElse(null);
        if (user != null) {
            if (user.getFechaHoraBaja() != null) {
                return ResponseEntity.status(403).body(Map.of("message", "Tu cuenta de usuario ha sido desactivada. Contacta al administrador."));
            }
            if (user.getEmpresa() != null && user.getEmpresa().getFechaBajaEmpresa() != null) {
                return ResponseEntity.status(403).body(Map.of("message", "La empresa (" + user.getEmpresa().getRazonSocialEmpresa() + ") asociada a esta cuenta se encuentra desactivada."));
            }
            if (user.getLockoutTime() != null) {
                int lockMins = globalConfigService.getGlobalConfig().getLockDurationMinutes();
                if (user.getLockoutTime().plusMinutes(lockMins).isAfter(java.time.LocalDateTime.now())) {
                    return ResponseEntity.status(403).body(Map.of("message", "Cuenta bloqueada temporalmente por intentos fallidos. Intenta más tarde."));
                } else {
                    user.setLockoutTime(null);
                    user.setFailedLoginAttempts(0);
                    userRepository.save(user);
                }
            }
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(user != null ? user.getUsername() : identifier, request.getPassword())
            );
        } catch (org.springframework.security.authentication.DisabledException ex) {
            return ResponseEntity.status(403).body(Map.of("message", "La cuenta o su empresa asociada se encuentra desactivada."));
        } catch (BadCredentialsException ex) {
            if (user != null) {
                int attempts = (user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts()) + 1;
                user.setFailedLoginAttempts(attempts);
                if (attempts >= globalConfigService.getGlobalConfig().getMaxLoginAttempts()) {
                    user.setLockoutTime(java.time.LocalDateTime.now());
                }
                userRepository.save(user);
            }
            return ResponseEntity.status(401).body(Map.of("message", "Credenciales inválidas. Verifica tu usuario y contraseña."));
        } catch (Exception ex) {
            return ResponseEntity.status(401).body(Map.of("message", "Error al iniciar sesión: " + ex.getMessage()));
        }

        if (user != null && (user.getFailedLoginAttempts() != null && user.getFailedLoginAttempts() > 0)) {
            user.setFailedLoginAttempts(0);
            user.setLockoutTime(null);
            userRepository.save(user);
        }

        UserDetails ud = userDetailsService.loadUserByUsername(user != null ? user.getUsername() : identifier);
        String token = jwtService.generateToken(ud);

        List<String> roles = ud.getAuthorities().stream().map(auth -> auth.getAuthority()).toList();
        
        setJwtCookie(response, token);

        return ResponseEntity.ok(new AuthResponse(token, roles));
    }

    @GetMapping("/my-roles")
    public ResponseEntity<?> getMyRolesInfo(org.springframework.security.core.Authentication auth) {
        if (auth == null) {
            return ResponseEntity.status(401).body("No autenticado");
        }
        AppUser user = userRepository.findByUsernameOrEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Map<String, String>> roleInfos = user.getRoles().stream()
                .map(r -> Map.of(
                        "name", r.getName(),
                        "descripcion", r.getDescripcion() != null ? r.getDescripcion() : "Sin descripción"
                ))
                .toList();

        return ResponseEntity.ok(roleInfos);
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(org.springframework.security.core.Authentication auth) {
        if (auth == null) {
            return ResponseEntity.status(401).body(Map.of("message", "No autenticado"));
        }
        AppUser user = userRepository.findByUsernameOrEmailIgnoreCase(auth.getName()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("message", "Usuario no encontrado"));
        }
        
        List<String> roles = user.getRoles().stream().map(Role::getName).toList();
        
        return ResponseEntity.ok(Map.of(
            "username", user.getUsername(),
            "roles", roles
        ));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletResponse response) {
        Cookie cookie = new Cookie("jwt", null);
        cookie.setHttpOnly(true);
        cookie.setSecure(false);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        response.addCookie(cookie);
        return ResponseEntity.ok(Map.of("message", "Logged out"));
    }

    // ==========================================
    // ENDPOINTS DE RECUPERACIÓN DE CONTRASEÑA
    // ==========================================

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody Map<String, String> request) {
        String email = request.get("email");

        // Verificamos en silencio si el usuario existe
        boolean userExists = userRepository.findAll().stream()
                .anyMatch(u -> u.getEmail().equals(email));

        if (userExists) {
            // Solo si el usuario existe en la BD, generamos y enviamos el código
            String code = passwordResetService.generateAndSaveCode(email);
            emailService.sendPasswordResetEmail(email, code);
        }

        // SEGURIDAD: SIEMPRE devolvemos este mensaje (exista o no el correo)
        return ResponseEntity.ok(Map.of("message", "Si el correo está registrado, recibirás un código de recuperación en breve."));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody ResetPasswordRequest request) {
        if (!passwordResetService.validateCode(request.getEmail(), request.getCode())) {
            return ResponseEntity.badRequest().body("Código inválido o expirado.");
        }

        validationService.validatePasswordPolicy(request.getNewPassword());

        // Buscamos al usuario por correo y actualizamos la contraseña
        AppUser user = userRepository.findAll().stream()
                .filter(u -> u.getEmail().equals(request.getEmail()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        return ResponseEntity.ok(Map.of("message", "Contraseña actualizada exitosamente."));
    }
}
