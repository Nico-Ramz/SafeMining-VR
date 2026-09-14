package org.example.dto.reportes;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReporteEmpleadoDTO {
    private Long idEmpleado;
    private String nombreCompleto;
    private String email;
    private String empresaNombre;
    private Long idPrograma;
    private String nombrePrograma;
    private String estadoPrograma;
    private Double progresoPorcentaje;
    private Float notaFinal;
    private Float notaSimulacion;
    private Float notaExamen;
    private Integer simulacionesAprobadas;
    private Integer totalSimulaciones;
    private Integer examenesAprobados;
    private Integer totalExamenes;
    private Integer totalIntentos;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime ultimaActividad;
}
