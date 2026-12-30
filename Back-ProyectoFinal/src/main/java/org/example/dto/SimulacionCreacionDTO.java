package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulacionCreacionDTO {

    private String nombre;
    private String descripcion;
    private String dificultad;
    private Integer duracion;
    private String version;
    private String idEscenaUnity;
    private String urlAssetBundle;
    private String repoVrUrl;
    private Boolean implemented;
    private Boolean status; // Simulación activa

    @Builder.Default
    private List<MetricaEvaluacionDTO> metricas = new ArrayList<>();

    @Builder.Default
    private List<Long> empresaIds = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MetricaEvaluacionDTO {
        private Long id;
        private String codObj;
        private String name;
        private String description;
        private Float weight;
        private Float threshold;
    }
}
