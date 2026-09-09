package org.example.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulacionRendirResponseDTO {
    private Long idIntentoCapacitacion;
    private Long idCapacitacion;
    private String codCapacitacion;
    private String nombreCapacitacion;
    private String descripcionCapacitacion;
    private String dificultadCapacitacion;
    private Integer tiempoLimiteCapacitacion;
    private Integer versionActualCapacitacion;
    private String versionTexto;
    private Float umbralAprobacion;

    private Long idPrograma;
    private String nombrePrograma;
    private Long idProgramaCapacitacion;

    private Integer nroDeIntento;
    private Integer maxIntentos;
    private Integer intentosRestantes;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime fechaInicio;

    private List<ObjetivoRendirDTO> objetivos;
}
