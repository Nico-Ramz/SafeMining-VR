package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.enums.TipoCorreo;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "plantilla_correo_base")
@Audited
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlantillaCorreoBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_correo", nullable = false, unique = true, length = 60)
    private TipoCorreo tipoCorreo;

    @Column(name = "nombre_descriptivo", nullable = false)
    private String nombreDescriptivo;

    @Column(name = "descripcion", columnDefinition = "TEXT")
    private String descripcion;

    @Column(name = "asunto", nullable = false, columnDefinition = "TEXT")
    private String asunto;

    @Column(name = "titulo_encabezado", nullable = false, columnDefinition = "TEXT")
    private String tituloEncabezado;

    @Column(name = "cuerpo_html", nullable = false, columnDefinition = "TEXT")
    private String cuerpoHtml;

    @Column(name = "variables_disponibles", columnDefinition = "TEXT")
    private String variablesDisponibles;

    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;
}
