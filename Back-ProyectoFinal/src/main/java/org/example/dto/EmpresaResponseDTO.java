package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmpresaResponseDTO {

    private Long idEmpresa;
    private String razonSocialEmpresa;
    private String nombreComercial;
    private String mailEmpresa;
    private String cuitEmpresa;
    private LocalDateTime fechaAltaEmpresa;
    private LocalDateTime fechaBajaEmpresa;
    private Boolean activo;
}
