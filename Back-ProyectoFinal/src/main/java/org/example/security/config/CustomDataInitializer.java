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

import java.time.LocalDate;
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
    private final CoordinadorRepository coordinadorRepository;
    private final ProgramaRepository programaRepository;
    private final EstadoProgramaRepository estadoProgramaRepository;
    private final EstadoCapacitadoProgramaRepository estadoCapacitadoProgramaRepository;
    private final ProgramaCapacitacionRepository programaCapacitacionRepository;
    private final ProgramaExamenRepository programaExamenRepository;
    private final CoordinadorProgramaRepository coordinadorProgramaRepository;
    private final CapacitadoProgramaRepository capacitadoProgramaRepository;
    private final ObjetivosCapacitacionProgramaRepository objetivosCapacitacionProgramaRepository;
    private final NotificacionesRepository notificacionesRepository;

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

        // 6. Programas de Capacitación iniciales (F3)
        seedProgramas(empresas);

        // 7. Saneamiento de coordinadores inválidos, nombres de personas y aseguramiento de objetivos de programas
        limpiarCoordinadoresInvalidos();
        sanitizarNombresYRoles();
        seedObjetivosParaProgramaCapacitacionExistentes();

        // 8. Permisos modulares para Reportes (I1)
        setupPermisosReportes();

        // 9. Permisos modulares para Dashboard (I2)
        setupPermisosDashboard();

        // 10. Notificaciones iniciales por rol
        seedNotificaciones(empresas);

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

    private void setupPermisosReportes() {
        // 1. Permiso modular para reportes de empresa
        Permiso permisoReportesEmpresa = permisoRepository.findByModulo("REPORTES_EMPRESA").orElse(null);
        if (permisoReportesEmpresa == null) {
            permisoReportesEmpresa = Permiso.builder()
                    .modulo("REPORTES_EMPRESA")
                    .adminOnly(false)
                    .build();
            permisoReportesEmpresa = permisoRepository.save(permisoReportesEmpresa);
        }
        // Forzar limpieza y reasignación correcta
        permisoReportesEmpresa.getFrontendPaths().clear();
        FrontendPath compPath = frontendPathRepository.findByUrl("/company/reports").orElse(null);
        if (compPath != null) permisoReportesEmpresa.getFrontendPaths().add(compPath);
        permisoRepository.save(permisoReportesEmpresa);

        // Permiso modular para reportes de coordinador
        Permiso permisoReportesCoord = permisoRepository.findByModulo("REPORTES_COORDINADOR").orElse(null);
        if (permisoReportesCoord == null) {
            permisoReportesCoord = Permiso.builder()
                    .modulo("REPORTES_COORDINADOR")
                    .adminOnly(false)
                    .build();
            permisoReportesCoord = permisoRepository.save(permisoReportesCoord);
        }
        // Forzar limpieza y reasignación correcta
        permisoReportesCoord.getFrontendPaths().clear();
        FrontendPath coordPath = frontendPathRepository.findByUrl("/coordinator/reports").orElse(null);
        if (coordPath != null) permisoReportesCoord.getFrontendPaths().add(coordPath);
        permisoRepository.save(permisoReportesCoord);

        // Asociar endpoints de empleados y programas (tanto /api/v1 como /api)
        List<Endpoint> reportEndpoints = endpointRepository.findAll().stream()
                .filter(e -> e.getPath().contains("/reportes/empleados") || e.getPath().contains("/reportes/programas"))
                .collect(Collectors.toList());

        for (Endpoint endpoint : reportEndpoints) {
            boolean hasEndpointEmp = permisoEndpointRepository
                    .findByPermisoIdAndEndpointId(permisoReportesEmpresa.getId(), endpoint.getId()).isPresent();
            if (!hasEndpointEmp) {
                PermisoEndpoint pe = PermisoEndpoint.builder()
                        .permiso(permisoReportesEmpresa)
                        .endpoint(endpoint)
                        .fechaAsignacion(LocalDateTime.now())
                        .build();
                permisoEndpointRepository.save(pe);
            }
            
            boolean hasEndpointCoord = permisoEndpointRepository
                    .findByPermisoIdAndEndpointId(permisoReportesCoord.getId(), endpoint.getId()).isPresent();
            if (!hasEndpointCoord) {
                PermisoEndpoint pe = PermisoEndpoint.builder()
                        .permiso(permisoReportesCoord)
                        .endpoint(endpoint)
                        .fechaAsignacion(LocalDateTime.now())
                        .build();
                permisoEndpointRepository.save(pe);
            }
        }

        asignarPermisoARolSiNoExiste("ROLE_COMPANY", permisoReportesEmpresa);
        removerPermisoDeRol("ROLE_COORDINATOR", permisoReportesEmpresa); // Cleanup if previously assigned
        
        asignarPermisoARolSiNoExiste("ROLE_COORDINATOR", permisoReportesCoord);
        removerPermisoDeRol("ROLE_COMPANY", permisoReportesCoord); // Cleanup if previously assigned

        // 2. Permiso modular para reportes globales (SysAdmin)
        Permiso permisoReportesGlobal = permisoRepository.findByModulo("REPORTES_GLOBALES").orElse(null);
        if (permisoReportesGlobal == null) {
            permisoReportesGlobal = Permiso.builder()
                    .modulo("REPORTES_GLOBALES")
                    .adminOnly(true)
                    .build();
            permisoReportesGlobal = permisoRepository.save(permisoReportesGlobal);

            FrontendPath adminPath = frontendPathRepository.findByUrl("/admin/reports").orElse(null);
            if (adminPath != null) permisoReportesGlobal.getFrontendPaths().add(adminPath);
            permisoRepository.save(permisoReportesGlobal);
        }

        List<Endpoint> globalEndpoints = endpointRepository.findAll().stream()
                .filter(e -> e.getPath().contains("/reportes/global"))
                .collect(Collectors.toList());

        for (Endpoint endpoint : globalEndpoints) {
            boolean hasEndpoint = permisoEndpointRepository
                    .findByPermisoIdAndEndpointId(permisoReportesGlobal.getId(), endpoint.getId()).isPresent();
            if (!hasEndpoint) {
                PermisoEndpoint pe = PermisoEndpoint.builder()
                        .permiso(permisoReportesGlobal)
                        .endpoint(endpoint)
                        .fechaAsignacion(LocalDateTime.now())
                        .build();
                permisoEndpointRepository.save(pe);
            }
        }

        asignarPermisoARolSiNoExiste("ROLE_ADMIN", permisoReportesGlobal);
    }

    private void setupPermisosDashboard() {
        // 1. Permiso modular para dashboard de empresa
        Permiso permisoDashboardEmpresa = permisoRepository.findByModulo("DASHBOARD_EMPRESA").orElse(null);
        if (permisoDashboardEmpresa == null) {
            permisoDashboardEmpresa = Permiso.builder()
                    .modulo("DASHBOARD_EMPRESA")
                    .adminOnly(false)
                    .build();
            permisoDashboardEmpresa = permisoRepository.save(permisoDashboardEmpresa);
        }
        permisoDashboardEmpresa.getFrontendPaths().clear();
        FrontendPath compPath = frontendPathRepository.findByUrl("/company").orElse(null);
        if (compPath != null) {
            permisoDashboardEmpresa.getFrontendPaths().add(compPath);
        }
        permisoRepository.save(permisoDashboardEmpresa);

        List<Endpoint> compEndpoints = endpointRepository.findAll().stream()
                .filter(e -> e.getPath().contains("/dashboard/empresa"))
                .collect(Collectors.toList());

        for (Endpoint endpoint : compEndpoints) {
            boolean hasEndpoint = permisoEndpointRepository
                    .findByPermisoIdAndEndpointId(permisoDashboardEmpresa.getId(), endpoint.getId()).isPresent();
            if (!hasEndpoint) {
                PermisoEndpoint pe = PermisoEndpoint.builder()
                        .permiso(permisoDashboardEmpresa)
                        .endpoint(endpoint)
                        .fechaAsignacion(LocalDateTime.now())
                        .build();
                permisoEndpointRepository.save(pe);
            }
        }

        asignarPermisoARolSiNoExiste("ROLE_COMPANY", permisoDashboardEmpresa);
        removerPermisoDeRol("ROLE_ADMIN", permisoDashboardEmpresa); // Cleanup

        // 2. Permiso modular para dashboard de coordinador
        Permiso permisoDashboardCoord = permisoRepository.findByModulo("DASHBOARD_COORDINADOR").orElse(null);
        if (permisoDashboardCoord == null) {
            permisoDashboardCoord = Permiso.builder()
                    .modulo("DASHBOARD_COORDINADOR")
                    .adminOnly(false)
                    .build();
            permisoDashboardCoord = permisoRepository.save(permisoDashboardCoord);
        }
        permisoDashboardCoord.getFrontendPaths().clear();
        FrontendPath coordPath = frontendPathRepository.findByUrl("/coordinator").orElse(null);
        if (coordPath != null) {
            permisoDashboardCoord.getFrontendPaths().add(coordPath);
        }
        permisoRepository.save(permisoDashboardCoord);

        List<Endpoint> coordEndpoints = endpointRepository.findAll().stream()
                .filter(e -> e.getPath().contains("/dashboard/coordinador"))
                .collect(Collectors.toList());

        for (Endpoint endpoint : coordEndpoints) {
            boolean hasEndpoint = permisoEndpointRepository
                    .findByPermisoIdAndEndpointId(permisoDashboardCoord.getId(), endpoint.getId()).isPresent();
            if (!hasEndpoint) {
                PermisoEndpoint pe = PermisoEndpoint.builder()
                        .permiso(permisoDashboardCoord)
                        .endpoint(endpoint)
                        .fechaAsignacion(LocalDateTime.now())
                        .build();
                permisoEndpointRepository.save(pe);
            }
        }

        asignarPermisoARolSiNoExiste("ROLE_COORDINATOR", permisoDashboardCoord);
        removerPermisoDeRol("ROLE_COMPANY", permisoDashboardCoord); // Cleanup
        removerPermisoDeRol("ROLE_ADMIN", permisoDashboardCoord); // Cleanup

        // 3. Permiso modular para dashboard de sistema (SysAdmin)
        Permiso permisoDashboardSistema = permisoRepository.findByModulo("DASHBOARD_SISTEMA").orElse(null);
        if (permisoDashboardSistema == null) {
            permisoDashboardSistema = Permiso.builder()
                    .modulo("DASHBOARD_SISTEMA")
                    .adminOnly(true)
                    .build();
            permisoDashboardSistema = permisoRepository.save(permisoDashboardSistema);

            FrontendPath adminPath = frontendPathRepository.findByUrl("/admin").orElse(null);
            if (adminPath != null) {
                permisoDashboardSistema.getFrontendPaths().add(adminPath);
            }
            permisoRepository.save(permisoDashboardSistema);
        }

        List<Endpoint> sistemaEndpoints = endpointRepository.findAll().stream()
                .filter(e -> e.getPath().contains("/dashboard/sistema"))
                .collect(Collectors.toList());

        for (Endpoint endpoint : sistemaEndpoints) {
            boolean hasEndpoint = permisoEndpointRepository
                    .findByPermisoIdAndEndpointId(permisoDashboardSistema.getId(), endpoint.getId()).isPresent();
            if (!hasEndpoint) {
                PermisoEndpoint pe = PermisoEndpoint.builder()
                        .permiso(permisoDashboardSistema)
                        .endpoint(endpoint)
                        .fechaAsignacion(LocalDateTime.now())
                        .build();
                permisoEndpointRepository.save(pe);
            }
        }

        asignarPermisoARolSiNoExiste("ROLE_ADMIN", permisoDashboardSistema);
    }

    private void asignarPermisoARolSiNoExiste(String roleName, Permiso permiso) {
        Role role = roleRepository.findByName(roleName).orElse(null);
        if (role != null) {
            boolean hasPermiso = rolPermisoRepository.findByRoleIdAndPermisoId(role.getId(), permiso.getId()).isPresent();
            if (!hasPermiso) {
                RolPermiso rp = RolPermiso.builder()
                        .role(role)
                        .permiso(permiso)
                        .fechaAltaRolPermiso(LocalDateTime.now())
                        .build();
                rolPermisoRepository.save(rp);
            }
        }
    }

    private void removerPermisoDeRol(String roleName, Permiso permiso) {
        if (permiso == null) return;
        Role role = roleRepository.findByName(roleName).orElse(null);
        if (role != null) {
            rolPermisoRepository.findByRoleIdAndPermisoId(role.getId(), permiso.getId())
                    .ifPresent(rolPermisoRepository::delete);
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
        AppUser luciaUser = getOrCreateUser("lucia", "Lucia123@", "lucia@mineraandina.com", andina, roleCoordinator);
        getOrCreateCoordinador(luciaUser, "Lucía", "Méndez", "lucia@mineraandina.com", andina);
        AppUser pabloUser = getOrCreateUser("pablo", "Pablo123@", "pablo@mineraandina.com", andina, roleCoordinator);
        getOrCreateCoordinador(pabloUser, "Pablo", "Salgado", "pablo@mineraandina.com", andina);
        AppUser esteban = getOrCreateUser("esteban", "Esteban123@", "esteban@mineraandina.com", andina, roleUser);
        getOrCreateCapacitado(esteban, "Esteban", "Morales", "esteban@mineraandina.com", andina);
        AppUser valeria = getOrCreateUser("valeria", "Valeria123@", "valeria@mineraandina.com", andina, roleUser);
        getOrCreateCapacitado(valeria, "Valeria", "Gómez", "valeria@mineraandina.com", andina);

        // 3. Cerro Vanguardia S.A.
        Empresa cerro = empresas.get("cerro");
        getOrCreateUser("fernando", "Fernando123@", "fernando@cerrovanguardia.com", cerro, roleCompany);
        AppUser sofiaUser = getOrCreateUser("sofia", "Sofia123@", "sofia@cerrovanguardia.com", cerro, roleCoordinator);
        getOrCreateCoordinador(sofiaUser, "Sofía", "Castro", "sofia@cerrovanguardia.com", cerro);
        AppUser gabrielUser = getOrCreateUser("gabriel", "Gabriel123@", "gabriel@cerrovanguardia.com", cerro, roleCoordinator);
        getOrCreateCoordinador(gabrielUser, "Gabriel", "Vargas", "gabriel@cerrovanguardia.com", cerro);
        AppUser mateo = getOrCreateUser("mateo", "Mateo123@", "mateo@cerrovanguardia.com", cerro, roleUser);
        getOrCreateCapacitado(mateo, "Mateo", "Pérez", "mateo@cerrovanguardia.com", cerro);
        AppUser camila = getOrCreateUser("camila", "Camila123@", "camila@cerrovanguardia.com", cerro, roleUser);
        getOrCreateCapacitado(camila, "Camila", "Silva", "camila@cerrovanguardia.com", cerro);

        // 4. Yamana Gold Argentina
        Empresa yamana = empresas.get("yamana");
        getOrCreateUser("rodrigo", "Rodrigo123@", "rodrigo@yamanagold.com", yamana, roleCompany);
        AppUser danielaUser = getOrCreateUser("daniela", "Daniela123@", "daniela@yamanagold.com", yamana, roleCoordinator);
        getOrCreateCoordinador(danielaUser, "Daniela", "López", "daniela@yamanagold.com", yamana);
        AppUser matiasUser = getOrCreateUser("matias", "Matias123@", "matias@yamanagold.com", yamana, roleCoordinator);
        getOrCreateCoordinador(matiasUser, "Matías", "Peralta", "matias@yamanagold.com", yamana);
        AppUser agustin = getOrCreateUser("agustin", "Agustin123@", "agustin@yamanagold.com", yamana, roleUser);
        getOrCreateCapacitado(agustin, "Agustin", "Ríos", "agustin@yamanagold.com", yamana);
        AppUser florencia = getOrCreateUser("florencia", "Florencia123@", "florencia@yamanagold.com", yamana, roleUser);
        getOrCreateCapacitado(florencia, "Florencia", "Torres", "florencia@yamanagold.com", yamana);
    }

    private Coordinador getOrCreateCoordinador(AppUser user, String nombre, String apellido, String email, Empresa empresa) {
        return coordinadorRepository.findAll().stream()
                .filter(c -> c.getUsuario() != null && c.getUsuario().getId().equals(user.getId()))
                .findFirst()
                .orElseGet(() -> {
                    Coordinador coord = Coordinador.builder()
                            .nombreCoordinador(nombre)
                            .apellidoCoordinador(apellido)
                            .emailCoordinador(email)
                            .usuario(user)
                            .empresa(empresa)
                            .fechaAltaCoordinador(LocalDateTime.now())
                            .build();
                    return coordinadorRepository.save(coord);
                });
    }

    private AppUser getOrCreateUser(String username, String rawPassword, String email, Empresa empresa, Role role) {
        AppUser user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            user = new AppUser();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(rawPassword));
            user.setEmail(email);
            user.setEmpresa(empresa);
            user = userRepository.save(user);

            UsuarioRol ur = new UsuarioRol();
            ur.setUsuario(user);
            ur.setRole(role);
            ur.setFechaAsignacion(LocalDateTime.now());
            ur = usuarioRolRepository.save(ur);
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
                .escenaUnity("VR_Subterraneo_Fuego_v2.unity")
                .nombre("Escena subterránea profunda con generación de humo y fuego activo")
                .build());

        EntornoVR envGases = entornoVRRepository.save(EntornoVR.builder()
                .escenaUnity("VR_Ventilacion_Gases_v1.unity")
                .nombre("Galerías interconectadas con niveles dinámicos de gases tóxicos")
                .build());

        EntornoVR envLOTO = entornoVRRepository.save(EntornoVR.builder()
                .escenaUnity("loto_simulacion")
                .nombre("Área de subestación eléctrica y tableros de bloqueo y etiquetado")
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
                .entornovr(List.of(envFuego))
                .build());

        envFuego.setCapacitacion(sim1);
        entornoVRRepository.save(envFuego);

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
                .entornovr(List.of(envGases))
                .build());

        envGases.setCapacitacion(sim2);
        entornoVRRepository.save(envGases);

        crearMetrica(sim2, "Precisión de Medición", "Calibración y lectura correcta del detector multigás", 85.0f, 40.0f);
        crearMetrica(sim2, "Protocolo de Ventilación", "Inspección y ajuste de ductos de ventilación secundaria", 75.0f, 35.0f);
        crearMetrica(sim2, "Comunicación con Superficie", "Reporte radial claro según código de emergencias", 80.0f, 25.0f);

        // Simulación 3: EPP, Limpieza y LOTO (Niveles VR)
        Capacitacion sim3 = capacitacionRepository.save(Capacitacion.builder()
                .codCapacitacion("loto_simulacion")
                .nombreCapacitacion("Inspección de EPP, Limpieza y Bloqueo y Etiquetado (LOTO)")
                .descripcionCapacitacion("Simulación inmersiva multinivel: Inspección pre-uso de EPP, limpieza y despeje del área de trabajo, y procedimiento de bloqueo y etiquetado LOTO.")
                .dificultadCapacitacion("Intermedio")
                .tiempoLimiteCapacitacion(15)
                .versionActualCapacitacion(1)
                .versionTexto("1.0")
                .umbralAprobacionCapacitacion(75.0f)
                .fechaAltaCapacitacion(LocalDateTime.now())
                .entornovr(List.of(envLOTO))
                .build());

        envLOTO.setCapacitacion(sim3);
        entornoVRRepository.save(envLOTO);

        // Los 3 niveles evaluados por el casco VR
        crearMetrica(sim3, "OBJ-EPP", "Inspección de EPP", "Verificación y uso correcto de casco con barbiquejo, lentes de seguridad y botas dieléctricas", 75.0f, 30.0f);
        crearMetrica(sim3, "OBJ-LIMPIEZA", "Limpieza y Despeje de Área", "Retiro de obstáculos, limpieza de residuos y delimitación de la zona de mantenimiento", 75.0f, 30.0f);
        crearMetrica(sim3, "OBJ-LOTO", "Procedimiento de Bloqueo LOTO", "Desenergización, verificación de energía cero, colocación de candado de seguridad y tarjeta de advertencia", 80.0f, 40.0f);

        // Asignar visibilidad a todas las empresas
        for (Empresa emp : empresas.values()) {
            vincularEmpresaSimulacion(sim1, emp);
            vincularEmpresaSimulacion(sim2, emp);
            vincularEmpresaSimulacion(sim3, emp);
        }
    }

    private void crearMetrica(Capacitacion sim, String nombre, String desc, float umbral, float peso) {
        crearMetrica(sim, null, nombre, desc, umbral, peso);
    }

    private void crearMetrica(Capacitacion sim, String codigo, String nombre, String desc, float umbral, float peso) {
        ObjetivosCapacitacion obj = objetivosCapacitacionRepository.save(ObjetivosCapacitacion.builder()
                .codObjCapacitacion(codigo)
                .enunciadoOC(nombre)
                .descripcionOC(desc)
                .umbralObjetivo(umbral)
                .pesoObjetivoDefault(peso)
                .fechaInicioOC(LocalDateTime.now())
                .build());

        capacitacionObjetivosRepository.save(CapacitacionObjetivos.builder()
                .capacitacion(sim)
                .objetivoscapacitacion(obj)
                .build());
    }

    private void vincularEmpresaSimulacion(Capacitacion sim, Empresa emp) {
        capacitacionEmpresaRepository.save(CapacitacionEmpresa.builder()
                .capacitacion(sim)
                .empresa(emp)
                .fechaInicioCE(LocalDateTime.now())
                .build());
    }

    private void seedExamenesYPreguntas(Map<String, Empresa> empresas) {
        examenRepository.findAll().forEach(e -> {
            boolean updated = false;
            if (e.getTiempoLimiteExamen() == null || e.getTiempoLimiteExamen() <= 0) {
                e.setTiempoLimiteExamen(20);
                updated = true;
            }
            if (e.getActivoExamen() == null) {
                e.setActivoExamen(true);
                updated = true;
            }
            if (e.getCategoriaExamen() == null || e.getCategoriaExamen().isBlank()) {
                e.setCategoriaExamen("Seguridad");
                updated = true;
            }
            if (updated) {
                examenRepository.save(e);
            }
        });

        if (examenRepository.count() > 0) return;

        // Minera Andina S.A.
        Empresa andina = empresas.get("andina");
        Examen exAndina = examenRepository.save(Examen.builder()
                .nombreExamen("Evaluación Teórica de Seguridad y Protocolos Subterráneos")
                .descripcionExamen("Examen obligatorio para personal de interior mina enfocado en evacuación, autorrescatadores y refugios mineros.")
                .categoriaExamen("Seguridad")
                .activoExamen(true)
                .versionExamen(1)
                .tiempoLimiteExamen(20)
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
                .categoriaExamen("Gases")
                .activoExamen(true)
                .versionExamen(1)
                .tiempoLimiteExamen(15)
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
                .categoriaExamen("LOTO")
                .activoExamen(true)
                .versionExamen(1)
                .tiempoLimiteExamen(25)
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
                    .textoOpcionPregunta(opData.texto)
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

    private void seedProgramas(Map<String, Empresa> empresas) {
        if (programaRepository.count() > 0) return;

        Empresa andina = empresas.get("andina");
        if (andina == null) return;

        EstadoPrograma estBorrador = estadoProgramaRepository.findByCodigoEstadoPrograma("BORRADOR").orElse(null);
        EstadoPrograma estActivo = estadoProgramaRepository.findByCodigoEstadoPrograma("ACTIVO").orElse(null);
        EstadoPrograma estCerrado = estadoProgramaRepository.findByCodigoEstadoPrograma("CERRADO").orElse(null);
        EstadoPrograma estCompletado = estadoProgramaRepository.findByCodigoEstadoPrograma("COMPLETADO").orElse(null);

        EstadoCapacitadoPrograma ecpEnProgreso = estadoCapacitadoProgramaRepository.findByCodigoEstadoCP("EN_PROGRESO").orElse(null);
        EstadoCapacitadoPrograma ecpCompletado = estadoCapacitadoProgramaRepository.findByCodigoEstadoCP("COMPLETADO").orElse(null);

        AppUser marcos = userRepository.findByUsername("marcos").orElse(null);
        AppUser luciaUser = userRepository.findByUsername("lucia").orElse(null);
        AppUser pabloUser = userRepository.findByUsername("pablo").orElse(null);

        Coordinador coordLucia = coordinadorRepository.findAll().stream()
                .filter(c -> c.getUsuario() != null && "lucia".equals(c.getUsuario().getUsername()))
                .findFirst().orElse(null);
        Coordinador coordPablo = coordinadorRepository.findAll().stream()
                .filter(c -> c.getUsuario() != null && "pablo".equals(c.getUsuario().getUsername()))
                .findFirst().orElse(null);

        Capacitado capEsteban = capacitadoRepository.findAll().stream()
                .filter(c -> c.getUsuario() != null && "esteban".equals(c.getUsuario().getUsername()))
                .findFirst().orElse(null);
        Capacitado capValeria = capacitadoRepository.findAll().stream()
                .filter(c -> c.getUsuario() != null && "valeria".equals(c.getUsuario().getUsername()))
                .findFirst().orElse(null);

        List<Capacitacion> sims = capacitacionRepository.findAll();
        Capacitacion simEvacuacion = sims.stream().filter(s -> "SIM-001".equals(s.getCodCapacitacion())).findFirst().orElse(null);
        Capacitacion simGases = sims.stream().filter(s -> "SIM-002".equals(s.getCodCapacitacion())).findFirst().orElse(null);
        Capacitacion simLoto = sims.stream().filter(s -> "loto_simulacion".equalsIgnoreCase(s.getCodCapacitacion()) || "SIM-003".equalsIgnoreCase(s.getCodCapacitacion())).findFirst().orElse(null);

        Examen exAndina = examenRepository.findAll().stream()
                .filter(e -> e.getEmpresa() != null && e.getEmpresa().getIdEmpresa().equals(andina.getIdEmpresa()))
                .findFirst().orElse(null);

        LocalDateTime now = LocalDateTime.now();

        // 1. Programa Activo: Seguridad en Minería Subterránea
        Programa p1 = programaRepository.save(Programa.builder()
                .nombrePrograma("Programa de Seguridad en Minería Subterránea")
                .descripcionPrograma("Capacitación integral en ventilación, sostenimiento de roca y evacuación subterránea.")
                .fechaInicioPrograma(LocalDate.now().minusDays(10))
                .fechaFinEstimadaPrograma(LocalDate.now().plusDays(20))
                .fechaAltaPrograma(now.minusDays(10))
                .estadoPrograma(estActivo)
                .empresa(andina)
                .creadoPor(luciaUser != null ? luciaUser : marcos)
                .asignarTodos(false)
                .notificarAlAsignar(true)
                .build());

        if (coordLucia != null) {
            coordinadorProgramaRepository.save(CoordinadorPrograma.builder().programa(p1).coordinador(coordLucia).fechaInicioCP(now).build());
        }
        if (simEvacuacion != null) {
            programaCapacitacionRepository.save(ProgramaCapacitacion.builder().programa(p1).capacitacion(simEvacuacion).ordenPC(1).ponderacionCapacitacion(50.0f).umbralCapacitacion(75.0f).maxIntentosPC(3).obligatoriaPC(true).fechaAltaPC(now).build());
        }
        if (exAndina != null) {
            programaExamenRepository.save(ProgramaExamen.builder().programa(p1).examen(exAndina).ordenProgramaExamen(2).ponderacionExamen(50.0f).notaMinimaProgramaExamen(70.0f).maxIntentosProgramaExamen(2).obligatorioProgramaExamen(true).politicaRevision("AL_FINALIZAR_INTENTOS").fechaAltaPE(now).build());
        }
        if (capEsteban != null) {
            capacitadoProgramaRepository.save(CapacitadoPrograma.builder().programa(p1).capacitado(capEsteban).estadoCapacitadoPrograma(ecpEnProgreso).notaFinalCapacitadoP(50.0f).fechaInicioCapacitadoP(now.minusDays(5)).asignadoPor(marcos).build());
        }
        if (capValeria != null) {
            capacitadoProgramaRepository.save(CapacitadoPrograma.builder().programa(p1).capacitado(capValeria).estadoCapacitadoPrograma(ecpEnProgreso).notaFinalCapacitadoP(25.0f).fechaInicioCapacitadoP(now.minusDays(3)).asignadoPor(marcos).build());
        }

        // 2. Programa Activo: Protocolo de Bloqueo y Etiquetado (LOTO)
        Programa p2 = programaRepository.save(Programa.builder()
                .nombrePrograma("Protocolo de Bloqueo y Etiquetado (LOTO)")
                .descripcionPrograma("Entrenamiento práctico en aislamiento de fuentes de energía y candados de seguridad.")
                .fechaInicioPrograma(LocalDate.now().minusDays(5))
                .fechaFinEstimadaPrograma(LocalDate.now().plusDays(25))
                .fechaAltaPrograma(now.minusDays(5))
                .estadoPrograma(estActivo)
                .empresa(andina)
                .creadoPor(pabloUser != null ? pabloUser : marcos)
                .asignarTodos(false)
                .notificarAlAsignar(true)
                .build());

        if (coordPablo != null) {
            coordinadorProgramaRepository.save(CoordinadorPrograma.builder().programa(p2).coordinador(coordPablo).fechaInicioCP(now).build());
        }
        if (simLoto != null) {
            programaCapacitacionRepository.save(ProgramaCapacitacion.builder().programa(p2).capacitacion(simLoto).ordenPC(1).ponderacionCapacitacion(50.0f).umbralCapacitacion(85.0f).maxIntentosPC(100).obligatoriaPC(true).fechaAltaPC(now).build());
        }
        if (exAndina != null) {
            programaExamenRepository.save(ProgramaExamen.builder().programa(p2).examen(exAndina).ordenProgramaExamen(2).ponderacionExamen(50.0f).notaMinimaProgramaExamen(70.0f).maxIntentosProgramaExamen(2).obligatorioProgramaExamen(true).politicaRevision("AL_FINALIZAR_INTENTOS").fechaAltaPE(now).build());
        }
        if (capEsteban != null) {
            capacitadoProgramaRepository.save(CapacitadoPrograma.builder().programa(p2).capacitado(capEsteban).estadoCapacitadoPrograma(ecpEnProgreso).notaFinalCapacitadoP(60.0f).fechaInicioCapacitadoP(now.minusDays(2)).asignadoPor(marcos).build());
        }

        // 3. Programa Completado: Entrada Segura a Espacios Confinados
        Programa p3 = programaRepository.save(Programa.builder()
                .nombrePrograma("Entrada Segura a Espacios Confinados")
                .descripcionPrograma("Monitoreo atmosférico, uso de vigía y protocolos de rescate en tolvas y chutes.")
                .fechaInicioPrograma(LocalDate.now().minusDays(30))
                .fechaFinEstimadaPrograma(LocalDate.now().minusDays(5))
                .fechaAltaPrograma(now.minusDays(30))
                .estadoPrograma(estCompletado)
                .empresa(andina)
                .creadoPor(luciaUser != null ? luciaUser : marcos)
                .asignarTodos(false)
                .notificarAlAsignar(false)
                .build());

        if (coordLucia != null) {
            coordinadorProgramaRepository.save(CoordinadorPrograma.builder().programa(p3).coordinador(coordLucia).fechaInicioCP(now).build());
        }
        if (simGases != null) {
            programaCapacitacionRepository.save(ProgramaCapacitacion.builder().programa(p3).capacitacion(simGases).ordenPC(1).ponderacionCapacitacion(50.0f).umbralCapacitacion(80.0f).maxIntentosPC(2).obligatoriaPC(true).fechaAltaPC(now).build());
        }
        if (exAndina != null) {
            programaExamenRepository.save(ProgramaExamen.builder().programa(p3).examen(exAndina).ordenProgramaExamen(2).ponderacionExamen(50.0f).notaMinimaProgramaExamen(75.0f).maxIntentosProgramaExamen(2).obligatorioProgramaExamen(true).politicaRevision("AL_FINALIZAR_INTENTOS").fechaAltaPE(now).build());
        }
        if (capValeria != null) {
            capacitadoProgramaRepository.save(CapacitadoPrograma.builder().programa(p3).capacitado(capValeria).estadoCapacitadoPrograma(ecpCompletado).notaFinalCapacitadoP(100.0f).fechaInicioCapacitadoP(now.minusDays(25)).fechaFinCapacitadoP(now.minusDays(6)).asignadoPor(marcos).build());
        }

        // 4. Programa Borrador: Manejo Seguro de Sustancias Químicas
        Programa p4 = programaRepository.save(Programa.builder()
                .nombrePrograma("Manejo Seguro de Sustancias Químicas")
                .descripcionPrograma("Manipulación de cianuro y reactivos de flotación conforme a Hojas de Seguridad (HDS).")
                .fechaInicioPrograma(LocalDate.now().plusDays(5))
                .fechaFinEstimadaPrograma(LocalDate.now().plusDays(35))
                .fechaAltaPrograma(now.minusDays(1))
                .estadoPrograma(estBorrador)
                .empresa(andina)
                .creadoPor(pabloUser != null ? pabloUser : marcos)
                .asignarTodos(false)
                .notificarAlAsignar(true)
                .build());

        if (coordPablo != null) {
            coordinadorProgramaRepository.save(CoordinadorPrograma.builder().programa(p4).coordinador(coordPablo).fechaInicioCP(now).build());
        }
        if (simLoto != null) {
            programaCapacitacionRepository.save(ProgramaCapacitacion.builder().programa(p4).capacitacion(simLoto).ordenPC(1).ponderacionCapacitacion(100.0f).umbralCapacitacion(80.0f).maxIntentosPC(3).obligatoriaPC(true).fechaAltaPC(now).build());
        }

        // 5. Programa Cerrado: Inducción General de EPP y Bioseguridad 2025
        Programa p5 = programaRepository.save(Programa.builder()
                .nombrePrograma("Inducción General de EPP y Bioseguridad 2025")
                .descripcionPrograma("Ciclo anual cerrado de inducción obligatoria para personal de contratistas.")
                .fechaInicioPrograma(LocalDate.now().minusDays(60))
                .fechaFinEstimadaPrograma(LocalDate.now().minusDays(15))
                .fechaAltaPrograma(now.minusDays(60))
                .fechaCierrePrograma(now.minusDays(10))
                .estadoPrograma(estCerrado)
                .empresa(andina)
                .creadoPor(luciaUser != null ? luciaUser : marcos)
                .asignarTodos(false)
                .notificarAlAsignar(false)
                .build());

        if (coordLucia != null) {
            coordinadorProgramaRepository.save(CoordinadorPrograma.builder().programa(p5).coordinador(coordLucia).fechaInicioCP(now).build());
        }
        if (simEvacuacion != null) {
            programaCapacitacionRepository.save(ProgramaCapacitacion.builder().programa(p5).capacitacion(simEvacuacion).ordenPC(1).ponderacionCapacitacion(50.0f).umbralCapacitacion(75.0f).maxIntentosPC(2).obligatoriaPC(true).fechaAltaPC(now).build());
        }
        if (exAndina != null) {
            programaExamenRepository.save(ProgramaExamen.builder().programa(p5).examen(exAndina).ordenProgramaExamen(2).ponderacionExamen(50.0f).notaMinimaProgramaExamen(70.0f).maxIntentosProgramaExamen(2).obligatorioProgramaExamen(true).politicaRevision("AL_FINALIZAR_INTENTOS").fechaAltaPE(now).build());
        }
        if (capEsteban != null) {
            capacitadoProgramaRepository.save(CapacitadoPrograma.builder().programa(p5).capacitado(capEsteban).estadoCapacitadoPrograma(ecpCompletado).notaFinalCapacitadoP(100.0f).fechaInicioCapacitadoP(now.minusDays(55)).fechaFinCapacitadoP(now.minusDays(16)).asignadoPor(marcos).build());
        }
    }

    private void limpiarCoordinadoresInvalidos() {
        List<Coordinador> todos = coordinadorRepository.findAll();
        for (Coordinador c : todos) {
            if (c.getUsuario() != null && c.getFechaBajaCoordinador() == null) {
                boolean esCoordinador = usuarioRolRepository.findByUsuarioId(c.getUsuario().getId()).stream()
                        .filter(ur -> ur.getFechaBaja() == null && ur.getRole() != null)
                        .anyMatch(ur -> "ROLE_COORDINATOR".equals(ur.getRole().getName()));
                if (!esCoordinador) {
                    log.warn("Desactivando entidad Coordinador #{} asociada erróneamente al usuario '{}' (rol no-coordinador)",
                            c.getIdCoordinador(), c.getUsuario().getUsername());
                    c.setFechaBajaCoordinador(LocalDateTime.now());
                    coordinadorRepository.save(c);
                }
            }
        }
    }

    private void seedObjetivosParaProgramaCapacitacionExistentes() {
        List<ProgramaCapacitacion> pcs = programaCapacitacionRepository.findAll();
        LocalDateTime now = LocalDateTime.now();
        for (ProgramaCapacitacion pc : pcs) {
            if (pc.getFechaBajaPC() == null && pc.getCapacitacion() != null) {
                List<ObjetivosCapacitacionPrograma> ocps = objetivosCapacitacionProgramaRepository
                        .findByProgramaCapacitacionIdProgramaCapacitacionAndFechaBajaOCPIsNull(pc.getIdProgramaCapacitacion());
                if (ocps.isEmpty()) {
                    List<CapacitacionObjetivos> cos = capacitacionObjetivosRepository
                            .findByCapacitacionIdCapacitacionAndFechaBajaCapacitacionOIsNull(pc.getCapacitacion().getIdCapacitacion());
                    for (CapacitacionObjetivos co : cos) {
                        if (co.getObjetivoscapacitacion() != null) {
                            ObjetivosCapacitacion oc = co.getObjetivoscapacitacion();
                            objetivosCapacitacionProgramaRepository.save(ObjetivosCapacitacionPrograma.builder()
                                    .programaCapacitacion(pc)
                                    .objetivosCapacitacion(oc)
                                    .pesoObjetivoCapacitacionPrograma(oc.getPesoObjetivoDefault() != null ? oc.getPesoObjetivoDefault() : 0.0f)
                                    .esObligatorio(true)
                                    .fechaAltaOCP(now)
                                    .build());
                        }
                    }
                }
            }
        }
    }

    private void sanitizarNombresYRoles() {
        for (Capacitado c : capacitadoRepository.findAll()) {
            boolean changed = false;
            if (c.getNombreCapacitado() != null) {
                String nom = c.getNombreCapacitado().trim();
                if (nom.toLowerCase().endsWith(" empleado")) {
                    c.setNombreCapacitado(nom.substring(0, nom.length() - 9).trim());
                    changed = true;
                } else if (nom.toLowerCase().endsWith(" coordinador")) {
                    c.setNombreCapacitado(nom.substring(0, nom.length() - 12).trim());
                    changed = true;
                } else if ("Empleado".equalsIgnoreCase(nom) || "Coordinador".equalsIgnoreCase(nom)) {
                    c.setNombreCapacitado(c.getUsuario() != null ? c.getUsuario().getUsername() : "");
                    changed = true;
                }
            }
            if (c.getApellidoCapacitado() != null) {
                String ape = c.getApellidoCapacitado().trim();
                if ("Empleado".equalsIgnoreCase(ape) || "Coordinador".equalsIgnoreCase(ape)) {
                    c.setApellidoCapacitado("");
                    changed = true;
                }
            }
            if (changed) {
                capacitadoRepository.save(c);
            }
        }

        for (Coordinador coord : coordinadorRepository.findAll()) {
            boolean changed = false;
            if (coord.getNombreCoordinador() != null) {
                String nom = coord.getNombreCoordinador().trim();
                if (nom.toLowerCase().endsWith(" coordinador")) {
                    coord.setNombreCoordinador(nom.substring(0, nom.length() - 12).trim());
                    changed = true;
                } else if (nom.toLowerCase().endsWith(" empleado")) {
                    coord.setNombreCoordinador(nom.substring(0, nom.length() - 9).trim());
                    changed = true;
                } else if ("Coordinador".equalsIgnoreCase(nom) || "Empleado".equalsIgnoreCase(nom)) {
                    coord.setNombreCoordinador(coord.getUsuario() != null ? coord.getUsuario().getUsername() : "");
                    changed = true;
                }
            }
            if (coord.getApellidoCoordinador() != null) {
                String ape = coord.getApellidoCoordinador().trim();
                if ("Coordinador".equalsIgnoreCase(ape) || "Empleado".equalsIgnoreCase(ape)) {
                    coord.setApellidoCoordinador("");
                    changed = true;
                }
            }
            if (changed) {
                coordinadorRepository.save(coord);
            }
        }
    }

    private void seedNotificaciones(Map<String, Empresa> empresas) {
        if (notificacionesRepository.count() > 0) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        // 1. Admin (ROLE_ADMIN)
        AppUser admin = userRepository.findByUsername("admin").orElse(null);
        if (admin != null) {
            notificacionesRepository.save(Notificaciones.builder()
                    .tituloN("Bienvenido a SafeMining VR")
                    .descripcionN("Plataforma iniciada y configurada correctamente con soporte para simulaciones VR y evaluaciones.")
                    .fechaNotificacion(now.minusHours(4))
                    .usuario(admin)
                    .link("/admin/global-config")
                    .leida(false)
                    .build());
            notificacionesRepository.save(Notificaciones.builder()
                    .tituloN("Empresa cliente registrada")
                    .descripcionN("Minera Andina S.A. ha sido dada de alta en el sistema con coordinadores y empleados activos.")
                    .fechaNotificacion(now.minusHours(2).minusMinutes(15))
                    .usuario(admin)
                    .link("/admin/companies")
                    .leida(false)
                    .build());
            notificacionesRepository.save(Notificaciones.builder()
                    .tituloN("Auditoría del Sistema")
                    .descripcionN("Parámetros globales y servidor SMTP verificados con éxito.")
                    .fechaNotificacion(now.minusMinutes(35))
                    .usuario(admin)
                    .link("/admin/audit")
                    .leida(true)
                    .build());
        }

        // 2. Marcos (ROLE_COMPANY - Minera Andina)
        AppUser marcos = userRepository.findByUsername("marcos").orElse(null);
        if (marcos != null) {
            notificacionesRepository.save(Notificaciones.builder()
                    .tituloN("Programas de capacitación configurados")
                    .descripcionN("Se han establecido los programas formativos para el personal operativo de Minera Andina.")
                    .fechaNotificacion(now.minusHours(5))
                    .usuario(marcos)
                    .link("/company/programs")
                    .leida(false)
                    .build());
            notificacionesRepository.save(Notificaciones.builder()
                    .tituloN("Asignación de personal")
                    .descripcionN("Esteban Morales y Valeria Gómez han sido asignados al programa 'Seguridad Minera y Protocolos Críticos'.")
                    .fechaNotificacion(now.minusHours(3))
                    .usuario(marcos)
                    .link("/company/users")
                    .leida(false)
                    .build());
            notificacionesRepository.save(Notificaciones.builder()
                    .tituloN("Capacitación completada")
                    .descripcionN("Valeria Gómez ha completado satisfactoriamente el programa con nota 100/100.")
                    .fechaNotificacion(now.minusHours(1))
                    .usuario(marcos)
                    .link("/company/reports")
                    .leida(true)
                    .build());
        }

        // 3. Lucía (ROLE_COORDINATOR - Minera Andina)
        AppUser lucia = userRepository.findByUsername("lucia").orElse(null);
        if (lucia != null) {
            notificacionesRepository.save(Notificaciones.builder()
                    .tituloN("Programa asignado para coordinar")
                    .descripcionN("Has sido designada como coordinadora del programa 'Seguridad Minera y Protocolos Críticos'.")
                    .fechaNotificacion(now.minusHours(4))
                    .usuario(lucia)
                    .link("/coordinator/programs")
                    .leida(false)
                    .build());
            notificacionesRepository.save(Notificaciones.builder()
                    .tituloN("Exámenes listos para revisión")
                    .descripcionN("Las evaluaciones teóricas y banco de preguntas están habilitados para supervisión.")
                    .fechaNotificacion(now.minusHours(2))
                    .usuario(lucia)
                    .link("/coordinator/exams")
                    .leida(false)
                    .build());
            notificacionesRepository.save(Notificaciones.builder()
                    .tituloN("Seguimiento de alumnos")
                    .descripcionN("Esteban Morales ha iniciado sus evaluaciones teóricas.")
                    .fechaNotificacion(now.minusMinutes(45))
                    .usuario(lucia)
                    .link("/coordinator/reports")
                    .leida(true)
                    .build());
        }

        // 4. Esteban (ROLE_USER - Capacitado)
        AppUser esteban = userRepository.findByUsername("esteban").orElse(null);
        if (esteban != null) {
            notificacionesRepository.save(Notificaciones.builder()
                    .tituloN("Nuevo Programa Asignado")
                    .descripcionN("Has sido matriculado en el programa 'Seguridad Minera y Protocolos Críticos'. Plazo habilitado para rendir.")
                    .fechaNotificacion(now.minusHours(3))
                    .usuario(esteban)
                    .link("/")
                    .leida(false)
                    .build());
            notificacionesRepository.save(Notificaciones.builder()
                    .tituloN("Evaluación disponible")
                    .descripcionN("Tienes habilitado el examen de evaluación y simulador VR.")
                    .fechaNotificacion(now.minusMinutes(40))
                    .usuario(esteban)
                    .link("/")
                    .leida(false)
                    .build());
        }

        // 5. Valeria (ROLE_USER - Capacitado)
        AppUser valeria = userRepository.findByUsername("valeria").orElse(null);
        if (valeria != null) {
            notificacionesRepository.save(Notificaciones.builder()
                    .tituloN("¡Felicitaciones! Programa completado")
                    .descripcionN("Has finalizado satisfactoriamente el programa 'Prevención de Riesgos Operativos' con nota final 100/100.")
                    .fechaNotificacion(now.minusHours(5))
                    .usuario(valeria)
                    .link("/employee/certificates")
                    .leida(false)
                    .build());
            notificacionesRepository.save(Notificaciones.builder()
                    .tituloN("Certificado oficial disponible")
                    .descripcionN("Tu certificado de aprobación ya está emitido y listo para descargar.")
                    .fechaNotificacion(now.minusHours(2))
                    .usuario(valeria)
                    .link("/employee/certificates")
                    .leida(true)
                    .build());
        }
    }
}
