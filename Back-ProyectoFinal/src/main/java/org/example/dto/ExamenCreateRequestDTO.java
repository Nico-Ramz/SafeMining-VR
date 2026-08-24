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

    @Builder.Default
    private Boolean ordenAleatorio = false;

    @NotEmpty(message = "Debe seleccionar al menos 1 pregunta para el examen")
    private List<Long> preguntasIds;
}
