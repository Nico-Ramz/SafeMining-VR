package org.example.security.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.entity.*;
import org.example.repository.*;
import org.example.security.entity.AppUser;
import org.example.security.entity.Role;
import org.example.security.entity.UsuarioRol;
import org.example.security.repository.RoleRepository;
import org.example.security.repository.UserRepository;
import org.example.security.repository.UsuarioRolRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Inicializador masivo de datos para testing representativo, dashboards y demostraciones de negocio.
 * Diseñado con arquitectura limpia, integridad referencial y entidades de la industria minera e industrial.
 *
 * Estructura de credenciales para TODO usuario:
 * - Usuario: <nombre_usuario> en minúsculas (ej: carlos, mariana, federico, emanuel)
 * - Contraseña: <Nombre_usuario123@> (ej: Carlos123@, Mariana123@, Federico123@, Emanuel123@)
 */
@Component
@Order(5)
@RequiredArgsConstructor
@Slf4j
public class MockDataMassiveInitializer implements CommandLineRunner {

    private final EmpresaRepository empresaRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UsuarioRolRepository usuarioRolRepository;
    private final CapacitadoRepository capacitadoRepository;
    private final CoordinadorRepository coordinadorRepository;
    private final ProgramaRepository programaRepository;
    private final CapacitacionRepository capacitacionRepository;
    private final EntornoVRRepository entornoVRRepository;
    private final ObjetivosCapacitacionRepository objetivosCapacitacionRepository;
    private final CapacitacionObjetivosRepository capacitacionObjetivosRepository;
    private final CapacitacionEmpresaRepository capacitacionEmpresaRepository;
    private final ExamenRepository examenRepository;
    private final PreguntaRepository preguntaRepository;
    private final OpcionPreguntaRepository opcionPreguntaRepository;
    private final CapacitadoProgramaRepository capacitadoProgramaRepository;
    private final IntentoCapacitacionCapacitadoRepository intentoCCRepository;
    private final IntentoExamenCapacitadoRepository intentoExamenRepository;
    private final EstadoProgramaRepository estadoProgramaRepository;
    private final EstadoIntentoCapacitacionCapacitadoRepository estadoICCRepository;
    private final EstadoIntentoExamenRepository estadoIERepository;
    private final EstadoCapacitadoProgramaRepository estadoCPRepository;
    private final ProgramaCapacitacionRepository programaCapacitacionRepository;
    private final ProgramaExamenRepository programaExamenRepository;
    private final CoordinadorProgramaRepository coordinadorProgramaRepository;
    private final ObjetivosCapacitacionProgramaRepository objetivosCapacitacionProgramaRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // 1. Limpieza de datos ficticios antiguos generados con patrones obsoletos
        limpiarDatosFicticiosAntiguos();

        // 2. Control de idempotencia: Si ya existen las empresas representativas, omitir
        if (empresaRepository.findAll().stream()
                .anyMatch(e -> e.getRazonSocialEmpresa() != null && e.getRazonSocialEmpresa().contains("Barrick Veladero"))) {
            log.info("MockDataMassiveInitializer: Los datos representativos de minería ya están cargados. Omitiendo.");
            return;
        }

        log.info("MockDataMassiveInitializer: Iniciando sembrado masivo de datos representativos del sector minero e industrial...");

        // 3. Roles del sistema
        Role roleCompany = roleRepository.findByName("ROLE_COMPANY").orElseThrow();
        Role roleCoordinator = roleRepository.findByName("ROLE_COORDINATOR").orElseThrow();
        Role roleUser = roleRepository.findByName("ROLE_USER").orElseThrow();

        // 4. Catálogos de estado
        EstadoPrograma estProgActivo = getOrCreateEstadoPrograma("ACTIVO", "Activo");
        EstadoPrograma estProgBorrador = getOrCreateEstadoPrograma("BORRADOR", "Borrador");
        EstadoPrograma estProgCerrado = getOrCreateEstadoPrograma("CERRADO", "Cerrado");
        EstadoPrograma estProgCompletado = getOrCreateEstadoPrograma("COMPLETADO", "Completado");

        EstadoCapacitadoPrograma estCpSinComenzar = getOrCreateEstadoCP("SIN_COMENZAR", "Sin comenzar");
        EstadoCapacitadoPrograma estCpEnProgreso = getOrCreateEstadoCP("EN_PROGRESO", "En progreso");
        EstadoCapacitadoPrograma estCpCompletado = getOrCreateEstadoCP("COMPLETADO", "Completado");
        EstadoCapacitadoPrograma estCpFallado = getOrCreateEstadoCP("FALLADO", "Fallado");

        EstadoIntentoCapacitacionCapacitado estIccAprobado = getOrCreateEstadoICC("APROBADO", "Aprobado");
        EstadoIntentoCapacitacionCapacitado estIccReprobado = getOrCreateEstadoICC("REPROBADO", "Reprobado");

        EstadoIntentoExamen estIeAprobado = getOrCreateEstadoIE("APROBADO", "Aprobado");
        EstadoIntentoExamen estIeReprobado = getOrCreateEstadoIE("REPROBADO", "Reprobado");

        // 5. Catálogo extendido de Simulaciones VR y métricas
        List<Capacitacion> todasSimulaciones = seedSimulacionesVRExtra();

        // 6. Banco extendido de Exámenes teóricos y preguntas técnicas
        List<Examen> todosExamenes = seedExamenesExtra();

        // 7. Sembrar las 12 Empresas Representativas con personal, programas, métricas e historial
        seedEmpresasConUsuariosYProgramas(
                roleCompany, roleCoordinator, roleUser,
                estProgActivo, estProgBorrador, estProgCerrado, estProgCompletado,
                estCpSinComenzar, estCpEnProgreso, estCpCompletado, estCpFallado,
                estIccAprobado, estIccReprobado,
                estIeAprobado, estIeReprobado,
                todasSimulaciones, todosExamenes
        );

        log.info("MockDataMassiveInitializer: Sembrado masivo completado exitosamente.");
    }

    /**
     * Construye la contraseña estricta siguiendo la regla requerida:
     * Nombre_usuario con la primera letra mayúscula + "123@"
     * Ejemplo: "lucia" -> "Lucia123@", "carlos" -> "Carlos123@"
     */
    private String buildPassword(String username) {
        if (username == null || username.isBlank()) {
            return "Seguridad123@";
        }
        String trimmed = username.trim();
        return Character.toUpperCase(trimmed.charAt(0)) + trimmed.substring(1) + "123@";
    }

    /**
     * Crea o recupera un usuario asignándole credenciales estrictas, correo corporativo y rol.
     */
    private AppUser getOrCreateUser(String username, String domain, Empresa empresa, Role role) {
        String rawPassword = buildPassword(username);
        AppUser user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            user = new AppUser();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(rawPassword));
            user.setEmail(username + "@" + domain);
            user.setEmpresa(empresa);
            user.setFechaHoraBaja(null);
            user = userRepository.save(user);

            UsuarioRol ur = UsuarioRol.builder()
                    .usuario(user)
                    .role(role)
                    .fechaAsignacion(LocalDateTime.now())
                    .fechaBaja(null)
                    .build();
            usuarioRolRepository.save(ur);
            user.getUsuarioRoles().add(ur);

            return user;
        } else {
            user.setPassword(passwordEncoder.encode(rawPassword));
            user.setFailedLoginAttempts(0);
            user.setLockoutTime(null);
            if (role != null) {
                user.addRole(role, null);
            }
            return userRepository.save(user);
        }
    }

    private Coordinador getOrCreateCoordinador(AppUser user, String nombre, String apellido, Empresa empresa) {
        return coordinadorRepository.findAll().stream()
                .filter(c -> c.getUsuario() != null && c.getUsuario().getId().equals(user.getId()))
                .findFirst()
                .orElseGet(() -> coordinadorRepository.save(Coordinador.builder()
                        .nombreCoordinador(nombre)
                        .apellidoCoordinador(apellido)
                        .emailCoordinador(user.getEmail())
                        .usuario(user)
                        .empresa(empresa)
                        .fechaAltaCoordinador(empresa.getFechaAltaEmpresa() != null ? empresa.getFechaAltaEmpresa().plusDays(2) : LocalDateTime.now())
                        .build()));
    }

    private Capacitado getOrCreateCapacitado(AppUser user, String nombre, String apellido, Empresa empresa) {
        return capacitadoRepository.findAll().stream()
                .filter(c -> c.getUsuario() != null && c.getUsuario().getId().equals(user.getId()))
                .findFirst()
                .orElseGet(() -> capacitadoRepository.save(Capacitado.builder()
                        .nombreCapacitado(nombre)
                        .apellidoCapacitado(apellido)
                        .emailCapacitado(user.getEmail())
                        .usuario(user)
                        .empresa(empresa)
                        .fechaAltaCapacitado(empresa.getFechaAltaEmpresa() != null ? empresa.getFechaAltaEmpresa().plusDays(5) : LocalDateTime.now())
                        .build()));
    }

    private void vincularEmpresaSimulacion(Capacitacion sim, Empresa emp) {
        boolean exists = capacitacionEmpresaRepository.findByEmpresaIdEmpresaAndFechaBajaCEIsNull(emp.getIdEmpresa()).stream()
                .anyMatch(ce -> ce.getCapacitacion() != null && ce.getCapacitacion().getIdCapacitacion().equals(sim.getIdCapacitacion()));
        if (!exists) {
            capacitacionEmpresaRepository.save(CapacitacionEmpresa.builder()
                    .capacitacion(sim)
                    .empresa(emp)
                    .fechaInicioCE(LocalDateTime.now())
                    .build());
        }
    }

    private void poblarObjetivosParaProgramaCapacitacion(ProgramaCapacitacion pc, Capacitacion sim) {
        List<CapacitacionObjetivos> cos = capacitacionObjetivosRepository
                .findByCapacitacionIdCapacitacionAndFechaBajaCapacitacionOIsNull(sim.getIdCapacitacion());
        for (CapacitacionObjetivos co : cos) {
            if (co.getObjetivoscapacitacion() != null) {
                ObjetivosCapacitacion oc = co.getObjetivoscapacitacion();
                objetivosCapacitacionProgramaRepository.save(ObjetivosCapacitacionPrograma.builder()
                        .programaCapacitacion(pc)
                        .objetivosCapacitacion(oc)
                        .pesoObjetivoCapacitacionPrograma(oc.getPesoObjetivoDefault() != null ? oc.getPesoObjetivoDefault() : 33.33f)
                        .esObligatorio(true)
                        .fechaAltaOCP(LocalDateTime.now())
                        .build());
            }
        }
    }

    private List<Capacitacion> seedSimulacionesVRExtra() {
        // SIM-004: Trabajos en Altura
        crearSimulacionSiNoExiste(
                "SIM-004",
                "Trabajos Seguros en Altura y Montaje Estructural",
                "Entrenamiento inmersivo en inspección de arnés paracaidista, instalación de líneas de vida, puntos de anclaje y prevención de caídas a distinto nivel.",
                "Intermedio", 15, "1.1", 80.0f,
                "VR_Trabajos_Altura_Planta_v1.unity",
                "Estructuras elevadas, pasarelas industriales y silos de molienda",
                List.of(
                        new MetricaData("Inspección Pre-Uso de Arnés y Cabo de Vida", "Verificación visual de costuras, mosquetones y absorbedor de impacto", 85.0f, 35.0f),
                        new MetricaData("Anclaje Doble y Factor de Caída", "Uso continuo del 100% de amarre en puntos certificados y factor de caída cero", 80.0f, 40.0f),
                        new MetricaData("Delimitación e Izaje de Herramientas", "Señalización perimetral inferior y sujeción de herramientas de mano", 75.0f, 25.0f)
                )
        );

        // SIM-005: Camión Fuera de Ruta
        crearSimulacionSiNoExiste(
                "SIM-005",
                "Operación Segura de Camión Fuera de Ruta y Maniobras en Rampa",
                "Conducción en circuito de mina a cielo abierto, control de pendientes, gestión de puntos ciegos y protocolo de descarga en botaderos.",
                "Avanzado", 25, "2.0", 85.0f,
                "VR_Camion_Extraccion_Haul_v2.unity",
                "Rampas mineras de alta montaña con visibilidad reducida y curvas pronunciadas",
                List.of(
                        new MetricaData("Inspección Pre-Operacional (Checklist de 360°)", "Comprobación de neumáticos gigantes, frenos retardadores y fluidos", 85.0f, 30.0f),
                        new MetricaData("Control de Velocidad y Distancia de Seguridad", "Mantenimiento de distancia de 50 metros en rampa y velocidad máxima de 25 km/h", 90.0f, 40.0f),
                        new MetricaData("Procedimiento de Aculatado en Botadero", "Alineación perpendicular al berma de seguridad y descarga controlada", 80.0f, 30.0f)
                )
        );

        // SIM-006: Manejo de Cianuro y Químicos
        crearSimulacionSiNoExiste(
                "SIM-006",
                "Control de Derrames de Sustancias Químicas y Protocolo Cianuro",
                "Protocolo de emergencia química en planta de lixiviación, colocación de traje encapsulado Nivel A, neutralización y primeros auxilios.",
                "Avanzado", 18, "1.3", 85.0f,
                "VR_Planta_Lixiviacion_Quimica_v1.unity",
                "Área de preparación de reactivos y tuberías de cianuro de sodio",
                List.of(
                        new MetricaData("Aislamiento y Alerta Inmediata", "Activación del pulsador de emergencia y corte de válvulas automáticas", 90.0f, 35.0f),
                        new MetricaData("Uso de EPP Autónomo Nivel A", "Colocación hermética de traje de protección química con equipo SCBA", 85.0f, 35.0f),
                        new MetricaData("Neutralización con Hipoclorito de Sodio", "Aplicación de reactivo neutralizador conforme a la Hoja de Seguridad", 80.0f, 30.0f)
                )
        );

        // SIM-007: Desatado de Rocas (Acuñadura)
        crearSimulacionSiNoExiste(
                "SIM-007",
                "Desatado Manual de Rocas (Acuñadura) y Fortificación Subterránea",
                "Técnica de percusión y escucha para identificar roca suelta en techos y hastiales de galerías, posicionamiento ergonómico seguro y escape.",
                "Intermedio", 12, "1.5", 80.0f,
                "VR_Desatado_Acunadura_Mina_v1.unity",
                "Frente de avance recién volado con presencia de bloques inestables y agua subterránea",
                List.of(
                        new MetricaData("Identificación y Sondeo de Roca Floja", "Detección sonora de huecos usando barretilla de aluminio de 8 pies", 85.0f, 40.0f),
                        new MetricaData("Postura Segura y Línea de Fuga", "Ubicación bajo techo seguro fortificado y despeje de ruta de escape", 85.0f, 35.0f),
                        new MetricaData("Secuencia de Acuñadura de Techo a Pared", "Ejecución de saneamiento progresivo desde zona segura hacia el frente", 75.0f, 25.0f)
                )
        );

        // SIM-008: Seguridad Eléctrica y Arc Flash
        crearSimulacionSiNoExiste(
                "SIM-008",
                "Seguridad en Maniobras Eléctricas y Prevención de Arco Eléctrico",
                "Procedimiento de apertura de seccionadores en media tensión (13.2 kV), uso de traje Arc Flash cal/cm2 y prueba de ausencia de tensión.",
                "Avanzado", 15, "1.0", 90.0f,
                "VR_Subestacion_ArcFlash_v2.unity",
                "Sala de distribución eléctrica de mina y celdas de alimentación principal",
                List.of(
                        new MetricaData("Equipamiento de Protección Arc Flash", "Selección de escafandra, guantes dieléctricos Clase 2 y traje 40 cal/cm2", 95.0f, 30.0f),
                        new MetricaData("Verificación de Tensión Cero con Pértiga", "Comprobación de detector acústico-óptico antes y después del ensayo", 90.0f, 40.0f),
                        new MetricaData("Instalación de Puesta a Tierra y Cortocircuito", "Colocación de equipo de aterramiento temporal en barras de carga", 85.0f, 30.0f)
                )
        );

        return capacitacionRepository.findAll();
    }

    private static class MetricaData {
        String nombre;
        String desc;
        float umbral;
        float peso;
        MetricaData(String nombre, String desc, float umbral, float peso) {
            this.nombre = nombre;
            this.desc = desc;
            this.umbral = umbral;
            this.peso = peso;
        }
    }

    private void crearSimulacionSiNoExiste(String cod, String nombre, String desc, String dificultad,
                                          int tiempo, String versionTxt, float umbral,
                                          String escena, String nombreEntorno, List<MetricaData> metricas) {
        boolean exists = capacitacionRepository.findAll().stream()
                .anyMatch(c -> cod.equalsIgnoreCase(c.getCodCapacitacion()));
        if (exists) return;

        EntornoVR entorno = entornoVRRepository.save(EntornoVR.builder()
                .escenaUnity(escena)
                .nombre(nombreEntorno)
                .creadoEn(LocalDateTime.now())
                .build());

        Capacitacion sim = capacitacionRepository.save(Capacitacion.builder()
                .codCapacitacion(cod)
                .nombreCapacitacion(nombre)
                .descripcionCapacitacion(desc)
                .dificultadCapacitacion(dificultad)
                .tiempoLimiteCapacitacion(tiempo)
                .versionActualCapacitacion(1)
                .versionTexto(versionTxt)
                .umbralAprobacionCapacitacion(umbral)
                .fechaAltaCapacitacion(LocalDateTime.now())
                .entornovr(List.of(entorno))
                .build());

        entorno.setCapacitacion(sim);
        entornoVRRepository.save(entorno);

        for (MetricaData md : metricas) {
            ObjetivosCapacitacion obj = objetivosCapacitacionRepository.save(ObjetivosCapacitacion.builder()
                    .enunciadoOC(md.nombre)
                    .descripcionOC(md.desc)
                    .umbralObjetivo(md.umbral)
                    .pesoObjetivoDefault(md.peso)
                    .fechaInicioOC(LocalDateTime.now())
                    .build());

            capacitacionObjetivosRepository.save(CapacitacionObjetivos.builder()
                    .capacitacion(sim)
                    .objetivoscapacitacion(obj)
                    .build());
        }
    }

    private List<Examen> seedExamenesExtra() {
        // Examen 1: Trabajo en Altura
        crearExamenSiNoExiste(
                "Evaluación Integral de Trabajo Seguro en Altura y Andamios",
                "Evaluación sobre cálculo de factor de caída, inspección de arneses según norma IRAM 3622-1 y procedimientos de rescate en suspensión.",
                "Altura",
                15,
                List.of(
                        new PreguntaConfig(
                                "¿Cuál es el valor recomendado del 'Factor de Caída' en trabajos con sistemas personales de detención de caídas?",
                                "Altura",
                                List.of(
                                        new OpcionData("Factor 0 o idealmente menor a 1, manteniendo el punto de anclaje siempre por encima de la cabeza.", true),
                                        new OpcionData("Factor 3, sin importar la altura del anclaje respecto al arnés.", false),
                                        new OpcionData("Factor 5 si se utiliza cabo de vida doble.", false),
                                        new OpcionData("No existe límite si el arnés cuenta con sello IRAM.", false)
                                )
                        ),
                        new PreguntaConfig(
                                "¿A partir de qué altura sobre el nivel del suelo se considera obligatoria la protección contra caídas en faena minera?",
                                "Normativa",
                                List.of(
                                        new OpcionData("1.80 metros (o 1.50 metros en bordes desprotegidos y andamios).", true),
                                        new OpcionData("5.00 metros exclusivamente.", false),
                                        new OpcionData("10.00 metros si el suelo es de hormigón.", false),
                                        new OpcionData("Solo en trabajos sobre cubiertas de chapa.", false)
                                )
                        ),
                        new PreguntaConfig(
                                "¿Cuál es el tiempo máximo recomendado antes de rescatar a un trabajador suspendido en un arnés para prevenir el trauma por suspensión?",
                                "Emergencia",
                                List.of(
                                        new OpcionData("Menos de 15 minutos, utilizando correas de alivio de suspensión inmediatamente.", true),
                                        new OpcionData("2 horas si el trabajador está consciente.", false),
                                        new OpcionData("No hay límite médico si no existen heridas sangrantes.", false),
                                        new OpcionData("Al término de la jornada habitual de trabajo.", false)
                                )
                        )
                )
        );

        // Examen 2: Camión Fuera de Ruta
        crearExamenSiNoExiste(
                "Certificación de Operación de Camiones Fuera de Ruta y Seguridad Vial",
                "Control de conocimientos de normas de tránsito minero, prioridades de paso, frenado retardador y distancia entre equipos pesados.",
                "Operación",
                20,
                List.of(
                        new PreguntaConfig(
                                "¿Qué equipo tiene siempre la máxima prioridad de paso absoluta en caminos y rampas de una mina a cielo abierto?",
                                "Tránsito",
                                List.of(
                                        new OpcionData("Las ambulancias y vehículos de brigada de rescate con balizas y sirenas de emergencia activadas.", true),
                                        new OpcionData("Los camiones de extracción vacíos que ascienden por la rampa.", false),
                                        new OpcionData("Las palas cargadoras de producción en traslado.", false),
                                        new OpcionData("Las camionetas de supervisión general.", false)
                                )
                        ),
                        new PreguntaConfig(
                                "En caso de falla total del sistema de frenos de servicio en rampa descendente de un camión minero, ¿cuál es la maniobra adecuada?",
                                "Operación",
                                List.of(
                                        new OpcionData("Aplicar freno retardador y freno dinámico de emergencia e ingresar inmediatamente a la rampa de escape.", true),
                                        new OpcionData("Apagar el motor de inmediato y saltar fuera de la cabina.", false),
                                        new OpcionData("Girar el volante bruscamente contra el talud de roca sin reducir velocidad.", false),
                                        new OpcionData("Poner la transmisión en neutro y esperar que se detenga por fricción.", false)
                                )
                        ),
                        new PreguntaConfig(
                                "¿Cuál es la distancia mínima de seguimiento obligatoria entre dos camiones de acarreo fuera de ruta en rampa?",
                                "Distancias",
                                List.of(
                                        new OpcionData("50 metros en condiciones secas normales y 100 metros con lluvia, hielo o barro.", true),
                                        new OpcionData("5 metros para aprovechar la visibilidad del equipo delantero.", false),
                                        new OpcionData("15 metros únicamente si se circula a baja velocidad.", false),
                                        new OpcionData("No hay distancia obligatoria si ambos operadores se comunican por radio.", false)
                                )
                        )
                )
        );

        // Examen 3: Manejo de Cianuro y Químicos
        crearExamenSiNoExiste(
                "Examen de Manejo de Sustancias Químicas y Protocolo Cianuro",
                "Evaluación de procedimientos de seguridad con cianuro de sodio, Hojas de Seguridad (HDS), almacenamiento y neutralización de vertidos.",
                "Químicos",
                20,
                List.of(
                        new PreguntaConfig(
                                "¿Cuál es el valor de pH que debe mantenerse obligatoriamente en las soluciones de lixiviación para evitar la formación de gas cianhídrico (HCN)?",
                                "Química",
                                List.of(
                                        new OpcionData("pH alcalino superior a 10.5 (idealmente entre 10.5 y 11.5).", true),
                                        new OpcionData("pH ácido inferior a 4.0.", false),
                                        new OpcionData("pH neutro exacto de 7.0.", false),
                                        new OpcionData("El pH no influye en la formación de gases tóxicos.", false)
                                )
                        ),
                        new PreguntaConfig(
                                "¿Cuál es el antídoto específico de primera línea que debe estar disponible en la sala médica minera ante intoxicación por cianuro?",
                                "Salud",
                                List.of(
                                        new OpcionData("Hidroxocobalamina (Cyanokit) o nitrito de sodio combinado con tiosulfato de sodio.", true),
                                        new OpcionData("Aspirina efervescente con abundante agua.", false),
                                        new OpcionData("Solución salina intravenosa simple sin medicación.", false),
                                        new OpcionData("Paracetamol comprimidos de 1 gramo.", false)
                                )
                        ),
                        new PreguntaConfig(
                                "Ante el derrame de una bolsa de briquetas de cianuro sólido en el piso seco de planta, ¿qué acción está TERMINANTEMENTE PROHIBIDA?",
                                "Emergencia",
                                List.of(
                                        new OpcionData("Arrojar agua a presión o soluciones ácidas, ya que liberan gas cianhídrico letal inmediatamente.", true),
                                        new OpcionData("Utilizar palas antichispas de bronce o plástico.", false),
                                        new OpcionData("Recoger el material en recipientes herméticos identificados.", false),
                                        new OpcionData("Barrer en seco utilizando protección respiratoria adecuada.", false)
                                )
                        )
                )
        );

        // Examen 4: Desatado y Geomecánica
        crearExamenSiNoExiste(
                "Evaluación de Desatado de Rocas y Sostenimiento con Shotcrete",
                "Conocimientos geomecánicos prácticos sobre acuñadura, fallas de macizo rocoso, pernos de anclaje y aplicación de hormigón proyectado.",
                "Geomecánica",
                15,
                List.of(
                        new PreguntaConfig(
                                "¿Qué tipo de sonido produce una roca inestable al ser percutida con la punta de una barretilla de acuñar?",
                                "Geomecánica",
                                List.of(
                                        new OpcionData("Un sonido sordo o hueco ('a tambor'), que indica discontinuidad o fractura detrás del bloque.", true),
                                        new OpcionData("Un sonido metálico claro y agudo, idéntico a una campana.", false),
                                        new OpcionData("La roca inestable no produce ningún sonido al ser golpeada.", false),
                                        new OpcionData("Un zumbido continuo de baja frecuencia.", false)
                                )
                        ),
                        new PreguntaConfig(
                                "¿Cuál es la regla de oro de posicionamiento que debe respetar el operador durante la acuñadura manual de techos?",
                                "Operación",
                                List.of(
                                        new OpcionData("Ubicarse siempre bajo techo seguro previamente fortificado, acuñando hacia adelante en ángulo de 45°.", true),
                                        new OpcionData("Pararse directamente debajo del bloque que se pretende soltar para hacer mejor palanca.", false),
                                        new OpcionData("Acuñar mirando fijamente al suelo sin observar la caída del bloque.", false),
                                        new OpcionData("Trabajar de espaldas a la galería sin vía de escape despejada.", false)
                                )
                        ),
                        new PreguntaConfig(
                                "¿Cuál es la función principal de la malla electrosoldada combinada con pernos helicoidales en galerías subterráneas?",
                                "Fortificación",
                                List.of(
                                        new OpcionData("Contener los bloques rocosos menores fracturados y distribuir la carga hacia los pernos de anclaje.", true),
                                        new OpcionData("Mejorar la reflectividad de la luz y servir como soporte de cables eléctricos.", false),
                                        new OpcionData("Evitar filtraciones de humedad y condensación de aire.", false),
                                        new OpcionData("Eliminar la necesidad de monitoreo de convergencia en la galería.", false)
                                )
                        )
                )
        );

        // Examen 5: Seguridad Eléctrica
        crearExamenSiNoExiste(
                "Control Teórico de Seguridad Eléctrica y Reglas de Oro (NFPA 70E)",
                "Evaluación sobre las Cinco Reglas de Oro de seguridad eléctrica, cálculo del límite de aproximación y maniobras en media tensión.",
                "Electricidad",
                20,
                List.of(
                        new PreguntaConfig(
                                "¿Cuál es la secuencia correcta de las 'Cinco Reglas de Oro' para trabajar sin tensión en instalaciones eléctricas?",
                                "Reglas de Oro",
                                List.of(
                                        new OpcionData("1. Corte visible, 2. Bloqueo y enclavamiento, 3. Verificación de ausencia de tensión, 4. Puesta a tierra y en cortocircuito, 5. Señalización.", true),
                                        new OpcionData("1. Señalización, 2. Encendido del interruptor, 3. Verificación manual, 4. Corte, 5. Puesta a tierra.", false),
                                        new OpcionData("1. Puesta a tierra, 2. Corte visible, 3. Restablecer corriente, 4. Medir tensión, 5. Desbloquear.", false),
                                        new OpcionData("1. Cortar cables, 2. Avisar verbalmente, 3. Medir temperatura, 4. Conectar fusible, 5. Finalizar.", false)
                                )
                        ),
                        new PreguntaConfig(
                                "¿Por qué es obligatorio probar el detector de ausencia de tensión en una fuente conocida ANTES y DESPUÉS de la maniobra?",
                                "Instrumental",
                                List.of(
                                        new OpcionData("Para verificar el funcionamiento del instrumento y descartar falsos negativos por batería o daño interno.", true),
                                        new OpcionData("Para calibrar el tono de color del led indicador.", false),
                                        new OpcionData("Para calentar la resistencia interna del sensor.", false),
                                        new OpcionData("No es necesario si el equipo tiene certificado de calibración vigente.", false)
                                )
                        ),
                        new PreguntaConfig(
                                "En presencia de una persona sufriendo una electrocución por contacto con un conductor de media tensión, ¿cuál es la primera acción?",
                                "Primeros Auxilios",
                                List.of(
                                        new OpcionData("Desconectar la fuente de alimentación principal o separar a la víctima usando pértiga aislante adecuada, sin contacto directo.", true),
                                        new OpcionData("Tomar inmediatamente a la víctima con las manos desnudas para apartarla del cable.", false),
                                        new OpcionData("Arrojar agua con manguera para disipar la carga residual.", false),
                                        new OpcionData("Esperar a que la víctima se despegue del conductor por reflejo muscular.", false)
                                )
                        )
                )
        );

        return examenRepository.findAll();
    }

    private static class OpcionData {
        String texto;
        boolean correcta;
        OpcionData(String texto, boolean correcta) {
            this.texto = texto;
            this.correcta = correcta;
        }
    }

    private static class PreguntaConfig {
        String enunciado;
        String categoria;
        List<OpcionData> opciones;
        PreguntaConfig(String enunciado, String categoria, List<OpcionData> opciones) {
            this.enunciado = enunciado;
            this.categoria = categoria;
            this.opciones = opciones;
        }
    }

    private void crearExamenSiNoExiste(String nombre, String desc, String categoria, int tiempo, List<PreguntaConfig> preguntas) {
        boolean exists = examenRepository.findAll().stream()
                .anyMatch(e -> nombre.equalsIgnoreCase(e.getNombreExamen()));
        if (exists) return;

        Examen examen = examenRepository.save(Examen.builder()
                .nombreExamen(nombre)
                .descripcionExamen(desc)
                .categoriaExamen(categoria)
                .activoExamen(true)
                .tiempoLimiteExamen(tiempo)
                .versionExamen(1)
                .ordenAleatorio(true)
                .build());

        for (PreguntaConfig pc : preguntas) {
            Pregunta preg = preguntaRepository.save(Pregunta.builder()
                    .enunciadoPregunta(pc.enunciado)
                    .categoria(pc.categoria)
                    .build());

            for (OpcionData od : pc.opciones) {
                opcionPreguntaRepository.save(OpcionPregunta.builder()
                        .pregunta(preg)
                        .textoOpcionPregunta(od.texto)
                        .esCorrecta(od.correcta)
                        .build());
            }

            int orden = examen.getExamenPreguntas().size() + 1;
            ExamenPregunta ep = ExamenPregunta.builder()
                    .examen(examen)
                    .pregunta(preg)
                    .ordenExamenPregunta(orden)
                    .ponderacionExamenPregunta(100.0f / preguntas.size())
                    .fechaInicioExamenPregunta(LocalDateTime.now())
                    .build();

            examen.getExamenPreguntas().add(ep);
        }
        examenRepository.save(examen);
    }

    // ==========================================
    // DEFINICIÓN Y SIEMBRA DE EMPRESAS REALES
    // ==========================================

    private static class PersonaInfo {
        String username;
        String nombre;
        String apellido;
        PersonaInfo(String username, String nombre, String apellido) {
            this.username = username;
            this.nombre = nombre;
            this.apellido = apellido;
        }
    }

    private static class ProgramaConfig {
        String nombre;
        String descripcion;
        String estado; // "ACTIVO", "COMPLETADO", "BORRADOR", "CERRADO"
        int diasInicio;
        int diasFin;
        int simOffset;
        int examOffset;
        ProgramaConfig(String nombre, String descripcion, String estado, int diasInicio, int diasFin, int simOffset, int examOffset) {
            this.nombre = nombre;
            this.descripcion = descripcion;
            this.estado = estado;
            this.diasInicio = diasInicio;
            this.diasFin = diasFin;
            this.simOffset = simOffset;
            this.examOffset = examOffset;
        }
    }

    private static class EmpresaTemplate {
        String razonSocial;
        String nombreComercial;
        String cuit;
        String email;
        String domain;
        PersonaInfo admin;
        List<PersonaInfo> coordinadores;
        List<PersonaInfo> capacitados;
        List<ProgramaConfig> programas;

        EmpresaTemplate(String razonSocial, String nombreComercial, String cuit, String email, String domain,
                        PersonaInfo admin, List<PersonaInfo> coordinadores, List<PersonaInfo> capacitados, List<ProgramaConfig> programas) {
            this.razonSocial = razonSocial;
            this.nombreComercial = nombreComercial;
            this.cuit = cuit;
            this.email = email;
            this.domain = domain;
            this.admin = admin;
            this.coordinadores = coordinadores;
            this.capacitados = capacitados;
            this.programas = programas;
        }
    }

    private void seedEmpresasConUsuariosYProgramas(
            Role roleCompany, Role roleCoordinator, Role roleUser,
            EstadoPrograma estProgActivo, EstadoPrograma estProgBorrador, EstadoPrograma estProgCerrado, EstadoPrograma estProgCompletado,
            EstadoCapacitadoPrograma estCpSinComenzar, EstadoCapacitadoPrograma estCpEnProgreso, EstadoCapacitadoPrograma estCpCompletado, EstadoCapacitadoPrograma estCpFallado,
            EstadoIntentoCapacitacionCapacitado estIccAprobado, EstadoIntentoCapacitacionCapacitado estIccReprobado,
            EstadoIntentoExamen estIeAprobado, EstadoIntentoExamen estIeReprobado,
            List<Capacitacion> todasSimulaciones, List<Examen> todosExamenes
    ) {
        List<EmpresaTemplate> templates = buildEmpresasTemplates();
        Random random = new java.security.SecureRandom();
        LocalDateTime now = LocalDateTime.now();

        for (int empIdx = 0; empIdx < templates.size(); empIdx++) {
            EmpresaTemplate t = templates.get(empIdx);

            // 1. Guardar Empresa
            Empresa emp = empresaRepository.save(Empresa.builder()
                    .razonSocialEmpresa(t.razonSocial)
                    .nombreComercial(t.nombreComercial)
                    .cuitEmpresa(t.cuit)
                    .mailEmpresa(t.email)
                    .fechaAltaEmpresa(now.minusDays(180 + random.nextInt(180)))
                    .build());

            // Vincular todas las simulaciones a esta empresa
            for (Capacitacion sim : todasSimulaciones) {
                vincularEmpresaSimulacion(sim, emp);
            }

            // 2. Admin Empresa
            AppUser adminUser = getOrCreateUser(t.admin.username, t.domain, emp, roleCompany);

            // 3. Coordinadores
            List<Coordinador> coords = new ArrayList<>();
            for (PersonaInfo cInfo : t.coordinadores) {
                AppUser cUser = getOrCreateUser(cInfo.username, t.domain, emp, roleCoordinator);
                coords.add(getOrCreateCoordinador(cUser, cInfo.nombre, cInfo.apellido, emp));
            }

            // 4. Capacitados
            List<Capacitado> capacitados = new ArrayList<>();
            for (PersonaInfo capInfo : t.capacitados) {
                AppUser capUser = getOrCreateUser(capInfo.username, t.domain, emp, roleUser);
                capacitados.add(getOrCreateCapacitado(capUser, capInfo.nombre, capInfo.apellido, emp));
            }

            // 5. Programas de Capacitación
            for (ProgramaConfig pConf : t.programas) {
                EstadoPrograma ep = switch (pConf.estado) {
                    case "ACTIVO" -> estProgActivo;
                    case "COMPLETADO" -> estProgCompletado;
                    case "BORRADOR" -> estProgBorrador;
                    default -> estProgCerrado;
                };

                Coordinador coordAsignado = coords.get(random.nextInt(coords.size()));
                AppUser creador = coordAsignado.getUsuario() != null ? coordAsignado.getUsuario() : adminUser;

                Programa prog = programaRepository.save(Programa.builder()
                        .nombrePrograma(pConf.nombre)
                        .descripcionPrograma(pConf.descripcion)
                        .fechaInicioPrograma(LocalDate.now().minusDays(pConf.diasInicio))
                        .fechaFinEstimadaPrograma(LocalDate.now().plusDays(pConf.diasFin))
                        .fechaAltaPrograma(now.minusDays(pConf.diasInicio + 2))
                        .fechaCierrePrograma("CERRADO".equals(pConf.estado) || "COMPLETADO".equals(pConf.estado) ? now.minusDays(Math.max(1, pConf.diasFin * -1)) : null)
                        .estadoPrograma(ep)
                        .empresa(emp)
                        .creadoPor(creador)
                        .asignarTodos(false)
                        .notificarAlAsignar(true)
                        .build());

                // Asignar Coordinador al Programa
                coordinadorProgramaRepository.save(CoordinadorPrograma.builder()
                        .programa(prog)
                        .coordinador(coordAsignado)
                        .fechaInicioCP(prog.getFechaAltaPrograma())
                        .build());

                // Asignar Simulación VR al Programa
                Capacitacion simProg = todasSimulaciones.get((empIdx + pConf.simOffset) % todasSimulaciones.size());
                ProgramaCapacitacion pc = programaCapacitacionRepository.save(ProgramaCapacitacion.builder()
                        .programa(prog)
                        .capacitacion(simProg)
                        .ordenPC(1)
                        .ponderacionCapacitacion(50.0f)
                        .umbralCapacitacion(simProg.getUmbralAprobacionCapacitacion() != null ? simProg.getUmbralAprobacionCapacitacion() : 75.0f)
                        .maxIntentosPC(3)
                        .obligatoriaPC(true)
                        .fechaAltaPC(prog.getFechaAltaPrograma())
                        .usuarioAltaPC(creador)
                        .build());

                poblarObjetivosParaProgramaCapacitacion(pc, simProg);

                // Asignar Examen al Programa
                Examen examProg = todosExamenes.get((empIdx + pConf.examOffset) % todosExamenes.size());
                ProgramaExamen pe = programaExamenRepository.save(ProgramaExamen.builder()
                        .programa(prog)
                        .examen(examProg)
                        .ordenProgramaExamen(2)
                        .ponderacionExamen(50.0f)
                        .notaMinimaProgramaExamen(70.0f)
                        .maxIntentosProgramaExamen(2)
                        .obligatorioProgramaExamen(true)
                        .politicaRevision("AL_FINALIZAR_INTENTOS")
                        .fechaAltaPE(prog.getFechaAltaPrograma())
                        .build());

                // Asignar 8 a 10 capacitados aleatorios al Programa
                List<Capacitado> capacitadosMezclados = new ArrayList<>(capacitados);
                Collections.shuffle(capacitadosMezclados, random);
                int cantidadAsignar = Math.min(capacitadosMezclados.size(), 8 + random.nextInt(3));

                for (int u = 0; u < cantidadAsignar; u++) {
                    Capacitado cap = capacitadosMezclados.get(u);

                    EstadoCapacitadoPrograma ecp;
                    Float notaFinal = 0.0f;
                    LocalDateTime fechaFinP = null;

                    if ("COMPLETADO".equals(pConf.estado)) {
                        boolean aprobo = (u < cantidadAsignar - 1);
                        ecp = aprobo ? estCpCompletado : estCpFallado;
                        notaFinal = aprobo ? (80.0f + random.nextInt(19)) : (35.0f + random.nextInt(25));
                        fechaFinP = now.minusDays(random.nextInt(15) + 1);
                    } else if ("CERRADO".equals(pConf.estado)) {
                        boolean aprobo = (u % 4 != 0);
                        ecp = aprobo ? estCpCompletado : estCpFallado;
                        notaFinal = aprobo ? (78.0f + random.nextInt(20)) : (40.0f + random.nextInt(20));
                        fechaFinP = now.minusDays(random.nextInt(20) + 5);
                    } else if ("ACTIVO".equals(pConf.estado)) {
                        if (u < 3) {
                            ecp = estCpCompletado;
                            notaFinal = 85.0f + random.nextInt(15);
                            fechaFinP = now.minusDays(random.nextInt(5) + 1);
                        } else if (u < 7) {
                            ecp = estCpEnProgreso;
                            notaFinal = 45.0f + random.nextInt(25);
                        } else {
                            ecp = estCpSinComenzar;
                            notaFinal = 0.0f;
                        }
                    } else { // BORRADOR
                        ecp = estCpSinComenzar;
                        notaFinal = 0.0f;
                    }

                    CapacitadoPrograma cp = capacitadoProgramaRepository.save(CapacitadoPrograma.builder()
                            .programa(prog)
                            .capacitado(cap)
                            .estadoCapacitadoPrograma(ecp)
                            .notaFinalCapacitadoP(notaFinal)
                            .fechaInicioCapacitadoP(now.minusDays(pConf.diasInicio - 1))
                            .fechaFinCapacitadoP(fechaFinP)
                            .asignadoPor(creador)
                            .build());

                    // Generar Intentos de Capacitación VR para los que avanzaron
                    if (ecp == estCpEnProgreso || ecp == estCpCompletado || ecp == estCpFallado) {
                        int cantIntentos = (ecp == estCpCompletado) ? (random.nextInt(2) + 1) : (random.nextInt(3) + 1);
                        for (int att = 1; att <= cantIntentos; att++) {
                            boolean esUltimo = (att == cantIntentos);
                            boolean esAprobado = (esUltimo && ecp == estCpCompletado);
                            float notaIntento = esAprobado ? (75.0f + random.nextInt(24)) : (30.0f + random.nextInt(38));

                            int diasAtrasIntento = Math.min(28, Math.max(0, random.nextInt(30)));
                            LocalDateTime fInicioIntento = now.minusDays(diasAtrasIntento).minusHours(random.nextInt(10)).minusMinutes(random.nextInt(50));
                            LocalDateTime fFinIntento = fInicioIntento.plusMinutes(10 + random.nextInt(12));

                            intentoCCRepository.save(IntentoCapacitacionCapacitado.builder()
                                    .capacitado(cap)
                                    .capacitacion(simProg)
                                    .programaCapacitacion(pc)
                                    .empresa(emp)
                                    .nroDeIntento(att)
                                    .contadorIntento(att)
                                    .notaIntento(notaIntento)
                                    .estadoIntentoCapacitacionCapacitado(esAprobado ? estIccAprobado : estIccReprobado)
                                    .fechaInicioIntentoCC(fInicioIntento)
                                    .fechaFinIntentoCC(fFinIntento)
                                    .build());
                        }

                        // Generar Intentos de Examen
                        int cantIntentosEx = (ecp == estCpCompletado) ? 1 : (random.nextInt(2) + 1);
                        for (int attEx = 1; attEx <= cantIntentosEx; attEx++) {
                            boolean esUltimo = (attEx == cantIntentosEx);
                            boolean esAprobado = (esUltimo && ecp == estCpCompletado);

                            int diasAtrasEx = Math.min(28, Math.max(0, random.nextInt(28)));
                            LocalDateTime fInicioEx = now.minusDays(diasAtrasEx).minusHours(random.nextInt(8)).minusMinutes(random.nextInt(45));
                            LocalDateTime fFinEx = fInicioEx.plusMinutes(8 + random.nextInt(10));

                            intentoExamenRepository.save(IntentoExamenCapacitado.builder()
                                    .capacitado(cap)
                                    .examen(examProg)
                                    .programaExamen(pe)
                                    .empresa(emp)
                                    .numeroIntentoExamen(attEx)
                                    .estadoIntentoExamen(esAprobado ? estIeAprobado : estIeReprobado)
                                    .fechaInicioIEC(fInicioEx)
                                    .fechaFinIEC(fFinEx)
                                    .build());
                        }
                    }
                }
            }
        }
    }

    private List<EmpresaTemplate> buildEmpresasTemplates() {
        List<EmpresaTemplate> list = new ArrayList<>();

        // 1. Barrick Veladero
        list.add(new EmpresaTemplate(
                "Minera Argentina Gold S.A. (Barrick Veladero)", "Barrick Veladero",
                "30-70894521-4", "contacto@barrickveladero.com.ar", "barrickveladero.com.ar",
                new PersonaInfo("carlos", "Carlos", "Benítez"),
                List.of(new PersonaInfo("federico", "Federico", "Navarrete"), new PersonaInfo("julieta", "Julieta", "Morales")),
                List.of(
                        new PersonaInfo("emanuel", "Emanuel", "Carrizo"),
                        new PersonaInfo("gisela", "Gisela", "Quiroga"),
                        new PersonaInfo("alejandro", "Alejandro", "Godoy"),
                        new PersonaInfo("noelia", "Noelia", "Sosa"),
                        new PersonaInfo("emiliano", "Emiliano", "Castro"),
                        new PersonaInfo("debora", "Débora", "Toledo"),
                        new PersonaInfo("bruno", "Bruno", "Lucero"),
                        new PersonaInfo("carina", "Carina", "Páez"),
                        new PersonaInfo("claudio", "Claudio", "Villegas"),
                        new PersonaInfo("antonella", "Antonella", "Heredia"),
                        new PersonaInfo("ramiro", "Ramiro", "Bustos"),
                        new PersonaInfo("belen", "Belén", "Mercado")
                ),
                List.of(
                        new ProgramaConfig("Prevención de Caída de Rocas y Fortificación", "Saneamiento manual de frentes, colocación de pernos split-set y mallas de contención.", "ACTIVO", 20, 25, 0, 0),
                        new ProgramaConfig("Aislamiento Seguro de Energías Peligrosas (LOTO)", "Aplicación de las 5 reglas de oro y candados de consignación en plantas de trituración.", "ACTIVO", 10, 30, 1, 1),
                        new ProgramaConfig("Evacuación y Uso de Refugios Subterráneos", "Procedimientos de emergencia, rutas de escape y respiradores de oxígeno autónomo.", "COMPLETADO", 45, -5, 2, 2),
                        new ProgramaConfig("Manejo de Sustancias Químicas y Protocolo Cianuro", "Manipulación de reactivos críticos, neutralización con hipoclorito y primeros auxilios.", "BORRADOR", -5, 35, 3, 3),
                        new ProgramaConfig("Seguridad Vial en Rutas de Alta Montaña 2025", "Conducción defensiva en caminos cordilleranos, hielo en calzada y uso de cadenas.", "CERRADO", 80, -15, 4, 4)
                )
        ));

        // 2. Newmont Cerro Negro
        list.add(new EmpresaTemplate(
                "Oroplata S.A. - Minera Cerro Negro", "Newmont Cerro Negro",
                "30-71192834-5", "seguridad@newmontcerronegro.com.ar", "newmontcerronegro.com.ar",
                new PersonaInfo("mariana", "Mariana", "Rossi"),
                List.of(new PersonaInfo("lucas", "Lucas", "Mansilla"), new PersonaInfo("paula", "Paula", "Santillán")),
                List.of(
                        new PersonaInfo("mauricio", "Mauricio", "Vega"),
                        new PersonaInfo("vanesa", "Vanesa", "Ferreyra"),
                        new PersonaInfo("tomas", "Tomás", "Cordero"),
                        new PersonaInfo("yanina", "Yanina", "Giménez"),
                        new PersonaInfo("joaquin", "Joaquín", "Albarracín"),
                        new PersonaInfo("eugenia", "Eugenia", "Cabrera"),
                        new PersonaInfo("mauro", "Mauro", "Funes"),
                        new PersonaInfo("laura", "Laura", "Villalba"),
                        new PersonaInfo("ezequiel", "Ezequiel", "Montiel"),
                        new PersonaInfo("tamara", "Tamara", "Acuña"),
                        new PersonaInfo("gaston", "Gastón", "Maidana"),
                        new PersonaInfo("jimena", "Jimena", "Duarte")
                ),
                List.of(
                        new ProgramaConfig("Monitoreo de Gases y Ventilación en Galerías", "Detección temprana de CO, metano y verificación de caudales de aire limpio.", "ACTIVO", 15, 20, 1, 1),
                        new ProgramaConfig("Trabajos Seguros en Altura y Andamios", "Inspección de arneses de cuerpo entero, líneas de vida y prevención de caídas.", "ACTIVO", 8, 28, 3, 0),
                        new ProgramaConfig("Inducción Operativa y Rescate en Faena", "Entrenamiento integral de ingreso a mina y protocolos de rescate subterráneo.", "COMPLETADO", 50, -10, 0, 2),
                        new ProgramaConfig("Maniobras Eléctricas y Prevención de Arc Flash", "Procedimientos de consignación eléctrica y uso de trajes ignífugos 40 cal/cm2.", "BORRADOR", -10, 40, 4, 4),
                        new ProgramaConfig("Campaña Anual de Ergonomía y Manejo de Cargas 2025", "Técnicas ergonómicas en levantamiento manual de materiales y herramientas.", "CERRADO", 90, -20, 2, 3)
                )
        ));

        // 3. Livent Litio del Norte
        list.add(new EmpresaTemplate(
                "Minera del Altiplano S.A. (Livent)", "Livent Litio",
                "30-68934125-7", "operaciones@liventlitio.com.ar", "liventlitio.com.ar",
                new PersonaInfo("roberto", "Roberto", "Valenzuela"),
                List.of(new PersonaInfo("santiago", "Santiago", "Cárdenas"), new PersonaInfo("victoria", "Victoria", "Palacios")),
                List.of(
                        new PersonaInfo("leandro", "Leandro", "Saldaño"),
                        new PersonaInfo("pamela", "Pamela", "Olmos"),
                        new PersonaInfo("facundo", "Facundo", "Reynoso"),
                        new PersonaInfo("daiana", "Daiana", "Ponce"),
                        new PersonaInfo("mariano", "Mariano", "Chaves"),
                        new PersonaInfo("giselle", "Giselle", "Barrionuevo"),
                        new PersonaInfo("ariel", "Ariel", "Figueroa"),
                        new PersonaInfo("celeste", "Celeste", "Nieva"),
                        new PersonaInfo("andres", "Andrés", "Bazán"),
                        new PersonaInfo("soledad", "Soledad", "Coria"),
                        new PersonaInfo("adrian", "Adrián", "Ledesma"),
                        new PersonaInfo("barbara", "Bárbara", "Cejas")
                ),
                List.of(
                        new ProgramaConfig("Operación Segura en Pozas de Evaporación de Litio", "Seguridad en bombeo de salmuera concentrada y manejo de reactivos de purificación.", "ACTIVO", 18, 22, 2, 2),
                        new ProgramaConfig("Operación de Camiones Fuera de Ruta en Salar", "Tránsito seguro sobre costras salinas y protocolo de descarga de carbonato.", "ACTIVO", 12, 35, 4, 1),
                        new ProgramaConfig("Protocolo Químico ante Fugas de Ácido Clorhídrico", "Neutralización de ácidos y uso de trajes de protección química encapsulados.", "COMPLETADO", 40, -8, 3, 2),
                        new ProgramaConfig("Mantenimiento Eléctrico en Subestaciones Solares", "Aislamiento de parques fotovoltaicos y celdas de media tensión en la Puna.", "BORRADOR", -8, 45, 1, 4),
                        new ProgramaConfig("Gestión de Riesgos Ambientales y Gestión de Residuos 2025", "Disposición final de barros de descarte y control de acuíferos salinos.", "CERRADO", 70, -12, 0, 3)
                )
        ));

        // 4. Minera Exar
        list.add(new EmpresaTemplate(
                "Minera Exar S.A. - Salar Cauchari Olaroz", "Minera Exar",
                "30-71045612-8", "rrhh@mineraexar.com.ar", "mineraexar.com.ar",
                new PersonaInfo("patricia", "Patricia", "Domínguez"),
                List.of(new PersonaInfo("leonardo", "Leonardo", "Cardozo"), new PersonaInfo("nadia", "Nadia", "Choque")),
                List.of(
                        new PersonaInfo("walter", "Walter", "Quispe"),
                        new PersonaInfo("yesica", "Yésica", "Mamani"),
                        new PersonaInfo("hugo", "Hugo", "Calisaya"),
                        new PersonaInfo("gladys", "Gladys", "Tintilay"),
                        new PersonaInfo("guillermo", "Guillermo", "Condori"),
                        new PersonaInfo("monica", "Mónica", "Guitián"),
                        new PersonaInfo("oscar", "Oscar", "Alancay"),
                        new PersonaInfo("liliana", "Liliana", "Farfán"),
                        new PersonaInfo("sergio", "Sergio", "Churquina"),
                        new PersonaInfo("silvia", "Silvia", "Tolaba"),
                        new PersonaInfo("daniel", "Daniel", "Colque"),
                        new PersonaInfo("marta", "Marta", "Vilte")
                ),
                List.of(
                        new ProgramaConfig("Seguridad en Planta de Carbonato de Litio", "Control de presiones en reactores químicos, centrífugas y secadores rotativos.", "ACTIVO", 14, 26, 3, 2),
                        new ProgramaConfig("Aislamiento Mecánico y Eléctrico en Pozas (LOTO)", "Consignación de bombas de lodo sumergibles y líneas de transmisión eléctrica.", "ACTIVO", 9, 30, 1, 4),
                        new ProgramaConfig("Seguridad Vial y Cruces de Vía Férrea en Altiplano", "Conducción preventiva en rampa y cruces ferroviarios con camiones tolva.", "COMPLETADO", 42, -6, 4, 1),
                        new ProgramaConfig("Trabajo Seguro en Espacios Confinados en Silos", "Ingreso y rescate en silos de carbonato de sodio y cal apagada.", "BORRADOR", -6, 38, 0, 0),
                        new ProgramaConfig("Inducción a la Seguridad y Primeros Auxilios 2025", "Capacitación obligatoria para contratistas y brigadistas de primera respuesta.", "CERRADO", 75, -18, 2, 3)
                )
        ));

        // 5. Mansfield Minera (Mina Lindero)
        list.add(new EmpresaTemplate(
                "Mansfield Minera S.A. - Mina Lindero", "Mansfield Lindero",
                "30-70982341-2", "seguridad@mansfieldminera.com.ar", "mansfieldminera.com.ar",
                new PersonaInfo("gustavo", "Gustavo", "Araya"),
                List.of(new PersonaInfo("maximiliano", "Maximiliano", "Zerda"), new PersonaInfo("sabrina", "Sabrina", "Chocobar")),
                List.of(
                        new PersonaInfo("marcelo", "Marcelo", "Lamas"),
                        new PersonaInfo("beatriz", "Beatriz", "Casimiro"),
                        new PersonaInfo("hector", "Héctor", "Viveros"),
                        new PersonaInfo("alicia", "Alicia", "Yapura"),
                        new PersonaInfo("mario", "Mario", "Salva"),
                        new PersonaInfo("teresa", "Teresa", "Cruz"),
                        new PersonaInfo("eduardo", "Eduardo", "Sarapura"),
                        new PersonaInfo("susana", "Susana", "Chauque"),
                        new PersonaInfo("enrique", "Enrique", "Guanuco"),
                        new PersonaInfo("rosa", "Rosa", "Maza"),
                        new PersonaInfo("raul", "Raúl", "Saiquita"),
                        new PersonaInfo("maria", "María", "Huertas")
                ),
                List.of(
                        new ProgramaConfig("Seguridad en Perforación y Voladura a Cielo Abierto", "Verificación de frentes de carguío de ANFO y evacuación de banco activo.", "ACTIVO", 16, 24, 0, 3),
                        new ProgramaConfig("Operación de Camiones Fuera de Ruta en Botadero", "Procedimientos de aculatado en berma y descarga controlada de estéril.", "ACTIVO", 11, 28, 4, 1),
                        new ProgramaConfig("Control de Lixiviación y Manejo de Soluciones Oro", "Inspección de canaletas, piping de alta presión y dosificación de cianuro.", "COMPLETADO", 48, -4, 3, 2),
                        new ProgramaConfig("Inspección de Equipos de Izaje y Grúas Móviles", "Verificación de eslingas, cables de acero y tablas de carga para izajes críticos.", "BORRADOR", -7, 42, 1, 0),
                        new ProgramaConfig("Campaña de Prevención de Fatiga y Somnolencia 2025", "Control de turnos rotativos en altura geográfica (3.800 msnm) y ciclo de sueño.", "CERRADO", 85, -22, 2, 4)
                )
        ));

        // 6. Josemaría Resources
        list.add(new EmpresaTemplate(
                "Desarrollo de Prospectos Mineros S.A. (Josemaría)", "Josemaría Cobre",
                "30-71456789-3", "info@josemariaresources.com.ar", "josemariaresources.com.ar",
                new PersonaInfo("claudia", "Claudia", "Arancibia"),
                List.of(new PersonaInfo("nicolas", "Nicolas", "Campillay"), new PersonaInfo("micaela", "Micaela", "Bordon")),
                List.of(
                        new PersonaInfo("alvaro", "Alvaro", "Espejo"),
                        new PersonaInfo("clara", "Clara", "Pasten"),
                        new PersonaInfo("boris", "Boris", "Tejada"),
                        new PersonaInfo("elena", "Elena", "Videla"),
                        new PersonaInfo("pedro", "Pedro", "Jofre"),
                        new PersonaInfo("carmen", "Carmen", "Mallea"),
                        new PersonaInfo("manuel", "Manuel", "Aballay"),
                        new PersonaInfo("isabel", "Isabel", "Poblete"),
                        new PersonaInfo("josefa", "Josefa", "Carrizo"),
                        new PersonaInfo("felipe", "Felipe", "Santander"),
                        new PersonaInfo("josefina", "Josefina", "Marin"),
                        new PersonaInfo("german", "German", "Cortez")
                ),
                List.of(
                        new ProgramaConfig("Seguridad en Sondeos y Perforación Diamantina", "Operación segura de máquinas perforadoras de núcleo y manipulación de barras.", "ACTIVO", 13, 27, 2, 3),
                        new ProgramaConfig("Protección contra Caídas en Montaje de Campamento", "Uso de sistemas de detención de caídas en naves industriales y talleres modulares.", "ACTIVO", 7, 32, 1, 0),
                        new ProgramaConfig("Rescate en Terreno Agreste y Primeros Auxilios", "Evacuación médica en helicóptero, inmovilización de columna y uso de desfibrilador.", "COMPLETADO", 52, -7, 0, 4),
                        new ProgramaConfig("Manejo de Sustancias Combustibles e Hidrocarburos", "Protocolos de prevención de derrames y extinción de incendios en parque de tanques.", "BORRADOR", -4, 40, 3, 2),
                        new ProgramaConfig("Inducción a la Seguridad en Exploraciones 2025", "Protocolos de supervivencia en cordillera, comunicación satelital y navegación GPS.", "CERRADO", 95, -15, 4, 1)
                )
        ));

        // 7. Eramine Sudamérica
        list.add(new EmpresaTemplate(
                "Eramine Sudamérica S.A. - Salar Centenario", "Eramine Litio",
                "30-71239845-6", "contacto@eraminesudamerica.com.ar", "eraminesudamerica.com.ar",
                new PersonaInfo("gonzalo", "Gonzalo", "Barboza"),
                List.of(new PersonaInfo("diego", "Diego", "Saldivia"), new PersonaInfo("lorena", "Lorena", "Ceballos")),
                List.of(
                        new PersonaInfo("cesar", "Cesar", "Villagran"),
                        new PersonaInfo("ines", "Ines", "Altamirano"),
                        new PersonaInfo("dario", "Dario", "Balderrama"),
                        new PersonaInfo("irene", "Irene", "Cayo"),
                        new PersonaInfo("mercedes", "Mercedes", "Llampa"),
                        new PersonaInfo("norma", "Norma", "Quispe"),
                        new PersonaInfo("rafael", "Rafael", "Soruco"),
                        new PersonaInfo("raquel", "Raquel", "Tinte"),
                        new PersonaInfo("ivan", "Ivan", "Albornoz"),
                        new PersonaInfo("lucio", "Lucio", "Bejarano"),
                        new PersonaInfo("amalia", "Amalia", "Canavire"),
                        new PersonaInfo("dante", "Dante", "Zerpa")
                ),
                List.of(
                        new ProgramaConfig("Extracción Directa de Litio y Seguridad Química", "Operación de columnas de adsorción, manejo de agua desmineralizada y ácidos.", "ACTIVO", 19, 21, 3, 2),
                        new ProgramaConfig("Seguridad en Maniobras Eléctricas de Alta Tensión", "Apertura de celdas de media tensión y aterramiento temporario de seccionadores.", "ACTIVO", 10, 30, 2, 4),
                        new ProgramaConfig("Aislamiento de Energías en Plantas de Proceso (LOTO)", "Bloqueo multipunto en bombas centrífugas y reactores de carbonatación.", "COMPLETADO", 44, -5, 1, 0),
                        new ProgramaConfig("Operación de Autoelevadores y Transporte de Carga", "Inspección pre-uso de uñas, límites de carga y circulación en almacén central.", "BORRADOR", -9, 36, 4, 1),
                        new ProgramaConfig("Campaña de Bioseguridad y Ergonomía en Faena 2025", "Prevención de deshidratación en altura, radiación UV extrema y vestimenta térmica.", "CERRADO", 82, -14, 0, 3)
                )
        ));

        // 8. Minera Sierra Grande
        list.add(new EmpresaTemplate(
                "Minera Sierra Grande S.A. - Hierro Patagónico", "Sierra Grande Hierro",
                "30-69874523-1", "seguridad@sierragrande.com.ar", "sierragrande.com.ar",
                new PersonaInfo("romina", "Romina", "Iriarte"),
                List.of(new PersonaInfo("hernan", "Hernan", "Catrileo"), new PersonaInfo("natalia", "Natalia", "Millanao")),
                List.of(
                        new PersonaInfo("franco", "Franco", "Painemal"),
                        new PersonaInfo("guadalupe", "Guadalupe", "Antilef"),
                        new PersonaInfo("marina", "Marina", "Curiqueo"),
                        new PersonaInfo("evelyn", "Evelyn", "Nahuel"),
                        new PersonaInfo("guido", "Guido", "Calfu"),
                        new PersonaInfo("karina", "Karina", "Cayunao"),
                        new PersonaInfo("alberto", "Alberto", "Huichaqueo"),
                        new PersonaInfo("silvana", "Silvana", "Epullan"),
                        new PersonaInfo("serafin", "Serafin", "Pichimil"),
                        new PersonaInfo("miriam", "Miriam", "Llancaqueo"),
                        new PersonaInfo("ruben", "Ruben", "Carriqueo"),
                        new PersonaInfo("analia", "Analia", "Porma")
                ),
                List.of(
                        new ProgramaConfig("Seguridad en Piques y Winches de Extracción Subterránea", "Inspección de cables de izaje minero, jaulas de personal y señales de pique.", "ACTIVO", 17, 23, 0, 3),
                        new ProgramaConfig("Ventilación Forzada y Extracción de Polvo de Hierro", "Control de filtros de mangas, ventiladores axiales principales y ductos metálicos.", "ACTIVO", 8, 29, 1, 1),
                        new ProgramaConfig("Prevención de Incendios en Fajas Transportadoras", "Monitoreo termográfico de rodillos, sistemas de aspersión y paradas de emergencia.", "COMPLETADO", 47, -6, 2, 4),
                        new ProgramaConfig("Fortificación Mecanizada con Pernos de Fricción", "Colocación de pernos Swellex y lanzado de hormigón reforzado con fibra de acero.", "BORRADOR", -5, 41, 4, 0),
                        new ProgramaConfig("Inducción a la Seguridad Minera y Primeros Auxilios 2025", "Formación básica obligatoria de evacuación, camilleros y uso de desfibrilador DEA.", "CERRADO", 88, -25, 3, 2)
                )
        ));

        // 9. Patagonia Gold
        list.add(new EmpresaTemplate(
                "Patagonia Gold S.A. - Proyecto Calcatreu y Martha", "Patagonia Gold",
                "30-70812365-9", "rrhh@patagoniagold.com.ar", "patagoniagold.com.ar",
                new PersonaInfo("damian", "Damian", "Berardi"),
                List.of(new PersonaInfo("sebastian", "Sebastian", "Carcamo"), new PersonaInfo("silvina", "Silvina", "Barrientos")),
                List.of(
                        new PersonaInfo("nestor", "Nestor", "Bahamonde"),
                        new PersonaInfo("roxana", "Roxana", "Mansilla"),
                        new PersonaInfo("cristobal", "Cristobal", "Soto"),
                        new PersonaInfo("flavia", "Flavia", "Vera"),
                        new PersonaInfo("marcelino", "Marcelino", "Cardenas"),
                        new PersonaInfo("carolina", "Carolina", "Alvarado"),
                        new PersonaInfo("horacio", "Horacio", "Triviño"),
                        new PersonaInfo("viviana", "Viviana", "Vidal"),
                        new PersonaInfo("rodolfo", "Rodolfo", "Ojeda"),
                        new PersonaInfo("mabel", "Mabel", "Gallardo"),
                        new PersonaInfo("norberto", "Norberto", "Haro"),
                        new PersonaInfo("graciela", "Graciela", "Mancilla")
                ),
                List.of(
                        new ProgramaConfig("Sostenimiento y Monitoreo de Taludes en Cantera", "Inspección de prismas topográficos, fisuras en bermas y control de estabilidad.", "ACTIVO", 15, 25, 4, 3),
                        new ProgramaConfig("Manejo Defensivo en Caminos Rurales y Ripio", "Control de velocidad en caminos de ripio patagónico con presencia de guanacos.", "ACTIVO", 9, 31, 2, 1),
                        new ProgramaConfig("Aislamiento LOTO en Plantas de Chancado y Molienda", "Consignación de trituradoras de mandíbula y cribas vibratorias secundarias.", "COMPLETADO", 41, -8, 1, 0),
                        new ProgramaConfig("Manejo de Reactivos de Flotación y Colectores", "Manipulación de xantatos, espumantes y agentes modificadores de pH.", "BORRADOR", -8, 39, 3, 2),
                        new ProgramaConfig("Campaña Invernal de Seguridad y Nevadas 2025", "Operación de quitanieves, abrigo térmico y protocolos de confinamiento por temporal.", "CERRADO", 78, -16, 0, 4)
                )
        ));

        // 10. First Quantum Taca Taca
        list.add(new EmpresaTemplate(
                "Corriente Argentina S.A. (First Quantum Taca Taca)", "Minera Taca Taca",
                "30-71567823-4", "seguridad@mineratacataca.com.ar", "mineratacataca.com.ar",
                new PersonaInfo("cecilia", "Cecilia", "Almonacid"),
                List.of(new PersonaInfo("javier", "Javier", "Villagran"), new PersonaInfo("marcela", "Marcela", "Guaymas")),
                List.of(
                        new PersonaInfo("braian", "Braian", "Copa"),
                        new PersonaInfo("luciana", "Luciana", "Maza"),
                        new PersonaInfo("ramon", "Ramon", "Tolaba"),
                        new PersonaInfo("jessica", "Jessica", "Alancay"),
                        new PersonaInfo("samuel", "Samuel", "Flores"),
                        new PersonaInfo("melisa", "Melisa", "Farfan"),
                        new PersonaInfo("anibal", "Anibal", "Liquin"),
                        new PersonaInfo("estela", "Estela", "Cruz"),
                        new PersonaInfo("isidro", "Isidro", "Colque"),
                        new PersonaInfo("sonia", "Sonia", "Mamani"),
                        new PersonaInfo("victor", "Victor", "Calpanchay"),
                        new PersonaInfo("elsa", "Elsa", "Ramos")
                ),
                List.of(
                        new ProgramaConfig("Operación Segura de Palas Hidráulicas y Camiones", "Delimitación de zonas de carga, radio de giro y bocina reglamentaria en pala.", "ACTIVO", 18, 22, 1, 1),
                        new ProgramaConfig("Trabajos de Soldadura y Corte en Espacios Cerrados", "Ventilación forzada, permisos de trabajo en caliente y vigía permanente.", "ACTIVO", 11, 29, 3, 0),
                        new ProgramaConfig("Aislamiento Eléctrico de Subestación Transformadora", "Desconexión de transformadores de 132/33 kV y verificación de tierra de protección.", "COMPLETADO", 49, -5, 2, 4),
                        new ProgramaConfig("Seguridad en Montaje de Líneas de Relaves", "Inspección de uniones de tuberías HDPE, termofusión y presurización de prueba.", "BORRADOR", -6, 44, 0, 2),
                        new ProgramaConfig("Prevención de Riesgos en Campamento y Transporte 2025", "Reglamento interno de convivencia, alcohol cero y pruebas aleatorias de alcoholemia.", "CERRADO", 84, -20, 4, 3)
                )
        ));

        // 11. Glencore El Pachón
        list.add(new EmpresaTemplate(
                "El Pachón S.A. - Glencore Copper", "Glencore El Pachón",
                "30-70765432-8", "operaciones@glencorepachon.com.ar", "glencorepachon.com.ar",
                new PersonaInfo("martin", "Martin", "Arredondo"),
                List.of(new PersonaInfo("ignacio", "Ignacio", "Recabarren"), new PersonaInfo("melina", "Melina", "Peñaloza")),
                List.of(
                        new PersonaInfo("valentin", "Valentin", "Muñoz"),
                        new PersonaInfo("candela", "Candela", "Quiroga"),
                        new PersonaInfo("benjamin", "Benjamin", "Castro"),
                        new PersonaInfo("delfina", "Delfina", "Diaz"),
                        new PersonaInfo("bautista", "Bautista", "Lucero"),
                        new PersonaInfo("martina", "Martina", "Paez"),
                        new PersonaInfo("santino", "Santino", "Villegas"),
                        new PersonaInfo("renata", "Renata", "Heredia"),
                        new PersonaInfo("thiago", "Thiago", "Bustos"),
                        new PersonaInfo("catalina", "Catalina", "Mercado"),
                        new PersonaInfo("ciro", "Ciro", "Navarrete"),
                        new PersonaInfo("morena", "Morena", "Morales")
                ),
                List.of(
                        new ProgramaConfig("Protocolos de Alta Montaña y Avalanchas", "Uso de transceptores ARVA, sondas de nieve y planes de evacuación de campamento.", "ACTIVO", 16, 24, 0, 4),
                        new ProgramaConfig("Operación de Maquinaria Pesada en Pendiente", "Técnicas de tracción en retroexcavadoras sobre orugas y motoniveladoras en nieve.", "ACTIVO", 10, 30, 4, 1),
                        new ProgramaConfig("Inspección de Plataformas de Sondaje y Geotecnia", "Control de estabilidad de plataformas en talud y anclaje de torres de perforación.", "COMPLETADO", 45, -7, 2, 3),
                        new ProgramaConfig("Manejo de Sustancias Peligrosas y Aceites Hidráulicos", "Bandejas antiderrame, disposición de trapos con hidrocarburo y neutralizantes.", "BORRADOR", -7, 37, 3, 2),
                        new ProgramaConfig("Inducción Integral de Seguridad y Climatología 2025", "Orientación geográfica, comunicación VHF/UHF y protocolo de mal de montaña (apunamiento).", "CERRADO", 90, -18, 1, 0)
                )
        ));

        // 12. Minera Alumbrera (YMAD)
        list.add(new EmpresaTemplate(
                "Minera Alumbrera Limited S.A. - YMAD", "Minera Alumbrera",
                "30-67894512-3", "capacitacion@alumbrera.com.ar", "alumbrera.com.ar",
                new PersonaInfo("andrea", "Andrea", "Sotomayor"),
                List.of(new PersonaInfo("cristian", "Cristian", "Reales"), new PersonaInfo("brenda", "Brenda", "Chaile")),
                List.of(
                        new PersonaInfo("fausto", "Fausto", "Marcial"),
                        new PersonaInfo("amparo", "Amparo", "Carrizo"),
                        new PersonaInfo("lisandro", "Lisandro", "Nieva"),
                        new PersonaInfo("lourdes", "Lourdes", "Albarracin"),
                        new PersonaInfo("salvador", "Salvador", "Yapura"),
                        new PersonaInfo("paloma", "Paloma", "Casimiro"),
                        new PersonaInfo("simon", "Simon", "Viveros"),
                        new PersonaInfo("jazmin", "Jazmin", "Salva"),
                        new PersonaInfo("lautaro", "Lautaro", "Cruz"),
                        new PersonaInfo("abril", "Abril", "Sarapura"),
                        new PersonaInfo("elias", "Elias", "Chauque"),
                        new PersonaInfo("pilar", "Pilar", "Guanuco")
                ),
                List.of(
                        new ProgramaConfig("Seguridad en Mantenimiento de Molinos SAG y Bolas", "Aislamiento de motores síncronos de 15.000 HP y cambio seguro de revestimientos.", "ACTIVO", 14, 26, 1, 4),
                        new ProgramaConfig("Prevención de Riesgos en Diques de Colas", "Inspección de piezómetros de cuerda vibrante, vertederos y líneas de decantación.", "ACTIVO", 8, 32, 2, 3),
                        new ProgramaConfig("Operación de Filtrado y Transporte de Concentrado", "Seguridad en prensas de filtro cerámico y despacho de tren con tolvas cerradas.", "COMPLETADO", 43, -9, 0, 1),
                        new ProgramaConfig("Seguridad en Espacios Confinados en Flotación", "Permisos de entrada con vigía a celdas de flotación de 300 metros cúbicos.", "BORRADOR", -5, 45, 3, 0),
                        new ProgramaConfig("Cierre de Minas y Remediación Ambiental 2025", "Cobertura de botaderos de roca estéril, hidrosembrado y control de drenaje ácido.", "CERRADO", 76, -15, 4, 2)
                )
        ));

        return list;
    }

    /**
     * Limpia de forma ordenada y respetando integridad referencial cualquier dato antiguo
     * que haya sido creado con nombres ficticios o usuarios genéricos (ej: Empresa Ficticia 1).
     */
    private void limpiarDatosFicticiosAntiguos() {
        List<Empresa> empresasFicticias = empresaRepository.findAll().stream()
                .filter(e -> (e.getRazonSocialEmpresa() != null && e.getRazonSocialEmpresa().toLowerCase().contains("ficticia"))
                        || (e.getNombreComercial() != null && e.getNombreComercial().toLowerCase().contains("ficticia")))
                .collect(Collectors.toList());

        if (empresasFicticias.isEmpty()) {
            return;
        }

        log.info("Limpiando {} empresas ficticias obsoletas...", empresasFicticias.size());

        for (Empresa emp : empresasFicticias) {
            Long empId = emp.getIdEmpresa();

            // 1. Intentos de capacitacion de la empresa
            intentoCCRepository.findAll().stream()
                    .filter(i -> i.getEmpresa() != null && empId.equals(i.getEmpresa().getIdEmpresa()))
                    .forEach(intentoCCRepository::delete);

            // 2. Intentos de examen de la empresa
            intentoExamenRepository.findAll().stream()
                    .filter(i -> i.getEmpresa() != null && empId.equals(i.getEmpresa().getIdEmpresa()))
                    .forEach(intentoExamenRepository::delete);

            // 3. Programas de la empresa
            List<Programa> progs = programaRepository.findByEmpresaIdEmpresaAndFechaBajaProgramaIsNull(empId);
            for (Programa p : progs) {
                capacitadoProgramaRepository.findByProgramaIdProgramaAndFechaBajaCapacitadoPIsNull(p.getIdPrograma())
                        .forEach(capacitadoProgramaRepository::delete);

                List<ProgramaCapacitacion> pcs = programaCapacitacionRepository.findAll().stream()
                        .filter(pc -> pc.getPrograma() != null && pc.getPrograma().getIdPrograma().equals(p.getIdPrograma()))
                        .collect(Collectors.toList());
                for (ProgramaCapacitacion pc : pcs) {
                    objetivosCapacitacionProgramaRepository.findByProgramaCapacitacionIdProgramaCapacitacionAndFechaBajaOCPIsNull(pc.getIdProgramaCapacitacion())
                            .forEach(objetivosCapacitacionProgramaRepository::delete);
                    programaCapacitacionRepository.delete(pc);
                }

                programaExamenRepository.findAll().stream()
                        .filter(pe -> pe.getPrograma() != null && pe.getPrograma().getIdPrograma().equals(p.getIdPrograma()))
                        .forEach(programaExamenRepository::delete);

                coordinadorProgramaRepository.findByProgramaIdProgramaAndFechaBajaCPIsNull(p.getIdPrograma())
                        .forEach(coordinadorProgramaRepository::delete);

                programaRepository.delete(p);
            }

            // 4. CapacitacionEmpresa
            capacitacionEmpresaRepository.findByEmpresaIdEmpresaAndFechaBajaCEIsNull(empId)
                    .forEach(capacitacionEmpresaRepository::delete);

            // 5. Exámenes de la empresa
            examenRepository.findAll().stream()
                    .filter(ex -> ex.getEmpresa() != null && empId.equals(ex.getEmpresa().getIdEmpresa()))
                    .forEach(ex -> {
                        ex.getExamenPreguntas().clear();
                        examenRepository.delete(ex);
                    });

            // 6. Capacitados
            capacitadoRepository.findAll().stream()
                    .filter(c -> c.getEmpresa() != null && empId.equals(c.getEmpresa().getIdEmpresa()))
                    .forEach(capacitadoRepository::delete);

            // 7. Coordinadores
            coordinadorRepository.findAll().stream()
                    .filter(c -> c.getEmpresa() != null && empId.equals(c.getEmpresa().getIdEmpresa()))
                    .forEach(coordinadorRepository::delete);

            // 8. Usuarios de la empresa
            List<AppUser> users = userRepository.findAll().stream()
                    .filter(u -> u.getEmpresa() != null && empId.equals(u.getEmpresa().getIdEmpresa()))
                    .collect(Collectors.toList());

            for (AppUser u : users) {
                coordinadorRepository.findAll().stream()
                        .filter(c -> c.getUsuario() != null && c.getUsuario().getId().equals(u.getId()))
                        .forEach(coordinadorRepository::delete);
                capacitadoRepository.findAll().stream()
                        .filter(c -> c.getUsuario() != null && c.getUsuario().getId().equals(u.getId()))
                        .forEach(capacitadoRepository::delete);
                usuarioRolRepository.findByUsuarioId(u.getId()).forEach(usuarioRolRepository::delete);
                userRepository.delete(u);
            }

            // 9. Empresa
            empresaRepository.delete(emp);
        }
        log.info("Limpieza de empresas ficticias finalizada exitosamente.");
    }

    private EstadoPrograma getOrCreateEstadoPrograma(String cod, String nom) {
        return estadoProgramaRepository.findByCodigoEstadoPrograma(cod)
                .orElseGet(() -> estadoProgramaRepository.save(EstadoPrograma.builder().codigoEstadoPrograma(cod).nombreEstadoPrograma(nom).build()));
    }

    private EstadoCapacitadoPrograma getOrCreateEstadoCP(String cod, String nom) {
        return estadoCPRepository.findByCodigoEstadoCP(cod)
                .orElseGet(() -> estadoCPRepository.save(EstadoCapacitadoPrograma.builder().codigoEstadoCP(cod).nombreEstadoCP(nom).build()));
    }

    private EstadoIntentoCapacitacionCapacitado getOrCreateEstadoICC(String cod, String nom) {
        return estadoICCRepository.findAll().stream().filter(e -> e.getCodigoEstadoIntentoCC().equalsIgnoreCase(cod)).findFirst()
                .orElseGet(() -> estadoICCRepository.save(EstadoIntentoCapacitacionCapacitado.builder().codigoEstadoIntentoCC(cod).nombreEstadoIntentoCC(nom).build()));
    }

    private EstadoIntentoExamen getOrCreateEstadoIE(String cod, String nom) {
        return estadoIERepository.findAll().stream().filter(e -> e.getCodigoEstadoIntentoExamen().equalsIgnoreCase(cod)).findFirst()
                .orElseGet(() -> estadoIERepository.save(EstadoIntentoExamen.builder().codigoEstadoIntentoExamen(cod).nombreEstadoIntentoExamen(nom).build()));
    }
}
