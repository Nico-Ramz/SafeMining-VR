package org.example.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProgramaFechasDTO {

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate fechaInicioPrograma;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate fechaFinEstimadaPrograma;
}
