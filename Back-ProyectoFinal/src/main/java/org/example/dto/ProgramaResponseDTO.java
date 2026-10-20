package org.example.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProgramaResponseDTO {

    private Long idPrograma;
    private String nombrePrograma;
    private String descripcionPrograma;
    private LocalDate fechaInicioPrograma;
    private LocalDate fechaFinEstimadaPrograma;
    private LocalDateTime fechaAltaPrograma;
    private LocalDateTime fechaModPrograma;
    private LocalDateTime fechaBajaPrograma;
    private LocalDateTime fechaCierrePrograma;

    private String estado;
    private String codigoEstadoPrograma;
    private Long idEmpresa;
    private String nombreEmpresa;
    private String creadoPorUsername;

    private Boolean asignarTodos;
    private Boolean notificarAlAsignar;
    private Boolean rendicionSecuencial;
    private Boolean permitirReintentarAprobados;
    private String politicaRevision;

    private Boolean hasAttempts;
    private Boolean canEdit;

    @Builder.Default
    private List<Long> coordinadorIds = new ArrayList<>();

    @Builder.Default
    private List<String> coordinadorNombres = new ArrayList<>();

    @Builder.Default
    private List<ProgramaItemContenidoDTO> itemsContenido = new ArrayList<>();
}
