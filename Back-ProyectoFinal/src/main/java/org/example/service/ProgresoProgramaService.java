package org.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.*;
import org.example.entity.*;
import org.example.repository.*;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.example.security.service.EmailService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProgresoProgramaService {

    private final ProgramaRepository programaRepository;
    private final CapacitadoProgramaRepository capacitadoProgramaRepository;
    private final EstadoCapacitadoProgramaRepository estadoCapacitadoProgramaRepository;
    private final CapacitadoRepository capacitadoRepository;
    private final UserRepository userRepository;
    private final NotificacionesRepository notificacionesRepository;
    private final IntentoExamenCapacitadoRepository intentoExamenCapacitadoRepository;
    private final IntentoCapacitacionCapacitadoRepository intentoCapacitacionCapacitadoRepository;
    private final EmailService emailService;
    private final UsuarioProgramaArchivadoRepository usuarioProgramaArchivadoRepository;
    private final CertificadoService certificadoService;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMM, yyyy", Locale.forLanguageTag("es-ES"));

    // =========================================================================
    // 1. EVALUAR Y ACTUALIZAR PROGRESO DEL PROGRAMA (HU-106, HU-107)
    // =========================================================================

    @Transactional
    public CapacitadoPrograma evaluarYActualizarProgresoPrograma(Long idPrograma, Long idCapacitado) {
        Programa p = programaRepository.findById(idPrograma)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Programa no encontrado con ID: " + idPrograma));

        CapacitadoPrograma cp = capacitadoProgramaRepository
                .findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(idPrograma, idCapacitado)
                .orElse(null);

        if (cp == null) {
            log.warn("No existe asignación activa para capacitado #{} en programa #{}", idCapacitado, idPrograma);
            return null;
        }

        int totalObligatorios = 0;
        int obligatoriosAprobados = 0;
        boolean algunObligatorioAgotado = false;
        List<String> actividadesAgotadas = new ArrayList<>();
        int totalIntentosRealizados = 0;

        List<Float> notasExamenesObligatorios = new ArrayList<>();
        List<Float> notasSimulacionesObligatorias = new ArrayList<>();
        List<Float> todasNotasRendidas = new ArrayList<>();

        float sumaPonderada = 0.0f;
        float sumaPesos = 0.0f;
        List<Float> notasObligatoriasSimples = new ArrayList<>();

        if (p.getProgramaExamenes() != null) {
            for (ProgramaExamen pe : p.getProgramaExamenes()) {
                if (pe.getFechaBajaPE() == null && pe.getExamen() != null) {
                    boolean oblig = Boolean.TRUE.equals(pe.getObligatorioProgramaExamen());
                    if (oblig) totalObligatorios++;
                    int extraIntentos = cp != null ? cp.getIntentosAdicionales("pe_" + pe.getIdProgramaExamen()) : 0;
                    int maxIntentos = (pe.getMaxIntentosProgramaExamen() != null ? pe.getMaxIntentosProgramaExamen() : 3) + extraIntentos;

                    List<IntentoExamenCapacitado> intentos = intentoExamenCapacitadoRepository
                            .findByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNullOrderByNumeroIntentoExamenDesc(pe.getIdProgramaExamen(), idCapacitado);

                    int nroIntentos = intentos != null ? intentos.size() : 0;
                    totalIntentosRealizados += nroIntentos;

                    Float mejorNota = null;
                    boolean aprobado = false;

                    if (intentos != null) {
                        for (IntentoExamenCapacitado iec : intentos) {
                            if (iec.getResultadoIntentoExamen() != null && iec.getResultadoIntentoExamen().getPuntajeResultadoIntentoExamen() != null) {
                                float puntaje = iec.getResultadoIntentoExamen().getPuntajeResultadoIntentoExamen();
                                if (mejorNota == null || puntaje > mejorNota) {
                                    mejorNota = puntaje;
                                }
                                float notaMinima = pe.getNotaMinimaProgramaExamen() != null ? pe.getNotaMinimaProgramaExamen() : 75.0f;
                                if (puntaje >= notaMinima || (iec.getEstadoIntentoExamen() != null &&
                                        "APROBADO".equalsIgnoreCase(iec.getEstadoIntentoExamen().getCodigoEstadoIntentoExamen()))) {
                                    aprobado = true;
                                }
                            }
                        }
                    }

                    if (mejorNota != null) {
                        todasNotasRendidas.add(mejorNota);
                        if (oblig) {
                            notasExamenesObligatorios.add(mejorNota);
                            notasObligatoriasSimples.add(mejorNota);
                            float peso = (pe.getPonderacionExamen() != null && pe.getPonderacionExamen() > 0)
                                    ? pe.getPonderacionExamen() : 0.0f;
                            if (peso > 0) {
                                sumaPonderada += mejorNota * peso;
                                sumaPesos += peso;
                            }
                        }
                    }

                    if (aprobado) {
                        if (oblig) obligatoriosAprobados++;
                    } else if (nroIntentos >= maxIntentos) {
                        if (oblig) {
                            algunObligatorioAgotado = true;
                            String nomEx = pe.getExamen().getNombreExamen() != null ? pe.getExamen().getNombreExamen().trim() : "Examen Teórico";
                            actividadesAgotadas.add("Examen: " + nomEx);
                        }
                    }
                }
            }
        }

        if (p.getProgramaCapacitaciones() != null) {
            for (ProgramaCapacitacion pc : p.getProgramaCapacitaciones()) {
                if (pc.getFechaBajaPC() == null && pc.getCapacitacion() != null) {
                    boolean oblig = Boolean.TRUE.equals(pc.getObligatoriaPC());
                    if (oblig) totalObligatorios++;
                    int extraIntentos = cp != null ? cp.getIntentosAdicionales("pc_" + pc.getIdProgramaCapacitacion()) : 0;
                    int maxIntentos = (pc.getMaxIntentosPC() != null ? pc.getMaxIntentosPC() : 3) + extraIntentos;

                    List<IntentoCapacitacionCapacitado> intentos = intentoCapacitacionCapacitadoRepository
                            .findByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(pc.getIdProgramaCapacitacion(), idCapacitado);

                    int nroIntentos = intentos != null ? intentos.size() : 0;
                    totalIntentosRealizados += nroIntentos;

                    Float mejorNota = null;
                    boolean aprobado = false;

                    if (intentos != null) {
                        for (IntentoCapacitacionCapacitado icc : intentos) {
                            if (icc.getNotaIntento() != null) {
                                float puntaje = icc.getNotaIntento();
                                if (mejorNota == null || puntaje > mejorNota) {
                                    mejorNota = puntaje;
                                }
                                float umbralMinimo = pc.getUmbralCapacitacion() != null ? pc.getUmbralCapacitacion() : 75.0f;
                                if (puntaje >= umbralMinimo || (icc.getEstadoIntentoCapacitacionCapacitado() != null &&
                                        "APROBADO".equalsIgnoreCase(icc.getEstadoIntentoCapacitacionCapacitado().getCodigoEstadoIntentoCC()))) {
                                    aprobado = true;
                                }
                            }
                        }
                    }

                    if (mejorNota != null) {
                        todasNotasRendidas.add(mejorNota);
                        if (oblig) {
                            notasSimulacionesObligatorias.add(mejorNota);
                            notasObligatoriasSimples.add(mejorNota);
                            float peso = (pc.getPonderacionCapacitacion() != null && pc.getPonderacionCapacitacion() > 0)
                                    ? pc.getPonderacionCapacitacion() : 0.0f;
                            if (peso > 0) {
                                sumaPonderada += mejorNota * peso;
                                sumaPesos += peso;
                            }
                        }
                    }

                    if (aprobado) {
                        if (oblig) obligatoriosAprobados++;
                    } else if (nroIntentos >= maxIntentos) {
                        if (oblig) {
                            algunObligatorioAgotado = true;
                            String nomSim = pc.getCapacitacion().getNombreCapacitacion() != null ? pc.getCapacitacion().getNombreCapacitacion().trim() : "Simulación VR";
                            actividadesAgotadas.add("Simulación: " + nomSim);
                        }
                    }
                }
            }
        }

        if (!notasExamenesObligatorios.isEmpty()) {
            float suma = 0.0f;
            for (Float n : notasExamenesObligatorios) suma += n;
            cp.setNotaExamen(Math.round((suma / notasExamenesObligatorios.size()) * 10.0f) / 10.0f);
        } else {
            cp.setNotaExamen(null);
        }

        if (!notasSimulacionesObligatorias.isEmpty()) {
            float suma = 0.0f;
            for (Float n : notasSimulacionesObligatorias) suma += n;
            cp.setNotaSimulacion(Math.round((suma / notasSimulacionesObligatorias.size()) * 10.0f) / 10.0f);
        } else {
            cp.setNotaSimulacion(null);
        }

        float notaFinal = 0.0f;
        if (sumaPesos > 0) {
            notaFinal = Math.round((sumaPonderada / sumaPesos) * 10.0f) / 10.0f;
        } else if (!notasObligatoriasSimples.isEmpty()) {
            float s = 0.0f;
            for (Float n : notasObligatoriasSimples) s += n;
            notaFinal = Math.round((s / notasObligatoriasSimples.size()) * 10.0f) / 10.0f;
        } else if (totalObligatorios == 0 && !todasNotasRendidas.isEmpty()) {
            float s = 0.0f;
            for (Float n : todasNotasRendidas) s += n;
            notaFinal = Math.round((s / todasNotasRendidas.size()) * 10.0f) / 10.0f;
        }
        cp.setNotaFinalCapacitadoP(notaFinal);

        if (totalObligatorios > 0 && obligatoriosAprobados == totalObligatorios) {
            EstadoCapacitadoPrograma estadoCompletado = getOrCreateEstadoCapacitadoPrograma("COMPLETADO", "Completado");
            cp.setEstadoCapacitadoPrograma(estadoCompletado);
            if (cp.getFechaFinCapacitadoP() == null) cp.setFechaFinCapacitadoP(LocalDateTime.now());
            
            if (cp.getCapacitado() != null && cp.getCapacitado().getUsuario() != null) {
                String empEmail = cp.getCapacitado().getUsuario().getEmail();
                String empNom = cp.getCapacitado().getNombreCapacitado() != null ? cp.getCapacitado().getNombreCapacitado().trim() : "";
                if (empNom.toLowerCase().endsWith(" empleado")) empNom = empNom.substring(0, empNom.length() - 9).trim();
                if ("Empleado".equalsIgnoreCase(empNom)) empNom = "";
                String empApe = (cp.getCapacitado().getApellidoCapacitado() != null && !cp.getCapacitado().getApellidoCapacitado().isBlank() && !"Empleado".equalsIgnoreCase(cp.getCapacitado().getApellidoCapacitado().trim()))
                        ? cp.getCapacitado().getApellidoCapacitado().trim() : "";
                String empNombre = (empNom + (empApe.isEmpty() ? "" : " " + empApe)).trim();
                if (empNombre.isEmpty() && cp.getCapacitado().getUsuario() != null) {
                    empNombre = cp.getCapacitado().getUsuario().getUsername();
                }

                Notificaciones notif = Notificaciones.builder()
                        .tituloN("¡Felicitaciones! Has completado el programa: " + p.getNombrePrograma())
                        .descripcionN("Has completado satisfactoriamente el programa '" + p.getNombrePrograma() + "' con nota final " + notaFinal + "/100. Tu certificado ya está disponible.")
                        .fechaNotificacion(LocalDateTime.now())
                        .usuario(cp.getCapacitado().getUsuario())
                        .programa(p)
                        .link("/employee/certificates")
                        .leida(false)
                        .build();
                notificacionesRepository.save(notif);

                // Patrón 1: Emitir y congelar el certificado PDF oficial inmutable con la plantilla vigente hoy
                try {
                    certificadoService.emitirCertificadoParaCapacitadoPrograma(cp);
                } catch (Exception e) {
                    log.error("Error al emitir archivo físico inmutable de certificado para CP #{}", cp.getIdCapacitadoPrograma(), e);
                }

                String fechaHoy = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
                String fechaLimiteProg = p.getFechaFinEstimadaPrograma() != null
                        ? p.getFechaFinEstimadaPrograma().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                        : (p.getFechaCierrePrograma() != null ? p.getFechaCierrePrograma().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "Sin fecha límite");

                if (empEmail != null && !empEmail.isBlank()) {
                    String nomEmpresa = p.getEmpresa() != null ? p.getEmpresa().getRazonSocialEmpresa() : "SafeMining VR";
                    Map<String, String> vars = Map.of(
                            "nombreEmpleado", empNombre,
                            "nombrePrograma", p.getNombrePrograma(),
                            "empresa", nomEmpresa,
                            "notaFinal", String.valueOf(notaFinal),
                            "fechaAprobacion", fechaHoy,
                            "fechaFin", fechaLimiteProg,
                            "fechaLimite", fechaLimiteProg
                    );
                    emailService.sendTemplatedEmail(org.example.enums.TipoCorreo.PROGRAMA_APROBADO, p.getEmpresa(), empEmail, vars);
                }
            }
            if (p.getCoordinadorProgramas() != null) {
                String empNom = cp.getCapacitado() != null && cp.getCapacitado().getNombreCapacitado() != null ? cp.getCapacitado().getNombreCapacitado().trim() : "";
                if (empNom.toLowerCase().endsWith(" empleado")) empNom = empNom.substring(0, empNom.length() - 9).trim();
                if ("Empleado".equalsIgnoreCase(empNom)) empNom = "";
                String empApe = cp.getCapacitado() != null && cp.getCapacitado().getApellidoCapacitado() != null && !cp.getCapacitado().getApellidoCapacitado().isBlank() && !"Empleado".equalsIgnoreCase(cp.getCapacitado().getApellidoCapacitado().trim())
                        ? cp.getCapacitado().getApellidoCapacitado().trim() : "";
                String empNombre = (empNom + (empApe.isEmpty() ? "" : " " + empApe)).trim();
                if (empNombre.isEmpty() && cp.getCapacitado() != null && cp.getCapacitado().getUsuario() != null) {
                    empNombre = cp.getCapacitado().getUsuario().getUsername();
                }
                String fechaHoy = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
                String fechaLimiteProg = p.getFechaFinEstimadaPrograma() != null
                        ? p.getFechaFinEstimadaPrograma().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                        : (p.getFechaCierrePrograma() != null ? p.getFechaCierrePrograma().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "Sin fecha límite");

                for (CoordinadorPrograma coordP : p.getCoordinadorProgramas()) {
                    if (coordP.getFechaBajaCP() == null && coordP.getCoordinador() != null && coordP.getCoordinador().getUsuario() != null && coordP.getCoordinador().getUsuario().getEmail() != null) {
                        String nomCoord = coordP.getCoordinador().getNombreCoordinador() != null ? coordP.getCoordinador().getNombreCoordinador() : "Coordinador";
                        String nomEmpresa = p.getEmpresa() != null ? p.getEmpresa().getRazonSocialEmpresa() : "SafeMining VR";
                        Map<String, String> vars = Map.of(
                                "nombreEmpleado", empNombre,
                                "nombreCoordinador", nomCoord,
                                "nombrePrograma", p.getNombrePrograma(),
                                "empresa", nomEmpresa,
                                "notaFinal", String.valueOf(notaFinal),
                                "fechaAprobacion", fechaHoy,
                                "fechaFin", fechaLimiteProg,
                                "fechaLimite", fechaLimiteProg
                        );
                        emailService.sendTemplatedEmail(org.example.enums.TipoCorreo.PROGRAMA_FINALIZADO_COORDINADOR, p.getEmpresa(), coordP.getCoordinador().getUsuario().getEmail(), vars);
                    }
                }
            }
        } else if (algunObligatorioAgotado) {
            EstadoCapacitadoPrograma estadoReprobado = getOrCreateEstadoCapacitadoPrograma("REPROBADO", "Reprobado");
            cp.setEstadoCapacitadoPrograma(estadoReprobado);
            if (cp.getFechaFinCapacitadoP() == null) cp.setFechaFinCapacitadoP(LocalDateTime.now());

            String detalleFallo = actividadesAgotadas.isEmpty() ? "Módulos obligatorios del programa" : String.join(", ", actividadesAgotadas);
            String fechaHoy = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
            String fechaLimiteProg = p.getFechaFinEstimadaPrograma() != null
                    ? p.getFechaFinEstimadaPrograma().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    : (p.getFechaCierrePrograma() != null ? p.getFechaCierrePrograma().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "No establecida");

            if (cp.getCapacitado() != null && cp.getCapacitado().getUsuario() != null) {
                String empEmail = cp.getCapacitado().getUsuario().getEmail();
                String empNom = cp.getCapacitado().getNombreCapacitado() != null ? cp.getCapacitado().getNombreCapacitado().trim() : "";
                if (empNom.toLowerCase().endsWith(" empleado")) empNom = empNom.substring(0, empNom.length() - 9).trim();
                if ("Empleado".equalsIgnoreCase(empNom)) empNom = "";
                String empApe = (cp.getCapacitado().getApellidoCapacitado() != null && !cp.getCapacitado().getApellidoCapacitado().isBlank() && !"Empleado".equalsIgnoreCase(cp.getCapacitado().getApellidoCapacitado().trim()))
                        ? cp.getCapacitado().getApellidoCapacitado().trim() : "";
                String empNombre = (empNom + (empApe.isEmpty() ? "" : " " + empApe)).trim();
                if (empNombre.isEmpty() && cp.getCapacitado().getUsuario() != null) {
                    empNombre = cp.getCapacitado().getUsuario().getUsername();
                }

                Notificaciones notif = Notificaciones.builder()
                        .tituloN("Programa de Capacitación Reprobado")
                        .descripcionN("Has agotado los intentos máximos permitidos en: " + detalleFallo + " del programa '" + p.getNombrePrograma() + "'. Consulta con tu coordinador para más información.")
                        .fechaNotificacion(LocalDateTime.now())
                        .usuario(cp.getCapacitado().getUsuario())
                        .programa(p)
                        .link("/")
                        .leida(false)
                        .build();
                notificacionesRepository.save(notif);
                if (empEmail != null && !empEmail.isBlank()) {
                    String nomEmpresa = p.getEmpresa() != null ? p.getEmpresa().getRazonSocialEmpresa() : "SafeMining VR";
                    Map<String, String> vars = Map.of(
                            "nombreEmpleado", empNombre,
                            "nombrePrograma", p.getNombrePrograma(),
                            "empresa", nomEmpresa,
                            "actividadFallida", detalleFallo,
                            "fechaReprobacion", fechaHoy,
                            "fechaLimite", fechaLimiteProg,
                            "fechaFin", fechaLimiteProg
                    );
                    emailService.sendTemplatedEmail(org.example.enums.TipoCorreo.PROGRAMA_REPROBADO, p.getEmpresa(), empEmail, vars);
                }
            }
            if (p.getCoordinadorProgramas() != null) {
                String empNom = cp.getCapacitado() != null && cp.getCapacitado().getNombreCapacitado() != null ? cp.getCapacitado().getNombreCapacitado().trim() : "";
                if (empNom.toLowerCase().endsWith(" empleado")) empNom = empNom.substring(0, empNom.length() - 9).trim();
                if ("Empleado".equalsIgnoreCase(empNom)) empNom = "";
                String empApe = cp.getCapacitado() != null && cp.getCapacitado().getApellidoCapacitado() != null && !cp.getCapacitado().getApellidoCapacitado().isBlank() && !"Empleado".equalsIgnoreCase(cp.getCapacitado().getApellidoCapacitado().trim())
                        ? cp.getCapacitado().getApellidoCapacitado().trim() : "";
                String empNombre = (empNom + (empApe.isEmpty() ? "" : " " + empApe)).trim();
                if (empNombre.isEmpty() && cp.getCapacitado() != null && cp.getCapacitado().getUsuario() != null) {
                    empNombre = cp.getCapacitado().getUsuario().getUsername();
                }
                for (CoordinadorPrograma coordP : p.getCoordinadorProgramas()) {
                    if (coordP.getFechaBajaCP() == null && coordP.getCoordinador() != null && coordP.getCoordinador().getUsuario() != null) {
                        Notificaciones notifCoord = Notificaciones.builder()
                                .tituloN("Empleado sin intentos: " + p.getNombrePrograma())
                                .descripcionN("El alumno " + empNombre + " ha agotado los intentos permitidos en: " + detalleFallo + " del programa '" + p.getNombrePrograma() + "'.")
                                .fechaNotificacion(LocalDateTime.now())
                                .usuario(coordP.getCoordinador().getUsuario())
                                .programa(p)
                        .link("/coordinator/reports")
                        .leida(false)
                                .build();
                        notificacionesRepository.save(notifCoord);

                        if (coordP.getCoordinador().getUsuario().getEmail() != null) {
                            String nomCoord = coordP.getCoordinador().getNombreCoordinador() != null ? coordP.getCoordinador().getNombreCoordinador() : "Coordinador";
                            String nomEmpresa = p.getEmpresa() != null ? p.getEmpresa().getRazonSocialEmpresa() : "SafeMining VR";
                            Map<String, String> vars = Map.of(
                                    "nombreEmpleado", empNombre,
                                    "nombreCoordinador", nomCoord,
                                    "nombrePrograma", p.getNombrePrograma(),
                                    "empresa", nomEmpresa,
                                    "actividadFallida", detalleFallo,
                                    "fechaReprobacion", fechaHoy,
                                    "fechaLimite", fechaLimiteProg,
                                    "fechaFin", fechaLimiteProg
                            );
                            emailService.sendTemplatedEmail(org.example.enums.TipoCorreo.PROGRAMA_REPROBADO_COORDINADOR, p.getEmpresa(), coordP.getCoordinador().getUsuario().getEmail(), vars);
                        }
                    }
                }
            }
        } else if (totalIntentosRealizados > 0) {
            cp.setEstadoCapacitadoPrograma(getOrCreateEstadoCapacitadoPrograma("EN_PROGRESO", "En progreso"));
        }
        return capacitadoProgramaRepository.save(cp);
    }

    // =========================================================================
    // 2. OBTENER PROGRESO DE EMPLEADOS PARA COORDINADORES (HU-103)
    // =========================================================================

    @Transactional(readOnly = true)
    public List<EmpleadoProgresoDTO> obtenerProgresoPrograma(Long id, Authentication authentication) {
        Programa p = programaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + id));

        List<CapacitadoPrograma> inscriptos = capacitadoProgramaRepository.findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNullOrderByIdCapacitadoProgramaAsc(id);

        List<EmpleadoProgresoDTO> resultado = new ArrayList<>();

        for (CapacitadoPrograma cp : inscriptos) {
            Capacitado c = cp.getCapacitado();
            if (c == null || c.getFechaBajaCapacitado() != null) continue;

            String nom = c.getNombreCapacitado() != null ? c.getNombreCapacitado().trim() : "";
            if (nom.toLowerCase().endsWith(" empleado")) {
                nom = nom.substring(0, nom.length() - 9).trim();
            }
            if ("Empleado".equalsIgnoreCase(nom)) nom = "";
            String ape = (c.getApellidoCapacitado() != null && !c.getApellidoCapacitado().isBlank()
                    && !"Empleado".equalsIgnoreCase(c.getApellidoCapacitado().trim()))
                    ? " " + c.getApellidoCapacitado().trim() : "";
            String nombreCompleto = (nom + ape).trim();
            if (nombreCompleto.isEmpty()) {
                nombreCompleto = (c.getUsuario() != null && c.getUsuario().getUsername() != null)
                        ? c.getUsuario().getUsername()
                        : "Empleado";
            }
            String estadoCP = cp.getEstadoCapacitadoPrograma() != null
                    ? cp.getEstadoCapacitadoPrograma().getNombreEstadoCP()
                    : "Sin comenzar";
            if ("PENDIENTE".equalsIgnoreCase(estadoCP) || "No iniciado".equalsIgnoreCase(estadoCP)) {
                estadoCP = "Sin comenzar";
            }

            boolean completado = "COMPLETADO".equalsIgnoreCase(
                    cp.getEstadoCapacitadoPrograma() != null ? cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP() : ""
            );

            List<EmpleadoProgresoItemDTO> items = new ArrayList<>();
            int totalItems = 0;
            int itemsCompletados = 0;
            int totalSesionesVREjecutadas = 0;
            int totalExamenesRespondidos = 0;
            LocalDateTime fechaUltimaActividad = cp.getFechaInicioCapacitadoP();

            // 1. Simulaciones del Programa
            if (p.getProgramaCapacitaciones() != null) {
                for (ProgramaCapacitacion pc : p.getProgramaCapacitaciones()) {
                    if (pc.getFechaBajaPC() == null && pc.getCapacitacion() != null) {
                        totalItems++;
                        List<IntentoCapacitacionCapacitado> intentosSim = intentoCapacitacionCapacitadoRepository
                                .findByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(pc.getIdProgramaCapacitacion(), c.getIdCapacitado());
                        int nroIntentosSim = intentosSim != null ? intentosSim.size() : 0;
                        Float mejorNotaSim = null;
                        boolean simAprobada = false;
                        LocalDateTime ultimaFechaSim = null;

                        if (intentosSim != null && !intentosSim.isEmpty()) {
                            for (IntentoCapacitacionCapacitado icc : intentosSim) {
                                if (icc.getNotaIntento() != null) {
                                    float puntaje = icc.getNotaIntento();
                                    if (mejorNotaSim == null || puntaje > mejorNotaSim) {
                                        mejorNotaSim = puntaje;
                                    }
                                }
                                float umbralSim = pc.getUmbralCapacitacion() != null ? pc.getUmbralCapacitacion() : 75.0f;
                                if ((icc.getNotaIntento() != null && icc.getNotaIntento() >= umbralSim) ||
                                        (icc.getEstadoIntentoCapacitacionCapacitado() != null &&
                                                "APROBADO".equalsIgnoreCase(icc.getEstadoIntentoCapacitacionCapacitado().getCodigoEstadoIntentoCC()))) {
                                    simAprobada = true;
                                }
                                LocalDateTime fSim = icc.getFechaFinIntentoCC() != null ? icc.getFechaFinIntentoCC() : icc.getFechaInicioIntentoCC();
                                if (fSim != null) {
                                    if (ultimaFechaSim == null || fSim.isAfter(ultimaFechaSim)) {
                                        ultimaFechaSim = fSim;
                                    }
                                }
                            }
                        }

                        if (completado) {
                            simAprobada = true;
                            if (nroIntentosSim == 0) nroIntentosSim = 1;
                            if (mejorNotaSim == null && cp.getNotaSimulacion() != null) {
                                mejorNotaSim = cp.getNotaSimulacion();
                            }
                        }

                        int sesionesSim = nroIntentosSim;
                        if (simAprobada && sesionesSim == 0) {
                            sesionesSim = 1;
                        }
                        totalSesionesVREjecutadas += sesionesSim;

                        if (simAprobada) itemsCompletados++;

                        if (ultimaFechaSim != null && (fechaUltimaActividad == null || ultimaFechaSim.isAfter(fechaUltimaActividad))) {
                            fechaUltimaActividad = ultimaFechaSim;
                        }

                        int extraIntentosSim = cp.getIntentosAdicionales("pc_" + pc.getIdProgramaCapacitacion());
                        int maxIntentosSim = (pc.getMaxIntentosPC() != null ? pc.getMaxIntentosPC() : 3) + extraIntentosSim;

                        String resultadoSim;
                        if (simAprobada) {
                            resultadoSim = "Aprobado";
                        } else if (nroIntentosSim >= maxIntentosSim) {
                            resultadoSim = "Bloqueado";
                        } else if (nroIntentosSim > 0) {
                            resultadoSim = "Desaprobado";
                        } else {
                            resultadoSim = "Pendiente";
                        }

                        items.add(EmpleadoProgresoItemDTO.builder()
                                .nombreItem(pc.getCapacitacion().getNombreCapacitacion())
                                .tipo("VR Sim")
                                .resultado(resultadoSim)
                                .intentosUtilizados(nroIntentosSim)
                                .intentosMaximos(maxIntentosSim)
                                .mejorNota(mejorNotaSim)
                                .fechaCompletado(simAprobada && ultimaFechaSim != null ? ultimaFechaSim.format(DATE_FORMATTER) : (simAprobada && cp.getFechaFinCapacitadoP() != null ? cp.getFechaFinCapacitadoP().format(DATE_FORMATTER) : null))
                                .itemId(pc.getCapacitacion().getIdCapacitacion())
                                .programaExamenId(null)
                                .programaCapacitacionId(pc.getIdProgramaCapacitacion())
                                .revisionHabilitada(false)
                                .politicaRevision(null)
                                .build());
                    }
                }
            }

            // 2. Exámenes del Programa
            if (p.getProgramaExamenes() != null) {
                for (ProgramaExamen pe : p.getProgramaExamenes()) {
                    if (pe.getFechaBajaPE() == null && pe.getExamen() != null) {
                        totalItems++;
                        List<IntentoExamenCapacitado> intentos = intentoExamenCapacitadoRepository
                                .findByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNullOrderByNumeroIntentoExamenDesc(pe.getIdProgramaExamen(), c.getIdCapacitado());

                        int nroIntentos = intentos != null ? intentos.size() : 0;
                        Float mejorNota = null;
                        boolean aprobado = false;
                        LocalDateTime ultimaFechaIntento = null;

                        if (intentos != null && !intentos.isEmpty()) {
                            for (IntentoExamenCapacitado iec : intentos) {
                                if (iec.getResultadoIntentoExamen() != null && iec.getResultadoIntentoExamen().getPuntajeResultadoIntentoExamen() != null) {
                                    float puntaje = iec.getResultadoIntentoExamen().getPuntajeResultadoIntentoExamen();
                                    if (mejorNota == null || puntaje > mejorNota) {
                                        mejorNota = puntaje;
                                    }
                                }
                                float notaMinima = pe.getNotaMinimaProgramaExamen() != null ? pe.getNotaMinimaProgramaExamen() : 75.0f;
                                if ((iec.getResultadoIntentoExamen() != null && iec.getResultadoIntentoExamen().getPuntajeResultadoIntentoExamen() != null && iec.getResultadoIntentoExamen().getPuntajeResultadoIntentoExamen() >= notaMinima) ||
                                        (iec.getEstadoIntentoExamen() != null && "APROBADO".equalsIgnoreCase(iec.getEstadoIntentoExamen().getCodigoEstadoIntentoExamen()))) {
                                    aprobado = true;
                                }
                                LocalDateTime fExam = iec.getFechaFinIEC() != null ? iec.getFechaFinIEC() : iec.getFechaInicioIEC();
                                if (fExam != null) {
                                    if (ultimaFechaIntento == null || fExam.isAfter(ultimaFechaIntento)) {
                                        ultimaFechaIntento = fExam;
                                    }
                                }
                            }
                        }

                        if (completado) {
                            aprobado = true;
                            if (nroIntentos == 0) nroIntentos = 1;
                            if (mejorNota == null && cp.getNotaExamen() != null) {
                                mejorNota = cp.getNotaExamen();
                            }
                        }

                        int examenesCount = nroIntentos;
                        if (aprobado && examenesCount == 0) {
                            examenesCount = 1;
                        }
                        totalExamenesRespondidos += examenesCount;

                        if (aprobado) {
                            itemsCompletados++;
                        }

                        int extraIntentosExam = cp.getIntentosAdicionales("pe_" + pe.getIdProgramaExamen());
                        int maxIntentosExam = (pe.getMaxIntentosProgramaExamen() != null ? pe.getMaxIntentosProgramaExamen() : 1) + extraIntentosExam;

                        String resultadoItem;
                        if (aprobado) {
                            resultadoItem = "Aprobado";
                        } else if (nroIntentos >= maxIntentosExam) {
                            resultadoItem = "Bloqueado";
                        } else if (nroIntentos > 0) {
                            resultadoItem = "Desaprobado";
                        } else {
                            resultadoItem = "Pendiente";
                        }

                        if (ultimaFechaIntento != null && (fechaUltimaActividad == null || ultimaFechaIntento.isAfter(fechaUltimaActividad))) {
                            fechaUltimaActividad = ultimaFechaIntento;
                        }

                        String pol = pe.getPoliticaRevision() != null ? pe.getPoliticaRevision()
                                : (p.getPoliticaRevision() != null ? p.getPoliticaRevision() : "AL_FINALIZAR_INTENTOS");

                        boolean revHab;
                        if (cp.getRevisionHabilitada() != null) {
                            revHab = Boolean.TRUE.equals(cp.getRevisionHabilitada());
                        } else if ("INMEDIATAMENTE".equalsIgnoreCase(pol)) {
                            boolean explicitamenteDeshabilitada = intentos != null && !intentos.isEmpty()
                                    && intentos.stream().anyMatch(i -> Boolean.FALSE.equals(i.getRevisionHabilitada()));
                            revHab = !explicitamenteDeshabilitada;
                        } else {
                            revHab = intentos != null && intentos.stream().anyMatch(i -> Boolean.TRUE.equals(i.getRevisionHabilitada()));
                        }

                        items.add(EmpleadoProgresoItemDTO.builder()
                                .nombreItem(pe.getExamen().getNombreExamen())
                                .tipo("Exam")
                                .resultado(resultadoItem)
                                .intentosUtilizados(nroIntentos)
                                .intentosMaximos(maxIntentosExam)
                                .mejorNota(mejorNota)
                                .fechaCompletado(ultimaFechaIntento != null ? ultimaFechaIntento.format(DATE_FORMATTER) : (completado && cp.getFechaFinCapacitadoP() != null ? cp.getFechaFinCapacitadoP().format(DATE_FORMATTER) : null))
                                .itemId(pe.getExamen().getIdExamen())
                                .programaExamenId(pe.getIdProgramaExamen())
                                .revisionHabilitada(revHab)
                                .politicaRevision(pe.getPoliticaRevision() != null ? pe.getPoliticaRevision() : "AL_FINALIZAR_INTENTOS")
                                .build());
                    }
                }
            }

            int progresoPct = completado ? 100 : (totalItems > 0 ? Math.round(((float) itemsCompletados / totalItems) * 100) : 0);

            String strUltimaActividad = "Sin actividad";
            if (cp.getFechaFinCapacitadoP() != null) {
                strUltimaActividad = cp.getFechaFinCapacitadoP().format(DATE_FORMATTER);
            } else if (fechaUltimaActividad != null) {
                strUltimaActividad = fechaUltimaActividad.format(DATE_FORMATTER);
            }

            resultado.add(EmpleadoProgresoDTO.builder()
                    .idEmpleado(c.getIdCapacitado())
                    .nombreCompleto(nombreCompleto)
                    .email(c.getEmailCapacitado())
                    .estado(estadoCP)
                    .porcentajeProgreso(progresoPct)
                    .sesionesVREjecutadas(completado ? Math.max(totalSesionesVREjecutadas, p.getProgramaCapacitaciones() != null ? p.getProgramaCapacitaciones().size() : 0) : totalSesionesVREjecutadas)
                    .examenesRespondidos(completado ? Math.max(totalExamenesRespondidos, p.getProgramaExamenes() != null ? p.getProgramaExamenes().size() : 0) : totalExamenesRespondidos)
                    .ultimaActividad(strUltimaActividad)
                    .certificadoDisponible(completado)
                    .asignacionActiva(cp.getFechaBajaCapacitadoP() == null)
                    .items(items)
                    .build());
        }

        return resultado;
    }

    // =========================================================================
    // 3. DASHBOARD Y CONSULTA DE PROGRAMAS DE EMPLEADO (HU-106)
    // =========================================================================

    @Transactional
    public EmpleadoDashboardDTO obtenerDashboardEmpleado(Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        Capacitado capacitado = getCapacitadoParaUsuario(currentUser);

        List<CapacitadoPrograma> asignaciones = capacitadoProgramaRepository
                .findByCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(capacitado.getIdCapacitado());

        int completados = 0;
        int simsPendientes = 0;
        List<EmpleadoProgramaResumenDTO> programasResumen = new ArrayList<>();

        if (asignaciones != null) {
            for (CapacitadoPrograma cp : asignaciones) {
                Programa p = cp.getPrograma();
                if (p == null || p.getFechaBajaPrograma() != null) continue;

                boolean isClosed = p.getEstadoPrograma() != null &&
                        ("CERRADO".equalsIgnoreCase(p.getEstadoPrograma().getCodigoEstadoPrograma()) ||
                         "ARCHIVADO".equalsIgnoreCase(p.getEstadoPrograma().getCodigoEstadoPrograma()));

                // Si el programa está cerrado o archivado a nivel administración, no aparece en Mi Entrenamiento del empleado
                if (isClosed) {
                    continue;
                }

                String codigoEstadoCP = cp.getEstadoCapacitadoPrograma() != null
                        ? cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP()
                        : "SIN_COMENZAR";
                String nombreEstado = cp.getEstadoCapacitadoPrograma() != null
                        ? cp.getEstadoCapacitadoPrograma().getNombreEstadoCP()
                        : "Sin comenzar";

                if ("PENDIENTE".equalsIgnoreCase(codigoEstadoCP) || "SIN_COMENZAR".equalsIgnoreCase(codigoEstadoCP)
                        || "Pendiente".equalsIgnoreCase(nombreEstado) || "No iniciado".equalsIgnoreCase(nombreEstado)) {
                    nombreEstado = "Sin comenzar";
                }

                boolean esCompletado = "COMPLETADO".equalsIgnoreCase(codigoEstadoCP);
                if (esCompletado) {
                    completados++;
                }

                int totalModulos = 0;
                int modulosAprobados = 0;

                if (p.getProgramaCapacitaciones() != null) {
                    for (ProgramaCapacitacion pc : p.getProgramaCapacitaciones()) {
                        if (pc.getFechaBajaPC() == null && pc.getCapacitacion() != null) {
                            totalModulos++;
                            boolean simAprobada = esCompletado || intentoCapacitacionCapacitadoRepository
                                    .existsByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndEstadoIntentoCapacitacionCapacitadoCodigoEstadoIntentoCCAndFechaBajaIntentoCCIsNull(pc.getIdProgramaCapacitacion(), capacitado.getIdCapacitado(), "APROBADO");
                            if (simAprobada) {
                                modulosAprobados++;
                            } else {
                                simsPendientes++;
                            }
                        }
                    }
                }

                if (p.getProgramaExamenes() != null) {
                    for (ProgramaExamen pe : p.getProgramaExamenes()) {
                        if (pe.getFechaBajaPE() == null && pe.getExamen() != null) {
                            totalModulos++;
                            if (esCompletado) {
                                modulosAprobados++;
                            } else {
                                boolean aprobado = intentoExamenCapacitadoRepository
                                        .existsByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndEstadoIntentoExamenCodigoEstadoIntentoExamenAndFechaBajaIECIsNull(pe.getIdProgramaExamen(), capacitado.getIdCapacitado(), "APROBADO");
                                if (aprobado) modulosAprobados++;
                            }
                        }
                    }
                }

                int progresoPct = esCompletado ? 100 : (totalModulos > 0 ? Math.round(((float) modulosAprobados / totalModulos) * 100) : 0);

                Long diasRestantes = null;
                if (p.getFechaFinEstimadaPrograma() != null) {
                    diasRestantes = ChronoUnit.DAYS.between(LocalDate.now(), p.getFechaFinEstimadaPrograma());
                }

                LocalDate today = LocalDate.now();
                boolean noIniciado = p.getFechaInicioPrograma() != null && today.isBefore(p.getFechaInicioPrograma());
                boolean finalizado = p.getFechaFinEstimadaPrograma() != null && today.isAfter(p.getFechaFinEstimadaPrograma());
                boolean isArchived = currentUser != null && usuarioProgramaArchivadoRepository.existsByUsuarioIdAndProgramaIdPrograma(currentUser.getId(), p.getIdPrograma());
                boolean alertaDias = diasRestantes != null && diasRestantes <= 7 && diasRestantes >= 0;
                boolean alertaUrgente = diasRestantes != null && diasRestantes <= 3 && diasRestantes >= 0;

                programasResumen.add(EmpleadoProgramaResumenDTO.builder()
                        .id(p.getIdPrograma())
                        .name(p.getNombrePrograma())
                        .description(p.getDescripcionPrograma())
                        .status(nombreEstado)
                        .progress(progresoPct)
                        .deadline(p.getFechaFinEstimadaPrograma() != null ? p.getFechaFinEstimadaPrograma().format(DATE_FORMATTER) : "Sin fecha límite")
                        .daysLeft(diasRestantes)
                        .date(p.getFechaInicioPrograma() != null ? p.getFechaInicioPrograma().toString() : "")
                        .startDate(p.getFechaInicioPrograma() != null ? p.getFechaInicioPrograma().format(DATE_FORMATTER) : "")
                        .endDate(p.getFechaFinEstimadaPrograma() != null ? p.getFechaFinEstimadaPrograma().format(DATE_FORMATTER) : "")
                        .noIniciadoPorFecha(noIniciado)
                        .finalizadoPorFecha(finalizado)
                        .isClosed(isClosed)
                        .isArchived(isArchived)
                        .alertaDias(alertaDias)
                        .alertaUrgente(alertaUrgente)
                        .build());
            }
        }

        // Certificados obtenidos: incluye todos los programas completados históricos
        int certificados = (int) capacitadoProgramaRepository.findByCapacitadoIdCapacitado(capacitado.getIdCapacitado()).stream()
                .filter(cp -> cp.getEstadoCapacitadoPrograma() != null &&
                        "COMPLETADO".equalsIgnoreCase(cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP()) &&
                        cp.getPrograma() != null && cp.getPrograma().getFechaBajaPrograma() == null)
                .count();

        return EmpleadoDashboardDTO.builder()
                .programasCompletados(completados)
                .simulacionesPendientes(simsPendientes)
                .certificadosObtenidos(certificados)
                .programas(programasResumen)
                .build();
    }

    // =========================================================================
    // 4. DETALLE DE PROGRAMA PARA EL EMPLEADO (HU-106)
    // =========================================================================

    @Transactional
    public EmpleadoProgramaDetalleDTO obtenerDetalleProgramaEmpleado(Long programaId, Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        Capacitado capacitado = getCapacitadoParaUsuario(currentUser);

        CapacitadoPrograma cp = capacitadoProgramaRepository
                .findByProgramaIdProgramaAndCapacitadoIdCapacitadoAndFechaBajaCapacitadoPIsNull(programaId, capacitado.getIdCapacitado())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Programa no encontrado o no asignado a este empleado."));

        Programa p = cp.getPrograma();
        if (p == null || p.getFechaBajaPrograma() != null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Programa dado de baja o no disponible.");
        }

        boolean isProgramClosed = p.getEstadoPrograma() != null && ("CERRADO".equalsIgnoreCase(p.getEstadoPrograma().getCodigoEstadoPrograma()) || "ARCHIVADO".equalsIgnoreCase(p.getEstadoPrograma().getCodigoEstadoPrograma()));
        String nombreEstado = cp.getEstadoCapacitadoPrograma() != null
                ? cp.getEstadoCapacitadoPrograma().getNombreEstadoCP()
                : "Sin comenzar";
        if ("PENDIENTE".equalsIgnoreCase(nombreEstado) || "No iniciado".equalsIgnoreCase(nombreEstado)) {
            nombreEstado = "Sin comenzar";
        }
        boolean esCompletado = cp.getEstadoCapacitadoPrograma() != null &&
                "COMPLETADO".equalsIgnoreCase(cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP());

        if (isProgramClosed && !esCompletado) {
            nombreEstado = "Cerrado";
        }

        String coordinadorNombre = p.getCoordinadorProgramas() != null ? p.getCoordinadorProgramas().stream()
                .filter(cprog -> cprog.getFechaBajaCP() == null && cprog.getCoordinador() != null)
                .map(cprog -> {
                    Coordinador coord = cprog.getCoordinador();
                    String nom = coord.getNombreCoordinador() != null ? coord.getNombreCoordinador().trim() : "";
                    if (nom.toLowerCase().endsWith(" coordinador")) nom = nom.substring(0, nom.length() - 12).trim();
                    if ("Coordinador".equalsIgnoreCase(nom)) nom = "";
                    String ape = coord.getApellidoCoordinador() != null && !coord.getApellidoCoordinador().isBlank() && !"Coordinador".equalsIgnoreCase(coord.getApellidoCoordinador().trim())
                            ? coord.getApellidoCoordinador().trim() : "";
                    String full = (nom + (ape.isEmpty() ? "" : " " + ape)).trim();
                    if (full.isEmpty() && coord.getUsuario() != null) full = coord.getUsuario().getUsername();
                    return full;
                })
                .filter(s -> !s.isEmpty())
                .findFirst()
                .orElse("Sin asignar") : "Sin asignar";

        List<EmpleadoItemDetalleDTO> rawItems = new ArrayList<>();

        for (ProgramaCapacitacion pc : p.getProgramaCapacitaciones()) {
            if (pc.getFechaBajaPC() == null && pc.getCapacitacion() != null) {
                int extraIntentos = cp != null ? cp.getIntentosAdicionales("pc_" + pc.getIdProgramaCapacitacion()) : 0;
                int maxIntentos = (pc.getMaxIntentosPC() != null ? pc.getMaxIntentosPC() : 3) + extraIntentos;
                List<IntentoCapacitacionCapacitado> intentos = intentoCapacitacionCapacitadoRepository
                        .findByProgramaCapacitacionIdProgramaCapacitacionAndCapacitadoIdCapacitadoAndFechaBajaIntentoCCIsNullOrderByNroDeIntentoDesc(pc.getIdProgramaCapacitacion(), capacitado.getIdCapacitado());

                int nroIntentos = intentos != null ? intentos.size() : 0;
                Float mejorNota = null;
                boolean aprobado = false;
                LocalDateTime ultimaFecha = null;

                if (intentos != null) {
                    for (IntentoCapacitacionCapacitado icc : intentos) {
                        if (icc.getNotaIntento() != null) {
                            float puntaje = icc.getNotaIntento();
                            if (mejorNota == null || puntaje > mejorNota) {
                                mejorNota = puntaje;
                            }
                        }
                        if (icc.getEstadoIntentoCapacitacionCapacitado() != null &&
                                "APROBADO".equalsIgnoreCase(icc.getEstadoIntentoCapacitacionCapacitado().getCodigoEstadoIntentoCC())) {
                            aprobado = true;
                        }
                        if (icc.getFechaInicioIntentoCC() != null && (ultimaFecha == null || icc.getFechaInicioIntentoCC().isAfter(ultimaFecha))) {
                            ultimaFecha = icc.getFechaInicioIntentoCC();
                        }
                    }
                }

                if (intentos != null && !intentos.isEmpty()) {
                    // El estado y nota se derivan de los intentos reales registrados
                } else if (esCompletado) {
                    aprobado = true;
                    if (nroIntentos == 0) nroIntentos = 1;
                    if (mejorNota == null) mejorNota = cp.getNotaSimulacion() != null ? cp.getNotaSimulacion() : 100.0f;
                }

                String itemStatus;
                if (aprobado) {
                    itemStatus = "aprobado";
                } else if (nroIntentos >= maxIntentos) {
                    itemStatus = "agotado";
                } else if (nroIntentos > 0) {
                    itemStatus = "en progreso";
                } else {
                    itemStatus = "pendiente";
                }
                Capacitacion capItem = pc.getCapacitacion();
                if (intentos != null && !intentos.isEmpty()) {
                    for (IntentoCapacitacionCapacitado icc : intentos) {
                        if (icc.getCapacitacion() != null) {
                            capItem = icc.getCapacitacion();
                            break;
                        }
                    }
                }

                rawItems.add(EmpleadoItemDetalleDTO.builder()
                        .id(pc.getIdProgramaCapacitacion())
                        .itemId(capItem.getIdCapacitacion())
                        .type("simulation")
                        .name(capItem.getNombreCapacitacion())
                        .order(pc.getOrdenPC() != null ? pc.getOrdenPC() : 0)
                        .isMandatory(Boolean.TRUE.equals(pc.getObligatoriaPC()))
                        .status(itemStatus)
                        .attempts(nroIntentos)
                        .maxAttempts(maxIntentos)
                        .bestScore(mejorNota)
                        .locked(false)
                        .lastAttemptDate(ultimaFecha != null ? ultimaFecha.format(DATE_FORMATTER) : (esCompletado && cp.getFechaFinCapacitadoP() != null ? cp.getFechaFinCapacitadoP().format(DATE_FORMATTER) : null))
                        .build());
            }
        }

        for (ProgramaExamen pe : p.getProgramaExamenes()) {
            if (pe.getFechaBajaPE() == null && pe.getExamen() != null) {
                int extraIntentos = cp != null ? cp.getIntentosAdicionales("pe_" + pe.getIdProgramaExamen()) : 0;
                int maxIntentos = (pe.getMaxIntentosProgramaExamen() != null ? pe.getMaxIntentosProgramaExamen() : 3) + extraIntentos;
                List<IntentoExamenCapacitado> intentos = intentoExamenCapacitadoRepository
                        .findByProgramaExamenIdProgramaExamenAndCapacitadoIdCapacitadoAndFechaBajaIECIsNullOrderByNumeroIntentoExamenDesc(pe.getIdProgramaExamen(), capacitado.getIdCapacitado());

                int nroIntentos = intentos != null ? intentos.size() : 0;
                Float mejorNota = null;
                boolean aprobado = false;
                LocalDateTime ultimaFecha = null;

                if (intentos != null) {
                    for (IntentoExamenCapacitado iec : intentos) {
                        if (iec.getResultadoIntentoExamen() != null && iec.getResultadoIntentoExamen().getPuntajeResultadoIntentoExamen() != null) {
                            float puntaje = iec.getResultadoIntentoExamen().getPuntajeResultadoIntentoExamen();
                            if (mejorNota == null || puntaje > mejorNota) {
                                mejorNota = puntaje;
                            }
                        }
                        if (iec.getEstadoIntentoExamen() != null &&
                                "APROBADO".equalsIgnoreCase(iec.getEstadoIntentoExamen().getCodigoEstadoIntentoExamen())) {
                            aprobado = true;
                        }
                        if (iec.getFechaInicioIEC() != null && (ultimaFecha == null || iec.getFechaInicioIEC().isAfter(ultimaFecha))) {
                            ultimaFecha = iec.getFechaInicioIEC();
                        }
                    }
                }

                if (intentos != null && !intentos.isEmpty()) {
                    // El estado y nota se derivan de los intentos reales registrados
                } else if (esCompletado) {
                    aprobado = true;
                    if (nroIntentos == 0) nroIntentos = 1;
                    if (mejorNota == null) mejorNota = cp.getNotaExamen() != null ? cp.getNotaExamen() : 100.0f;
                }

                String itemStatus;
                if (aprobado) {
                    itemStatus = "aprobado";
                } else if (nroIntentos >= maxIntentos) {
                    itemStatus = "agotado";
                } else if (nroIntentos > 0) {
                    itemStatus = "en progreso";
                } else {
                    itemStatus = "pendiente";
                }

                rawItems.add(EmpleadoItemDetalleDTO.builder()
                        .id(pe.getIdProgramaExamen())
                        .itemId(pe.getExamen().getIdExamen())
                        .type("exam")
                        .name(pe.getExamen().getNombreExamen())
                        .order(pe.getOrdenProgramaExamen() != null ? pe.getOrdenProgramaExamen() : 0)
                        .isMandatory(Boolean.TRUE.equals(pe.getObligatorioProgramaExamen()))
                        .status(itemStatus)
                        .attempts(nroIntentos)
                        .maxAttempts(maxIntentos)
                        .bestScore(mejorNota)
                        .locked(false)
                        .lastAttemptDate(ultimaFecha != null ? ultimaFecha.format(DATE_FORMATTER) : (esCompletado && cp.getFechaFinCapacitadoP() != null ? cp.getFechaFinCapacitadoP().format(DATE_FORMATTER) : null))
                        .build());
            }
        }

        // Ordenar secuencialmente por orden
        rawItems.sort(Comparator.comparingInt(EmpleadoItemDetalleDTO::getOrder));

        // Calcular bloqueo secuencial
        List<EmpleadoItemDetalleDTO> finalItems = new ArrayList<>();
        boolean previousItemCompleted = true;
        int totalObligatorios = 0;
        int obligatoriosAprobados = 0;
        boolean aplicarSecuencia = p.getRendicionSecuencial() == null || Boolean.TRUE.equals(p.getRendicionSecuencial());
        boolean permitirReintentar = p.getPermitirReintentarAprobados() == null || Boolean.TRUE.equals(p.getPermitirReintentarAprobados());

        for (EmpleadoItemDetalleDTO item : rawItems) {
            boolean isLocked = false;
            String lockReason = null;

            if (isProgramClosed && !"aprobado".equalsIgnoreCase(item.getStatus())) {
                isLocked = true;
                lockReason = "El programa ha sido cerrado por la administración.";
            } else if (aplicarSecuencia && !previousItemCompleted && !esCompletado) {
                isLocked = true;
                lockReason = "Completa el módulo anterior primero";
            }

            if (item.isMandatory()) {
                totalObligatorios++;
                if ("aprobado".equalsIgnoreCase(item.getStatus())) {
                    obligatoriosAprobados++;
                }
            }

            boolean isCurrentCompleted = "aprobado".equalsIgnoreCase(item.getStatus());
            if (item.isMandatory() && !isCurrentCompleted) {
                previousItemCompleted = false;
            }

            finalItems.add(item.toBuilder()
                    .locked(isLocked)
                    .lockReason(lockReason)
                    .build());
        }

        int totalItems = rawItems.size();
        int itemsAprobados = 0;
        for (EmpleadoItemDetalleDTO item : rawItems) {
            if ("aprobado".equalsIgnoreCase(item.getStatus())) {
                itemsAprobados++;
            }
        }

        int progresoPct = esCompletado ? 100 : (totalItems > 0 ? Math.round(((float) itemsAprobados / totalItems) * 100) : 0);

        Long diasRestantes = null;
        if (p.getFechaFinEstimadaPrograma() != null) {
            diasRestantes = ChronoUnit.DAYS.between(LocalDate.now(), p.getFechaFinEstimadaPrograma());
        }

        LocalDate today = LocalDate.now();
        boolean noIniciado = p.getFechaInicioPrograma() != null && today.isBefore(p.getFechaInicioPrograma());
        boolean finalizado = p.getFechaFinEstimadaPrograma() != null && today.isAfter(p.getFechaFinEstimadaPrograma());

        return EmpleadoProgramaDetalleDTO.builder()
                .id(p.getIdPrograma())
                .name(p.getNombrePrograma())
                .description(p.getDescripcionPrograma())
                .status(nombreEstado)
                .progress(progresoPct)
                .overallProgress(progresoPct)
                .coordinator(coordinadorNombre)
                .deadline(p.getFechaFinEstimadaPrograma() != null ? p.getFechaFinEstimadaPrograma().format(DATE_FORMATTER) : "Sin fecha límite")
                .endDate(p.getFechaFinEstimadaPrograma() != null ? p.getFechaFinEstimadaPrograma().format(DATE_FORMATTER) : "")
                .daysLeft(diasRestantes)
                .startDate(p.getFechaInicioPrograma() != null ? p.getFechaInicioPrograma().format(DATE_FORMATTER) : "")
                .noIniciadoPorFecha(noIniciado)
                .finalizadoPorFecha(finalizado)
                .isClosed(isProgramClosed)
                .programaCerrado(isProgramClosed)
                .certificateAvailable(esCompletado)
                .finalScore(cp.getNotaFinalCapacitadoP())
                .examScore(cp.getNotaExamen())
                .simulationScore(cp.getNotaSimulacion())
                .rendicionSecuencial(aplicarSecuencia)
                .permitirReintentarAprobados(permitirReintentar)
                .items(finalItems)
                .content(finalItems)
                .build();
    }

    private EstadoCapacitadoPrograma getOrCreateEstadoCapacitadoPrograma(String codigo, String nombre) {
        return estadoCapacitadoProgramaRepository.findByCodigoEstadoCP(codigo)
                .orElseGet(() -> estadoCapacitadoProgramaRepository.save(EstadoCapacitadoPrograma.builder()
                        .codigoEstadoCP(codigo)
                        .nombreEstadoCP(nombre)
                        .build()));
    }

    private AppUser getCurrentUser(Authentication authentication) {
        if (authentication == null) {
            throw new IllegalStateException("No hay un usuario autenticado en la sesión.");
        }
        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Usuario autenticado no encontrado en base de datos."));
    }

    private Capacitado getCapacitadoParaUsuario(AppUser currentUser) {
        if (currentUser == null) {
            throw new IllegalStateException("Usuario no encontrado en la sesión.");
        }
        return capacitadoRepository.findByUsuario(currentUser)
                .or(() -> capacitadoRepository.findByUsuarioId(currentUser.getId()))
                .or(() -> {
                    if (currentUser.getEmail() != null && !currentUser.getEmail().isBlank()) {
                        return capacitadoRepository.findByEmailCapacitado(currentUser.getEmail());
                    }
                    return java.util.Optional.empty();
                })
                .orElseGet(() -> {
                    String username = currentUser.getUsername() != null ? currentUser.getUsername() : "Usuario";
                    String email = currentUser.getEmail() != null && !currentUser.getEmail().isBlank()
                            ? currentUser.getEmail()
                            : username + "@empresa.com";

                    Capacitado c = Capacitado.builder()
                            .nombreCapacitado(username)
                            .apellidoCapacitado("")
                            .emailCapacitado(email)
                            .fechaAltaCapacitado(LocalDateTime.now())
                            .usuario(currentUser)
                            .empresa(currentUser.getEmpresa())
                            .build();
                    return capacitadoRepository.save(c);
                });
    }
}
