package org.example.dto;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CatalogoContenidoResponseDTO {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SimItem {
        private Long id;
        private String name;
        private String category;
        private String duration;
        @Builder.Default
        private List<ObjItem> objectives = new ArrayList<>();
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ObjItem {
        private Long id;
        private String name;
        private Float weight;
        private Boolean isMandatory;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExamItem {
        private Long id;
        private String name;
        private String category;
        private Integer questions;
    }

    @Builder.Default
    private List<SimItem> simulations = new ArrayList<>();

    @Builder.Default
    private List<ExamItem> exams = new ArrayList<>();
}
