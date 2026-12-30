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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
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
    private final ProgramaCapacitacionRepository programaCapacitacionRepository;
    private final ObjetivosCapacitacionProgramaRepository objetivosCapacitacionProgramaRepository;

    @Transactional
    public SimulacionDetalleDTO crearSimulacion(SimulacionCreacionDTO dto, String username) {
        log.info("Creando nueva simulación VR por usuario: {}", username);

        if (username != null && !"GITHUB_SYNC".equalsIgnoreCase(username)) {
            AppUser usuarioCheck = userRepository.findByUsername(username).orElse(null);
            boolean isAdmin = usuarioCheck != null && usuarioCheck.getRoles() != null && usuarioCheck.getRoles().stream()
                    .anyMatch(r -> "ROLE_ADMIN".equalsIgnoreCase(r.getName()));
            if (!isAdmin) {
                throw new AccessDeniedException("Acceso denegado: únicamente el administrador de sistemas puede crear o modificar simulaciones");
            }
        }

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
                .codCapacitacion(dto.getIdEscenaUnity() != null && !dto.getIdEscenaUnity().trim().isEmpty() ? dto.getIdEscenaUnity().trim() : ("SIM-" + System.currentTimeMillis() % 100000))
                .nombreCapacitacion(dto.getNombre().trim())
                .descripcionCapacitacion(dto.getDescripcion().trim())
                .dificultadCapacitacion(dto.getDificultad() != null ? dto.getDificultad() : "Intermedio")
                .tiempoLimiteCapacitacion(dto.getDuracion())
                .versionTexto(dto.getVersion() != null && !dto.getVersion().trim().isEmpty() ? dto.getVersion().trim() : "1.0")
                .versionActualCapacitacion(1)
                .umbralAprobacionCapacitacion(75.0f)
                .repoVrUrl(dto.getRepoVrUrl() != null && !dto.getRepoVrUrl().trim().isEmpty() ? dto.getRepoVrUrl().trim() : "https://github.com/AguExposito/SafeMiningVR")
                .esJugableVr(dto.getImplemented() != null ? dto.getImplemented() : true)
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
                String codObj = (m.getCodObj() != null && !m.getCodObj().trim().isEmpty())
                        ? m.getCodObj().trim().toLowerCase()
                        : "OBJ-" + orden;

                ObjetivosCapacitacion objetivo = ObjetivosCapacitacion.builder()
                        .codObjCapacitacion(codObj)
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

    @Transactional
    public SimulacionDetalleDTO actualizarSimulacion(Long id, SimulacionCreacionDTO dto, String username) {
        log.info("Actualizando simulación VR ID: {} por usuario: {}", id, username);

        if (username != null && !"GITHUB_SYNC".equalsIgnoreCase(username)) {
            AppUser usuarioCheck = userRepository.findByUsername(username).orElse(null);
            boolean isAdmin = usuarioCheck != null && usuarioCheck.getRoles() != null && usuarioCheck.getRoles().stream()
                    .anyMatch(r -> "ROLE_ADMIN".equalsIgnoreCase(r.getName()));
            if (!isAdmin) {
                throw new AccessDeniedException("Acceso denegado: únicamente el administrador de sistemas puede crear o modificar simulaciones");
            }
        }

        Capacitacion original = capacitacionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Simulación no encontrada con ID: " + id));

        // Si la simulación recibida ya estaba dada de baja por una edición previa, resolver a la versión activa
        if (original.getFechaBajaCapacitacion() != null) {
            final Capacitacion target = original;
            Optional<Capacitacion> latestOpt = capacitacionRepository.findByFechaBajaCapacitacionIsNull().stream()
                    .filter(other -> (target.getCodCapacitacion() != null && target.getCodCapacitacion().equalsIgnoreCase(other.getCodCapacitacion()))
                            || target.getNombreCapacitacion().equalsIgnoreCase(other.getNombreCapacitacion()))
                    .max(Comparator.comparingInt(other -> other.getVersionActualCapacitacion() != null ? other.getVersionActualCapacitacion() : 1));
            if (latestOpt.isPresent()) {
                original = latestOpt.get();
            }
        }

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

        // CA3: Validar que la suma de los pesos de las métricas sea 100%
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

        // Asegurar código estable
        String simCode = original.getCodCapacitacion();
        if (simCode == null || simCode.trim().isEmpty()) {
            simCode = "SIM-" + original.getIdCapacitacion();
            original.setCodCapacitacion(simCode);
            capacitacionRepository.save(original);
        }

        // Verificar si hubo cambios en el contenido base de la simulación
        List<EntornoVR> entornosExistentes = entornoVRRepository.findByCapacitacionIdCapacitacionAndFechaBajaIsNull(original.getIdCapacitacion());
        String currentSceneId = !entornosExistentes.isEmpty() ? entornosExistentes.get(0).getEscenaUnity() : "";
        String currentAssetUrl = !entornosExistentes.isEmpty() && entornosExistentes.get(0).getUrlBundle() != null ? entornosExistentes.get(0).getUrlBundle() : "";

        List<CapacitacionObjetivos> capObjsExistentes = capacitacionObjetivosRepository.findByCapacitacionIdCapacitacionAndFechaBajaCapacitacionOIsNull(original.getIdCapacitacion());
        
        VersionChangeType changeType = determineVersionChangeType(original, currentSceneId, currentAssetUrl, capObjsExistentes, dto);

        // Si solo se cambiaron las empresas asignadas o el estado activo/inactivo, sincronizar sin cambiar versión
        if (changeType == VersionChangeType.NONE) {
            log.info("Actualización de simulación ID #{} sin cambios de contenido base. Sincronizando asignación a empresas sin modificar versionado.", original.getIdCapacitacion());

            if (dto.getStatus() != null) {
                original.setFechaBajaCapacitacion(dto.getStatus() ? null : ahora);
            }
            original.setFechaModCapacitacion(ahora);
            capacitacionRepository.save(original);

            // Sincronizar empresas en esta versión
            sincronizarEmpresas(original, dto.getEmpresaIds(), usuario, ahora);

            return obtenerSimulacionPorId(original.getIdCapacitacion(), username);
        }

        // 1. Calcular nueva versión automática según SemVer (MAJOR -> +1.0, MINOR -> +0.1)
        int[] semver = parseSemver(original.getVersionTexto(), original.getVersionActualCapacitacion());
        int major = semver[0];
        int minor = semver[1];

        if (changeType == VersionChangeType.MAJOR) {
            major = major + 1;
            minor = 0;
        } else {
            minor = minor + 1;
        }

        int nuevaVersionInt = major;
        String nuevaVersionTexto = major + "." + minor;

        log.info("Incrementando versión de simulación ID #{} de '{}' a '{}' (Tipo: {})",
                original.getIdCapacitacion(), original.getVersionTexto(), nuevaVersionTexto, changeType);

        // 2. Crear nueva entidad Capacitacion con la nueva versión
        Capacitacion nueva = Capacitacion.builder()
                .codCapacitacion(simCode)
                .nombreCapacitacion(dto.getNombre().trim())
                .descripcionCapacitacion(dto.getDescripcion().trim())
                .dificultadCapacitacion(dto.getDificultad() != null ? dto.getDificultad() : original.getDificultadCapacitacion())
                .tiempoLimiteCapacitacion(dto.getDuracion() != null ? dto.getDuracion() : original.getTiempoLimiteCapacitacion())
                .versionActualCapacitacion(nuevaVersionInt)
                .versionTexto(nuevaVersionTexto)
                .umbralAprobacionCapacitacion(original.getUmbralAprobacionCapacitacion() != null ? original.getUmbralAprobacionCapacitacion() : 75.0f)
                .repoVrUrl(dto.getRepoVrUrl() != null && !dto.getRepoVrUrl().trim().isEmpty() ? dto.getRepoVrUrl().trim() : (original.getRepoVrUrl() != null ? original.getRepoVrUrl() : "https://github.com/AguExposito/SafeMiningVR"))
                .esJugableVr(dto.getImplemented() != null ? dto.getImplemented() : (original.getEsJugableVr() != null ? original.getEsJugableVr() : true))
                .fechaAltaCapacitacion(ahora)
                .fechaBajaCapacitacion(dto.getStatus() != null && !dto.getStatus() ? ahora : null)
                .build();

        nueva = capacitacionRepository.save(nueva);

        // 3. Dar de baja la versión anterior para archivarla (los intentos previos quedan vinculados a la entidad original)
        original.setFechaBajaCapacitacion(ahora);
        original.setFechaModCapacitacion(ahora);
        capacitacionRepository.save(original);

        // 4. Crear nuevo EntornoVR para la nueva versión
        EntornoVR entornoVR = EntornoVR.builder()
                .nombre(nueva.getNombreCapacitacion())
                .escenaUnity(dto.getIdEscenaUnity().trim())
                .urlBundle(dto.getUrlAssetBundle())
                .creadoEn(ahora)
                .creadoPor(usuario != null ? usuario.getId() : null)
                .capacitacion(nueva)
                .build();
        entornoVRRepository.save(entornoVR);

        // 5. Crear nuevos Objetivos y CapacitacionObjetivos para la nueva versión
        List<ObjetivosCapacitacion> nuevosObjetivos = new ArrayList<>();
        int orden = 1;
        if (dto.getMetricas() != null) {
            for (SimulacionCreacionDTO.MetricaEvaluacionDTO m : dto.getMetricas()) {
                String codObj = (m.getCodObj() != null && !m.getCodObj().trim().isEmpty())
                        ? m.getCodObj().trim().toLowerCase()
                        : "OBJ-" + orden;

                ObjetivosCapacitacion objetivo = ObjetivosCapacitacion.builder()
                        .codObjCapacitacion(codObj)
                        .enunciadoOC(m.getName() != null && !m.getName().trim().isEmpty() ? m.getName().trim() : "Métrica " + orden)
                        .descripcionOC(m.getDescription() != null ? m.getDescription().trim() : "")
                        .pesoObjetivoDefault(m.getWeight() != null ? m.getWeight() : 0.0f)
                        .umbralObjetivo(m.getThreshold() != null ? m.getThreshold() : 75.0f)
                        .fechaInicioOC(ahora)
                        .build();

                objetivo = objetivosCapacitacionRepository.save(objetivo);
                nuevosObjetivos.add(objetivo);

                CapacitacionObjetivos capObj = CapacitacionObjetivos.builder()
                        .ordenCapacitacionObjetivo(orden++)
                        .fechaInicioCapacitacionO(ahora)
                        .capacitacion(nueva)
                        .objetivoscapacitacion(objetivo)
                        .build();

                capacitacionObjetivosRepository.save(capObj);
            }
        }

        // 6. Asignar empresas a la nueva versión
        sincronizarEmpresas(nueva, dto.getEmpresaIds(), usuario, ahora);

        // 7. Actualizar asignaciones en programas activos (ProgramaCapacitacion)
        // Quienes aún no rindieron tomarán automáticamente la nueva versión.
        List<ProgramaCapacitacion> allPCs = programaCapacitacionRepository.findAll();
        for (ProgramaCapacitacion pc : allPCs) {
            if (pc.getFechaBajaPC() == null && pc.getCapacitacion() != null) {
                boolean match = pc.getCapacitacion().getIdCapacitacion().equals(original.getIdCapacitacion()) ||
                        (simCode != null && simCode.equalsIgnoreCase(pc.getCapacitacion().getCodCapacitacion())) ||
                        original.getNombreCapacitacion().equalsIgnoreCase(pc.getCapacitacion().getNombreCapacitacion());
                if (match) {
                    pc.setCapacitacion(nueva);
                    programaCapacitacionRepository.save(pc);

                    // Reconfigurar objetivos del programa con los nuevos objetivos de la versión actualizada
                    if (!nuevosObjetivos.isEmpty()) {
                        if (pc.getObjetivosCapacitacionPrograma() != null) {
                            for (ObjetivosCapacitacionPrograma ocpViejo : pc.getObjetivosCapacitacionPrograma()) {
                                if (ocpViejo.getFechaBajaOCP() == null) {
                                    ocpViejo.setFechaBajaOCP(ahora);
                                    objetivosCapacitacionProgramaRepository.save(ocpViejo);
                                }
                            }
                        }
                        for (ObjetivosCapacitacion ocNuevo : nuevosObjetivos) {
                            ObjetivosCapacitacionPrograma ocpNuevo = ObjetivosCapacitacionPrograma.builder()
                                    .programaCapacitacion(pc)
                                    .objetivosCapacitacion(ocNuevo)
                                    .pesoObjetivoCapacitacionPrograma(ocNuevo.getPesoObjetivoDefault() != null ? ocNuevo.getPesoObjetivoDefault() : 0.0f)
                                    .esObligatorio(true)
                                    .fechaAltaOCP(ahora)
                                    .build();
                            objetivosCapacitacionProgramaRepository.save(ocpNuevo);
                        }
                    }
                }
            }
        }

        log.info("Simulación VR actualizada de v{} a v{} exitosamente (ID original #{}, nuevo ID #{})",
                original.getVersionTexto(), nueva.getVersionTexto(), original.getIdCapacitacion(), nueva.getIdCapacitacion());

        return obtenerSimulacionPorId(nueva.getIdCapacitacion(), username);
    }

    public enum VersionChangeType {
        NONE,
        MINOR,
        MAJOR
    }

    private int[] parseSemver(String versionTexto, Integer versionActualInt) {
        int major = 1;
        int minor = 0;
        if (versionTexto != null && !versionTexto.trim().isEmpty()) {
            String clean = versionTexto.trim().replaceAll("^[vV]", "");
            String[] parts = clean.split("\\.");
            if (parts.length > 0) {
                try {
                    major = Integer.parseInt(parts[0].trim());
                } catch (NumberFormatException ignored) {}
            }
            if (parts.length > 1) {
                try {
                    minor = Integer.parseInt(parts[1].trim());
                } catch (NumberFormatException ignored) {}
            }
        } else if (versionActualInt != null && versionActualInt > 0) {
            major = versionActualInt;
            minor = 0;
        }
        return new int[]{major, minor};
    }

    private VersionChangeType determineVersionChangeType(
            Capacitacion original,
            String currentSceneId,
            String currentAssetUrl,
            List<CapacitacionObjetivos> capObjsExistentes,
            SimulacionCreacionDTO dto
    ) {
        // --- 1. Reglas MAJOR (+1.0) ---
        // Cambio de Escena Unity
        String newSceneId = dto.getIdEscenaUnity() != null ? dto.getIdEscenaUnity().trim() : "";
        if (!Objects.equals(newSceneId, currentSceneId != null ? currentSceneId.trim() : "")) {
            return VersionChangeType.MAJOR;
        }

        // Cambio de AssetBundle VR
        String newAssetUrl = dto.getUrlAssetBundle() != null ? dto.getUrlAssetBundle().trim() : "";
        if (!Objects.equals(newAssetUrl, currentAssetUrl != null ? currentAssetUrl.trim() : "")) {
            return VersionChangeType.MAJOR;
        }

        // Cambio estructural en métricas (agregar, quitar o renombrar métricas)
        List<SimulacionCreacionDTO.MetricaEvaluacionDTO> nuevasMetricas = dto.getMetricas() != null ? dto.getMetricas() : Collections.emptyList();
        if (nuevasMetricas.size() != capObjsExistentes.size()) {
            return VersionChangeType.MAJOR;
        }

        for (int i = 0; i < nuevasMetricas.size(); i++) {
            SimulacionCreacionDTO.MetricaEvaluacionDTO nm = nuevasMetricas.get(i);
            ObjetivosCapacitacion em = capObjsExistentes.get(i).getObjetivoscapacitacion();
            if (em == null) {
                return VersionChangeType.MAJOR;
            }
            String nmName = nm.getName() != null ? nm.getName().trim() : "";
            String emName = em.getEnunciadoOC() != null ? em.getEnunciadoOC().trim() : "";
            if (!Objects.equals(nmName, emName)) {
                return VersionChangeType.MAJOR;
            }
        }

        // --- 2. Reglas MINOR (+0.1) ---
        // Nombre de la simulación
        String newNombre = dto.getNombre() != null ? dto.getNombre().trim() : "";
        String origNombre = original.getNombreCapacitacion() != null ? original.getNombreCapacitacion().trim() : "";
        if (!Objects.equals(newNombre, origNombre)) {
            return VersionChangeType.MINOR;
        }

        // Descripción
        String newDesc = dto.getDescripcion() != null ? dto.getDescripcion().trim() : "";
        String origDesc = original.getDescripcionCapacitacion() != null ? original.getDescripcionCapacitacion().trim() : "";
        if (!Objects.equals(newDesc, origDesc)) {
            return VersionChangeType.MINOR;
        }

        // Dificultad
        String newDiff = dto.getDificultad() != null ? dto.getDificultad().trim() : "";
        String origDiff = original.getDificultadCapacitacion() != null ? original.getDificultadCapacitacion().trim() : "";
        if (!Objects.equals(newDiff, origDiff)) {
            return VersionChangeType.MINOR;
        }

        // Duración
        if (dto.getDuracion() != null && !Objects.equals(dto.getDuracion(), original.getTiempoLimiteCapacitacion())) {
            return VersionChangeType.MINOR;
        }

        // Pesos o umbrales de las métricas existentes
        for (int i = 0; i < nuevasMetricas.size(); i++) {
            SimulacionCreacionDTO.MetricaEvaluacionDTO nm = nuevasMetricas.get(i);
            ObjetivosCapacitacion em = capObjsExistentes.get(i).getObjetivoscapacitacion();
            if (em != null) {
                if (nm.getWeight() != null && !Objects.equals(nm.getWeight(), em.getPesoObjetivoDefault())) {
                    return VersionChangeType.MINOR;
                }
                if (nm.getThreshold() != null && !Objects.equals(nm.getThreshold(), em.getUmbralObjetivo())) {
                    return VersionChangeType.MINOR;
                }
            }
        }

        // --- 3. Ningún cambio de contenido relevante (solo empresas o estado) ---
        return VersionChangeType.NONE;
    }

    private void sincronizarEmpresas(Capacitacion capacitacion, List<Long> empresaIds, AppUser usuario, LocalDateTime ahora) {
        List<CapacitacionEmpresa> existentes = capacitacionEmpresaRepository.findByCapacitacionIdCapacitacion(capacitacion.getIdCapacitacion());
        Set<Long> targetIds = empresaIds != null ? new HashSet<>(empresaIds) : Collections.emptySet();

        for (CapacitacionEmpresa ce : existentes) {
            Long empId = ce.getEmpresa().getIdEmpresa();
            if (!targetIds.contains(empId)) {
                if (ce.getFechaBajaCE() == null) {
                    ce.setFechaBajaCE(ahora);
                    capacitacionEmpresaRepository.save(ce);
                }
            } else {
                if (ce.getFechaBajaCE() != null) {
                    ce.setFechaBajaCE(null);
                    capacitacionEmpresaRepository.save(ce);
                }
            }
        }

        Set<Long> existingEmpIds = existentes.stream()
                .map(ce -> ce.getEmpresa().getIdEmpresa())
                .collect(Collectors.toSet());

        for (Long targetId : targetIds) {
            if (!existingEmpIds.contains(targetId)) {
                Empresa empresa = empresaRepository.findById(targetId).orElse(null);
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
    }

    @Transactional(readOnly = true)
    public List<SimulacionResumenDTO> obtenerTodasSimulaciones() {
        return obtenerTodasSimulaciones(null);
    }

    @Transactional(readOnly = true)
    public List<SimulacionResumenDTO> obtenerTodasSimulaciones(String username) {
        AppUser user = null;
        if (username != null) {
            user = userRepository.findByUsername(username).orElse(null);
        }

        boolean isAdmin = user == null || user.getRoles() == null || user.getRoles().stream()
                .anyMatch(r -> "ROLE_ADMIN".equals(r.getName()));

        List<Capacitacion> list = capacitacionRepository.findByFechaBajaCapacitacionIsNull();

        // Si no es admin y pertenece a una empresa, filtrar por asignación de empresa
        if (!isAdmin && user.getEmpresa() != null) {
            Long userEmpresaId = user.getEmpresa().getIdEmpresa();
            List<CapacitacionEmpresa> capEmps = capacitacionEmpresaRepository.findByEmpresaIdEmpresaAndFechaBajaCEIsNull(userEmpresaId);

            Set<Long> allowedCapIds = capEmps.stream()
                    .map(ce -> ce.getCapacitacion().getIdCapacitacion())
                    .collect(Collectors.toSet());

            Set<String> allowedCodes = capEmps.stream()
                    .map(ce -> ce.getCapacitacion().getCodCapacitacion())
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .map(String::toUpperCase)
                    .collect(Collectors.toSet());

            Set<String> allowedNames = capEmps.stream()
                    .map(ce -> ce.getCapacitacion().getNombreCapacitacion())
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .map(String::toLowerCase)
                    .collect(Collectors.toSet());

            list = list.stream()
                    .filter(c -> allowedCapIds.contains(c.getIdCapacitacion())
                            || (c.getCodCapacitacion() != null && allowedCodes.contains(c.getCodCapacitacion().trim().toUpperCase()))
                            || allowedNames.contains(c.getNombreCapacitacion().trim().toLowerCase()))
                    .collect(Collectors.toList());
        }

        // Agrupar por clave única (código o nombre) para garantizar que siempre se retorne la última versión
        Map<String, Capacitacion> latestMap = new LinkedHashMap<>();
        for (Capacitacion c : list) {
            String key = (c.getCodCapacitacion() != null && !c.getCodCapacitacion().trim().isEmpty())
                    ? c.getCodCapacitacion().trim().toUpperCase()
                    : c.getNombreCapacitacion().trim().toLowerCase();

            Capacitacion existing = latestMap.get(key);
            if (existing == null) {
                latestMap.put(key, c);
            } else {
                int[] vExistingSemver = parseSemver(existing.getVersionTexto(), existing.getVersionActualCapacitacion());
                int[] vCurrentSemver = parseSemver(c.getVersionTexto(), c.getVersionActualCapacitacion());

                boolean isNewer = false;
                if (vCurrentSemver[0] > vExistingSemver[0]) {
                    isNewer = true;
                } else if (vCurrentSemver[0] == vExistingSemver[0]) {
                    if (vCurrentSemver[1] > vExistingSemver[1]) {
                        isNewer = true;
                    } else if (vCurrentSemver[1] == vExistingSemver[1]) {
                        isNewer = c.getIdCapacitacion() > existing.getIdCapacitacion();
                    }
                }

                if (isNewer) {
                    latestMap.put(key, c);
                }
            }
        }

        return latestMap.values().stream()
                .map(c -> {
                    String status = "activo";
                    String durationStr = "~" + (c.getTiempoLimiteCapacitacion() != null ? c.getTiempoLimiteCapacitacion() : 10) + " min";
                    String versionStr = c.getVersionTexto() != null ? c.getVersionTexto() : ((c.getVersionActualCapacitacion() != null ? c.getVersionActualCapacitacion() : 1) + ".0");
                    if (!versionStr.toLowerCase().startsWith("v")) {
                        versionStr = "v" + versionStr;
                    }
                    return SimulacionResumenDTO.builder()
                            .id(c.getIdCapacitacion())
                            .name(c.getNombreCapacitacion())
                            .category(deducirCategoria(c.getNombreCapacitacion()))
                            .difficulty(c.getDificultadCapacitacion() != null ? c.getDificultadCapacitacion() : "Intermedio")
                            .duration(durationStr)
                            .version(versionStr)
                            .status(status)
                            .repoVrUrl(c.getRepoVrUrl() != null ? c.getRepoVrUrl() : "https://github.com/AguExposito/SafeMiningVR")
                            .implemented(c.getEsJugableVr() != null ? c.getEsJugableVr() : true)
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
        return obtenerSimulacionPorId(id, null);
    }

    @Transactional(readOnly = true)
    public SimulacionDetalleDTO obtenerSimulacionPorId(Long id, String username) {
        Capacitacion c = capacitacionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Simulación no encontrada con ID: " + id));

        AppUser user = null;
        if (username != null) {
            user = userRepository.findByUsername(username).orElse(null);
        }

        boolean isAdmin = user == null || user.getRoles() == null || user.getRoles().stream()
                .anyMatch(r -> "ROLE_ADMIN".equals(r.getName()));

        if (!isAdmin && user.getEmpresa() != null) {
            Long userEmpresaId = user.getEmpresa().getIdEmpresa();
            boolean isAssigned = capacitacionEmpresaRepository.findByCapacitacionIdCapacitacionAndFechaBajaCEIsNull(c.getIdCapacitacion())
                    .stream().anyMatch(ce -> ce.getEmpresa().getIdEmpresa().equals(userEmpresaId));

            if (!isAssigned && c.getCodCapacitacion() != null) {
                isAssigned = capacitacionEmpresaRepository.findByEmpresaIdEmpresaAndFechaBajaCEIsNull(userEmpresaId)
                        .stream().anyMatch(ce -> c.getCodCapacitacion().equalsIgnoreCase(ce.getCapacitacion().getCodCapacitacion()));
            }

            if (!isAssigned) {
                throw new org.springframework.security.access.AccessDeniedException("No tiene permisos para acceder a esta simulación.");
            }
        }

        Long targetId = c.getIdCapacitacion();

        List<EntornoVR> entornos = entornoVRRepository.findByCapacitacionIdCapacitacionAndFechaBajaIsNull(targetId);
        String sceneId = !entornos.isEmpty() ? entornos.get(0).getEscenaUnity() : "";
        String assetUrl = !entornos.isEmpty() ? entornos.get(0).getUrlBundle() : "";

        List<CapacitacionObjetivos> capObjs = capacitacionObjetivosRepository.findByCapacitacionIdCapacitacionAndFechaBajaCapacitacionOIsNull(targetId);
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

        List<CapacitacionEmpresa> capEmps = capacitacionEmpresaRepository.findByCapacitacionIdCapacitacionAndFechaBajaCEIsNull(targetId);
        List<Long> companyIds = capEmps.stream()
                .map(ce -> ce.getEmpresa().getIdEmpresa())
                .collect(Collectors.toList());

        String versionDisplay = c.getVersionTexto() != null ? c.getVersionTexto() : ((c.getVersionActualCapacitacion() != null ? c.getVersionActualCapacitacion() : 1) + ".0");

        return SimulacionDetalleDTO.builder()
                .id(c.getIdCapacitacion())
                .name(c.getNombreCapacitacion())
                .description(c.getDescripcionCapacitacion())
                .category("General")
                .difficulty(c.getDificultadCapacitacion())
                .duration(c.getTiempoLimiteCapacitacion())
                .version(versionDisplay)
                .sceneId(sceneId)
                .assetUrl(assetUrl)
                .repoVrUrl(c.getRepoVrUrl() != null ? c.getRepoVrUrl() : "https://github.com/AguExposito/SafeMiningVR")
                .implemented(c.getEsJugableVr() != null ? c.getEsJugableVr() : true)
                .status(c.getFechaBajaCapacitacion() == null)
                .metrics(metricas)
                .selectedCompanyIds(companyIds)
                .build();
    }
}
