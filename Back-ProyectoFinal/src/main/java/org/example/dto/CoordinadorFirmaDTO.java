package org.example.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CoordinadorFirmaDTO {
    private Long idCoordinador;
    private String nombre;
    private String apellido;
    private String email;
    private String username;
    private String cargoFirmante;
    private Boolean tieneFirma;
    private String firmaDigital;
}
