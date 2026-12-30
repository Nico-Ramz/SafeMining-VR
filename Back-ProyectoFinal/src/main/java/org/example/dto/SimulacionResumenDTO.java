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
public class SimulacionResumenDTO {
    private Long id;
    private String name;
    private String category;
    private String difficulty;
    private String duration;
    private String version;
    private String status;
    private String repoVrUrl;
    private Boolean implemented;
}
