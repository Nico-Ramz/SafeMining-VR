package org.example.security.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class UserResponseDTO {
    private Long id;
    private String username;
    private String email;
    private List<String> roles;
    private LocalDateTime fechaHoraBaja;
}