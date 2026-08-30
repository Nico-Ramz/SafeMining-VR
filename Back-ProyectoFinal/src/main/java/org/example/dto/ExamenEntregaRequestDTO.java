package org.example.dto;

import jakarta.validation.Valid;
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
public class ExamenEntregaRequestDTO {
    private Long idIntento;

    @NotEmpty(message = "Debe enviar al menos una respuesta")
    @Valid
    private List<RespuestaItemDTO> respuestas;
}
