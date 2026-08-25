package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.dto.CreateCompanyAdminDTO;
import org.example.dto.CreateCompanyUserDTO;
import org.example.dto.EmpresaRequestDTO;
import org.example.dto.EmpresaResponseDTO;
import org.example.security.dto.UserResponseDTO;
import org.example.service.EmpresaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/empresa")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@org.springframework.security.access.prepost.PreAuthorize("@securityAccessService.hasAccess(authentication)")
public class EmpresaController {

    private final EmpresaService empresaService;

    @GetMapping
    public ResponseEntity<List<EmpresaResponseDTO>> findAll() {
        return ResponseEntity.ok(empresaService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmpresaResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(empresaService.findById(id));
    }

    @PostMapping
    public ResponseEntity<EmpresaResponseDTO> create(@Valid @RequestBody EmpresaRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(empresaService.create(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmpresaResponseDTO> update(@PathVariable Long id, @Valid @RequestBody EmpresaRequestDTO dto) {
        return ResponseEntity.ok(empresaService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<EmpresaResponseDTO> toggleStatus(@PathVariable Long id) {
        return ResponseEntity.ok(empresaService.toggleStatus(id));
    }

    // ========================================================
    // ENDPOINTS DE ADMINISTRADORES DE EMPRESA
    // ========================================================

    @GetMapping("/{id}/admins")
    public ResponseEntity<List<UserResponseDTO>> getCompanyAdmins(@PathVariable Long id) {
        return ResponseEntity.ok(empresaService.getCompanyAdmins(id));
    }

    @PostMapping("/{id}/admins")
    public ResponseEntity<UserResponseDTO> createCompanyAdmin(
            @PathVariable Long id,
            @Valid @RequestBody CreateCompanyAdminDTO dto,
            Authentication auth
    ) {
        String currentUsername = auth != null ? auth.getName() : null;
        return ResponseEntity.status(HttpStatus.CREATED).body(empresaService.createCompanyAdmin(id, dto, currentUsername));
    }

    @DeleteMapping("/{id}/admins/{userId}")
    public ResponseEntity<UserResponseDTO> toggleCompanyAdminStatus(
            @PathVariable Long id,
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(empresaService.toggleCompanyAdminStatus(id, userId));
    }

    // ========================================================
    // ENDPOINTS DE USUARIOS / EMPLEADOS DE EMPRESA
    // ========================================================

    @GetMapping("/{id}/users")
    public ResponseEntity<List<UserResponseDTO>> getCompanyUsers(@PathVariable Long id) {
        return ResponseEntity.ok(empresaService.getCompanyUsers(id));
    }

    @PostMapping("/{id}/users")
    public ResponseEntity<UserResponseDTO> createCompanyUser(
            @PathVariable Long id,
            @Valid @RequestBody CreateCompanyUserDTO dto,
            Authentication auth
    ) {
        String currentUsername = auth != null ? auth.getName() : null;
        return ResponseEntity.status(HttpStatus.CREATED).body(empresaService.createCompanyUser(id, dto, currentUsername));
    }

    @DeleteMapping("/{id}/users/{userId}")
    public ResponseEntity<UserResponseDTO> toggleCompanyUserStatus(
            @PathVariable Long id,
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(empresaService.toggleCompanyUserStatus(id, userId));
    }

    // ========================================================
    // ENDPOINTS CONTEXTUALES DE LA EMPRESA DEL USUARIO AUTENTICADO
    // ========================================================

    @GetMapping("/my-company")
    public ResponseEntity<EmpresaResponseDTO> getMyCompany(Authentication auth) {
        String currentUsername = auth != null ? auth.getName() : null;
        return ResponseEntity.ok(empresaService.getMyCompany(currentUsername));
    }

    @GetMapping("/my-company/users")
    public ResponseEntity<List<UserResponseDTO>> getMyCompanyUsers(Authentication auth) {
        String currentUsername = auth != null ? auth.getName() : null;
        return ResponseEntity.ok(empresaService.getMyCompanyUsers(currentUsername));
    }

    @PostMapping("/my-company/users")
    public ResponseEntity<UserResponseDTO> createMyCompanyUser(
            @Valid @RequestBody CreateCompanyUserDTO dto,
            Authentication auth
    ) {
        String currentUsername = auth != null ? auth.getName() : null;
        return ResponseEntity.status(HttpStatus.CREATED).body(empresaService.createMyCompanyUser(dto, currentUsername));
    }

    @DeleteMapping("/my-company/users/{userId}")
    public ResponseEntity<UserResponseDTO> toggleMyCompanyUserStatus(
            @PathVariable Long userId,
            Authentication auth
    ) {
        String currentUsername = auth != null ? auth.getName() : null;
        return ResponseEntity.ok(empresaService.toggleMyCompanyUserStatus(userId, currentUsername));
    }
}
