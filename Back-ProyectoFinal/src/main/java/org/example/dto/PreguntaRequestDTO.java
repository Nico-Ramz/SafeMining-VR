package org.example.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PreguntaRequestDTO {

    @NotBlank(message = "El enunciado de la pregunta es obligatorio")
    private String enunciadoPregunta;

    @Size(max = 100, message = "La categoría no debe exceder 100 caracteres")
    private String categoria;

    @NotEmpty(message = "Debe incluir opciones de respuesta")
    @Size(min = 2, max = 5, message = "Debe incluir entre 2 y 5 opciones")
    private List<OpcionPreguntaDTO> opciones;
}
