package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsignacionProgramaResponseDTO {
    private int asignadosCount;
    private int omitidosCount;
    private List<Long> empleadosAsignadosIds;
    private List<Long> empleadosOmitidosIds;
    private String mensaje;
}
