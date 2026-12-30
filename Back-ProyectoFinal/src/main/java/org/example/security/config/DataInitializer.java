package org.example.security.config;

import lombok.RequiredArgsConstructor;
import org.example.security.entity.Endpoint;
import org.example.security.entity.FrontendPath;
import org.example.security.entity.PermisoEndpoint;
import org.example.security.entity.Role;
import org.example.security.repository.EndpointRepository;
import org.example.security.repository.FrontendPathRepository;
import org.example.security.repository.PermisoEndpointRepository;
import org.example.security.repository.RoleRepository;
import org.example.security.service.EndpointAutoDiscoveryService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Component
@org.springframework.core.annotation.Order(1)
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final FrontendPathRepository frontendPathRepository;
    private final org.example.security.repository.PermisoRepository permisoRepository;
    private final org.example.security.repository.RolPermisoRepository rolPermisoRepository;
    private final EndpointAutoDiscoveryService endpointAutoDiscoveryService;
    private final EndpointRepository endpointRepository;
    private final PermisoEndpointRepository permisoEndpointRepository;
    private final org.example.repository.EstadoProgramaRepository estadoProgramaRepository;
    private final org.example.repository.EstadoCapacitadoProgramaRepository estadoCapacitadoProgramaRepository;
    private final org.example.security.repository.GlobalConfigRepository globalConfigRepository;
    private final org.example.repository.PlantillaCertificadoBaseRepository plantillaCertificadoBaseRepository;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // Limpieza de endpoints asignados por error a roles equivocados
        cleanWrongEndpoints();

        // Inicializar catálogos de programas
        initCatalogos();

        initGlobalConfig();
        initPlantillaCertificadoBase();

        // Ejecutar el autodescubrimiento primero para asegurar que los endpoints existan en BD.
        endpointAutoDiscoveryService.discoverEndpoints();

        // Inicializar rutas y roles
        initPathsAndRoles();
    }

    private void cleanWrongEndpoints() {
        org.example.security.entity.Permiso baseCompany = permisoRepository.findByModulo("ACCESOS_BASE_ROLE_COMPANY").orElse(null);
        if (baseCompany != null) {
            List<PermisoEndpoint> pes = permisoEndpointRepository.findByPermisoId(baseCompany.getId()).stream()
                    .filter(pe -> pe.getEndpoint().getPath().contains("/dashboard/coordinador"))
                    .collect(Collectors.toList());
            if (!pes.isEmpty()) {
                permisoEndpointRepository.deleteAll(pes);
            }
        }
    }

    private void initCatalogos() {
        if (estadoProgramaRepository.findByCodigoEstadoPrograma("BORRADOR").isEmpty()) {
            estadoProgramaRepository.save(org.example.entity.EstadoPrograma.builder().codigoEstadoPrograma("BORRADOR").nombreEstadoPrograma("Borrador").build());
        }
        if (estadoProgramaRepository.findByCodigoEstadoPrograma("ACTIVO").isEmpty()) {
            estadoProgramaRepository.save(org.example.entity.EstadoPrograma.builder().codigoEstadoPrograma("ACTIVO").nombreEstadoPrograma("Activo").build());
        }
        if (estadoProgramaRepository.findByCodigoEstadoPrograma("CERRADO").isEmpty()) {
            estadoProgramaRepository.save(org.example.entity.EstadoPrograma.builder().codigoEstadoPrograma("CERRADO").nombreEstadoPrograma("Cerrado").build());
        }
        if (estadoProgramaRepository.findByCodigoEstadoPrograma("COMPLETADO").isEmpty()) {
            estadoProgramaRepository.save(org.example.entity.EstadoPrograma.builder().codigoEstadoPrograma("COMPLETADO").nombreEstadoPrograma("Completado").build());
        }

        if (estadoCapacitadoProgramaRepository.findByCodigoEstadoCP("PENDIENTE").isEmpty()) {
            estadoCapacitadoProgramaRepository.save(org.example.entity.EstadoCapacitadoPrograma.builder().codigoEstadoCP("PENDIENTE").nombreEstadoCP("Pendiente").build());
        }
        if (estadoCapacitadoProgramaRepository.findByCodigoEstadoCP("SIN_COMENZAR").isEmpty()) {
            estadoCapacitadoProgramaRepository.save(org.example.entity.EstadoCapacitadoPrograma.builder().codigoEstadoCP("SIN_COMENZAR").nombreEstadoCP("Sin comenzar").build());
        }
        if (estadoCapacitadoProgramaRepository.findByCodigoEstadoCP("EN_PROGRESO").isEmpty()) {
            estadoCapacitadoProgramaRepository.save(org.example.entity.EstadoCapacitadoPrograma.builder().codigoEstadoCP("EN_PROGRESO").nombreEstadoCP("En progreso").build());
        }
        if (estadoCapacitadoProgramaRepository.findByCodigoEstadoCP("COMPLETADO").isEmpty()) {
            estadoCapacitadoProgramaRepository.save(org.example.entity.EstadoCapacitadoPrograma.builder().codigoEstadoCP("COMPLETADO").nombreEstadoCP("Completado").build());
        }
        if (estadoCapacitadoProgramaRepository.findByCodigoEstadoCP("FALLADO").isEmpty()) {
            estadoCapacitadoProgramaRepository.save(org.example.entity.EstadoCapacitadoPrograma.builder().codigoEstadoCP("FALLADO").nombreEstadoCP("Fallado").build());
        }
    }

    private void initGlobalConfig() {
        if (globalConfigRepository.count() == 0) {
            org.example.security.entity.GlobalConfig config = org.example.security.entity.GlobalConfig.builder()
                    .jwtDurationMinutes(1440)
                    .maxLoginAttempts(5)
                    .lockDurationMinutes(15)
                    .build();
            globalConfigRepository.save(config);
        }
    }

    private void initPlantillaCertificadoBase() {
        if (plantillaCertificadoBaseRepository.count() == 0) {
            org.example.entity.PlantillaCertificadoBase base = org.example.entity.PlantillaCertificadoBase.builder()
                    .titulo("CERTIFICADO DE FINALIZACIÓN")
                    .subtitulo("Se hace constar por medio del presente documento que:")
                    .textoAcreditacion("Ha cumplido y aprobado satisfactoriamente todos los módulos y evaluaciones del programa de capacitación:")
                    .piePagina("SafeMining VR | Plataforma de Entrenamiento de Seguridad Minera | www.safemining.vr")
                    .firma1Nombre("Carlos Mendoza")
                    .firma1Cargo("Coordinador de Seguridad y Capacitación")
                    .firma2Nombre("Dirección de Operaciones")
                    .firma2Cargo("Gerencia de Operaciones y Minería")
                    .selloTexto("SELLO OFICIAL - SAFEMINING VR - VALIDADO Y REGISTRADO")
                    .mostrarNota(true)
                    .mostrarFecha(true)
                    .mostrarCodigoValidacion(true)
                    .fechaActualizacion(java.time.LocalDateTime.now())
                    .build();
            plantillaCertificadoBaseRepository.save(base);
        }
    }

    private void initPathsAndRoles() {
        // ADMIN PATHS
        FrontendPath adminPanel = createPath("Panel", "/admin", "LayoutDashboard", 1);
        FrontendPath adminEmpresas = createPath("Empresas", "/admin/companies", "Building2", 2);
        FrontendPath adminSimulaciones = createPath("Simulaciones", "/admin/simulations", "Play", 3);
        FrontendPath adminSeguridad = createPath("Seguridad", "/seguridad", "Shield", 4);
        FrontendPath adminRoles = createPath("Gestión de Cuentas", "/admin/role-management", "UsersRound", 5);
        FrontendPath adminReportes = createPath("Reportes", "/admin/reports", "BarChart2", 6);
        FrontendPath adminAuditoria = createPath("Auditoría", "/admin/audit", "FileText", 8);
        FrontendPath adminGlobalConfig = createPath("Configuración Global", "/admin/global-config", "Settings", 9);

        // COMPANY PATHS
        FrontendPath compPanel = createPath("Panel Empresa", "/company", "LayoutDashboard", 1);
        FrontendPath compUsuarios = createPath("Usuarios", "/company/users", "Users", 2);
        FrontendPath compSimulaciones = createPath("Simulaciones", "/company/simulations", "Play", 3);
        FrontendPath compProgramas = createPath("Programas", "/company/programs", "Briefcase", 5);
        FrontendPath compExamenes = createPath("Exámenes", "/company/exams", "FileText", 6);
        FrontendPath compReportes = createPath("Reportes de Empresa", "/company/reports", "BarChart2", 7);
        FrontendPath compAuditoria = createPath("Auditoría", "/company/audit", "FileText", 8);
        FrontendPath compConfig = createPath("Configuración", "/company/config", "Settings", 9);

        // COORDINATOR PATHS
        FrontendPath coordPanel = createPath("Panel Coordinador", "/coordinator", "LayoutDashboard", 1);
        FrontendPath coordProgramas = createPath("Mis Programas", "/coordinator/programs", "Briefcase", 2);
        FrontendPath coordEmpleados = createPath("Empleados", "/coordinator/employees", "Users", 3);
        FrontendPath coordExamenes = createPath("Exámenes", "/coordinator/exams", "FileText", 4);
        FrontendPath coordReportes = createPath("Reportes", "/coordinator/reports", "BarChart2", 6);

        // USER PATHS
        FrontendPath userEntrenamiento = createPath("Mi Entrenamiento", "/employee", "GraduationCap", 1);
        FrontendPath userCertificados = createPath("Mis Certificados", "/employee/certificates", "Award", 2);

        // SHARED PATHS
        FrontendPath profile = createPath("Mi Perfil", "/profile", "UserCircle", 98);
        FrontendPath help = createPath("Ayuda", "/help", "HelpCircle", 99);

        // Fetch all endpoints from DB
        List<Endpoint> allEndpoints = endpointRepository.findAll();

        // Assign to Roles (paths + endpoints)
        assignPathsAndEndpointsToRole("ROLE_ADMIN", 
            Arrays.asList(adminPanel, adminEmpresas, adminSimulaciones, adminSeguridad, adminReportes, adminAuditoria, adminRoles, adminGlobalConfig, profile, help),
            allEndpoints // Admin gets ALL endpoints
        );

        assignPathsAndEndpointsToRole("ROLE_COMPANY", 
            Arrays.asList(compPanel, compUsuarios, compSimulaciones, compProgramas, compExamenes, compAuditoria, compReportes, compConfig, adminRoles, profile, help),
            allEndpoints.stream().filter(e -> e.getPath().startsWith("/api/v1/empresa") || 
                                             e.getPath().startsWith("/api/v1/programas") || 
                                             (e.getPath().startsWith("/api/v1/simulaciones") && "GET".equalsIgnoreCase(e.getMetodo())) || 
                                             e.getPath().startsWith("/api/v1/examenes") || 
                                             e.getPath().startsWith("/api/v1/programa-examen") || 
                                             e.getPath().startsWith("/api/v1/preguntas") || 
                                             e.getPath().startsWith("/api/v1/auth") || 
                                             e.getPath().startsWith("/api/v1/admin/security") || 
                                             e.getPath().startsWith("/api/v1/auditoria") || 
                                             e.getPath().startsWith("/api/v1/profile") ||
                                             e.getPath().startsWith("/api/v1/reportes/empleados") ||
                                             e.getPath().startsWith("/api/reportes/empleados") ||
                                             e.getPath().startsWith("/api/v1/reportes/programas") ||
                                             e.getPath().startsWith("/api/reportes/programas") ||
                                             e.getPath().startsWith("/api/v1/dashboard/empresa") ||
                                             e.getPath().startsWith("/api/dashboard/empresa")).collect(Collectors.toList())
        );

        assignPathsAndEndpointsToRole("ROLE_COORDINATOR", 
            Arrays.asList(coordPanel, coordProgramas, coordEmpleados, coordExamenes, coordReportes, profile, help),
            allEndpoints.stream().filter(e -> e.getPath().startsWith("/api/v1/coordinator") || 
                                             e.getPath().startsWith("/api/v1/programas") || 
                                             (e.getPath().startsWith("/api/v1/simulaciones") && "GET".equalsIgnoreCase(e.getMetodo())) || 
                                             e.getPath().startsWith("/api/v1/examenes") || 
                                             e.getPath().startsWith("/api/v1/programa-examen") || 
                                             e.getPath().startsWith("/api/v1/preguntas") || 
                                             e.getPath().startsWith("/api/v1/auth") || 
                                             e.getPath().startsWith("/api/v1/profile") ||
                                             e.getPath().startsWith("/api/v1/reportes/empleados") ||
                                             e.getPath().startsWith("/api/reportes/empleados") ||
                                             e.getPath().startsWith("/api/v1/reportes/programas") ||
                                             e.getPath().startsWith("/api/reportes/programas") ||
                                             e.getPath().startsWith("/api/v1/dashboard/coordinador") ||
                                             e.getPath().startsWith("/api/dashboard/coordinador")).collect(Collectors.toList())
        );

        assignPathsAndEndpointsToRole("ROLE_USER", 
            Arrays.asList(userEntrenamiento, userCertificados, profile, help),
            allEndpoints.stream().filter(e -> e.getPath().startsWith("/api/v1/employee") || 
                                             e.getPath().startsWith("/api/v1/programas") || 
                                             (e.getPath().startsWith("/api/v1/simulaciones") && "GET".equalsIgnoreCase(e.getMetodo())) || 
                                             e.getPath().startsWith("/api/v1/result") || 
                                             e.getPath().startsWith("/api/v1/examenes") || 
                                             e.getPath().startsWith("/api/v1/auth") || 
                                             e.getPath().startsWith("/api/v1/profile")).collect(Collectors.toList())
        );
    }

    private FrontendPath createPath(String label, String url, String icon, int orden) {
        return frontendPathRepository.findByUrl(url)
                .map(existing -> {
                    if ("Ruta Autogenerada".equalsIgnoreCase(existing.getLabel()) || !existing.getLabel().equals(label)) {
                        existing.setLabel(label);
                        existing.setIconName(icon);
                        existing.setOrden(orden);
                        return frontendPathRepository.save(existing);
                    }
                    return existing;
                })
                .orElseGet(() -> frontendPathRepository.save(FrontendPath.builder()
                        .label(label)
                        .url(url)
                        .iconName(icon)
                        .orden(orden)
                        .build()));
    }

    private void assignPathsAndEndpointsToRole(String roleName, List<FrontendPath> paths, List<Endpoint> endpoints) {
        boolean isAdmin = "ROLE_ADMIN".equals(roleName);
        
        Role role = roleRepository.findByName(roleName).orElse(null);
        if (role == null) {
            role = Role.builder()
                    .name(roleName)
                    .descripcion("Rol generado automáticamente: " + roleName)
                    .adminOnly(isAdmin)
                    .build();
            role = roleRepository.save(role);
        } else if (isAdmin && (role.getAdminOnly() == null || !role.getAdminOnly())) {
            role.setAdminOnly(true);
            role = roleRepository.save(role);
        }

        // Crear un permiso base para el rol
        org.example.security.entity.Permiso perm = permisoRepository.findByModulo("ACCESOS_BASE_" + roleName)
                .orElseGet(() -> permisoRepository.save(org.example.security.entity.Permiso.builder()
                        .modulo("ACCESOS_BASE_" + roleName)
                        .adminOnly(isAdmin)
                        .build()));

        if (isAdmin && (perm.getAdminOnly() == null || !perm.getAdminOnly())) {
            perm.setAdminOnly(true);
        }

        // Asignar Frontend Paths al permiso si aún no están asignados
        if (perm.getFrontendPaths() == null) {
            perm.setFrontendPaths(new java.util.HashSet<>());
        }
        for (FrontendPath p : paths) {
            if (p != null && perm.getFrontendPaths().stream().noneMatch(existing -> existing.getId() != null && existing.getId().equals(p.getId()))) {
                perm.getFrontendPaths().add(p);
            }
        }
        permisoRepository.save(perm);

        // Asignar Rol -> Permiso
        boolean hasPermiso = rolPermisoRepository.findByRoleIdAndPermisoId(role.getId(), perm.getId()).isPresent();
        if (!hasPermiso) {
            org.example.security.entity.RolPermiso rp = org.example.security.entity.RolPermiso.builder()
                    .role(role)
                    .permiso(perm)
                    .fechaAltaRolPermiso(java.time.LocalDateTime.now())
                    .build();
            rolPermisoRepository.save(rp);
        }

        // Asignar Endpoints a Permiso (si no están asignados)
        for (Endpoint endpoint : endpoints) {
            boolean hasEndpoint = permisoEndpointRepository.findByPermisoIdAndEndpointId(perm.getId(), endpoint.getId()).isPresent();
            if (!hasEndpoint) {
                PermisoEndpoint pe = PermisoEndpoint.builder()
                        .permiso(perm)
                        .endpoint(endpoint)
                        .fechaAsignacion(java.time.LocalDateTime.now())
                        .build();
                permisoEndpointRepository.save(pe);
            }
        }
    }
}
