package org.example.security.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EndpointRequestDTO {

    @NotBlank(message = "El método HTTP es obligatorio")
    private String metodo;

    @NotBlank(message = "El path es obligatorio")
    private String path;

    private Boolean adminOnly;

    private String descripcion;
}
