package org.example.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CertificadoValidacionDTO {
    private boolean valido;
    private String mensaje;
    private String codigoValidacion;
    private String nombreEmpleado;
    private String dniEmpleado;
    private String nombrePrograma;
    private String nombreEmpresa;
    private Float notaFinal;
    private String fechaEmision;
    private String hashSha256;
    private String estado; // "VÁLIDO Y VIGENTE", "NO ENCONTRADO", "ALTERADO"
    private List<FirmanteValidacionDTO> firmantes;
    private String metodoSeguridad;
}
