package org.example.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ObjetivoReconfiguradoDTO {
    @JsonProperty("idObjetivo")
    @JsonAlias({"objetivoId", "id"})
    private Long idObjetivo;

    private String nombre;

    @JsonProperty("peso")
    @JsonAlias({"pesoObjetivoPrograma", "weight"})
    private Float peso;

    @JsonProperty("esObligatorio")
    @JsonAlias({"isMandatory", "obligatorio"})
    private Boolean esObligatorio;
}

