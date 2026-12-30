package org.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.SimulacionCreacionDTO;
import org.example.dto.SimulacionDetalleDTO;
import org.example.dto.SimulacionGithubJsonDTO;
import org.example.entity.Capacitacion;
import org.example.entity.Empresa;
import org.example.entity.EntornoVR;
import org.example.repository.CapacitacionRepository;
import org.example.repository.EmpresaRepository;
import org.example.repository.EntornoVRRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SimulacionSyncService {

    private static final String DEFAULT_GITHUB_RAW_URL = "https://raw.githubusercontent.com/AguExposito/SafeMiningVR/main/Assets/Resources/simulations.json";
    private static final String DEFAULT_REPO_URL = "https://github.com/AguExposito/SafeMiningVR";

    private final CapacitacionRepository capacitacionRepository;
    private final EntornoVRRepository entornoVRRepository;
    private final EmpresaRepository empresaRepository;
    private final SimulacionService simulacionService;

    @Value("${app.simulaciones.github-url:" + DEFAULT_GITHUB_RAW_URL + "}")
    private String githubRawUrl = DEFAULT_GITHUB_RAW_URL;

    /**
     * Tarea programada (Cron): sincroniza automáticamente cada 1 día (por defecto 03:00 AM).
     */
    @Scheduled(cron = "${app.simulaciones.sync-cron:0 0 3 * * *}")
    public void cronSincronizarCatalogo() {
        log.info("Iniciando cron automático de sincronización de simulaciones VR desde GitHub...");
        try {
            Map<String, Object> resultado = sincronizarCatalogoDesdeGitHub();
            log.info("Cron de sincronización finalizado exitosamente: {}", resultado);
        } catch (Exception e) {
            log.error("Error en la ejecución del cron de sincronización de simulaciones: {}", e.getMessage(), e);
        }
    }

    /**
     * Sincroniza el catálogo de simulaciones descargando el archivo JSON desde GitHub.
     */
    @Transactional
    public Map<String, Object> sincronizarCatalogoDesdeGitHub() {
        log.info("Descargando catálogo de simulaciones desde: {}", githubRawUrl);
        RestTemplate restTemplate = new RestTemplate();
        com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();

        SimulacionGithubJsonDTO catalogDto;
        try {
            String jsonStr = restTemplate.getForObject(githubRawUrl, String.class);
            if (jsonStr == null || jsonStr.trim().isEmpty()) {
                throw new RuntimeException("Respuesta vacía desde GitHub");
            }
            catalogDto = objectMapper.readValue(jsonStr, SimulacionGithubJsonDTO.class);
        } catch (Exception e) {
            log.error("Error al obtener catálogo desde GitHub: {}", e.getMessage());
            throw new RuntimeException("No se pudo descargar el catálogo de simulaciones desde GitHub: " + e.getMessage(), e);
        }

        return procesarCatalogo(catalogDto);
    }

    /**
     * Procesa un catálogo de simulaciones enviado directamente (por webhook o CI/CD GitHub Actions).
     * Retorna estadísticas (total, creadas, actualizadas, sin cambios).
     */
    @Transactional
    public Map<String, Object> procesarCatalogo(SimulacionGithubJsonDTO catalogDto) {
        if (catalogDto == null || catalogDto.getSimulations() == null || catalogDto.getSimulations().isEmpty()) {
            log.warn("El catálogo de simulaciones recibido está vacío o no contiene simulaciones.");
            Map<String, Object> emptyRes = new HashMap<>();
            emptyRes.put("total", 0);
            emptyRes.put("nuevas", 0);
            emptyRes.put("actualizadas", 0);
            emptyRes.put("sinCambios", 0);
            emptyRes.put("message", "Catálogo vacío");
            return emptyRes;
        }

        List<SimulacionGithubJsonDTO.SimulacionItemDTO> simulations = catalogDto.getSimulations();
        log.info("Procesando catálogo recibido (Versión: {}, Total simulaciones: {})...", catalogDto.getVersion(), simulations.size());

        List<Long> allEmpresaIds = empresaRepository.findByFechaBajaEmpresaIsNull().stream()
                .map(Empresa::getIdEmpresa)
                .collect(Collectors.toList());

        int nuevas = 0;
        int actualizadas = 0;
        int sinCambios = 0;

        for (SimulacionGithubJsonDTO.SimulacionItemDTO simItem : simulations) {
            if (simItem.getId() == null || simItem.getId().trim().isEmpty()) {
                continue;
            }

            String simId = simItem.getId().trim();
            log.info("Procesando simulación de GitHub ID: '{}' (nombre: '{}')", simId, simItem.getName());

            // Buscar si ya existe la simulación activa en la base de datos
            Capacitacion existente = buscarCapacitacionExistente(simId, simItem.getName());

            SimulacionCreacionDTO dto = mapearADto(simItem, allEmpresaIds);

            if (existente == null) {
                // Camino 1: Alta de nueva simulación
                log.info("Simulación '{}' no existe en BD. Creando nuevo registro...", simId);
                SimulacionDetalleDTO creada = simulacionService.crearSimulacion(dto, "GITHUB_SYNC");
                log.info("Simulación '{}' creada exitosamente con ID #{}", simId, creada.getId());
                nuevas++;
            } else {
                // Camino 2: Validación de cambios y actualización
                log.info("Simulación '{}' encontrada en BD (ID #{}). Verificando cambios...", simId, existente.getIdCapacitacion());
                String versionPrevia = existente.getVersionTexto() != null ? existente.getVersionTexto() : "1.0";

                SimulacionDetalleDTO actualizada = simulacionService.actualizarSimulacion(existente.getIdCapacitacion(), dto, "GITHUB_SYNC");
                String versionPosterior = actualizada.getVersion() != null ? actualizada.getVersion() : "1.0";

                if (!versionPrevia.equalsIgnoreCase(versionPosterior)) {
                    log.info("Simulación '{}' actualizada de versión {} a {}", simId, versionPrevia, versionPosterior);
                    actualizadas++;
                } else {
                    log.info("Simulación '{}' sin cambios en contenido respecto a la versión actual.", simId);
                    sinCambios++;
                }
            }
        }

        Map<String, Object> res = new HashMap<>();
        res.put("total", simulations.size());
        res.put("nuevas", nuevas);
        res.put("actualizadas", actualizadas);
        res.put("sinCambios", sinCambios);
        res.put("versionCatalogo", catalogDto.getVersion());
        res.put("message", String.format("Sincronización completada: %d nuevas, %d actualizadas, %d sin cambios.", nuevas, actualizadas, sinCambios));
        return res;
    }

    private Capacitacion buscarCapacitacionExistente(String simId, String nombre) {
        // 1. Por código exacto
        Optional<Capacitacion> opt = capacitacionRepository.findByCodCapacitacionIgnoreCaseAndFechaBajaCapacitacionIsNull(simId);
        if (opt.isPresent()) return opt.get();

        // 2. Equivalencia común LOTO: "loto_simulation" <-> "loto_simulacion"
        if ("loto_simulation".equalsIgnoreCase(simId)) {
            opt = capacitacionRepository.findByCodCapacitacionIgnoreCaseAndFechaBajaCapacitacionIsNull("loto_simulacion");
            if (opt.isPresent()) return opt.get();
        } else if ("loto_simulacion".equalsIgnoreCase(simId)) {
            opt = capacitacionRepository.findByCodCapacitacionIgnoreCaseAndFechaBajaCapacitacionIsNull("loto_simulation");
            if (opt.isPresent()) return opt.get();
        }

        // 3. Por escena Unity en EntornoVR activo
        Optional<EntornoVR> entornoOpt = entornoVRRepository.findByEscenaUnityIgnoreCaseAndFechaBajaIsNull(simId);
        if (entornoOpt.isPresent() && entornoOpt.get().getCapacitacion() != null && entornoOpt.get().getCapacitacion().getFechaBajaCapacitacion() == null) {
            return entornoOpt.get().getCapacitacion();
        }

        // 4. Por nombre de simulación
        if (nombre != null && !nombre.trim().isEmpty()) {
            List<Capacitacion> activas = capacitacionRepository.findByFechaBajaCapacitacionIsNull();
            for (Capacitacion c : activas) {
                if (c.getNombreCapacitacion() != null && c.getNombreCapacitacion().trim().equalsIgnoreCase(nombre.trim())) {
                    return c;
                }
            }
        }

        return null;
    }

    private SimulacionCreacionDTO mapearADto(SimulacionGithubJsonDTO.SimulacionItemDTO simItem, List<Long> allEmpresaIds) {
        String simId = simItem.getId().trim();
        String nombre = simItem.getName() != null && !simItem.getName().trim().isEmpty() ? simItem.getName().trim() : simId;

        // Construir métricas a partir de phases u objectives
        List<SimulacionCreacionDTO.MetricaEvaluacionDTO> metricas = new ArrayList<>();

        if (simItem.getPhases() != null && !simItem.getPhases().isEmpty()) {
            for (SimulacionGithubJsonDTO.PhaseItemDTO phase : simItem.getPhases()) {
                float weight100 = 0.0f;
                if (phase.getWeight() != null) {
                    weight100 = (phase.getWeight() <= 1.0f && phase.getWeight() > 0.0f) ? (phase.getWeight() * 100.0f) : phase.getWeight();
                }

                String phaseName = formatearNombreFase(phase.getApiKey(), phase.getId());
                float threshold = phase.getThreshold() != null ? phase.getThreshold() : (simItem.getApprovalThreshold() != null ? simItem.getApprovalThreshold() : 75.0f);

                metricas.add(SimulacionCreacionDTO.MetricaEvaluacionDTO.builder()
                        .codObj(phase.getApiKey() != null ? phase.getApiKey() : phase.getId())
                        .name(phaseName)
                        .description("Fase de evaluación " + phaseName + " sincronizada desde SafeMiningVR")
                        .weight(weight100)
                        .threshold(threshold)
                        .build());
            }
        } else if (simItem.getObjectives() != null && !simItem.getObjectives().isEmpty()) {
            for (SimulacionGithubJsonDTO.ObjectiveItemDTO obj : simItem.getObjectives()) {
                float weight = obj.getWeightPercent() != null ? obj.getWeightPercent() : (100.0f / simItem.getObjectives().size());
                metricas.add(SimulacionCreacionDTO.MetricaEvaluacionDTO.builder()
                        .codObj(obj.getId())
                        .name(formatearNombreObjetivo(obj.getId()))
                        .description("Objetivo evaluado en VR: " + obj.getId())
                        .weight(weight)
                        .threshold(simItem.getApprovalThreshold() != null ? simItem.getApprovalThreshold() : 75.0f)
                        .build());
            }
        }

        // Si no tenía fases ni objetivos, crear métrica general de 100%
        if (metricas.isEmpty()) {
            metricas.add(SimulacionCreacionDTO.MetricaEvaluacionDTO.builder()
                    .codObj("OBJ-GENERAL")
                    .name("Evaluación General VR")
                    .description("Nivel de cumplimiento general de la simulación")
                    .weight(100.0f)
                    .threshold(simItem.getApprovalThreshold() != null ? simItem.getApprovalThreshold() : 75.0f)
                    .build());
        } else {
            // Asegurar que la suma dé 100
            double sum = metricas.stream().mapToDouble(m -> m.getWeight() != null ? m.getWeight() : 0.0).sum();
            if (Math.abs(sum - 100.0) > 0.5 && sum > 0) {
                for (SimulacionCreacionDTO.MetricaEvaluacionDTO m : metricas) {
                    m.setWeight((float) Math.round((m.getWeight() / sum) * 100.0f));
                }
            }
        }

        return SimulacionCreacionDTO.builder()
                .nombre(nombre)
                .descripcion("Simulación sincronizada desde SafeMiningVR (" + simId + "). Plataforma: " + (simItem.getPlatform() != null ? simItem.getPlatform() : "VR"))
                .dificultad("Intermedio")
                .duracion(15)
                .version("1.0")
                .idEscenaUnity(simId)
                .urlAssetBundle("")
                .repoVrUrl(DEFAULT_REPO_URL)
                .implemented(Boolean.TRUE.equals(simItem.getImplemented()))
                .status(true)
                .metricas(metricas)
                .empresaIds(allEmpresaIds)
                .build();
    }

    private String formatearNombreFase(String apiKey, String id) {
        if ("epp".equalsIgnoreCase(apiKey)) return "Inspección de EPP";
        if ("limpieza".equalsIgnoreCase(apiKey)) return "Limpieza y Despeje de Área";
        if ("loto".equalsIgnoreCase(apiKey)) return "Procedimiento de Bloqueo LOTO";
        if (apiKey != null && !apiKey.trim().isEmpty()) {
            return apiKey.substring(0, 1).toUpperCase() + apiKey.substring(1).toLowerCase();
        }
        if (id != null && !id.trim().isEmpty()) {
            return id.replace("_", " ").toUpperCase();
        }
        return "Nivel Evaluado";
    }

    private String formatearNombreObjetivo(String id) {
        if (id == null) return "Objetivo de Simulación";
        String clean = id.replace("loto_obj_", "").replace("prueba_obj_", "").replace("_", " ");
        if (clean.length() > 1) {
            return clean.substring(0, 1).toUpperCase() + clean.substring(1);
        }
        return clean.toUpperCase();
    }
}
