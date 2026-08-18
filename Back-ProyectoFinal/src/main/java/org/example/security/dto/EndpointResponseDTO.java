package org.example.security.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EndpointResponseDTO {

    private Long id;
    private String metodo;
    private String path;
    private Boolean adminOnly;
    private String descripcion;
}
