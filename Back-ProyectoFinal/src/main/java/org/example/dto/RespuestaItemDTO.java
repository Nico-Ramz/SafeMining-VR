package org.example.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RespuestaItemDTO {
    @NotNull(message = "El id de pregunta es obligatorio")
    private Long idPregunta;

    private Long idOpcionSeleccionada;
}
