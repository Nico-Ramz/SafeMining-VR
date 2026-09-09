package org.example.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsignarProgramaRequestDTO {

    @NotEmpty(message = "Debe seleccionar al menos un empleado para asignar.")
    private List<Long> empleadoIds;
}
