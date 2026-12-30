package org.example.dto;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulacionVrNivelesSubmitDTO {

    @DecimalMin(value = "0.0", message = "El score de epp no puede ser menor a 0")
    @DecimalMax(value = "100.0", message = "El score de epp no puede ser mayor a 100")
    private Float epp;

    @DecimalMin(value = "0.0", message = "El score de limpieza no puede ser menor a 0")
    @DecimalMax(value = "100.0", message = "El score de limpieza no puede ser mayor a 100")
    private Float limpieza;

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

    @Builder.Default
    private Map<String, Object> propiedadesDesconocidas = new HashMap<>();

    @JsonAnySetter
    public void registrarPropiedadDesconocida(String key, Object value) {
        if (this.propiedadesDesconocidas == null) {
            this.propiedadesDesconocidas = new HashMap<>();
        }
        this.propiedadesDesconocidas.put(key, value);
    }

    @JsonAnyGetter
    public Map<String, Object> getPropiedadesDesconocidas() {
        return this.propiedadesDesconocidas;
    }

    public Map<String, Float> getScoresEnviados() {
        Map<String, Float> map = new LinkedHashMap<>();
        if (epp != null) map.put("epp", epp);
        if (limpieza != null) map.put("limpieza", limpieza);
        if (loto != null) map.put("loto", loto);

        if (propiedadesDesconocidas != null) {
            for (Map.Entry<String, Object> entry : propiedadesDesconocidas.entrySet()) {
                String key = entry.getKey().toLowerCase().trim();
                if (key.startsWith("duracion") || key.startsWith("tiempo")) {
                    continue;
                }
                Object val = entry.getValue();
                if (val instanceof Number n) {
                    map.put(key, n.floatValue());
                } else if (val != null) {
                    try {
                        map.put(key, Float.parseFloat(val.toString().trim()));
                    } catch (NumberFormatException ignored) {
                        map.put(key, null);
                    }
                }
            }
        }
        return map;
    }
}
