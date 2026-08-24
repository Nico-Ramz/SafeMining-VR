package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamenResponseDTO {
    private Long idExamen;
    private String nombreExamen;
    private String descripcionExamen;
    private int preguntas;
    private int intentosMax;
    private int usedIn;
    private String estado;
    private Boolean ordenAleatorio;
    private Integer versionExamen;
    private Long idEmpresa;
    private String nombreEmpresa;
    private List<PreguntaResponseDTO> preguntasDetalle;
}
