package org.example.security.controller;

import lombok.RequiredArgsConstructor;
import org.example.entity.Capacitado;
import org.example.entity.Coordinador;
import org.example.repository.CapacitadoRepository;
import org.example.repository.CoordinadorRepository;
import org.example.security.dto.UserProfileDTO;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.example.security.dto.ChangePasswordRequest;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("api/v1/profile")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@org.springframework.security.access.prepost.PreAuthorize("@securityAccessService.hasAccess(authentication)")
public class ProfileController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CapacitadoRepository capacitadoRepository;
    private final CoordinadorRepository coordinadorRepository;

    @GetMapping
    public ResponseEntity<UserProfileDTO> getProfile(Authentication authentication) {
        String username = authentication.getName();

        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado en el sistema"));

        String nombre = user.getUsername();
        String apellido = "";
        String empresaNombre = user.getEmpresa() != null ? user.getEmpresa().getRazonSocialEmpresa() : "SafeMining VR";

        // Intentar obtener de Capacitado o Coordinador
        Coordinador coord = coordinadorRepository.findByUsuarioId(user.getId()).orElse(null);

        // Intentar obtener de Capacitado
        Capacitado cap = capacitadoRepository.findByUsuario(user)
                .or(() -> capacitadoRepository.findByUsuarioId(user.getId()))
                .orElse(null);

        if (cap != null) {
            if (cap.getNombreCapacitado() != null && !cap.getNombreCapacitado().isBlank()) {
                nombre = cap.getNombreCapacitado().trim();
                if (nombre.toLowerCase().endsWith(" empleado")) {
                    nombre = nombre.substring(0, nombre.length() - 9).trim();
                }
                if (nombre.toLowerCase().endsWith(" coordinador")) {
                    nombre = nombre.substring(0, nombre.length() - 12).trim();
                }
                if ("Empleado".equalsIgnoreCase(nombre) || "Coordinador".equalsIgnoreCase(nombre)) {
                    nombre = user.getUsername();
                }
            }
            if (cap.getApellidoCapacitado() != null && !cap.getApellidoCapacitado().isBlank() && !"Empleado".equalsIgnoreCase(cap.getApellidoCapacitado().trim()) && !"Coordinador".equalsIgnoreCase(cap.getApellidoCapacitado().trim())) {
                apellido = cap.getApellidoCapacitado().trim();
            }
            if (cap.getEmpresa() != null && cap.getEmpresa().getRazonSocialEmpresa() != null) {
                empresaNombre = cap.getEmpresa().getRazonSocialEmpresa();
            }
        } else if (coord != null) {
            if (coord.getNombreCoordinador() != null && !coord.getNombreCoordinador().isBlank()) {
                nombre = coord.getNombreCoordinador().trim();
                if (nombre.toLowerCase().endsWith(" coordinador")) {
                    nombre = nombre.substring(0, nombre.length() - 12).trim();
                }
                if (nombre.toLowerCase().endsWith(" empleado")) {
                    nombre = nombre.substring(0, nombre.length() - 9).trim();
                }
                if ("Coordinador".equalsIgnoreCase(nombre) || "Empleado".equalsIgnoreCase(nombre)) {
                    nombre = user.getUsername();
                }
            }
            if (coord.getApellidoCoordinador() != null && !coord.getApellidoCoordinador().isBlank() && !"Coordinador".equalsIgnoreCase(coord.getApellidoCoordinador().trim()) && !"Empleado".equalsIgnoreCase(coord.getApellidoCoordinador().trim())) {
                apellido = coord.getApellidoCoordinador().trim();
            }
            if (coord.getEmpresa() != null && coord.getEmpresa().getRazonSocialEmpresa() != null) {
                empresaNombre = coord.getEmpresa().getRazonSocialEmpresa();
            }
        }

        String nombreCompleto = apellido.isBlank() ? nombre : (nombre + " " + apellido).trim();

        List<String> roles = user.getRoles() != null
                ? user.getRoles().stream().map(r -> r.getName()).collect(Collectors.toList())
                : List.of();

        String firmaDigital = null;
        String cargoFirmante = null;
        if (coord != null) {
            firmaDigital = coord.getFirmaDigital();
            cargoFirmante = coord.getCargoFirmante();
        }

        UserProfileDTO dto = UserProfileDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .nombre(nombre)
                .apellido(apellido)
                .nombreCompleto(nombreCompleto.trim())
                .empresa(empresaNombre)
                .empresaId(user.getEmpresa() != null ? user.getEmpresa().getIdEmpresa() : null)
                .roles(roles)
                .firmaDigital(firmaDigital)
                .cargoFirmante(cargoFirmante)
                .build();

        return ResponseEntity.ok(dto);
    }

    @PutMapping("/firma")
    public ResponseEntity<?> updateFirma(@RequestBody Map<String, String> body, Authentication authentication) {
        String username = authentication.getName();
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado"));

        Coordinador coord = coordinadorRepository.findByUsuarioId(user.getId())
                .orElseThrow(() -> new RuntimeException("El usuario actual no posee registro de coordinador asignado"));

        if (body.containsKey("firmaDigital")) {
            coord.setFirmaDigital(body.get("firmaDigital"));
        }
        if (body.containsKey("cargoFirmante")) {
            coord.setCargoFirmante(body.get("cargoFirmante"));
        }
        coordinadorRepository.save(coord);

        return ResponseEntity.ok(Map.of("message", "Firma digital actualizada exitosamente"));
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestBody ChangePasswordRequest request, Authentication authentication) {
        String username = authentication.getName();

        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado en el sistema"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            return ResponseEntity.badRequest().body(Map.of("message", "La contraseña actual es incorrecta."));
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        return ResponseEntity.ok(Map.of("message", "Contraseña actualizada exitosamente."));
    }
}