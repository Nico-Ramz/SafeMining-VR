package org.example.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulacionResultadoSubmitDTO {
    private Long idIntentoCapacitacion;
    private Long idCapacitacion;
    private Long idProgramaCapacitacion;
    private Integer duracionSegundos;
    private Integer erroresCriticos;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime fechaFin;

    private String estadoFinalizacion; // "COMPLETADA", "ABANDONADA", "ERROR_TECNICO"
    private List<MetricaResultadoDTO> metricas;
}
