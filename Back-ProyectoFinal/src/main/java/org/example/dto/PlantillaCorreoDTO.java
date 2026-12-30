package org.example.dto;

import lombok.*;
import org.example.enums.TipoCorreo;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlantillaCorreoDTO {
    private Long id;
    private TipoCorreo tipoCorreo;
    private String nombreDescriptivo;
    private String descripcion;
    private String asunto;
    private String tituloEncabezado;
    private String cuerpoHtml;
    private String variablesDisponibles;
    private boolean esPersonalizada;
    private String nombreEmpresa;
    private LocalDateTime fechaActualizacion;
}
