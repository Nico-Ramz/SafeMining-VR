package org.example.security.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.entity.*;
import org.example.repository.*;
import org.example.security.entity.*;
import org.example.security.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@Order(2) // Se ejecuta después del DataInitializer principal
@RequiredArgsConstructor
public class CustomDataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final PermisoRepository permisoRepository;
    private final RolPermisoRepository rolPermisoRepository;
    private final EndpointRepository endpointRepository;
    private final PermisoEndpointRepository permisoEndpointRepository;
    private final FrontendPathRepository frontendPathRepository;
    private final UserRepository userRepository;
    private final UsuarioRolRepository usuarioRolRepository;
    private final PasswordEncoder passwordEncoder;

    private final EmpresaRepository empresaRepository;
    private final CapacitadoRepository capacitadoRepository;
    private final EntornoVRRepository entornoVRRepository;
    private final CapacitacionRepository capacitacionRepository;
    private final ObjetivosCapacitacionRepository objetivosCapacitacionRepository;
    private final CapacitacionObjetivosRepository capacitacionObjetivosRepository;
    private final CapacitacionEmpresaRepository capacitacionEmpresaRepository;
    private final ExamenRepository examenRepository;
    private final PreguntaRepository preguntaRepository;
    private final OpcionPreguntaRepository opcionPreguntaRepository;
    private final ProgramaExamenRepository programaExamenRepository;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        log.info("Iniciando sembrado de datos iniciales en CustomDataInitializer...");

        // 1. Permisos y Roles personalizados
        setupPermisosYRolesPersonalizados();

        // 2. Empresas iniciales
        Map<String, Empresa> empresas = seedEmpresas();

        // 3. Usuarios del sistema
        seedUsuarios(empresas);

        // 4. Catálogo de Simulaciones VR y Métricas
        seedSimulacionesVR(empresas);

        // 5. Exámenes teóricos y Banco de preguntas
        seedExamenesYPreguntas(empresas);

        log.info("Sembrado de datos completado exitosamente.");
    }

    private void setupPermisosYRolesPersonalizados() {
        Permiso permiso = permisoRepository.findByModulo("GESTION DE CUENTA").orElse(null);
        if (permiso == null) {
            permiso = Permiso.builder()
                    .modulo("GESTION DE CUENTA")
                    .adminOnly(false)
                    .build();
            permiso = permisoRepository.save(permiso);

            FrontendPath path = frontendPathRepository.findByUrl("/admin/role-management").orElse(null);
            if (path != null) {
                permiso.getFrontendPaths().add(path);
                permisoRepository.save(permiso);
            }
        }

        List<Endpoint> adminSecurityEndpoints = endpointRepository.findAll().stream()
                .filter(e -> e.getPath().startsWith("/api/v1/admin/security"))
                .collect(Collectors.toList());

        for (Endpoint endpoint : adminSecurityEndpoints) {
            boolean hasEndpoint = permisoEndpointRepository
                    .findByPermisoIdAndEndpointId(permiso.getId(), endpoint.getId()).isPresent();
            if (!hasEndpoint) {
                PermisoEndpoint pe = PermisoEndpoint.builder()
                        .permiso(permiso)
                        .endpoint(endpoint)
                        .fechaAsignacion(LocalDateTime.now())
                        .build();
                permisoEndpointRepository.save(pe);
            }
        }
    }

    private Map<String, Empresa> seedEmpresas() {
        Map<String, Empresa> mapa = new HashMap<>();

        mapa.put("andina", getOrCreateEmpresa("Minera Andina S.A.", "Minera Andina", "30-71234567-8", "contacto@mineraandina.com"));
        mapa.put("cerro", getOrCreateEmpresa("Cerro Vanguardia S.A.", "Cerro Vanguardia", "30-68912345-9", "contacto@cerrovanguardia.com"));
        mapa.put("yamana", getOrCreateEmpresa("Yamana Gold Argentina", "Yamana Gold", "30-70567890-1", "contacto@yamanagold.com"));

        return mapa;
    }

    private Empresa getOrCreateEmpresa(String razonSocial, String nombreComercial, String cuit, String mail) {
        return empresaRepository.findAll().stream()
                .filter(e -> e.getCuitEmpresa().equals(cuit))
                .findFirst()
                .orElseGet(() -> {
                    Empresa nueva = Empresa.builder()
                            .razonSocialEmpresa(razonSocial)
                            .nombreComercial(nombreComercial)
                            .cuitEmpresa(cuit)
                            .mailEmpresa(mail)
                            .fechaAltaEmpresa(LocalDateTime.now())
                            .build();
                    return empresaRepository.save(nueva);
                });
    }

    private void seedUsuarios(Map<String, Empresa> empresas) {
        Role roleAdmin = roleRepository.findByName("ROLE_ADMIN").orElseThrow();
        Role roleCompany = roleRepository.findByName("ROLE_COMPANY").orElseThrow();
        Role roleCoordinator = roleRepository.findByName("ROLE_COORDINATOR").orElseThrow();
        Role roleUser = roleRepository.findByName("ROLE_USER").orElseThrow();

        // 1. Administrador Global
        getOrCreateUser("admin", "Admin123@", "admin@safemining.com", null, roleAdmin);

        // 2. Minera Andina S.A.
        Empresa andina = empresas.get("andina");
        getOrCreateUser("marcos", "Marcos123@", "marcos@mineraandina.com", andina, roleCompany);
        getOrCreateUser("lucia", "Lucia123@", "lucia@mineraandina.com", andina, roleCoordinator);
        getOrCreateUser("pablo", "Pablo123@", "pablo@mineraandina.com", andina, roleCoordinator);
        AppUser esteban = getOrCreateUser("esteban", "Esteban123@", "esteban@mineraandina.com", andina, roleUser);
        getOrCreateCapacitado(esteban, "Esteban", "Morales", "esteban@mineraandina.com", andina);
        AppUser valeria = getOrCreateUser("valeria", "Valeria123@", "valeria@mineraandina.com", andina, roleUser);
        getOrCreateCapacitado(valeria, "Valeria", "Gómez", "valeria@mineraandina.com", andina);
        AppUser minero = getOrCreateUser("minero", "Minero123@", "minero@mineraandina.com", andina, roleUser);
        getOrCreateCapacitado(minero, "Juan Carlos", "Minero", "minero@mineraandina.com", andina);

        // 3. Cerro Vanguardia S.A.
        Empresa cerro = empresas.get("cerro");
        getOrCreateUser("fernando", "Fernando123@", "fernando@cerrovanguardia.com", cerro, roleCompany);
        getOrCreateUser("sofia", "Sofia123@", "sofia@cerrovanguardia.com", cerro, roleCoordinator);
        getOrCreateUser("gabriel", "Gabriel123@", "gabriel@cerrovanguardia.com", cerro, roleCoordinator);
        AppUser mateo = getOrCreateUser("mateo", "Mateo123@", "mateo@cerrovanguardia.com", cerro, roleUser);
        getOrCreateCapacitado(mateo, "Mateo", "Pérez", "mateo@cerrovanguardia.com", cerro);
        AppUser camila = getOrCreateUser("camila", "Camila123@", "camila@cerrovanguardia.com", cerro, roleUser);
        getOrCreateCapacitado(camila, "Camila", "Silva", "camila@cerrovanguardia.com", cerro);

        // 4. Yamana Gold Argentina
        Empresa yamana = empresas.get("yamana");
        getOrCreateUser("rodrigo", "Rodrigo123@", "rodrigo@yamanagold.com", yamana, roleCompany);
        getOrCreateUser("daniela", "Daniela123@", "daniela@yamanagold.com", yamana, roleCoordinator);
        getOrCreateUser("matias", "Matias123@", "matias@yamanagold.com", yamana, roleCoordinator);
        AppUser agustin = getOrCreateUser("agustin", "Agustin123@", "agustin@yamanagold.com", yamana, roleUser);
        getOrCreateCapacitado(agustin, "Agustin", "Ríos", "agustin@yamanagold.com", yamana);
        AppUser florencia = getOrCreateUser("florencia", "Florencia123@", "florencia@yamanagold.com", yamana, roleUser);
        getOrCreateCapacitado(florencia, "Florencia", "Torres", "florencia@yamanagold.com", yamana);
    }

    private AppUser getOrCreateUser(String username, String rawPassword, String email, Empresa empresa, Role role) {
        return userRepository.findByUsername(username).orElseGet(() -> {
            AppUser user = new AppUser();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(rawPassword));
            user.setEmail(email);
            user.setEmpresa(empresa);
            user = userRepository.save(user);

            UsuarioRol ur = new UsuarioRol();
            ur.setUsuario(user);
            ur.setRole(role);
            ur.setFechaAsignacion(LocalDateTime.now());
            usuarioRolRepository.save(ur);

            return user;
        });
    }

    private void getOrCreateCapacitado(AppUser user, String nombre, String apellido, String email, Empresa empresa) {
        capacitadoRepository.findAll().stream()
                .filter(c -> c.getUsuario() != null && c.getUsuario().getId().equals(user.getId()))
                .findFirst()
                .orElseGet(() -> {
                    Capacitado cap = Capacitado.builder()
                            .nombreCapacitado(nombre)
                            .apellidoCapacitado(apellido)
                            .emailCapacitado(email)
                            .usuario(user)
                            .empresa(empresa)
                            .fechaAltaCapacitado(LocalDateTime.now())
                            .build();
                    return capacitadoRepository.save(cap);
                });
    }

    private void seedSimulacionesVR(Map<String, Empresa> empresas) {
        if (capacitacionRepository.count() > 0) return;

        LocalDateTime ahora = LocalDateTime.now();

        // Simulación 1: Fuego
        Capacitacion sim1 = capacitacionRepository.save(Capacitacion.builder()
                .codCapacitacion("SIM-001")
                .nombreCapacitacion("Evacuación y Respuesta a Incendios en Mina Subterránea")
                .descripcionCapacitacion("Simulación inmersiva de evacuación ante alerta de incendio en interior mina, uso de autorrescatadores y rutas de escape.")
                .dificultadCapacitacion("Intermedio")
                .tiempoLimiteCapacitacion(14)
                .versionActualCapacitacion(1)
                .versionTexto("2.1")
                .umbralAprobacionCapacitacion(75.0f)
                .fechaAltaCapacitacion(ahora)
                .build());

        entornoVRRepository.save(EntornoVR.builder()
                .nombre("Evacuación y Respuesta a Incendios en Mina Subterránea")
                .escenaUnity("VR_Subterraneo_Fuego_v2.unity")
                .creadoEn(ahora)
                .capacitacion(sim1)
                .build());

        crearMetrica(sim1, "Tiempo de Respuesta", "Tiempo total en alcanzar la zona segura", 70.0f, 30.0f, 1);
        crearMetrica(sim1, "Cumplimiento de Protocolo", "Seguimiento correcto del protocolo de evacuación", 75.0f, 40.0f, 2);
        crearMetrica(sim1, "Uso de EPP y Autorrescatador", "Correcta colocación del equipo de respiración autónoma", 80.0f, 30.0f, 3);

        // Simulación 2: Gases
        Capacitacion sim2 = capacitacionRepository.save(Capacitacion.builder()
                .codCapacitacion("SIM-002")
                .nombreCapacitacion("Monitoreo de Gases y Ventilación en Galerías")
                .descripcionCapacitacion("Entrenamiento en detección de monóxido de carbono (CO) y metano (CH4), verificación de mangas de ventilación y toma de decisiones.")
                .dificultadCapacitacion("Avanzado")
                .tiempoLimiteCapacitacion(20)
                .versionActualCapacitacion(1)
                .versionTexto("1.4")
                .umbralAprobacionCapacitacion(80.0f)
                .fechaAltaCapacitacion(ahora)
                .build());

        entornoVRRepository.save(EntornoVR.builder()
                .nombre("Monitoreo de Gases y Ventilación en Galerías")
                .escenaUnity("VR_Ventilacion_Gases_v1.unity")
                .creadoEn(ahora)
                .capacitacion(sim2)
                .build());

        crearMetrica(sim2, "Precisión de Medición", "Calibración y lectura correcta del detector multigás", 85.0f, 40.0f, 1);
        crearMetrica(sim2, "Protocolo de Ventilación", "Inspección y ajuste de ductos de ventilación secundaria", 75.0f, 35.0f, 2);
        crearMetrica(sim2, "Comunicación con Superficie", "Reporte radial claro según código de emergencias", 80.0f, 25.0f, 3);

        // Simulación 3: EPP & LOTO
        Capacitacion sim3 = capacitacionRepository.save(Capacitacion.builder()
                .codCapacitacion("SIM-003")
                .nombreCapacitacion("Inspección Pre-Uso de EPP y Bloqueo y Etiquetado (LOTO)")
                .descripcionCapacitacion("Práctica de aislamiento de energías peligrosas en maquinaria pesada de faena y verificación de equipo de protección personal.")
                .dificultadCapacitacion("Básico")
                .tiempoLimiteCapacitacion(10)
                .versionActualCapacitacion(1)
                .versionTexto("1.0")
                .umbralAprobacionCapacitacion(85.0f)
                .fechaAltaCapacitacion(ahora)
                .build());

        entornoVRRepository.save(EntornoVR.builder()
                .nombre("Inspección Pre-Uso de EPP y Bloqueo y Etiquetado (LOTO)")
                .escenaUnity("VR_LOTO_Taller_v3.unity")
                .creadoEn(ahora)
                .capacitacion(sim3)
                .build());

        crearMetrica(sim3, "Aislamiento de Energía Cero", "Verificación de energía residual y colocación de candado", 90.0f, 50.0f, 1);
        crearMetrica(sim3, "Inspección de EPP", "Revisión de arnés, casco, botas dieléctricas y guantes", 80.0f, 30.0f, 2);
        crearMetrica(sim3, "Señalización y Delimitación", "Colocación de tarjetas de advertencia y conos", 85.0f, 20.0f, 3);

        // Asignar visibilidad a todas las empresas
        for (Empresa emp : empresas.values()) {
            vincularEmpresaSimulacion(sim1, emp);
            vincularEmpresaSimulacion(sim2, emp);
            vincularEmpresaSimulacion(sim3, emp);
        }
    }

    private void crearMetrica(Capacitacion sim, String nombre, String desc, float umbral, float peso, int orden) {
        ObjetivosCapacitacion obj = objetivosCapacitacionRepository.save(ObjetivosCapacitacion.builder()
                .codObjCapacitacion("OBJ-" + orden)
                .enunciadoOC(nombre)
                .descripcionOC(desc)
                .umbralObjetivo(umbral)
                .pesoObjetivoDefault(peso)
                .fechaInicioOC(LocalDateTime.now())
                .build());

        capacitacionObjetivosRepository.save(CapacitacionObjetivos.builder()
                .capacitacion(sim)
                .objetivoscapacitacion(obj)
                .ordenCapacitacionObjetivo(orden)
                .fechaInicioCapacitacionO(LocalDateTime.now())
                .build());
    }

    private void vincularEmpresaSimulacion(Capacitacion sim, Empresa emp) {
        capacitacionEmpresaRepository.save(CapacitacionEmpresa.builder()
                .capacitacion(sim)
                .empresa(emp)
                .fechaInicioCE(LocalDateTime.now())
                .contadorCapacitacionE(0)
                .build());
    }

    private void seedExamenesYPreguntas(Map<String, Empresa> empresas) {
        Empresa andina = empresas.get("andina");
        Empresa cerro = empresas.get("cerro");
        Empresa yamana = empresas.get("yamana");

        // =========================================================================
        // MINERA ANDINA S.A. - 10 EXÁMENES DE SEGURIDAD Y OPERACIÓN MINERA
        // =========================================================================

        // Examen 1
        Examen ex1 = getOrCreateExamen(andina,
                "Protocolos de Evacuación, Autorrescatadores y Refugios Subterráneos",
                "Evaluación obligatoria sobre procedimientos de emergencia, uso de autorrescatadores de circuito cerrado y uso correcto de refugios mineros en interior mina.");
        vincularProgramaExamen(ex1, 1);
        crearPreguntaConOpciones(andina, ex1,
                "¿Cuál es el primer paso obligatorio al escuchar la alarma de evacuación por incendio o detectar olor a gas mercaptano en interior mina?",
                "Seguridad",
                List.of(
                        new OpcionData("Colocarse el autorrescatador inmediatamente, verificar su hermeticidad y avanzar hacia el refugio minero por la ruta señalizada.", true),
                        new OpcionData("Esperar confirmación visual del humo o consultar al supervisor antes de actuar.", false),
                        new OpcionData("Intentar apagar el fuego con agua sin importar la magnitud del siniestro.", false),
                        new OpcionData("Regresar al polvorín a resguardar los explosivos de la labor.", false)
                ));
        crearPreguntaConOpciones(andina, ex1,
                "¿Cuál es la distancia máxima recomendada entre refugios mineros móviles o fijos en galerías activas?",
                "Normativa",
                List.of(
                        new OpcionData("1000 metros o 15 minutos de caminata normal con autorrescatador colocado.", true),
                        new OpcionData("5000 metros en línea recta desde la bocamina.", false),
                        new OpcionData("50 metros en cada crucero secundario.", false),
                        new OpcionData("No hay límite de distancia si se dispone de camioneta 4x4 en la labor.", false)
                ));
        crearPreguntaConOpciones(andina, ex1,
                "Ante la presencia de humo denso en la galería subterránea, ¿cómo debe desplazarse el personal hacia la salida?",
                "Evacuación",
                List.of(
                        new OpcionData("Pegado a la línea de vida o tuberías, agachado para evitar la zona superior con mayor concentración térmica y de gases tóxicos.", true),
                        new OpcionData("Corriendo con el torso erguido por el centro del túnel.", false),
                        new OpcionData("En hilera tomados de las manos sin utilizar la línea de vida.", false),
                        new OpcionData("Esperando acostado en el piso del crucero a oscuras hasta que llegue la brigada.", false)
                ));

        // Examen 2
        Examen ex2 = getOrCreateExamen(andina,
                "Detección y Monitoreo de Gases Tóxicos e Inflamables en Galerías",
                "Evaluación técnica sobre monitoreo atmosférico continuo, límites permisibles ponderados (LPP) de CO, NO2, H2S y metano (CH4).");
        vincularProgramaExamen(ex2, 2);
        crearPreguntaConOpciones(andina, ex2,
                "¿Cuál es el rango seguro de concentración de Oxígeno (O2) en volumen para permitir el ingreso de trabajadores a labores subterráneas?",
                "Seguridad",
                List.of(
                        new OpcionData("Entre 19.5% y 23.5% de volumen de O2.", true),
                        new OpcionData("Entre 10.0% y 14.5% de volumen de O2.", false),
                        new OpcionData("Mayor al 35.0% de volumen para optimizar el rendimiento físico.", false),
                        new OpcionData("Cualquier porcentaje siempre que las mangas de ventilación estén infladas.", false)
                ));
        crearPreguntaConOpciones(andina, ex2,
                "¿Cuál es el Límite Permisible Ponderado (LPP) del Monóxido de Carbono (CO) según estándar de higiene minera?",
                "Gases",
                List.of(
                        new OpcionData("25 ppm (partes por millón).", true),
                        new OpcionData("500 ppm.", false),
                        new OpcionData("1000 ppm.", false),
                        new OpcionData("No existe límite fijado si la labor cuenta con ventilación forzada secundaria.", false)
                ));
        crearPreguntaConOpciones(andina, ex2,
                "Si un detector multigás portátil activa la alarma de nivel 2 por alta concentración de Ácido Sulfhídrico (H2S), ¿cuál es la acción inmediata?",
                "Emergencia",
                List.of(
                        new OpcionData("Detener tareas de inmediato, colocarse equipo de respiración, evacuar en sentido contrario al flujo de ventilación contaminada y avisar por radio.", true),
                        new OpcionData("Apagar y encender el detector para reiniciar el sensor en la misma labor.", false),
                        new OpcionData("Acelerar los equipos diésel para forzar la dilución del gas por turbulencia.", false),
                        new OpcionData("Rociar agua al ambiente para precipitar el gas sin necesidad de evacuar.", false)
                ));

        // Examen 3
        Examen ex3 = getOrCreateExamen(andina,
                "Aislamiento de Energías Peligrosas y Procedimiento de Bloqueo LOTO",
                "Control sobre las 5 reglas de oro para aislamiento de energías (eléctrica, neumática, hidráulica y gravitacional) y uso de candados y tarjetas personales.");
        vincularProgramaExamen(ex3, 3);
        crearPreguntaConOpciones(andina, ex3,
                "En el procedimiento de Bloqueo y Etiquetado (LOTO), ¿quién es la única persona autorizada para retirar un candado de seguridad personal?",
                "LOTO",
                List.of(
                        new OpcionData("El propio trabajador que lo colocó, tras verificar que la zona de trabajo es completamente segura.", true),
                        new OpcionData("Cualquier compañero de cuadrilla del mismo turno de trabajo.", false),
                        new OpcionData("El supervisor de planta si tiene apuro para energizar la máquina.", false),
                        new OpcionData("El operador de guardia sin requerir notificación previa.", false)
                ));
        crearPreguntaConOpciones(andina, ex3,
                "¿Qué paso es indispensable para comprobar el estado de 'Energía Cero' antes de intervenir un equipo mecánico o eléctrico?",
                "Procedimientos",
                List.of(
                        new OpcionData("Intentar el arranque local desde la botonera o interruptor y medir ausencia de tensión con instrumental calibrado.", true),
                        new OpcionData("Observar que los pilotos luminosos del panel de mando se encuentren apagados.", false),
                        new OpcionData("Tocar momentáneamente los bornes con guante de cuero de descarne.", false),
                        new OpcionData("Desconectar únicamente el fusible térmico del tablero auxiliar.", false)
                ));
        crearPreguntaConOpciones(andina, ex3,
                "Cuando un equipo retiene energía residual (como presión hidráulica o acumuladores de aire comprimido), ¿qué debe realizarse previo al inicio de trabajos?",
                "LOTO",
                List.of(
                        new OpcionData("Purgar, drenar o trabar mecánicamente los componentes hasta disipar y bloquear toda energía almacenada.", true),
                        new OpcionData("Ignorar la presión residual si el motor principal ya no gira.", false),
                        new OpcionData("Colocar cinta de señalización en el manómetro sin despresurizar.", false),
                        new OpcionData("Cubrir las mangueras hidráulicas con mantas ignífugas.", false)
                ));

        // Examen 4
        Examen ex4 = getOrCreateExamen(andina,
                "Geomecánica, Prevención de Caída de Rocas y Técnicas de Fortificación",
                "Evaluación sobre identificación de discontinuidades en el macizo rocoso, acuñadura manual y mecanizada, y sostenimiento con pernos, mallas y shotcrete.");
        vincularProgramaExamen(ex4, 4);
        crearPreguntaConOpciones(andina, ex4,
                "Durante la acuñadura manual con barretilla, ¿cuál es la posición corporal correcta y segura del operador?",
                "Geomecánica",
                List.of(
                        new OpcionData("Acuñar ubicado en zona fortificada o segura, a un lado de la barretilla a 45 grados y nunca debajo de la roca a desprender.", true),
                        new OpcionData("Pararse directamente debajo del planchón para ejercer mayor palanca vertical.", false),
                        new OpcionData("Sujetar la barretilla entre ambas piernas apoyada contra el pecho.", false),
                        new OpcionData("Acuñar desde el frente ciego avanzando de espaldas hacia la salida.", false)
                ));
        crearPreguntaConOpciones(andina, ex4,
                "Al percutir el techo o hastiales con la barretilla de acero, ¿qué sonido indica presencia de un planchón o roca suelta con riesgo de caída?",
                "Geomecánica",
                List.of(
                        new OpcionData("Un sonido sordo, seco o hueco (sonido 'bombo') que delata discontinuidad o separación del macizo.", true),
                        new OpcionData("Un sonido metálico agudo, firme y vibrante característico de roca sana compacta.", false),
                        new OpcionData("Un eco continuo que resuena por toda la labor.", false),
                        new OpcionData("La roca fracturada no emite ningún sonido distinguible al impacto.", false)
                ));
        crearPreguntaConOpciones(andina, ex4,
                "¿Cuál es el rol principal de la combinación de pernos helicoidales con resina/cemento y malla electrosoldada?",
                "Sostenimiento",
                List.of(
                        new OpcionData("Coser las cuñas y discontinuidades del macizo rocoso transfiriendo esfuerzos hacia zonas profundas y estables.", true),
                        new OpcionData("Servir de soporte exclusivo para el tendido de cables de comunicación y tuberías de desagüe.", false),
                        new OpcionData("Aislar la humedad para que no penetre agua a la galería.", false),
                        new OpcionData("Sustituir por completo la necesidad de ventilación forzada en frentes de avance.", false)
                ));

        // Examen 5
        Examen ex5 = getOrCreateExamen(andina,
                "Perforación, Manipulación de Explosivos y Protocolos de Voladura",
                "Normas de seguridad para polvorines, transporte de detonadores y altos explosivos, carga de barrenos, y despeje y verificación post-disparo.");
        vincularProgramaExamen(ex5, 5);
        crearPreguntaConOpciones(andina, ex5,
                "¿Cuál es el requisito indispensable al transportar simultáneamente detonadores y altos explosivos en interior mina?",
                "Explosivos",
                List.of(
                        new OpcionData("Deben trasladarse en vehículos autorizados con compartimentos separados, aislados e ignífugos, o en mochilas porta-detonadores independientes.", true),
                        new OpcionData("Pueden transportarse juntos en la caja trasera de una camioneta estándar si no están conectados.", false),
                        new OpcionData("No hay restricción de transporte si el traslado dura menos de 10 minutos.", false),
                        new OpcionData("Los detonadores pueden llevarse en los bolsillos del mameluco para mayor custodia.", false)
                ));
        crearPreguntaConOpciones(andina, ex5,
                "Si tras una tronadura se detecta un barreno no detonado o 'tiro quedado' en el frente de carguío, ¿qué procedimiento debe seguirse?",
                "Seguridad",
                List.of(
                        new OpcionData("Paralizar la labor, señalizar y acordonar el área, y notificar exclusivamente al supervisor o especialista autorizado en voladuras para su neutralización.", true),
                        new OpcionData("Perforar inmediatamente al lado del barreno fallido con el martillo neumático para descalzarlo.", false),
                        new OpcionData("Tirar con fuerza de los cables del detonador o manguera de choque para extraer el cebo.", false),
                        new OpcionData("Golpear la carga con una barretilla de cobre para fragmentar la emulsión.", false)
                ));
        crearPreguntaConOpciones(andina, ex5,
                "¿Cuál es el tiempo mínimo reglamentario de ventilación que debe respetarse antes de que el personal ingrese a una labor recién disparada?",
                "Procedimientos",
                List.of(
                        new OpcionData("El tiempo estipulado por el estudio de ventilación (mínimo 30 a 45 minutos) y hasta que la medición de gases confirme niveles seguros.", true),
                        new OpcionData("5 minutos posteriores al último estampido audible de la secuencia.", false),
                        new OpcionData("No se requiere esperar si el personal cuenta con mascarilla para polvo común.", false),
                        new OpcionData("Inmediatamente después del disparo para evitar que el material tronado se compacte.", false)
                ));

        // Examen 6
        Examen ex6 = getOrCreateExamen(andina,
                "Operación Segura de Equipos Pesados Mineros (LHD y Camiones de Bajo Perfil)",
                "Reglas de tránsito interior mina, distancias de frenado en rampas, gestión de puntos ciegos en palas cargadoras (Scooptram) y protocolos radiales.");
        vincularProgramaExamen(ex6, 6);
        crearPreguntaConOpciones(andina, ex6,
                "En rampas y galerías principales de interior mina, ¿cuál es la regla general de prioridad de paso vehicular?",
                "Tránsito",
                List.of(
                        new OpcionData("Los camiones o equipos cargados que ascienden por la rampa tienen prioridad sobre los equipos vacíos que descienden, salvo emergencias.", true),
                        new OpcionData("Las camionetas de supervisión livianas tienen siempre preferencia absoluta de paso.", false),
                        new OpcionData("El equipo de menor tamaño tiene prioridad para evitar maniobras de retroceso complejas.", false),
                        new OpcionData("El vehículo que primero toque la bocina en el cruce tiene derecho de paso.", false)
                ));
        crearPreguntaConOpciones(andina, ex6,
                "¿Cuál es la distancia mínima de seguridad que debe conservar un peatón o vehículo liviano detrás de un equipo LHD en operación?",
                "Operación",
                List.of(
                        new OpcionData("Al menos 25 a 30 metros, estableciendo contacto visual y confirmación radial positiva con el operador antes de aproximarse.", true),
                        new OpcionData("2 metros para caminar bajo la luz de los focos de trabajo traseros.", false),
                        new OpcionData("No se exige distancia mínima si el operador tiene encendida la baliza ámbar estroboscópica.", false),
                        new OpcionData("1 metro manteniéndose pegado a los neumáticos gigantes del equipo.", false)
                ));
        crearPreguntaConOpciones(andina, ex6,
                "Al descender con un dumper o camión minero totalmente cargado por una rampa empinada, ¿cuál es la técnica de frenado recomendada?",
                "Operación",
                List.of(
                        new OpcionData("Descender en una marcha baja con el retardador de motor/hidráulico activado, reservando el freno de servicio para detenciones puntuales.", true),
                        new OpcionData("Bajar en punto neutro para optimizar el consumo de combustible diésel.", false),
                        new OpcionData("Mantener pisado a fondo el pedal de freno de servicio durante toda la bajada.", false),
                        new OpcionData("Apagar el motor de combustión para permitir que los frenos de parqueo actúen.", false)
                ));

        // Examen 7
        Examen ex7 = getOrCreateExamen(andina,
                "Seguridad en Trabajos en Altura y Espacios Confinados en Faena",
                "Requisitos para ingreso a tolvas de recepción, silos de mineral, molinos y trabajos sobre plataformas elevadas con sistemas de protección contra caídas (SPDC).");
        vincularProgramaExamen(ex7, 7);
        crearPreguntaConOpciones(andina, ex7,
                "¿A partir de qué altura de trabajo respecto al nivel de piso o plataforma es obligatorio el uso de arnés de cuerpo entero con doble cabo de vida?",
                "Trabajo en Altura",
                List.of(
                        new OpcionData("A partir de 1.80 metros (o 1.50 metros según estándar de faena) o ante riesgo inminente de caída en bordes y fosas abiertas.", true),
                        new OpcionData("Únicamente a partir de los 10 metros de altura sobre el suelo.", false),
                        new OpcionData("Solo en exteriores cuando la velocidad del viento supere los 50 km/h.", false),
                        new OpcionData("No es obligatorio si el trabajador cuenta con más de dos años de antigüedad en planta.", false)
                ));
        crearPreguntaConOpciones(andina, ex7,
                "Para ingresar al interior de una tolva de mineral o molino SAG por tareas de mantenimiento, ¿cuáles son los requisitos indispensables previos?",
                "Espacios Confinados",
                List.of(
                        new OpcionData("Bloqueo LOTO total de equipos aguas arriba y abajo, medición continua de gases/oxígeno, permiso de espacio confinado y vigía exterior permanente.", true),
                        new OpcionData("Ingresar de forma ágil sin vigía exterior para culminar la inspección antes de agotar el aire interior.", false),
                        new OpcionData("Apagar el interruptor lumínico de la tolva y usar casco con linterna minera común.", false),
                        new OpcionData("Abrir la compuerta inferior para permitir que el aire ingrese por gravedad sin monitoreo.", false)
                ));
        crearPreguntaConOpciones(andina, ex7,
                "¿Cuál debe ser la capacidad de resistencia estructural mínima de un punto de anclaje certificado para soportar la detención de caída de un trabajador?",
                "Trabajo en Altura",
                List.of(
                        new OpcionData("5.000 libras fuerza (22.2 kN / aprox. 2.270 kgf) por persona anclada.", true),
                        new OpcionData("200 kilogramos fuerza aplicados en cualquier ángulo.", false),
                        new OpcionData("Cualquier tubería de agua potable de 1 pulgada de diámetro.", false),
                        new OpcionData("1.000 libras fuerza sin importar el factor de caída del absorbedor.", false)
                ));

        // Examen 8
        Examen ex8 = getOrCreateExamen(andina,
                "Manejo Seguro de Sustancias Peligrosas y Soluciones Cianuradas",
                "Requerimientos del Código Internacional para el Manejo del Cianuro, control de pH alcalino en lixiviación, antídotos y protocolos ante derrames químicos.");
        vincularProgramaExamen(ex8, 8);
        crearPreguntaConOpciones(andina, ex8,
                "¿Por qué es crítico mantener un pH alcalino estricto (generalmente mayor a 10.5 o 11) en soluciones de cianuro de sodio para lixiviación?",
                "Químicos",
                List.of(
                        new OpcionData("Para evitar que el ion cianuro reaccione con iones hidrógeno y se volatilice como gas Ácido Cianhídrico (HCN), que es letal al inhalarse.", true),
                        new OpcionData("Para acelerar la corrosión de los tanques de agitación y tuberías de acero.", false),
                        new OpcionData("Para evitar que la solución se congele a temperaturas ambiente bajo cero.", false),
                        new OpcionData("El valor de pH no guarda relación alguna con la emisión de gases tóxicos.", false)
                ));
        crearPreguntaConOpciones(andina, ex8,
                "Ante una salpicadura ocular o cutánea con solución concentrada de cianuro, ¿cuál es la primera medida de emergencia?",
                "Primeros Auxilios",
                List.of(
                        new OpcionData("Acudir inmediatamente a la ducha/lavaojos de emergencia, retirar ropa contaminada y lavar con agua abundante por 15 a 20 minutos mientras se activa la alarma médica.", true),
                        new OpcionData("Frotar enérgicamente con toallas secas para remover el líquido residual.", false),
                        new OpcionData("Colocar crema hidratante sobre la piel para neutralizar químicamente el compuesto.", false),
                        new OpcionData("Inducir inmediatamente el vómito a la víctima si no hubo ingestión.", false)
                ));
        crearPreguntaConOpciones(andina, ex8,
                "¿Qué agente neutralizante se utiliza habitualmente en faenas mineras para destruir soluciones cianuradas derramadas en canaletas de contención?",
                "Químicos",
                List.of(
                        new OpcionData("Hipoclorito de sodio (o peróxido de hidrógeno con catalizador) manteniendo el pH alcalino para oxidar el cianuro a cianato.", true),
                        new OpcionData("Ácido sulfúrico concentrado vertido directamente sobre el derrame.", false),
                        new OpcionData("Combustible diésel para diluir la fase acuosa del reactivo.", false),
                        new OpcionData("Arena común sin aplicar ningún tratamiento oxidante complementario.", false)
                ));

        // Examen 9
        Examen ex9 = getOrCreateExamen(andina,
                "Primeros Auxilios, Soporte Vital y Rescate en Emergencias Mineras",
                "Protocolo PAS (Proteger, Avisar, Socorrer), evaluación primaria ABCDE, manejo de torniquetes tácticos para hemorragias exanguinantes y uso de camillas de rescate.");
        vincularProgramaExamen(ex9, 9);
        crearPreguntaConOpciones(andina, ex9,
                "Al encontrar a un compañero accidentado inconsciente en el interior de una labor subterránea, ¿cuál es el primer paso del protocolo PAS?",
                "Primeros Auxilios",
                List.of(
                        new OpcionData("PROTEGER: Asegurar que la escena sea segura (descartar caída de rocas inminente, cables energizados o atmósfera tóxica) antes de acercarse.", true),
                        new OpcionData("SOCORRER: Arrastrar a la víctima por los brazos hacia la entrada de la galería inmediatamente.", false),
                        new OpcionData("Darle de beber café caliente para estimular su nivel de consciencia.", false),
                        new OpcionData("Retirar el casco y moverle la cabeza repetidamente para verificar respuesta pupilar.", false)
                ));
        crearPreguntaConOpciones(andina, ex9,
                "Ante una hemorragia arterial masiva y exanguinante en una extremidad producida por corte con plancha de desgaste, ¿cuál es el procedimiento indicado?",
                "Primeros Auxilios",
                List.of(
                        new OpcionData("Aplicar presión directa inmediata y colocar un torniquete táctico homologado por encima de la herida, anotando con claridad la hora de colocación.", true),
                        new OpcionData("Efectuar un torniquete con alambre de fardos apretándolo con una pinza de electricista.", false),
                        new OpcionData("Lavar la herida abierta con solvente de limpieza dieléctrico.", false),
                        new OpcionData("Aflojar el vendaje compresivo cada 30 segundos para permitir sangrado controlado.", false)
                ));
        crearPreguntaConOpciones(andina, ex9,
                "Para la extracción vertical de un lesionado a través de piques, chimeneas de ventilación o espacios reducidos, ¿qué elemento de inmovilización es el indicado?",
                "Rescate",
                List.of(
                        new OpcionData("Camilla de rescate envolvente tipo Sked o canasta con collarín cervical e inmovilización espinal integral.", true),
                        new OpcionData("Trasladar al accidentado en la cuchara delantera de una pala Scoop sin amarras.", false),
                        new OpcionData("Llevar al herido a horcajadas en la espalda de un brigadista por la escalera de gato.", false),
                        new OpcionData("Sujetar a la víctima con una soga atada al pecho sin tabla espinal rígida.", false)
                ));

        // Examen 10
        Examen ex10 = getOrCreateExamen(andina,
                "Seguridad Eléctrica y Subestaciones Transformadoras en Mina Subterránea",
                "Operación de subestaciones móviles de interior mina, líneas de media tensión (13.2 kV / 6.6 kV), cables de arrastre (trailing cables) y sistemas de monitoreo de falla a tierra.");
        vincularProgramaExamen(ex10, 10);
        crearPreguntaConOpciones(andina, ex10,
                "¿Cuál es el rol crítico del sistema de relé de protección contra fallas a tierra (Ground Fault) y verificación de continuidad de tierra (Ground Check)?",
                "Electricidad",
                List.of(
                        new OpcionData("Desconectar automáticamente el suministro eléctrico en milisegundos ante una corriente de fuga o corte del conductor a tierra para proteger la vida humana.", true),
                        new OpcionData("Aumentar el amperaje en los motores eléctricos para duplicar su velocidad de perforación.", false),
                        new OpcionData("Mantener caliente el cable de potencia para impedir condensación superficial de agua.", false),
                        new OpcionData("Eliminar la necesidad de colocar interruptores termomagnéticos en las subestaciones.", false)
                ));
        crearPreguntaConOpciones(andina, ex10,
                "Antes de manipular, enrollar o reparar un cable de arrastre de alta tensión ('trailing cable') de un jumbo o cargador eléctrico, ¿qué medida es obligatoria?",
                "Electricidad",
                List.of(
                        new OpcionData("Desconectar en la subestación, aplicar bloqueo y etiquetado LOTO, verificar ausencia de tensión con detector homologado y poner a tierra las fases.", true),
                        new OpcionData("Tomar el cable con las manos enguantadas para percibir si vibra con corriente activa.", false),
                        new OpcionData("Rociar el cable con agua a presión para detectar chispas de fuga en la cubierta de goma.", false),
                        new OpcionData("Pisar el cable con botas de goma mientras otro operario activa la cuchilla seccionadora.", false)
                ));
        crearPreguntaConOpciones(andina, ex10,
                "Ante un amago de fuego en el panel de control de una subestación transformadora subterránea energizada, ¿qué agente extintor está terminantemente PROHIBIDO?",
                "Emergencia",
                List.of(
                        new OpcionData("Agua a chorro directo o soluciones espumógenas acuosas no dieléctricas por riesgo fatal de arco eléctrico y electrocución.", true),
                        new OpcionData("Extintor de Dióxido de Carbono (CO2) apto para instalaciones eléctricas clase C.", false),
                        new OpcionData("Polvo Químico Seco (PQS) de tipo ABC.", false),
                        new OpcionData("Gas limpio halogenado que desplaza el oxígeno del compartimento estanco.", false)
                ));

        // =========================================================================
        // OTRAS EMPRESAS (CERRO VANGUARDIA Y YAMANA GOLD)
        // =========================================================================

        // Cerro Vanguardia S.A.
        Examen exCerro = getOrCreateExamen(cerro,
                "Evaluación de Ventilación y Manejo de Gases Tóxicos",
                "Evaluación técnica sobre monitoreo atmosférico, límites permisibles y ventilación en labores subterráneas.");
        vincularProgramaExamen(exCerro, 1);
        crearPreguntaConOpciones(cerro, exCerro,
                "¿Cuál es el límite permisible ponderado máximo de concentración de Monóxido de Carbono (CO) según estándar minero?",
                "Gases",
                List.of(
                        new OpcionData("25 ppm (partes por millón).", true),
                        new OpcionData("500 ppm.", false),
                        new OpcionData("1000 ppm.", false),
                        new OpcionData("No tiene límite si hay ventilación secundaria activa.", false)
                ));
        crearPreguntaConOpciones(cerro, exCerro,
                "¿Qué porcentaje mínimo de Oxígeno (O2) debe existir en la atmósfera subterránea para permitir el ingreso de trabajadores?",
                "Seguridad",
                List.of(
                        new OpcionData("19.5% de volumen.", true),
                        new OpcionData("12.0% de volumen.", false),
                        new OpcionData("35.0% de volumen.", false),
                        new OpcionData("15.0% de volumen.", false)
                ));

        // Yamana Gold Argentina
        Examen exYamana = getOrCreateExamen(yamana,
                "Examen de Prevención de Riesgos y Bloqueo LOTO",
                "Control de conocimientos sobre las 5 reglas de oro de aislamiento de energías y uso de EPP para plantas y mina.");
        vincularProgramaExamen(exYamana, 1);
        crearPreguntaConOpciones(yamana, exYamana,
                "En el procedimiento de Bloqueo y Etiquetado (LOTO), ¿quién es la única persona autorizada a retirar un candado de bloqueo?",
                "LOTO",
                List.of(
                        new OpcionData("El trabajador que colocó el candado tras verificar que el área es segura.", true),
                        new OpcionData("Cualquier compañero del mismo turno.", false),
                        new OpcionData("El supervisor de turno si tiene prisa por encender el equipo.", false),
                        new OpcionData("El operador del equipo sin necesidad de autorización.", false)
                ));
        crearPreguntaConOpciones(yamana, exYamana,
                "¿Qué debe verificarse siempre tras aplicar el bloqueo mecánico y eléctrico a un equipo?",
                "Procedimientos",
                List.of(
                        new OpcionData("La comprobación de 'Energía Cero' intentando encender el equipo localmente.", true),
                        new OpcionData("Que la llave quede colocada en el tablero.", false),
                        new OpcionData("Que el equipo esté pintado de amarillo.", false),
                        new OpcionData("Que haya suficiente combustible en el tanque.", false)
                ));
    }

    private Examen getOrCreateExamen(Empresa empresa, String nombreExamen, String descripcionExamen) {
        return examenRepository.findAll().stream()
                .filter(e -> e.getNombreExamen().equalsIgnoreCase(nombreExamen)
                        && e.getEmpresa() != null
                        && e.getEmpresa().getIdEmpresa().equals(empresa.getIdEmpresa()))
                .findFirst()
                .orElseGet(() -> examenRepository.save(Examen.builder()
                        .nombreExamen(nombreExamen)
                        .descripcionExamen(descripcionExamen)
                        .versionExamen(1)
                        .ordenAleatorio(true)
                        .empresa(empresa)
                        .build()));
    }

    private void vincularProgramaExamen(Examen examen, int orden) {
        if (examen.getProgramaExamenes() != null && !examen.getProgramaExamenes().isEmpty()) return;
        ProgramaExamen pe = ProgramaExamen.builder()
                .examen(examen)
                .maxIntentosProgramaExamen(3)
                .notaMinimaProgramaExamen(75.0f)
                .obligatorioProgramaExamen(true)
                .ponderacionExamen(10.0f)
                .ordenProgramaExamen(orden)
                .fechaAltaPE(LocalDateTime.now())
                .build();
        programaExamenRepository.save(pe);
        examen.getProgramaExamenes().add(pe);
    }

    private static class OpcionData {
        String texto;
        boolean correcta;
        OpcionData(String texto, boolean correcta) {
            this.texto = texto;
            this.correcta = correcta;
        }
    }

    private void crearPreguntaConOpciones(Empresa emp, Examen examen, String enunciado, String categoria, List<OpcionData> opciones) {
        boolean yaExiste = examen.getExamenPreguntas().stream()
                .anyMatch(ep -> ep.getPregunta() != null && ep.getPregunta().getEnunciadoPregunta().equalsIgnoreCase(enunciado));
        if (yaExiste) return;

        Pregunta preg = preguntaRepository.save(Pregunta.builder()
                .enunciadoPregunta(enunciado)
                .categoria(categoria)
                .empresa(emp)
                .build());

        int ordenOpcion = 1;
        for (OpcionData opData : opciones) {
            opcionPreguntaRepository.save(OpcionPregunta.builder()
                    .pregunta(preg)
                    .textoOpcionPregunta(opData.texto)
                    .esCorrecta(opData.correcta)
                    .ordenOpcionPregunta(ordenOpcion++)
                    .build());
        }

        int orden = examen.getExamenPreguntas().size() + 1;
        ExamenPregunta ep = ExamenPregunta.builder()
                .examen(examen)
                .pregunta(preg)
                .ordenExamenPregunta(orden)
                .ponderacionExamenPregunta(33.33f)
                .fechaInicioExamenPregunta(LocalDateTime.now())
                .build();

        examen.getExamenPreguntas().add(ep);
        examenRepository.save(examen);
    }
}
