package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlantillaCertificadoDTO {

    private Long id;
    private String titulo;
    private String subtitulo;
    private String textoAcreditacion;
    private String piePagina;
    private String logoUrl;
    private String firma1Nombre;
    private String firma1Cargo;
    private String firma1Imagen;
    private String firma2Nombre;
    private String firma2Cargo;
    private String firma2Imagen;
    private String selloTexto;
    private Boolean mostrarNota;
    private Boolean mostrarFecha;
    private Boolean mostrarCodigoValidacion;
    private Boolean esPersonalizada;
    private Long empresaId;
    private String nombreEmpresa;
    private LocalDateTime fechaActualizacion;
}
