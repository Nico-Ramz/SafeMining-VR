package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmpleadoCertificadoDTO {
    private Long idCapacitadoPrograma;
    private Long idPrograma;
    private Long idCapacitado;
    private String nombrePrograma;
    private String nombreEmpresa;
    private String fechaFinalizacion;
    private Float puntuacionFinal;
    private String nombreCoordinador;
    private String codigoValidacion;
    private String hashSha256;
}
