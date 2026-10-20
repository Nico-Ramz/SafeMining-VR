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
public class SimulacionDetalleDTO {
    private Long id;
    private String name;
    private String description;
    private String category;
    private String difficulty;
    private Integer duration;
    private String version;
    private String sceneId;
    private String assetUrl;
    private String repoVrUrl;
    private Boolean implemented;
    private Boolean status;

    @Builder.Default
    private List<SimulacionCreacionDTO.MetricaEvaluacionDTO> metrics = new ArrayList<>();

    @Builder.Default
    private List<Long> selectedCompanyIds = new ArrayList<>();
}
