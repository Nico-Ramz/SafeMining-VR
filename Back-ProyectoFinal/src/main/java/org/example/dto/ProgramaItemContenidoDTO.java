package org.example.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProgramaItemContenidoDTO {
    private Long id; // ID de Capacitacion o de Examen
    private String tipo; // "simulation" | "exam"
    private String nombre;
    private Integer orden;

    @Min(1)
    @Max(10)
    @Builder.Default
    private Integer maxIntentos = 3;

    @Min(0)
    @Max(100)
    @Builder.Default
    private Float notaMinima = 70.0f;

    @Min(0)
    @Max(100)
    private Float ponderacion;

    @Builder.Default
    private Boolean esObligatorio = true;

    @Builder.Default
    private String politicaRevision = "AL_FINALIZAR_INTENTOS";

    @Builder.Default
    private Boolean preguntasSecuenciales = false;

    @Builder.Default
    private List<ObjetivoReconfiguradoDTO> objetivos = new ArrayList<>();
}
