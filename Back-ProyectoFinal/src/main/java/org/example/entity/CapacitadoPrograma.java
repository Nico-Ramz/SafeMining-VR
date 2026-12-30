package org.example.entity;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.*;
import lombok.*;
import org.example.security.entity.AppUser;
import org.hibernate.envers.Audited;
import org.hibernate.envers.RelationTargetAuditMode;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "capacitado_programa")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class CapacitadoPrograma {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_capacitado_programa")
    private Long idCapacitadoPrograma;

    @Column(name = "nota_final_capacitado_p")
    private Float notaFinalCapacitadoP;

    @Column(name = "nota_simulacion")
    private Float notaSimulacion;

    @Column(name = "nota_examen")
    private Float notaExamen;

    @Column(name = "fecha_inicio_capacitado_p")
    private LocalDateTime fechaInicioCapacitadoP;

    @Column(name = "fecha_fin_capacitado_p")
    private LocalDateTime fechaFinCapacitadoP;

    @Column(name = "fecha_baja_capacitado_p")
    private LocalDateTime fechaBajaCapacitadoP;

    @Column(name = "revision_habilitada")
    private Boolean revisionHabilitada;

    @Column(name = "intentos_adicionales_json", columnDefinition = "TEXT")
    private String intentosAdicionalesJson;

    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "estado_capacitado_programa_id")
    private EstadoCapacitadoPrograma estadoCapacitadoPrograma;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "programa_id", nullable = false)
    private Programa programa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "capacitado_id", nullable = false)
    private Capacitado capacitado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asignado_por_id")
    private AppUser asignadoPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "revocado_por_id")
    private AppUser revocadoPor;

    public int getIntentosAdicionales(String key) {
        if (intentosAdicionalesJson == null || intentosAdicionalesJson.isBlank()) {
            return 0;
        }
        try {
            Map<String, Object> map = MAPPER.readValue(intentosAdicionalesJson, new TypeReference<Map<String, Object>>() {});
            if (map.containsKey(key)) {
                Object val = map.get(key);
                if (val instanceof Number) {
                    return ((Number) val).intValue();
                }
                return Integer.parseInt(val.toString());
            }
        } catch (Exception ignored) {}
        return 0;
    }

    public void sumarIntentosAdicionales(String key, int cantidad) {
        Map<String, Object> map = new HashMap<>();
        if (intentosAdicionalesJson != null && !intentosAdicionalesJson.isBlank()) {
            try {
                map = MAPPER.readValue(intentosAdicionalesJson, new TypeReference<Map<String, Object>>() {});
            } catch (Exception ignored) {}
        }
        int actual = 0;
        if (map.containsKey(key)) {
            Object val = map.get(key);
            if (val instanceof Number) {
                actual = ((Number) val).intValue();
            } else {
                try {
                    actual = Integer.parseInt(val.toString());
                } catch (Exception ignored) {}
            }
        }
        map.put(key, actual + cantidad);
        try {
            this.intentosAdicionalesJson = MAPPER.writeValueAsString(map);
        } catch (Exception ignored) {}
    }
}
