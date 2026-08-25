package org.example.security.dto;

import lombok.Data;
import java.util.List;

@Data
public class UpdateUserRequest {
    private String username;
    private String email;
    private List<String> roles; // Lista de nombres de roles a asignar
    private Long idEmpresa;     // Empresa asignada opcional para administradores
}