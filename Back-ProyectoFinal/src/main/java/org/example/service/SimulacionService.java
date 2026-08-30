package org.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.SimulacionCreacionDTO;
import org.example.dto.SimulacionDetalleDTO;
import org.example.dto.SimulacionResumenDTO;
import org.example.entity.*;
import org.example.repository.*;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SimulacionService {

    private final CapacitacionRepository capacitacionRepository;
    private final EntornoVRRepository entornoVRRepository;
    private final ObjetivosCapacitacionRepository objetivosCapacitacionRepository;
    private final CapacitacionObjetivosRepository capacitacionObjetivosRepository;
    private final CapacitacionEmpresaRepository capacitacionEmpresaRepository;
    private final EmpresaRepository empresaRepository;
    private final UserRepository userRepository;

    @Transactional
    public SimulacionDetalleDTO crearSimulacion(SimulacionCreacionDTO dto, String username) {
        log.info("Creando nueva simulación VR por usuario: {}", username);

        // CA4: Validaciones de campos obligatorios en español
        if (dto.getNombre() == null || dto.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la simulación es obligatorio");
        }
        if (dto.getDescripcion() == null || dto.getDescripcion().trim().isEmpty()) {
            throw new IllegalArgumentException("La descripción es obligatoria");
        }
        if (dto.getDuracion() == null || dto.getDuracion() <= 0) {
            throw new IllegalArgumentException("La duración debe ser un número entero mayor a 0");
        }
        if (dto.getIdEscenaUnity() == null || dto.getIdEscenaUnity().trim().isEmpty()) {
            throw new IllegalArgumentException("El ID de la escena Unity es obligatorio");
        }

        // CA3: Validar que la suma de los pesos de las métricas sea exactamente 100 si se configuran
        if (dto.getMetricas() != null && !dto.getMetricas().isEmpty()) {
            double totalPeso = dto.getMetricas().stream()
                    .mapToDouble(m -> m.getWeight() != null ? m.getWeight() : 0.0)
                    .sum();
            if (Math.abs(totalPeso - 100.0) > 0.001) {
                throw new IllegalArgumentException("La suma de los pesos de las métricas de evaluación debe ser exactamente 100%");
            }
        }

        AppUser usuario = null;
        if (username != null) {
            usuario = userRepository.findByUsername(username).orElse(null);
        }

        LocalDateTime ahora = LocalDateTime.now();

        // 1. Crear y persistir CAPACITACION
        Capacitacion capacitacion = Capacitacion.builder()
                .codCapacitacion("SIM-" + System.currentTimeMillis() % 100000)
                .nombreCapacitacion(dto.getNombre().trim())
                .descripcionCapacitacion(dto.getDescripcion().trim())
                .dificultadCapacitacion(dto.getDificultad() != null ? dto.getDificultad() : "Intermedio")
                .tiempoLimiteCapacitacion(dto.getDuracion())
                .versionTexto(dto.getVersion() != null && !dto.getVersion().trim().isEmpty() ? dto.getVersion().trim() : "1.0")
                .versionActualCapacitacion(1)
                .umbralAprobacionCapacitacion(75.0f)
                .fechaAltaCapacitacion(ahora)
                .fechaBajaCapacitacion(dto.getStatus() != null && !dto.getStatus() ? ahora : null)
                .build();

        capacitacion = capacitacionRepository.save(capacitacion);

        // 2. Crear y persistir EntornoVR
        EntornoVR entornoVR = EntornoVR.builder()
                .nombre(dto.getNombre().trim())
                .escenaUnity(dto.getIdEscenaUnity().trim())
                .urlBundle(dto.getUrlAssetBundle())
                .creadoEn(ahora)
                .creadoPor(usuario != null ? usuario.getId() : null)
                .capacitacion(capacitacion)
                .build();

        entornoVRRepository.save(entornoVR);

        // 3. Crear y persistir OBJETIVOSCapacitacion y CAPACITACIONOBJETIVOS
        int orden = 1;
        if (dto.getMetricas() != null) {
            for (SimulacionCreacionDTO.MetricaEvaluacionDTO m : dto.getMetricas()) {
                ObjetivosCapacitacion objetivo = ObjetivosCapacitacion.builder()
                        .codObjCapacitacion("OBJ-" + orden)
                        .enunciadoOC(m.getName() != null && !m.getName().trim().isEmpty() ? m.getName().trim() : "Métrica " + orden)
                        .descripcionOC(m.getDescription() != null ? m.getDescription().trim() : "")
                        .pesoObjetivoDefault(m.getWeight() != null ? m.getWeight() : 0.0f)
                        .umbralObjetivo(m.getThreshold() != null ? m.getThreshold() : 75.0f)
                        .fechaInicioOC(ahora)
                        .build();

                objetivo = objetivosCapacitacionRepository.save(objetivo);

                CapacitacionObjetivos capObj = CapacitacionObjetivos.builder()
                        .ordenCapacitacionObjetivo(orden++)
                        .fechaInicioCapacitacionO(ahora)
                        .capacitacion(capacitacion)
                        .objetivoscapacitacion(objetivo)
                        .build();

                capacitacionObjetivosRepository.save(capObj);
            }
        }

        // 4. CA11, CA12: Asignación a Empresas (CAPACITACION-EMPRESA)
        if (dto.getEmpresaIds() != null && !dto.getEmpresaIds().isEmpty()) {
            for (Long empId : dto.getEmpresaIds()) {
                Empresa empresa = empresaRepository.findById(empId).orElse(null);
                if (empresa != null && empresa.getFechaBajaEmpresa() == null) {
                    CapacitacionEmpresa capEmp = CapacitacionEmpresa.builder()
                            .fechaInicioCE(ahora)
                            .contadorCapacitacionE(0)
                            .capacitacion(capacitacion)
                            .empresa(empresa)
                            .usuarioAlta(usuario)
                            .build();
                    capacitacionEmpresaRepository.save(capEmp);
                }
            }
        }

        log.info("Simulación VR creada exitosamente con ID: {}", capacitacion.getIdCapacitacion());

        return obtenerSimulacionPorId(capacitacion.getIdCapacitacion());
    }

    @Transactional(readOnly = true)
    public List<SimulacionResumenDTO> obtenerTodasSimulaciones() {
        List<Capacitacion> list = capacitacionRepository.findAll();
        return list.stream()
                .map(c -> {
                    String status = c.getFechaBajaCapacitacion() == null ? "activo" : "inactivo";
                    String durationStr = "~" + (c.getTiempoLimiteCapacitacion() != null ? c.getTiempoLimiteCapacitacion() : 10) + " min";
                    return SimulacionResumenDTO.builder()
                            .id(c.getIdCapacitacion())
                            .name(c.getNombreCapacitacion())
                            .category(deducirCategoria(c.getNombreCapacitacion()))
                            .difficulty(c.getDificultadCapacitacion() != null ? c.getDificultadCapacitacion() : "Intermedio")
                            .duration(durationStr)
                            .version(c.getVersionTexto() != null ? "v" + c.getVersionTexto() : "v1.0")
                            .status(status)
                            .build();
                })
                .collect(Collectors.toList());
    }

    private String deducirCategoria(String nombre) {
        if (nombre == null) return "General";
        String n = nombre.toLowerCase();
        if (n.contains("fuego") || n.contains("incendio")) return "Fuego";
        if (n.contains("loto") || n.contains("energ") || n.contains("eléctric")) return "Energía";
        if (n.contains("confinad") || n.contains("rescate")) return "Confinado";
        if (n.contains("químic") || n.contains("cianuro") || n.contains("derrame")) return "Químico";
        return "General";
    }

    @Transactional(readOnly = true)
    public SimulacionDetalleDTO obtenerSimulacionPorId(Long id) {
        Capacitacion c = capacitacionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Simulación no encontrada con ID: " + id));

        List<EntornoVR> entornos = entornoVRRepository.findByCapacitacionIdCapacitacionAndFechaBajaIsNull(id);
        String sceneId = !entornos.isEmpty() ? entornos.get(0).getEscenaUnity() : "";
        String assetUrl = !entornos.isEmpty() ? entornos.get(0).getUrlBundle() : "";

        List<CapacitacionObjetivos> capObjs = capacitacionObjetivosRepository.findByCapacitacionIdCapacitacionAndFechaBajaCapacitacionOIsNull(id);
        List<SimulacionCreacionDTO.MetricaEvaluacionDTO> metricas = capObjs.stream()
                .map(co -> {
                    ObjetivosCapacitacion oc = co.getObjetivoscapacitacion();
                    return SimulacionCreacionDTO.MetricaEvaluacionDTO.builder()
                            .id(oc.getIdObjetivoCapacitacion())
                            .name(oc.getEnunciadoOC())
                            .description(oc.getDescripcionOC())
                            .weight(oc.getPesoObjetivoDefault())
                            .threshold(oc.getUmbralObjetivo())
                            .build();
                })
                .collect(Collectors.toList());

        List<CapacitacionEmpresa> capEmps = capacitacionEmpresaRepository.findByCapacitacionIdCapacitacionAndFechaBajaCEIsNull(id);
        List<Long> companyIds = capEmps.stream()
                .map(ce -> ce.getEmpresa().getIdEmpresa())
                .collect(Collectors.toList());

        return SimulacionDetalleDTO.builder()
                .id(c.getIdCapacitacion())
                .name(c.getNombreCapacitacion())
                .description(c.getDescripcionCapacitacion())
                .category("General")
                .difficulty(c.getDificultadCapacitacion())
                .duration(c.getTiempoLimiteCapacitacion())
                .version(c.getVersionTexto())
                .sceneId(sceneId)
                .assetUrl(assetUrl)
                .status(c.getFechaBajaCapacitacion() == null)
                .metrics(metricas)
                .selectedCompanyIds(companyIds)
                .build();
    }
}
