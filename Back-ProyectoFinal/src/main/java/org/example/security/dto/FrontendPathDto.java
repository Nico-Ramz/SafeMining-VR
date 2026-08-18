package org.example.security.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FrontendPathDto {
    private Long id;
    private String label;
    private String url;
    private String iconName;
    private Integer orden;
}
