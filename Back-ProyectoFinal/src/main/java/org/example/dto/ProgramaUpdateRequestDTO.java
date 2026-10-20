package org.example.dto;

import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProgramaUpdateRequestDTO {

    private String nombrePrograma;
    private String descripcionPrograma;
    private LocalDate fechaInicioPrograma;
    private LocalDate fechaFinEstimadaPrograma;

    @Builder.Default
    private List<ProgramaItemContenidoDTO> itemsContenido = new ArrayList<>();

    @Builder.Default
    private List<Long> coordinadorIds = new ArrayList<>();

    private Boolean asignarTodos;
    private Boolean notificarAlAsignar;
    private Boolean rendicionSecuencial;
    private Boolean permitirReintentarAprobados;
    private String politicaRevision;
    private Boolean activar;
}
