package org.example.security.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class RoleResponseDTO {
    private Long id;
    private String name;
    private LocalDateTime fechaHoraBaja;
}