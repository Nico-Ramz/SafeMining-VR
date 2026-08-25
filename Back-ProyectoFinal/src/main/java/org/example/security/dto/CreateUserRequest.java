package org.example.security.dto;

import lombok.Data;
import java.util.List;

@Data
public class CreateUserRequest {
    private String username;
    private String email;
    private String password;
    private List<String> roles; // Cambiado para soportar múltiples roles
    private Long idEmpresa;     // Empresa asignada opcional para administradores
}