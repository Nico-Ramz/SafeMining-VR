package org.example.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopSimulationDTO {
    private Integer rank;
    private Long id;
    private String name;
    private String category;
    private Long executions;
    private Double approvalRate;
    private String status;
}
