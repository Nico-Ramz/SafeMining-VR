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
@Order(3) // Se ejecuta después del DataInitializer principal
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

        // Entornos VR
        EntornoVR envFuego = entornoVRRepository.save(EntornoVR.builder()
                .identificadorEscenaEntorno("VR_Subterraneo_Fuego_v2.unity")
                .descripcionEntorno("Escena subterránea profunda con generación de humo y fuego activo")
                .build());

        EntornoVR envGases = entornoVRRepository.save(EntornoVR.builder()
                .identificadorEscenaEntorno("VR_Ventilacion_Gases_v1.unity")
                .descripcionEntorno("Galerías interconectadas con niveles dinámicos de gases tóxicos")
                .build());

        EntornoVR envLOTO = entornoVRRepository.save(EntornoVR.builder()
                .identificadorEscenaEntorno("VR_LOTO_Taller_v3.unity")
                .descripcionEntorno("Área de subestación eléctrica y tableros de bloqueo y etiquetado")
                .build());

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
                .fechaAltaCapacitacion(LocalDateTime.now())
                .entornoVR(envFuego)
                .build());

        crearMetrica(sim1, "Tiempo de Respuesta", "Tiempo total en alcanzar la zona segura", 70.0f, 30.0f);
        crearMetrica(sim1, "Cumplimiento de Protocolo", "Seguimiento correcto del protocolo de evacuación", 75.0f, 40.0f);
        crearMetrica(sim1, "Uso de EPP y Autorrescatador", "Correcta colocación del equipo de respiración autónoma", 80.0f, 30.0f);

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
                .fechaAltaCapacitacion(LocalDateTime.now())
                .entornoVR(envGases)
                .build());

        crearMetrica(sim2, "Precisión de Medición", "Calibración y lectura correcta del detector multigás", 85.0f, 40.0f);
        crearMetrica(sim2, "Protocolo de Ventilación", "Inspección y ajuste de ductos de ventilación secundaria", 75.0f, 35.0f);
        crearMetrica(sim2, "Comunicación con Superficie", "Reporte radial claro según código de emergencias", 80.0f, 25.0f);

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
                .fechaAltaCapacitacion(LocalDateTime.now())
                .entornoVR(envLOTO)
                .build());

        crearMetrica(sim3, "Aislamiento de Energía Cero", "Verificación de energía residual y colocación de candado", 90.0f, 50.0f);
        crearMetrica(sim3, "Inspección de EPP", "Revisión de arnés, casco, botas dieléctricas y guantes", 80.0f, 30.0f);
        crearMetrica(sim3, "Señalización y Delimitación", "Colocación de tarjetas de advertencia y conos", 85.0f, 20.0f);

        // Asignar visibilidad a todas las empresas
        for (Empresa emp : empresas.values()) {
            vincularEmpresaSimulacion(sim1, emp);
            vincularEmpresaSimulacion(sim2, emp);
            vincularEmpresaSimulacion(sim3, emp);
        }
    }

    private void crearMetrica(Capacitacion sim, String nombre, String desc, float umbral, float peso) {
        ObjetivosCapacitacion obj = objetivosCapacitacionRepository.save(ObjetivosCapacitacion.builder()
                .nombreObjetivo(nombre)
                .descripcionObjetivo(desc)
                .umbralMinimoObjetivo(umbral)
                .fechaAltaObjetivo(LocalDateTime.now())
                .build());

        capacitacionObjetivosRepository.save(CapacitacionObjetivos.builder()
                .capacitacion(sim)
                .objetivo(obj)
                .pesoObjetivo(peso)
                .build());
    }

    private void vincularEmpresaSimulacion(Capacitacion sim, Empresa emp) {
        capacitacionEmpresaRepository.save(CapacitacionEmpresa.builder()
                .capacitacion(sim)
                .empresa(emp)
                .fechaAsignacion(LocalDateTime.now())
                .build());
    }

    private void seedExamenesYPreguntas(Map<String, Empresa> empresas) {
        if (examenRepository.count() > 0) return;

        // Minera Andina S.A.
        Empresa andina = empresas.get("andina");
        Examen exAndina = examenRepository.save(Examen.builder()
                .nombreExamen("Evaluación Teórica de Seguridad y Protocolos Subterráneos")
                .descripcionExamen("Examen obligatorio para personal de interior mina enfocado en evacuación, autorrescatadores y refugios mineros.")
                .versionExamen(1)
                .ordenAleatorio(true)
                .empresa(andina)
                .build());

        crearPreguntaConOpciones(andina, exAndina,
                "¿Cuál es el primer paso obligatorio al escuchar la alarma de evacuación por incendio en interior mina?",
                "Seguridad",
                List.of(
                        new OpcionData("Colocarse el autorrescatador inmediatamente y verificar su hermeticidad.", true),
                        new OpcionData("Esperar confirmación visual del humo antes de actuar.", false),
                        new OpcionData("Intentar apagar el fuego con agua sin importar la magnitud.", false),
                        new OpcionData("Regresar al polvorín a resguardar los explosivos.", false)
                ));

        crearPreguntaConOpciones(andina, exAndina,
                "¿Cuál es la distancia máxima recomendada entre refugios mineros en galerías activas?",
                "Normativa",
                List.of(
                        new OpcionData("1000 metros o 15 minutos de caminata normal con autorrescatador.", true),
                        new OpcionData("5000 metros en línea recta.", false),
                        new OpcionData("50 metros en cada crucero.", false),
                        new OpcionData("No hay límite si se cuenta con vehículo liviano.", false)
                ));

        crearPreguntaConOpciones(andina, exAndina,
                "Ante la presencia de humo denso en la galería, ¿cómo debe desplazarse el personal hacia la salida?",
                "Evacuación",
                List.of(
                        new OpcionData("Pegado a la línea de vida o tuberías, agachado para evitar la zona superior con mayor concentración de calor y gases.", true),
                        new OpcionData("Corriendo lo más rápido posible de pie.", false),
                        new OpcionData("En grupo tomado de las manos sin usar la línea de vida.", false),
                        new OpcionData("Esperando acostado en el piso hasta que llegue la brigada de rescate.", false)
                ));

        // Cerro Vanguardia S.A.
        Empresa cerro = empresas.get("cerro");
        Examen exCerro = examenRepository.save(Examen.builder()
                .nombreExamen("Evaluación de Ventilación y Manejo de Gases Tóxicos")
                .descripcionExamen("Evaluación técnica sobre monitoreo atmosférico, límites permisibles y ventilación en labores subterráneas.")
                .versionExamen(1)
                .ordenAleatorio(true)
                .empresa(cerro)
                .build());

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

        crearPreguntaConOpciones(cerro, exCerro,
                "Si un detector multigás emite una alarma por presencia de Ácido Sulfhídrico (H2S), ¿cuál es la acción inmediata?",
                "Emergencia",
                List.of(
                        new OpcionData("Evacuar inmediatamente en dirección contraria al flujo del viento / ventilación y avisar por radio.", true),
                        new OpcionData("Silenciar la alarma y continuar perforando.", false),
                        new OpcionData("Buscar el origen de la fuga sin protección respiratoria.", false),
                        new OpcionData("Esperar a que el gas se disipe solo.", false)
                ));

        // Yamana Gold Argentina
        Empresa yamana = empresas.get("yamana");
        Examen exYamana = examenRepository.save(Examen.builder()
                .nombreExamen("Examen de Prevención de Riesgos y Bloqueo LOTO")
                .descripcionExamen("Control de conocimientos sobre las 5 reglas de oro de aislamiento de energías y uso de EPP para plantas y mina.")
                .versionExamen(1)
                .ordenAleatorio(true)
                .empresa(yamana)
                .build());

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

        crearPreguntaConOpciones(yamana, exYamana,
                "¿Con qué frecuencia debe realizarse la inspección visual del arnés de seguridad para trabajos en altura?",
                "EPP",
                List.of(
                        new OpcionData("Antes de cada uso por parte del usuario y periódicamente por personal competente.", true),
                        new OpcionData("Una vez al año únicamente.", false),
                        new OpcionData("Solo si el arnés sufrió una caída previa.", false),
                        new OpcionData("No requiere inspección si es de marca certificada.", false)
                ));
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
        Pregunta preg = preguntaRepository.save(Pregunta.builder()
                .enunciadoPregunta(enunciado)
                .categoria(categoria)
                .empresa(emp)
                .build());

        for (OpcionData opData : opciones) {
            opcionPreguntaRepository.save(OpcionPregunta.builder()
                    .pregunta(preg)
                    .textoOpcion(opData.texto)
                    .esCorrecta(opData.correcta)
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
