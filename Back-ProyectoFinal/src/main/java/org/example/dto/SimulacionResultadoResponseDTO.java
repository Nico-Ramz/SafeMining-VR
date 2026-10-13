package org.example.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulacionResultadoResponseDTO {
    private Long idIntentoCapacitacion;
    private Long idCapacitacion;
    private Long idProgramaCapacitacion;
    private String nombreCapacitacion;
    private String versionCapacitacion;
    private Integer versionActualCapacitacion;
    private Long idPrograma;
    private String nombrePrograma;

    private Integer nroDeIntento;
    private Integer maxIntentos;
    private Integer intentosRestantes;

    private Float puntajeObtenido;
    private Float umbralAprobacion;
    private String estado; // "APROBADO", "REPROBADO", "ABANDONADA"
    private Boolean aprobado;

    @com.fasterxml.jackson.annotation.JsonProperty("puntajeFinal")
    public Float getPuntajeFinal() {
        return puntajeObtenido;
    }

    private Integer duracionSegundos;
    private Integer erroresCriticos;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime fechaInicio;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime fechaFin;

    private Boolean puedeReintentar;
    private Boolean programaCompletado;

    private List<ObjetivoEvaluadoDTO> desgloseObjetivos;
}
