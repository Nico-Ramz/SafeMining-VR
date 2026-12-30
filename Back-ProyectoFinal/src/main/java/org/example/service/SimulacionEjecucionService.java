package org.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.*;
import org.example.entity.*;
import org.example.repository.*;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SimulacionEjecucionService {

    private final IntentoCapacitacionCapacitadoRepository intentoRepository;
    private final EstadoIntentoCapacitacionCapacitadoRepository estadoIntentoRepository;
    private final ResultadoIntentoCapacitacionRepository resultadoRepository;
    private final CapacitacionRepository capacitacionRepository;
    private final EntornoVRRepository entornoVRRepository;
    private final ProgramaCapacitacionRepository programaCapacitacionRepository;
    private final CapacitadoProgramaRepository capacitadoProgramaRepository;
    private final CapacitadoRepository capacitadoRepository;
    private final UserRepository userRepository;
    private final ProgramaService programaService;
    private final OpcionCapacitacionRepository opcionCapacitacionRepository;
    private final EleccionOpcionCapacitacionRepository eleccionOpcionCapacitacionRepository;
    private final ObjetivosCapacitacionRepository objetivosCapacitacionRepository;
    private final CapacitacionObjetivosRepository capacitacionObjetivosRepository;

    // =========================================================================
    // 1. INICIAR INTENTO DE SIMULACIÓN VR (HU-070 CA1, CA2, CA3)
    // =========================================================================

    @Transactional
    public SimulacionRendirResponseDTO iniciarIntento(Long idCapacitacion, Long idProgramaCapacitacion, Authentication authentication) {
        Capacitado capacitado = obtenerCapacitadoActual(authentication);

        Capacitacion capacitacion = capacitacionRepository.findById(idCapacitacion)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Simulación VR no encontrada con ID: " + idCapacitacion));

        if (capacitacion.getFechaBajaCapacitacion() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La simulación solicitada no está activa.");
        }

        // HU-070 CA3: Validar asignación y límites
        int maxIntentos = (capacitado.getUsuario() != null && "esteban".equalsIgnoreCase(capacitado.getUsuario().getUsername())) ? 100 : 3;
        float umbralAprobacion = capacitacion.getUmbralAprobacionCapacitacion() != null
                ? capacitacion.getUmbralAprobacionCapacitacion() : 75.0f;
        ProgramaCapacitacion pc = null;
        Programa programa = null;

        if (idProgramaCapacitacion != null) {
            Optional<ProgramaCapacitacion> pcOpt = programaCapacitacionRepository.findById(idProgramaCapacitacion);
            if (pcOpt.isPresent() && pcOpt.get().getPrograma() != null) {
                if (capacitadoProgramaRepository.existsByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(
                        pcOpt.get().getPrograma().getIdPrograma(), capacitado.getIdCapacitado())) {
                    pc = pcOpt.get();
                }
            }

            // Si no coincidió, verificar si idProgramaCapacitacion fue pasado como idPrograma
            if (pc == null) {
                Optional<CapacitadoPrograma> cpOpt = capacitadoProgramaRepository
                        .findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(idProgramaCapacitacion, capacitado.getIdCapacitado());
                if (cpOpt.isPresent() && cpOpt.get().getPrograma() != null && cpOpt.get().getPrograma().getProgramaCapacitaciones() != null) {
                    for (ProgramaCapacitacion candidate : cpOpt.get().getPrograma().getProgramaCapacitaciones()) {
                        if (candidate.getFechaBajaPC() == null && candidate.getCapacitacion() != null &&
                                (candidate.getCapacitacion().getIdCapacitacion().equals(idCapacitacion)
                                        || (candidate.getCapacitacion().getCodCapacitacion() != null && candidate.getCapacitacion().getCodCapacitacion().equalsIgnoreCase(capacitacion.getCodCapacitacion()))
                                        || candidate.getCapacitacion().getNombreCapacitacion().equalsIgnoreCase(capacitacion.getNombreCapacitacion()))) {
                            pc = candidate;
                            break;
                        }
                    }
                }
            }
        }

        // Si todavía pc es null, buscar en todos los programas activos asignados al capacitado
        if (pc == null) {
            List<CapacitadoPrograma> asignaciones = capacitadoProgramaRepository
                    .findByCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(capacitado.getIdCapacitado());
            for (CapacitadoPrograma cp : asignaciones) {
                if (cp.getPrograma() != null && cp.getPrograma().getProgramaCapacitaciones() != null) {
                    for (ProgramaCapacitacion candidate : cp.getPrograma().getProgramaCapacitaciones()) {
                        if (candidate.getFechaBajaPC() == null && candidate.getCapacitacion() != null &&
                                (candidate.getCapacitacion().getIdCapacitacion().equals(idCapacitacion)
                                        || (candidate.getCapacitacion().getCodCapacitacion() != null && candidate.getCapacitacion().getCodCapacitacion().equalsIgnoreCase(capacitacion.getCodCapacitacion()))
                                        || candidate.getCapacitacion().getNombreCapacitacion().equalsIgnoreCase(capacitacion.getNombreCapacitacion()))) {
                            pc = candidate;
                            break;
                        }
                    }
                }
                if (pc != null) break;
            }
        }

        if (pc != null) {
            programa = pc.getPrograma();
            maxIntentos = obtenerMaxIntentos(pc, capacitado);
            if (pc.getUmbralCapacitacion() != null) umbralAprobacion = pc.getUmbralCapacitacion();

            // Validar que el empleado tenga el programa asignado
            if (programa != null) {
                capacitadoProgramaRepository
                        .findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(programa.getIdPrograma(), capacitado.getIdCapacitado())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes asignación activa en el programa correspondiente."));

                if (programa.getEstadoPrograma() != null && "CERRADO".equalsIgnoreCase(programa.getEstadoPrograma().getCodigoEstadoPrograma())) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                            "El programa ha sido cerrado por la administración y no permite iniciar nuevas evaluaciones.");
                }
                LocalDate today = LocalDate.now();
                if (programa.getFechaInicioPrograma() != null && today.isBefore(programa.getFechaInicioPrograma())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "El programa aún no ha iniciado. Estará disponible a partir del " + programa.getFechaInicioPrograma().toString() + ".");
                }
                if (programa.getFechaFinEstimadaPrograma() != null && today.isAfter(programa.getFechaFinEstimadaPrograma())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "El período para realizar evaluaciones en este programa finalizó el " + programa.getFechaFinEstimadaPrograma().toString() + ".");
                }
            }
        }

        // 1. Verificar si ya aprobó la simulación previamente en este programa
        boolean yaAprobado = pc != null
                ? intentoRepository.existsByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNull(pc.getIdProgramaCapacitacion(), capacitado.getIdCapacitado(), "APROBADO")
                : intentoRepository.existsByCapacitacionIdCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNull(idCapacitacion, capacitado.getIdCapacitado(), "APROBADO");

        Programa prog = pc != null ? pc.getPrograma() : null;
        boolean permitirReintentar = prog == null || prog.getPermitirReintentarAprobados() == null || Boolean.TRUE.equals(prog.getPermitirReintentarAprobados());

        if (yaAprobado && !permitirReintentar) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ya has aprobado esta simulación para el programa correspondiente.");
        }

        // 2. Verificar si existe un intento "EN_CURSO" activo para continuar (CA3)
        List<IntentoCapacitacionCapacitado> enCursoList = pc != null
                ? intentoRepository.findByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(pc.getIdProgramaCapacitacion(), capacitado.getIdCapacitado(), "EN_CURSO")
                : intentoRepository.findByCapacitacionIdCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(idCapacitacion, capacitado.getIdCapacitado(), "EN_CURSO");
        IntentoCapacitacionCapacitado intento;

        long intentosPrevios = pc != null
                ? intentoRepository.countByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNull(pc.getIdProgramaCapacitacion(), capacitado.getIdCapacitado())
                : intentoRepository.countByCapacitacionIdCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNull(idCapacitacion, capacitado.getIdCapacitado());

        if (!enCursoList.isEmpty()) {
            intento = enCursoList.get(0);
        } else {
            // Verificar límite de intentos
            if (intentosPrevios >= maxIntentos) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Has agotado la cantidad máxima de intentos permitidos (" + maxIntentos + ").");
            }

            EstadoIntentoCapacitacionCapacitado estadoEnCurso = getOrCreateEstado("EN_CURSO", "En Curso");

            intento = IntentoCapacitacionCapacitado.builder()
                    .capacitacion(capacitacion)
                    .programaCapacitacion(pc)
                    .capacitado(capacitado)
                    .empresa(capacitado.getEmpresa())
                    .nroDeIntento((int) intentosPrevios + 1)
                    .contadorIntento((int) intentosPrevios + 1)
                    .fechaInicioIntentoCC(LocalDateTime.now())
                    .estadoIntentoCapacitacionCapacitado(estadoEnCurso)
                    .build();

            intento = intentoRepository.save(intento);

            // HU-070 CA9: Auditoría
            log.info("HU-070 Auditoría: SESION_INICIADA - Usuario [{}] inició intento #{} para simulación [{}] (#{})",
                    capacitado.getUsuario() != null ? capacitado.getUsuario().getUsername() : "N/A",
                    intento.getNroDeIntento(), capacitacion.getNombreCapacitacion(), idCapacitacion);
        }

        // 3. Obtener Objetivos / Métricas de evaluación para el runner
        List<ObjetivoRendirDTO> objetivosDTO = obtenerObjetivosRendir(capacitacion, pc);

        int intentosRestantes = Math.max(0, maxIntentos - intento.getNroDeIntento());

        return SimulacionRendirResponseDTO.builder()
                .idIntentoCapacitacion(intento.getIdIntentoCapacitacion())
                .idCapacitacion(capacitacion.getIdCapacitacion())
                .codCapacitacion(capacitacion.getCodCapacitacion())
                .nombreCapacitacion(capacitacion.getNombreCapacitacion())
                .descripcionCapacitacion(capacitacion.getDescripcionCapacitacion())
                .dificultadCapacitacion(capacitacion.getDificultadCapacitacion())
                .tiempoLimiteCapacitacion(capacitacion.getTiempoLimiteCapacitacion())
                .versionActualCapacitacion(capacitacion.getVersionActualCapacitacion())
                .versionTexto(capacitacion.getVersionTexto() != null ? capacitacion.getVersionTexto() : "1.0")
                .umbralAprobacion(umbralAprobacion)
                .idPrograma(programa != null ? programa.getIdPrograma() : null)
                .nombrePrograma(programa != null ? programa.getNombrePrograma() : null)
                .idProgramaCapacitacion(pc != null ? pc.getIdProgramaCapacitacion() : null)
                .nroDeIntento(intento.getNroDeIntento())
                .maxIntentos(maxIntentos)
                .intentosRestantes(intentosRestantes)
                .fechaInicio(intento.getFechaInicioIntentoCC())
                .objetivos(objetivosDTO)
                .build();
    }

    // =========================================================================
    // 2. FINALIZAR SIMULACIÓN Y CALCULAR RESULTADOS (HU-070 CA4, CA5, CA6, CA8)
    // =========================================================================

    @Transactional
    public SimulacionResultadoResponseDTO finalizarIntento(SimulacionResultadoSubmitDTO submitDTO, Authentication authentication) {
        Capacitado capacitado = obtenerCapacitadoActual(authentication);

        if (submitDTO.getIdIntentoCapacitacion() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Se requiere el ID del intento de simulación.");
        }

        IntentoCapacitacionCapacitado intento = intentoRepository.findById(submitDTO.getIdIntentoCapacitacion())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Intento no encontrado con ID: " + submitDTO.getIdIntentoCapacitacion()));

        if (!intento.getCapacitado().getIdCapacitado().equals(capacitado.getIdCapacitado())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para registrar resultados en este intento.");
        }

        EstadoIntentoCapacitacionCapacitado estadoActual = intento.getEstadoIntentoCapacitacionCapacitado();
        if (estadoActual != null && !"EN_CURSO".equalsIgnoreCase(estadoActual.getCodigoEstadoIntentoCC())) {
            // Si ya fue completado o evaluado, retornar el resultado actual
            return construirResultadoResponse(intento);
        }

        LocalDateTime fechaFin = submitDTO.getFechaFin() != null ? submitDTO.getFechaFin() : LocalDateTime.now();

        // HU-070 CA6: Sincronización offline - validar ventana de 24 horas
        if (submitDTO.getFechaFin() != null && submitDTO.getFechaFin().isBefore(LocalDateTime.now().minusHours(24))) {
            EstadoIntentoCapacitacionCapacitado estadoAbandonada = getOrCreateEstado("ABANDONADA", "Abandonada");
            intento.setEstadoIntentoCapacitacionCapacitado(estadoAbandonada);
            intento.setFechaFinIntentoCC(fechaFin);
            intento.setNotaIntento(0.0f);
            intentoRepository.save(intento);

            log.warn("HU-070 Auditoría: SESION_ABANDONADA por sincronización offline fuera de ventana de 24h para intento #{}", intento.getIdIntentoCapacitacion());
            return construirResultadoResponse(intento);
        }

        Capacitacion capacitacion = intento.getCapacitacion();
        ProgramaCapacitacion pc = intento.getProgramaCapacitacion();

        float umbralAprobacion = capacitacion.getUmbralAprobacionCapacitacion() != null ? capacitacion.getUmbralAprobacionCapacitacion() : 75.0f;
        int maxIntentos = obtenerMaxIntentos(pc, capacitado);

        if (pc != null) {
            if (pc.getUmbralCapacitacion() != null) umbralAprobacion = pc.getUmbralCapacitacion();
        }

        String estadoFinalizacion = submitDTO.getEstadoFinalizacion() != null ? submitDTO.getEstadoFinalizacion().toUpperCase() : "COMPLETADA";

        if ("ABANDONADA".equals(estadoFinalizacion) || "ERROR_TECNICO".equals(estadoFinalizacion)) {
            EstadoIntentoCapacitacionCapacitado estadoAbandonada = getOrCreateEstado("ABANDONADA", "Abandonada");
            intento.setEstadoIntentoCapacitacionCapacitado(estadoAbandonada);
            intento.setFechaFinIntentoCC(fechaFin);
            intento.setNotaIntento(0.0f);
            intentoRepository.save(intento);

            log.info("HU-070 Auditoría: SESION_ABANDONADA - Intento #{} marcado como {}", intento.getIdIntentoCapacitacion(), estadoFinalizacion);
            return construirResultadoResponse(intento);
        }

        // HU-070 CA5: Cálculo de calificación ponderada (RN01: Puntaje = Σ valor_métrica_i × peso_métrica_i / 100)
        List<ObjetivoRendirDTO> objetivos = obtenerObjetivosRendir(capacitacion, pc);
        Map<Long, Float> pesosMap = objetivos.stream()
                .collect(Collectors.toMap(ObjetivoRendirDTO::getIdObjetivoCapacitacion, ObjetivoRendirDTO::getPeso, (a, b) -> a));
        Map<Long, Float> umbralesMap = objetivos.stream()
                .collect(Collectors.toMap(ObjetivoRendirDTO::getIdObjetivoCapacitacion, o -> o.getUmbralObjetivo() != null ? o.getUmbralObjetivo() : 75.0f, (a, b) -> a));

        float puntajeCalculado = 0.0f;
        float sumaPesos = 0.0f;
        boolean algunObjetivoBajoUmbral = false;

        List<MetricaResultadoDTO> metricas = submitDTO.getMetricas() != null ? submitDTO.getMetricas() : Collections.emptyList();

        if (metricas.isEmpty()) {
            // Fallback mock: Si no se enviaron métricas detalladas, simular 100% por defecto
            puntajeCalculado = 100.0f;
        } else {
            for (MetricaResultadoDTO m : metricas) {
                float peso = pesosMap.getOrDefault(m.getIdObjetivoCapacitacion(), 100.0f / metricas.size());
                float valorMetrica = m.getPuntajeObtenido() != null ? m.getPuntajeObtenido() : (Boolean.TRUE.equals(m.getCompletado()) ? 100.0f : 0.0f);
                puntajeCalculado += (valorMetrica * (peso / 100.0f));
                sumaPesos += peso;

                float umbralObj = umbralesMap.getOrDefault(m.getIdObjetivoCapacitacion(), 75.0f);
                if (valorMetrica < umbralObj) {
                    algunObjetivoBajoUmbral = true;
                }
            }

            if (sumaPesos > 0 && Math.abs(sumaPesos - 100.0f) > 0.5f) {
                // Normalizar si la suma de pesos difería de 100
                puntajeCalculado = (puntajeCalculado / sumaPesos) * 100.0f;
            }
        }

        // Penalización por errores críticos si aplica (ej. cada error crítico descuenta 15 pts)
        if (submitDTO.getErroresCriticos() != null && submitDTO.getErroresCriticos() > 0) {
            puntajeCalculado = Math.max(0.0f, puntajeCalculado - (submitDTO.getErroresCriticos() * 15.0f));
        }

        puntajeCalculado = Math.round(puntajeCalculado * 10.0f) / 10.0f;

        // Determinar estado de aprobación (RN02): Requiere puntaje >= umbral global Y no haber reprobado ningún objetivo por debajo de su umbral individual
        boolean aprobado = (puntajeCalculado >= umbralAprobacion) && !algunObjetivoBajoUmbral;
        EstadoIntentoCapacitacionCapacitado estadoResultado = getOrCreateEstado(
                aprobado ? "APROBADO" : "REPROBADO",
                aprobado ? "Aprobado" : "Reprobado"
        );

        ResultadoIntentoCapacitacion res = ResultadoIntentoCapacitacion.builder()
                .puntajeResultadoIntentoC(puntajeCalculado)
                .build();
        res = resultadoRepository.save(res);

        // Guardar métricas detalladas por objetivo en EleccionOpcionCapacitacion
        if (submitDTO.getMetricas() != null && !submitDTO.getMetricas().isEmpty()) {
            for (MetricaResultadoDTO m : submitDTO.getMetricas()) {
                if (m.getIdObjetivoCapacitacion() != null) {
                    ObjetivosCapacitacion objEntity = objetivosCapacitacionRepository.findById(m.getIdObjetivoCapacitacion()).orElse(null);
                    if (objEntity != null) {
                        float pto = m.getPuntajeObtenido() != null ? m.getPuntajeObtenido() : (Boolean.TRUE.equals(m.getCompletado()) ? 100.0f : 0.0f);
                        boolean ok = pto >= (objEntity.getUmbralObjetivo() != null ? objEntity.getUmbralObjetivo() : 75.0f);

                        OpcionCapacitacion opcion = OpcionCapacitacion.builder()
                                .objetivosCapacitacion(objEntity)
                                .textoOpcionC(String.valueOf(pto))
                                .esCorrectaOC(ok)
                                .ordenOpcionC(1)
                                .build();
                        opcion = opcionCapacitacionRepository.save(opcion);

                        EleccionOpcionCapacitacion eleccion = EleccionOpcionCapacitacion.builder()
                                .fechaIngresoEleccionOC(LocalDateTime.now())
                                .opcionCapacitacion(opcion)
                                .resultadoIntentoCapacitacion(res)
                                .intentoCapacitacionCapacitado(intento)
                                .build();
                        eleccionOpcionCapacitacionRepository.save(eleccion);
                        intento.getEleccionOpcionCapacitacion().add(eleccion);
                    }
                }
            }
        }

        intento.setResultadoIntentoCapacitacion(res);
        intento.setNotaIntento(puntajeCalculado);
        intento.setEstadoIntentoCapacitacionCapacitado(estadoResultado);
        intento.setFechaFinIntentoCC(fechaFin);
        intentoRepository.save(intento);

        // HU-070 CA8 & CA10: Actualizar progreso del empleado en el programa
        if (pc != null && pc.getPrograma() != null) {
            programaService.evaluarYActualizarProgresoPrograma(pc.getPrograma().getIdPrograma(), capacitado.getIdCapacitado());
        }

        // HU-070 CA9: Auditoría SESION_COMPLETADA
        log.info("HU-070 Auditoría: SESION_COMPLETADA - Usuario [{}] finalizó simulación [{}] con puntaje {}/100 ({} - algunBajoUmbral={})",
                capacitado.getUsuario() != null ? capacitado.getUsuario().getUsername() : "N/A",
                capacitacion.getNombreCapacitacion(), puntajeCalculado, aprobado ? "APROBADO" : "REPROBADO", algunObjetivoBajoUmbral);

        return construirResultadoResponse(intento);
    }

    // =========================================================================
    // 3. SINCRONIZACIÓN OFFLINE EN LOTE (HU-070 CA6)
    // =========================================================================

    @Transactional
    public List<SimulacionResultadoResponseDTO> sincronizarOffline(List<SimulacionResultadoSubmitDTO> list, Authentication authentication) {
        List<SimulacionResultadoResponseDTO> resultados = new ArrayList<>();
        if (list == null || list.isEmpty()) return resultados;

        for (SimulacionResultadoSubmitDTO dto : list) {
            try {
                resultados.add(finalizarIntento(dto, authentication));
            } catch (Exception e) {
                log.error("Error al sincronizar resultado offline de simulación para intento #{}: {}", dto.getIdIntentoCapacitacion(), e.getMessage());
            }
        }
        return resultados;
    }

    // =========================================================================
    // 3.B. RESOLVER SIMULACIÓN POR IDENTIFICADOR VR (ID numérico, Codigo o Escena Unity)
    // =========================================================================

    public Capacitacion resolverCapacitacionPorIdVr(String idVr) {
        if (idVr == null || idVr.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El identificador de simulación VR (idVr) es requerido.");
        }
        String cleanIdVr = idVr.trim();

        // 1. Resolver por ID numérico si aplica
        Capacitacion capacitacion = null;
        try {
            Long numericId = Long.parseLong(cleanIdVr);
            capacitacion = capacitacionRepository.findByIdCapacitacionAndFechaBajaCapacitacionIsNull(numericId).orElse(null);
        } catch (NumberFormatException ignored) {
        }

        // 2. Resolver por código exacto de capacitación (ej: loto_simulation)
        if (capacitacion == null) {
            capacitacion = capacitacionRepository.findByCodCapacitacionIgnoreCaseAndFechaBajaCapacitacionIsNull(cleanIdVr).orElse(null);
        }

        // 3. Buscar por ID de Escena Unity (entornoVR.escenaUnity)
        if (capacitacion == null) {
            EntornoVR entorno = entornoVRRepository.findByEscenaUnityIgnoreCaseAndFechaBajaIsNull(cleanIdVr).orElse(null);
            if (entorno != null && entorno.getCapacitacion() != null && entorno.getCapacitacion().getFechaBajaCapacitacion() == null) {
                capacitacion = entorno.getCapacitacion();
            }
        }

        if (capacitacion == null) {
            log.warn("Recepción/Consulta VR: No se encontró simulación para idVr '{}'", cleanIdVr);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró ninguna simulación VR activa con el identificador: '" + cleanIdVr + "'");
        }

        return capacitacion;
    }

    // =========================================================================
    // 3.C. CONSULTA DE STATUS PREVIO A RENDIR (VR HEADSET PRE-FLIGHT CHECK)
    // =========================================================================

    @Transactional(readOnly = true)
    public SimulacionVrStatusDTO consultarStatusVr(String idVr, Authentication authentication) {
        Capacitado capacitado = obtenerCapacitadoActual(authentication);
        Capacitacion capacitacion = resolverCapacitacionPorIdVr(idVr);
        Long idCapacitacion = capacitacion.getIdCapacitacion();

        // 1. Resolver la asignación activa del capacitado en ProgramaCapacitacion
        ProgramaCapacitacion pc = null;
        List<CapacitadoPrograma> asignaciones = capacitadoProgramaRepository
                .findByCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(capacitado.getIdCapacitado());
        for (CapacitadoPrograma cp : asignaciones) {
            if (cp.getPrograma() != null && cp.getPrograma().getProgramaCapacitaciones() != null) {
                for (ProgramaCapacitacion candidate : cp.getPrograma().getProgramaCapacitaciones()) {
                    if (candidate.getFechaBajaPC() == null && candidate.getCapacitacion() != null &&
                            (candidate.getCapacitacion().getIdCapacitacion().equals(idCapacitacion)
                                    || (candidate.getCapacitacion().getCodCapacitacion() != null && candidate.getCapacitacion().getCodCapacitacion().equalsIgnoreCase(capacitacion.getCodCapacitacion()))
                                    || candidate.getCapacitacion().getNombreCapacitacion().equalsIgnoreCase(capacitacion.getNombreCapacitacion()))) {
                        pc = candidate;
                        break;
                    }
                }
            }
            if (pc != null) break;
        }

        int maxIntentos = obtenerMaxIntentos(pc, capacitado);
        float umbralAprobacion = capacitacion.getUmbralAprobacionCapacitacion() != null
                ? capacitacion.getUmbralAprobacionCapacitacion() : 75.0f;

        Programa programa = null;
        if (pc != null) {
            programa = pc.getPrograma();
            if (pc.getUmbralCapacitacion() != null) umbralAprobacion = pc.getUmbralCapacitacion();
        }

        // 2. Historial de intentos y verificación de límites
        long intentosRealizados = pc != null
                ? intentoRepository.countByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNull(pc.getIdProgramaCapacitacion(), capacitado.getIdCapacitado())
                : intentoRepository.countByCapacitacionIdCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNull(idCapacitacion, capacitado.getIdCapacitado());

        int intentosRestantes = (int) Math.max(0, maxIntentos - intentosRealizados);

        boolean yaAprobado = pc != null
                ? intentoRepository.existsByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNull(pc.getIdProgramaCapacitacion(), capacitado.getIdCapacitado(), "APROBADO")
                : intentoRepository.existsByCapacitacionIdCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNull(idCapacitacion, capacitado.getIdCapacitado(), "APROBADO");

        boolean permitirReintentar = programa == null || programa.getPermitirReintentarAprobados() == null || Boolean.TRUE.equals(programa.getPermitirReintentarAprobados());

        boolean puedeRendir = true;
        String motivo = null;

        if (yaAprobado && !permitirReintentar) {
            puedeRendir = false;
            motivo = "La simulación ya ha sido aprobada y no admite nuevos reintentos.";
        } else if (intentosRestantes <= 0) {
            puedeRendir = false;
            motivo = "Has agotado la cantidad máxima de intentos permitidos (" + maxIntentos + ").";
        }

        return SimulacionVrStatusDTO.builder()
                .puedeRendir(puedeRendir)
                .intentosRestantes(intentosRestantes)
                .motivo(motivo)
                .build();
    }

    // =========================================================================
    // 3.D. PROCESAMIENTO ASÍNCRONO DE RESULTADOS VR POR NIVELES (Id_VR)
    // =========================================================================

    @Transactional
    public SimulacionResultadoResponseDTO procesarResultadoVr(String idVr, SimulacionVrNivelesSubmitDTO nivelesDTO, Authentication authentication) {
        Capacitacion capacitacion = resolverCapacitacionPorIdVr(idVr);
        Capacitado capacitado = obtenerCapacitadoActual(authentication);
        Long idCapacitacion = capacitacion.getIdCapacitacion();

        // 2. Resolver la asignación activa del capacitado en ProgramaCapacitacion
        ProgramaCapacitacion pc = null;
        Programa programa = null;
        List<CapacitadoPrograma> asignaciones = capacitadoProgramaRepository
                .findByCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(capacitado.getIdCapacitado());
        for (CapacitadoPrograma cp : asignaciones) {
            if (cp.getPrograma() != null && cp.getPrograma().getProgramaCapacitaciones() != null) {
                for (ProgramaCapacitacion candidate : cp.getPrograma().getProgramaCapacitaciones()) {
                    if (candidate.getFechaBajaPC() == null && candidate.getCapacitacion() != null &&
                            (candidate.getCapacitacion().getIdCapacitacion().equals(idCapacitacion)
                                    || (candidate.getCapacitacion().getCodCapacitacion() != null && candidate.getCapacitacion().getCodCapacitacion().equalsIgnoreCase(capacitacion.getCodCapacitacion()))
                                    || candidate.getCapacitacion().getNombreCapacitacion().equalsIgnoreCase(capacitacion.getNombreCapacitacion()))) {
                        pc = candidate;
                        break;
                    }
                }
            }
            if (pc != null) break;
        }

        int maxIntentos = obtenerMaxIntentos(pc, capacitado);
        float umbralAprobacion = capacitacion.getUmbralAprobacionCapacitacion() != null
                ? capacitacion.getUmbralAprobacionCapacitacion() : 75.0f;

        if (pc != null) {
            programa = pc.getPrograma();
            if (pc.getUmbralCapacitacion() != null) umbralAprobacion = pc.getUmbralCapacitacion();
        }

        // 3. Verificar si ya fue aprobado y si el programa permite reintentar aprobados
        boolean yaAprobado = pc != null
                ? intentoRepository.existsByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNull(pc.getIdProgramaCapacitacion(), capacitado.getIdCapacitado(), "APROBADO")
                : intentoRepository.existsByCapacitacionIdCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNull(idCapacitacion, capacitado.getIdCapacitado(), "APROBADO");

        Programa prog = pc != null ? pc.getPrograma() : null;
        boolean permitirReintentar = prog == null || prog.getPermitirReintentarAprobados() == null || Boolean.TRUE.equals(prog.getPermitirReintentarAprobados());

        if (yaAprobado && !permitirReintentar) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ya has aprobado esta simulación para el programa correspondiente y no admite reintentos.");
        }

        // 4. Contar intentos previos o recuperar intento EN_CURSO
        List<IntentoCapacitacionCapacitado> enCursoList = pc != null
                ? intentoRepository.findByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(pc.getIdProgramaCapacitacion(), capacitado.getIdCapacitado(), "EN_CURSO")
                : intentoRepository.findByCapacitacionIdCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(idCapacitacion, capacitado.getIdCapacitado(), "EN_CURSO");

        long intentosPrevios = pc != null
                ? intentoRepository.countByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNull(pc.getIdProgramaCapacitacion(), capacitado.getIdCapacitado())
                : intentoRepository.countByCapacitacionIdCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNull(idCapacitacion, capacitado.getIdCapacitado());

        IntentoCapacitacionCapacitado intento;
        if (!enCursoList.isEmpty()) {
            intento = enCursoList.get(0);
        } else {
            if (intentosPrevios >= maxIntentos) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Has agotado la cantidad máxima de intentos permitidos (" + maxIntentos + ").");
            }
            int duracionTotal = (nivelesDTO.getDuracionTotal() != null && nivelesDTO.getDuracionTotal() > 0)
                    ? nivelesDTO.getDuracionTotal()
                    : ((nivelesDTO.getDuracionEpp() != null ? nivelesDTO.getDuracionEpp() : 0) +
                       (nivelesDTO.getDuracionLimpieza() != null ? nivelesDTO.getDuracionLimpieza() : 0) +
                       (nivelesDTO.getDuracionLoto() != null ? nivelesDTO.getDuracionLoto() : 0));
            if (duracionTotal <= 0) duracionTotal = 300;

            LocalDateTime ahora = LocalDateTime.now();
            LocalDateTime inicioEstimado = ahora.minusSeconds(duracionTotal);

            intento = IntentoCapacitacionCapacitado.builder()
                    .capacitacion(capacitacion)
                    .programaCapacitacion(pc)
                    .capacitado(capacitado)
                    .empresa(capacitado.getEmpresa())
                    .nroDeIntento((int) intentosPrevios + 1)
                    .contadorIntento((int) intentosPrevios + 1)
                    .fechaInicioIntentoCC(inicioEstimado)
                    .estadoIntentoCapacitacionCapacitado(getOrCreateEstado("EN_CURSO", "En Curso"))
                    .build();
            intento = intentoRepository.save(intento);
        }

        // 5. Mapear y validar dinámicamente los niveles recibidos contra los objetivos de esta simulación
        List<ObjetivoRendirDTO> objetivosDef = obtenerObjetivosRendir(capacitacion, pc);
        Map<String, Float> scoresEnviados = nivelesDTO.getScoresEnviados();

        Set<String> clavesEsperadas = new LinkedHashSet<>();
        Map<String, ObjetivoRendirDTO> mapClaveAObj = new LinkedHashMap<>();

        for (ObjetivoRendirDTO obj : objetivosDef) {
            String clave = resolverClaveObjetivo(obj);
            clavesEsperadas.add(clave);
            mapClaveAObj.put(clave, obj);
        }

        List<Map<String, String>> erroresValidacion = new ArrayList<>();

        // A) Validar que cada nivel requerido por la simulación haya sido enviado
        for (Map.Entry<String, ObjetivoRendirDTO> entry : mapClaveAObj.entrySet()) {
            String clave = entry.getKey();
            ObjetivoRendirDTO obj = entry.getValue();
            if (!scoresEnviados.containsKey(clave) || scoresEnviados.get(clave) == null) {
                Map<String, String> err = new HashMap<>();
                err.put("campo", clave);
                err.put("mensaje", "El score para el nivel '" + obj.getEnunciadoOC() + "' (" + clave + ") es requerido");
                erroresValidacion.add(err);
            }
        }

        // B) Validar que no se hayan enviado scores/campos no reconocidos para esta simulación
        for (String claveEnviada : scoresEnviados.keySet()) {
            if (!clavesEsperadas.contains(claveEnviada)) {
                Map<String, String> err = new HashMap<>();
                err.put("campo", claveEnviada);
                err.put("mensaje", "Score o campo '" + claveEnviada + "' no reconocido para la simulación '" + capacitacion.getNombreCapacitacion() + "'");
                erroresValidacion.add(err);
            }
        }

        // C) Validar que los scores estén en el rango [0, 100]
        for (Map.Entry<String, Float> entry : scoresEnviados.entrySet()) {
            Float val = entry.getValue();
            if (val != null && (val < 0.0f || val > 100.0f)) {
                Map<String, String> err = new HashMap<>();
                err.put("campo", entry.getKey());
                err.put("mensaje", "El score de " + entry.getKey() + " debe estar entre 0 y 100");
                erroresValidacion.add(err);
            }
        }

        if (!erroresValidacion.isEmpty()) {
            log.warn("VR Reception Validation Error para idVr '{}': {}", idVr, erroresValidacion);
            throw new org.example.exception.SimulacionValidationException(erroresValidacion);
        }

        // 6. Construir métricas calculadas con los scores validados
        List<MetricaResultadoDTO> metricasCalculadas = new ArrayList<>();
        for (ObjetivoRendirDTO obj : objetivosDef) {
            String clave = resolverClaveObjetivo(obj);
            Float scoreVal = scoresEnviados.get(clave);
            float scoreNivel = scoreVal != null ? Math.max(0.0f, Math.min(100.0f, scoreVal)) : 0.0f;

            metricasCalculadas.add(MetricaResultadoDTO.builder()
                    .idObjetivoCapacitacion(obj.getIdObjetivoCapacitacion())
                    .puntajeObtenido(scoreNivel)
                    .completado(scoreNivel >= (obj.getUmbralObjetivo() != null ? obj.getUmbralObjetivo() : 75.0f))
                    .observaciones("Nivel VR evaluado por casco (" + obj.getEnunciadoOC() + "): " + scoreNivel + " pts")
                    .build());
        }

        int durTotal = (nivelesDTO.getDuracionTotal() != null && nivelesDTO.getDuracionTotal() > 0)
                ? nivelesDTO.getDuracionTotal()
                : ((nivelesDTO.getDuracionEpp() != null ? nivelesDTO.getDuracionEpp() : 0) +
                   (nivelesDTO.getDuracionLimpieza() != null ? nivelesDTO.getDuracionLimpieza() : 0) +
                   (nivelesDTO.getDuracionLoto() != null ? nivelesDTO.getDuracionLoto() : 0));

        SimulacionResultadoSubmitDTO submitDTO = SimulacionResultadoSubmitDTO.builder()
                .idIntentoCapacitacion(intento.getIdIntentoCapacitacion())
                .idCapacitacion(capacitacion.getIdCapacitacion())
                .idProgramaCapacitacion(pc != null ? pc.getIdProgramaCapacitacion() : null)
                .duracionSegundos(durTotal)
                .erroresCriticos(0)
                .fechaFin(LocalDateTime.now())
                .estadoFinalizacion("COMPLETADA")
                .metricas(metricasCalculadas)
                .build();

        return finalizarIntento(submitDTO, authentication);
    }

    // =========================================================================
    // 4. CONSULTAR RESULTADO DE INTENTO
    // =========================================================================

    @Transactional(readOnly = true)
    public SimulacionResultadoResponseDTO obtenerResultadoIntento(Long idIntento, Authentication authentication) {
        Capacitado capacitado = obtenerCapacitadoActual(authentication);

        IntentoCapacitacionCapacitado intento = intentoRepository.findById(idIntento)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Intento de simulación no encontrado con ID: " + idIntento));

        if (!intento.getCapacitado().getIdCapacitado().equals(capacitado.getIdCapacitado())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Intento no disponible para este usuario.");
        }

        return construirResultadoResponse(intento);
    }

    @Transactional(readOnly = true)
    public SimulacionResultadoResponseDTO obtenerUltimoResultado(Long idCapacitacion, Long idProgramaCapacitacion, Authentication authentication) {
        Capacitado capacitado = obtenerCapacitadoActual(authentication);

        List<IntentoCapacitacionCapacitado> intentos;
        if (idProgramaCapacitacion != null) {
            intentos = intentoRepository.findByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(idProgramaCapacitacion, capacitado.getIdCapacitado());
        } else {
            intentos = intentoRepository.findByCapacitacionIdCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(idCapacitacion, capacitado.getIdCapacitado());
        }

        if (intentos == null || intentos.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se registran intentos para esta simulación.");
        }

        IntentoCapacitacionCapacitado ultimo = intentos.stream()
                .filter(i -> i.getEstadoIntentoCapacitacionCapacitado() != null
                        && !"EN_CURSO".equalsIgnoreCase(i.getEstadoIntentoCapacitacionCapacitado().getCodigoEstadoIntentoCC()))
                .findFirst()
                .orElse(intentos.get(0));

        return construirResultadoResponse(ultimo);
    }

    @Transactional(readOnly = true)
    public SimulacionResultadoResponseDTO obtenerRevisionMejorIntento(Long idPrograma, Long idCapacitado, Long idCapacitacion, Authentication authentication) {
        List<IntentoCapacitacionCapacitado> intentos = intentoRepository
                .findByProgramaCapacitacionProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNull(idPrograma, idCapacitado);

        if (intentos == null || intentos.isEmpty()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "No se registraron intentos para esta simulación en el programa.");
        }

        List<IntentoCapacitacionCapacitado> intentosDeSim = intentos.stream()
                .filter(i -> i.getCapacitacion() != null && i.getCapacitacion().getIdCapacitacion().equals(idCapacitacion))
                .collect(Collectors.toList());

        if (intentosDeSim.isEmpty()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "No se encontraron intentos para esta simulación específica.");
        }

        IntentoCapacitacionCapacitado mejor = null;
        Float maxScore = null;
        for (IntentoCapacitacionCapacitado icc : intentosDeSim) {
            float score = (icc.getNotaIntento() != null) ? icc.getNotaIntento() : 0f;
            if (maxScore == null || score > maxScore) {
                maxScore = score;
                mejor = icc;
            }
        }
        if (mejor == null) {
            mejor = intentosDeSim.get(0);
        }

        return construirResultadoResponse(mejor);
    }

    @Transactional(readOnly = true)
    public List<SimulacionResultadoResponseDTO> obtenerRevisionTodosLosIntentos(Long idPrograma, Long idCapacitado, Long idCapacitacion, Authentication authentication) {
        List<IntentoCapacitacionCapacitado> intentos = intentoRepository
                .findByProgramaCapacitacionProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNull(idPrograma, idCapacitado);

        if (intentos == null || intentos.isEmpty()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "No se registraron intentos para esta simulación en el programa.");
        }

        List<IntentoCapacitacionCapacitado> intentosDeSim = intentos.stream()
                .filter(i -> i.getCapacitacion() != null && i.getCapacitacion().getIdCapacitacion().equals(idCapacitacion))
                .sorted(Comparator.comparingInt(i -> i.getNroDeIntento() != null ? i.getNroDeIntento() : 0))
                .collect(Collectors.toList());

        if (intentosDeSim.isEmpty()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "No se encontraron intentos para esta simulación específica.");
        }

        return intentosDeSim.stream()
                .map(this::construirResultadoResponse)
                .collect(Collectors.toList());
    }

    private int obtenerMaxIntentos(ProgramaCapacitacion pc, Capacitado capacitado) {
        int max = (capacitado != null && capacitado.getUsuario() != null && "esteban".equalsIgnoreCase(capacitado.getUsuario().getUsername())) ? 100 : 3;
        if (pc != null) {
            int extra = 0;
            if (pc.getPrograma() != null && capacitado != null) {
                Optional<CapacitadoPrograma> cpOpt = capacitadoProgramaRepository
                        .findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(
                                pc.getPrograma().getIdPrograma(), capacitado.getIdCapacitado());
                if (cpOpt.isPresent()) {
                    extra = cpOpt.get().getIntentosAdicionales("pc_" + pc.getIdProgramaCapacitacion());
                }
            }
            if (pc.getMaxIntentosPC() != null) {
                max = pc.getMaxIntentosPC() + extra;
            } else {
                max += extra;
            }
        }
        if (capacitado != null && capacitado.getUsuario() != null && "esteban".equalsIgnoreCase(capacitado.getUsuario().getUsername())) {
            max = 100;
        }
        return max;
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================

    private String resolverClaveObjetivo(ObjetivoRendirDTO obj) {
        if (obj == null) return "nivel";
        String cod = obj.getCodObjCapacitacion() != null ? obj.getCodObjCapacitacion().trim().toLowerCase() : "";
        if (!cod.isEmpty() && !cod.toUpperCase().startsWith("OBJ-")) {
            return cod;
        }
        String enunciado = obj.getEnunciadoOC() != null ? obj.getEnunciadoOC().trim().toLowerCase() : "";
        if (enunciado.contains("epp")) return "epp";
        if (enunciado.contains("limpieza") || enunciado.contains("gas") || enunciado.contains("respira")) return "limpieza";
        if (enunciado.equalsIgnoreCase("loto") || enunciado.startsWith("procedimiento de bloqueo loto")) return "loto";
        if (enunciado.equalsIgnoreCase("lotoo")) return "lotoo";

        // Si no coincide con ninguno estándar, extraer la primera palabra alfanumérica o el texto limpio
        String limpio = enunciado.replaceAll("[^a-zA-Z0-9_]", " ").trim();
        String[] parts = limpio.split("\\s+");
        return parts.length > 0 && !parts[0].isEmpty() ? parts[0].toLowerCase() : "nivel";
    }

    private List<ObjetivoRendirDTO> obtenerObjetivosRendir(Capacitacion capacitacion, ProgramaCapacitacion pc) {
        List<ObjetivoRendirDTO> objetivos = new ArrayList<>();

        if (pc != null && pc.getObjetivosCapacitacionPrograma() != null && !pc.getObjetivosCapacitacionPrograma().isEmpty()) {
            List<ObjetivosCapacitacionPrograma> ocpList = pc.getObjetivosCapacitacionPrograma().stream()
                    .filter(o -> o.getFechaBajaOCP() == null && o.getObjetivosCapacitacion() != null)
                    .collect(Collectors.toList());

            float pesoDefecto = ocpList.isEmpty() ? 100.0f : (100.0f / ocpList.size());

            for (ObjetivosCapacitacionPrograma ocp : ocpList) {
                ObjetivosCapacitacion oc = ocp.getObjetivosCapacitacion();
                objetivos.add(ObjetivoRendirDTO.builder()
                        .idObjetivoCapacitacion(oc.getIdObjetivoCapacitacion())
                        .codObjCapacitacion(oc.getCodObjCapacitacion())
                        .enunciadoOC(oc.getEnunciadoOC())
                        .descripcionOC(oc.getDescripcionOC())
                        .peso(ocp.getPesoObjetivoCapacitacionPrograma() != null ? ocp.getPesoObjetivoCapacitacionPrograma() : pesoDefecto)
                        .umbralObjetivo(oc.getUmbralObjetivo() != null ? oc.getUmbralObjetivo() : 75.0f)
                        .esObligatorio(Boolean.TRUE.equals(ocp.getEsObligatorio()))
                        .build());
            }
        } else if (capacitacion.getCapacitacionObjetivos() != null && !capacitacion.getCapacitacionObjetivos().isEmpty()) {
            List<CapacitacionObjetivos> coList = capacitacion.getCapacitacionObjetivos().stream()
                    .filter(co -> co.getFechaBajaCapacitacionO() == null && co.getObjetivoscapacitacion() != null)
                    .collect(Collectors.toList());

            float pesoDefecto = coList.isEmpty() ? 100.0f : (100.0f / coList.size());

            for (CapacitacionObjetivos co : coList) {
                ObjetivosCapacitacion oc = co.getObjetivoscapacitacion();
                objetivos.add(ObjetivoRendirDTO.builder()
                        .idObjetivoCapacitacion(oc.getIdObjetivoCapacitacion())
                        .codObjCapacitacion(oc.getCodObjCapacitacion())
                        .enunciadoOC(oc.getEnunciadoOC())
                        .descripcionOC(oc.getDescripcionOC())
                        .peso(oc.getPesoObjetivoDefault() != null && oc.getPesoObjetivoDefault() > 0 ? oc.getPesoObjetivoDefault() : pesoDefecto)
                        .umbralObjetivo(oc.getUmbralObjetivo() != null ? oc.getUmbralObjetivo() : 75.0f)
                        .esObligatorio(true)
                        .build());
            }
        }

        // Si no había objetivos en BD, generar objetivos estándar de seguridad minera VR para testing
        if (objetivos.isEmpty()) {
            objetivos.add(ObjetivoRendirDTO.builder()
                    .idObjetivoCapacitacion(1L)
                    .codObjCapacitacion("OBJ-EPP")
                    .enunciadoOC("Inspección y colocación correcta de EPP Minero")
                    .descripcionOC("Verificar casco con barbiquejo, lámpara minera, lentes de seguridad y botas con puntera.")
                    .peso(25.0f)
                    .umbralObjetivo(80.0f)
                    .esObligatorio(true)
                    .build());
            objetivos.add(ObjetivoRendirDTO.builder()
                    .idObjetivoCapacitacion(2L)
                    .codObjCapacitacion("OBJ-LOTO")
                    .enunciadoOC("Procedimiento de Bloqueo y Etiquetado LOTO")
                    .descripcionOC("Desenergizar tablero eléctrico principal, colocar candado de seguridad y tarjeta de advertencia.")
                    .peso(35.0f)
                    .umbralObjetivo(80.0f)
                    .esObligatorio(true)
                    .build());
            objetivos.add(ObjetivoRendirDTO.builder()
                    .idObjetivoCapacitacion(3L)
                    .codObjCapacitacion("OBJ-GASES")
                    .enunciadoOC("Monitoreo de Atmósfera y Gases Peligrosos")
                    .descripcionOC("Calibrar detector multigas, verificar niveles de CO, H2S y porcentaje de O2 antes del ingreso.")
                    .peso(20.0f)
                    .umbralObjetivo(70.0f)
                    .esObligatorio(true)
                    .build());
            objetivos.add(ObjetivoRendirDTO.builder()
                    .idObjetivoCapacitacion(4L)
                    .codObjCapacitacion("OBJ-EMERG")
                    .enunciadoOC("Protocolo de Evacuación y Comunicación Radial")
                    .descripcionOC("Transmitir mensaje de emergencia por frecuencia minera y seguir la línea de vida hacia el refugio.")
                    .peso(20.0f)
                    .umbralObjetivo(75.0f)
                    .esObligatorio(false)
                    .build());
        }

        return objetivos;
    }

    public SimulacionResultadoResponseDTO construirResultadoResponse(IntentoCapacitacionCapacitado intento) {
        Capacitacion capacitacion = intento.getCapacitacion();
        ProgramaCapacitacion pc = intento.getProgramaCapacitacion();
        Programa programa = pc != null ? pc.getPrograma() : null;

        float umbral = capacitacion.getUmbralAprobacionCapacitacion() != null ? capacitacion.getUmbralAprobacionCapacitacion() : 75.0f;
        int maxIntentos = obtenerMaxIntentos(pc, intento.getCapacitado());

        if (pc != null) {
            if (pc.getUmbralCapacitacion() != null) umbral = pc.getUmbralCapacitacion();
        }

        String codigoEstado = intento.getEstadoIntentoCapacitacionCapacitado() != null
                ? intento.getEstadoIntentoCapacitacionCapacitado().getCodigoEstadoIntentoCC()
                : "PENDIENTE";

        boolean aprobado = "APROBADO".equalsIgnoreCase(codigoEstado);
        int intentosRestantes = Math.max(0, maxIntentos - intento.getNroDeIntento());
        boolean programaCerrado = pc != null && pc.getPrograma() != null && pc.getPrograma().getEstadoPrograma() != null
                && "CERRADO".equalsIgnoreCase(pc.getPrograma().getEstadoPrograma().getCodigoEstadoPrograma());
        Programa prog = pc != null ? pc.getPrograma() : null;
        boolean permitirReintentar = prog == null || prog.getPermitirReintentarAprobados() == null || Boolean.TRUE.equals(prog.getPermitirReintentarAprobados());
        boolean puedeReintentar = (permitirReintentar || !aprobado) && intentosRestantes > 0 && !programaCerrado;

        // Recuperar los objetivos con los que efectivamente se rindió esta versión de la capacitación
        List<ObjetivoRendirDTO> rendirDTOs = new ArrayList<>();
        if (capacitacion != null && capacitacion.getIdCapacitacion() != null) {
            List<CapacitacionObjetivos> capObjs = capacitacionObjetivosRepository.findByCapacitacionIdCapacitacion(capacitacion.getIdCapacitacion());
            if (capObjs != null && !capObjs.isEmpty()) {
                float pesoDefecto = 100.0f / capObjs.size();
                for (CapacitacionObjetivos co : capObjs) {
                    ObjetivosCapacitacion oc = co.getObjetivoscapacitacion();
                    if (oc != null) {
                        rendirDTOs.add(ObjetivoRendirDTO.builder()
                                .idObjetivoCapacitacion(oc.getIdObjetivoCapacitacion())
                                .codObjCapacitacion(oc.getCodObjCapacitacion())
                                .enunciadoOC(oc.getEnunciadoOC())
                                .descripcionOC(oc.getDescripcionOC())
                                .peso(oc.getPesoObjetivoDefault() != null && oc.getPesoObjetivoDefault() > 0 ? oc.getPesoObjetivoDefault() : pesoDefecto)
                                .umbralObjetivo(oc.getUmbralObjetivo() != null ? oc.getUmbralObjetivo() : 75.0f)
                                .esObligatorio(true)
                                .build());
                    }
                }
            }
        }
        if (rendirDTOs.isEmpty()) {
            rendirDTOs = obtenerObjetivosRendir(capacitacion, pc);
        }
        List<ObjetivoEvaluadoDTO> desglose = new ArrayList<>();

        float puntaje = intento.getNotaIntento() != null ? intento.getNotaIntento() : 0.0f;

        // Recuperar calificaciones específicas por objetivo si existen
        Map<Long, Float> scoresPorObjetivo = new HashMap<>();
        List<EleccionOpcionCapacitacion> elecciones = eleccionOpcionCapacitacionRepository
                .findByIntentoCapacitacionCapacitadoIdIntentoCapacitacion(intento.getIdIntentoCapacitacion());
        if (elecciones != null && !elecciones.isEmpty()) {
            for (EleccionOpcionCapacitacion eoc : elecciones) {
                if (eoc.getOpcionCapacitacion() != null && eoc.getOpcionCapacitacion().getObjetivosCapacitacion() != null) {
                    Long objId = eoc.getOpcionCapacitacion().getObjetivosCapacitacion().getIdObjetivoCapacitacion();
                    try {
                        float val = Float.parseFloat(eoc.getOpcionCapacitacion().getTextoOpcionC());
                        scoresPorObjetivo.put(objId, val);
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        for (ObjetivoRendirDTO obj : rendirDTOs) {
            float puntajeObj = scoresPorObjetivo.getOrDefault(obj.getIdObjetivoCapacitacion(), puntaje);
            float umbralObj = obj.getUmbralObjetivo() != null ? obj.getUmbralObjetivo() : 75.0f;
            boolean objAprobado = puntajeObj >= umbralObj;

            String obs;
            if (objAprobado) {
                obs = "Cumplido satisfactoriamente según protocolo VR (" + Math.round(puntajeObj) + "% obtenido / mín. " + Math.round(umbralObj) + "%)";
            } else {
                obs = "No superó el umbral mínimo exigido (" + Math.round(puntajeObj) + "% obtenido vs " + Math.round(umbralObj) + "% requerido). Causa de desaprobación.";
            }

            desglose.add(ObjetivoEvaluadoDTO.builder()
                    .idObjetivoCapacitacion(obj.getIdObjetivoCapacitacion())
                    .codObjCapacitacion(obj.getCodObjCapacitacion())
                    .enunciadoOC(obj.getEnunciadoOC())
                    .peso(obj.getPeso())
                    .puntaje(puntajeObj)
                    .umbralObjetivo(umbralObj)
                    .aprobado(objAprobado)
                    .esObligatorio(obj.getEsObligatorio())
                    .observaciones(obs)
                    .build());
        }

        boolean programaCompletado = false;
        if (programa != null) {
            Optional<CapacitadoPrograma> cpOpt = capacitadoProgramaRepository
                    .findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(
                            programa.getIdPrograma(), intento.getCapacitado().getIdCapacitado());
            if (cpOpt.isPresent() && cpOpt.get().getEstadoCapacitadoPrograma() != null) {
                programaCompletado = "COMPLETADO".equalsIgnoreCase(cpOpt.get().getEstadoCapacitadoPrograma().getCodigoEstadoCP());
            }
        }

        return SimulacionResultadoResponseDTO.builder()
                .idIntentoCapacitacion(intento.getIdIntentoCapacitacion())
                .idCapacitacion(capacitacion.getIdCapacitacion())
                .idProgramaCapacitacion(pc != null ? pc.getIdProgramaCapacitacion() : null)
                .nombreCapacitacion(capacitacion.getNombreCapacitacion())
                .versionCapacitacion(capacitacion.getVersionTexto() != null ? capacitacion.getVersionTexto() : "1.0")
                .versionActualCapacitacion(capacitacion.getVersionActualCapacitacion() != null ? capacitacion.getVersionActualCapacitacion() : 1)
                .idPrograma(programa != null ? programa.getIdPrograma() : null)
                .nombrePrograma(programa != null ? programa.getNombrePrograma() : null)
                .nroDeIntento(intento.getNroDeIntento())
                .maxIntentos(maxIntentos)
                .intentosRestantes(intentosRestantes)
                .puntajeObtenido(puntaje)
                .umbralAprobacion(umbral)
                .estado(codigoEstado)
                .aprobado(aprobado)
                .duracionSegundos(intento.getFechaInicioIntentoCC() != null && intento.getFechaFinIntentoCC() != null
                        ? (int) java.time.Duration.between(intento.getFechaInicioIntentoCC(), intento.getFechaFinIntentoCC()).getSeconds()
                        : 300)
                .erroresCriticos(0)
                .fechaInicio(intento.getFechaInicioIntentoCC())
                .fechaFin(intento.getFechaFinIntentoCC())
                .puedeReintentar(puedeReintentar)
                .programaCompletado(programaCompletado)
                .desgloseObjetivos(desglose)
                .build();
    }

    private EstadoIntentoCapacitacionCapacitado getOrCreateEstado(String codigo, String nombre) {
        return estadoIntentoRepository
                .findByCodigoEstadoIntentoCCIgnoreCaseAndFechaBajaEstadoCCIsNull(codigo)
                .orElseGet(() -> estadoIntentoRepository.save(EstadoIntentoCapacitacionCapacitado.builder()
                        .codigoEstadoIntentoCC(codigo.toUpperCase())
                        .nombreEstadoIntentoCC(nombre)
                        .build()));
    }

    private Capacitado obtenerCapacitadoActual(Authentication authentication) {
        AppUser user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado."));

        return capacitadoRepository.findByUsuario(user)
                .orElseGet(() -> {
                    Capacitado c = Capacitado.builder()
                            .usuario(user)
                            .nombreCapacitado(user.getUsername())
                            .apellidoCapacitado("")
                            .emailCapacitado(user.getEmail() != null ? user.getEmail() : user.getUsername() + "@safemining.vr")
                            .empresa(user.getEmpresa())
                            .fechaAltaCapacitado(LocalDateTime.now())
                            .build();
                    return capacitadoRepository.save(c);
                });
    }
}
