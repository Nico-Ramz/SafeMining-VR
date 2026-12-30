package org.example.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttentionNeededDTO {
    private Long id;
    private String name;
    private String issue;
    private String program;
    private String urgency;
}
