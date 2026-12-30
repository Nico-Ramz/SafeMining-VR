package org.example.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FirmanteValidacionDTO {
    private String nombre;
    private String cargo;
    private String tipo; // "COORDINADOR_ACADEMICO", "DIRECCION_EMPRESA"
    private boolean firmaRegistrada;
    private String estadoFirma; // "Firma Registrada", "Firma Digitalizada Institucional"
}
