package org.example.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CoordinadorDisponibleDTO {
    private Long id;
    private String nombre;
    private String apellido;
    private String email;
    private String username;
}
