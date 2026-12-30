package org.example.dto;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CambiarCoordinadorRequestDTO {

    private Long coordinadorId;

    @Builder.Default
    private List<Long> coordinadorIds = new ArrayList<>();
}
