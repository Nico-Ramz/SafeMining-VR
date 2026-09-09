package org.example.dto;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmpleadoDashboardDTO {
    private Integer programasCompletados;
    private Integer simulacionesPendientes;
    private Integer certificadosObtenidos;
    
    @Builder.Default
    private List<EmpleadoProgramaResumenDTO> programas = new ArrayList<>();
}
