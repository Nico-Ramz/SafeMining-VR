package org.example.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecentAssignmentDTO {
    private Long id;
    private String name;
    private String program;
    private String dateStr;
    private String date;
    private String status;
}
