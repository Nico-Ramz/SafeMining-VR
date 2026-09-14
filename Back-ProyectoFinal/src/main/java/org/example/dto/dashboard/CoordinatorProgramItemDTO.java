package org.example.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoordinatorProgramItemDTO {
    private Long id;
    private String name;
    private String status;
    private Integer completion;
    private Long enrolled;
    private Long completed;
    private String date;
    private String deadline;
}
