package org.example.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProgramaCreateRequestDTO {

    // Paso 1: Información básica
    @NotBlank(message = "El nombre del programa es obligatorio")
    private String nombrePrograma;

    private String descripcionPrograma;

    @NotNull(message = "La fecha de inicio es obligatoria")
    private LocalDate fechaInicioPrograma;

    private LocalDate fechaFinEstimadaPrograma;

    // Paso 2: Contenido
    @Builder.Default
    private List<ProgramaItemContenidoDTO> itemsContenido = new ArrayList<>();

    // Paso 3: Ajustes
    @Builder.Default
    private List<Long> coordinadorIds = new ArrayList<>();

    @Builder.Default
    private Boolean asignarTodos = false;

    @Builder.Default
    private Boolean notificarAlAsignar = true;

    @Builder.Default
    private Boolean rendicionSecuencial = true;

    @Builder.Default
    private Boolean permitirReintentarAprobados = true;

    @Builder.Default
    private String politicaRevision = "AL_FINALIZAR_INTENTOS";

    // Acción directa: guardar como borrador o activar
    @Builder.Default
    private Boolean activar = false;
}
