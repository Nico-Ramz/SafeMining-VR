package org.example.dto.reportes;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReporteProgramaDTO {
    private Long idPrograma;
    private String nombrePrograma;
    private String empresaNombre;
    private String estado;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate fechaInicio;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate fechaFinEstimada;

    private Integer totalInscriptos;
    private Integer totalCompletados;
    private Integer totalEnProgreso;
    private Integer totalNoIniciados;
    private Integer totalReprobados;
    private Double tasaCompletitud;
    private Double promedioNotaFinal;
    private Double promedioNotaSimulacion;
    private Double promedioNotaExamen;
    private Integer totalModulos;
    private String coordinadores;
}
