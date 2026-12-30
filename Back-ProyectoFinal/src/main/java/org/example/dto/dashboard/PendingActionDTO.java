package org.example.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PendingActionDTO {
    private Long id;
    private String name;
    private String program;
    private Long daysLeft;
    private String reason;
    private String urgency;
}
