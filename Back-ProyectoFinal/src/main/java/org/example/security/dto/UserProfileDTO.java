package org.example.security.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserProfileDTO {
    private Long id;
    private String username;
    private String email;
    private String nombre;
    private String apellido;
    private String nombreCompleto;
    private String empresa;
    private Long empresaId;
    private List<String> roles;
    private String firmaDigital;
    private String cargoFirmante;
}
