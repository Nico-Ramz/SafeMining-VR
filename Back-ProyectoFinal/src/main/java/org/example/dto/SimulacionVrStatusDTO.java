package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulacionVrStatusDTO {
    private boolean puedeRendir;
    private int intentosRestantes;
    private String motivo;
}
