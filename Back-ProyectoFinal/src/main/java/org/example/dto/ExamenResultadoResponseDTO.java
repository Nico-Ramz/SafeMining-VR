package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamenResultadoResponseDTO {
    private Long idIntento;
    private Long idExamen;
    private String nombreExamen;
    private Integer numeroIntento;
    private Integer maxIntentos;
    private Integer intentosRestantes;
    private Float puntajeObtenido;
    private Float notaMinima;
    private String estado;
    private Boolean aprobado;
    private Boolean puedeReintentar;
    private String politicaRevision;
    private Boolean puedeVerRespuestasCorrectas;
    private Boolean revisionHabilitada;
    private Integer preguntasTotales;
    private Integer preguntasAcertadas;
    private LocalDateTime fechaInicio;
    private LocalDateTime fechaFin;
    private List<DesglosePreguntaResultadoDTO> desglose;
}
