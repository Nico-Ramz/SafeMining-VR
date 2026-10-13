package org.example.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulacionVrNivelesSubmitDTO {

    @NotNull(message = "El score de epp es requerido")
    private Float epp;

    @NotNull(message = "El score de limpieza es requerido")
    private Float limpieza;

    @NotNull(message = "El score de loto es requerido")
    private Float loto;

    @JsonProperty("duracion_epp")
    private Integer duracionEpp;

    @JsonProperty("duracion_limpieza")
    private Integer duracionLimpieza;

    @JsonProperty("duracion_loto")
    private Integer duracionLoto;

    @JsonProperty("duracion_total")
    private Integer duracionTotal;
}
