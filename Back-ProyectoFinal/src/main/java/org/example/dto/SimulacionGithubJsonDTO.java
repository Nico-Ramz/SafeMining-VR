package org.example.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
@JsonIgnoreProperties(ignoreUnknown = true)
public class SimulacionGithubJsonDTO {

    private Object version; // Puede venir numérico 1.1 o string "1.1"

    @Builder.Default
    private List<SimulacionItemDTO> simulations = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SimulacionItemDTO {
        private String id;
        private String name;
        private String platform;
        private Boolean implemented;
        private Float approvalThreshold;

        @Builder.Default
        private List<PhaseItemDTO> phases = new ArrayList<>();

        @Builder.Default
        private List<ObjectiveItemDTO> objectives = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PhaseItemDTO {
        private String id;
        private String apiKey;
        private Float weight; // Base 1 (ej 0.30) o Base 100
        private Float threshold;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ObjectiveItemDTO {
        private String id;
        private Float weightPercent;
        private String phaseId;
    }
}
