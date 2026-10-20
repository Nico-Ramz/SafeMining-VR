package org.example.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulacionVrNivelesSubmitDTO {

    @NotNull(message = "El score de epp es requerido")
    @DecimalMin(value = "0.0", message = "El score de epp no puede ser menor a 0")
    @DecimalMax(value = "100.0", message = "El score de epp no puede ser mayor a 100")
    private Float epp;

    @NotNull(message = "El score de limpieza es requerido")
    @DecimalMin(value = "0.0", message = "El score de limpieza no puede ser menor a 0")
    @DecimalMax(value = "100.0", message = "El score de limpieza no puede ser mayor a 100")
    private Float limpieza;

    @NotNull(message = "El score de loto es requerido")
    @DecimalMin(value = "0.0", message = "El score de loto no puede ser menor a 0")
    @DecimalMax(value = "100.0", message = "El score de loto no puede ser mayor a 100")
    private Float loto;

    @JsonProperty("duracion_epp")
    @PositiveOrZero(message = "La duración de epp debe ser mayor o igual a 0")
    private Integer duracionEpp;

    @JsonProperty("duracion_limpieza")
    @PositiveOrZero(message = "La duración de limpieza debe ser mayor o igual a 0")
    private Integer duracionLimpieza;

    @JsonProperty("duracion_loto")
    @PositiveOrZero(message = "La duración de loto debe ser mayor o igual a 0")
    private Integer duracionLoto;

    @JsonProperty("duracion_total")
    @PositiveOrZero(message = "La duración total debe ser mayor o igual a 0")
    private Integer duracionTotal;
}
