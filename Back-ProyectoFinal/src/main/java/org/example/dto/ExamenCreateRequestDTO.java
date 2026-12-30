package org.example.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamenCreateRequestDTO {

    @NotBlank(message = "El nombre del examen es obligatorio")
    private String nombreExamen;

    @NotBlank(message = "La descripción del examen es obligatoria")
    private String descripcionExamen;

    private String categoria;
    private String categoriaExamen;

    public String resolveCategoria() {
        if (categoriaExamen != null && !categoriaExamen.trim().isEmpty()) {
            return categoriaExamen.trim();
        }
        if (categoria != null && !categoria.trim().isEmpty()) {
            return categoria.trim();
        }
        return null;
    }

    @jakarta.validation.constraints.NotNull(message = "El tiempo límite del examen es obligatorio")
    @jakarta.validation.constraints.Min(value = 1, message = "El tiempo límite debe ser al menos 1 minuto")
    private Integer tiempoLimiteExamen;

    @Builder.Default
    private Boolean ordenAleatorio = false;

    private Integer cantidadPreguntas;

    private List<Long> preguntasFijasIds;

    private java.util.Map<Long, Float> ponderaciones;

    @NotEmpty(message = "Debe seleccionar al menos 1 pregunta para el examen")
    private List<Long> preguntasIds;
}
