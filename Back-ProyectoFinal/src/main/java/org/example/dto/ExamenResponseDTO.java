package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamenResponseDTO {
    private Long idExamen;
    private String nombreExamen;
    private String descripcionExamen;
    private String categoria;
    private String categoriaExamen;
    private Boolean activoExamen;
    private int preguntas;
    private Integer tiempoLimiteExamen;
    private int intentosMax;
    private int usedIn;
    private String estado;
    private Boolean ordenAleatorio;
    private Integer versionExamen;
    private Long idEmpresa;
    private String nombreEmpresa;
    private Boolean hasAttempts;
    private Boolean canEdit;
    private Integer cantidadPreguntas;
    private List<Long> preguntasFijasIds;
    private java.util.Map<Long, Float> ponderaciones;
    private List<PreguntaResponseDTO> preguntasDetalle;
}
