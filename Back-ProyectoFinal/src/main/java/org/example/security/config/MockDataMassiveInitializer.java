package org.example.security.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.entity.*;
import org.example.repository.*;
import org.example.security.entity.AppUser;
import org.example.security.entity.Role;
import org.example.security.repository.RoleRepository;
import org.example.security.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Component
@Order(5)
@RequiredArgsConstructor
@Slf4j
public class MockDataMassiveInitializer implements CommandLineRunner {

    private final EmpresaRepository empresaRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CapacitadoRepository capacitadoRepository;
    private final CoordinadorRepository coordinadorRepository;
    private final ProgramaRepository programaRepository;
    private final CapacitacionRepository capacitacionRepository;
    private final ExamenRepository examenRepository;
    private final CapacitadoProgramaRepository capacitadoProgramaRepository;
    private final IntentoCapacitacionCapacitadoRepository intentoCCRepository;
    private final IntentoExamenCapacitadoRepository intentoExamenRepository;
    private final EstadoProgramaRepository estadoProgramaRepository;
    private final EstadoIntentoCapacitacionCapacitadoRepository estadoICCRepository;
    private final EstadoIntentoExamenRepository estadoIERepository;
    private final EstadoCapacitadoProgramaRepository estadoCPRepository;
    private final ProgramaCapacitacionRepository programaCapacitacionRepository;
    private final ProgramaExamenRepository programaExamenRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (empresaRepository.count() > 5) {
            log.info("MockDataMassiveInitializer: Base de datos ya poblada. Omitiendo carga masiva.");
            return;
        }

        log.info("MockDataMassiveInitializer: Iniciando carga masiva de datos para testing de Dashboards...");

        Role roleCompany = roleRepository.findByName("ROLE_COMPANY").orElseThrow();
        Role roleCoordinator = roleRepository.findByName("ROLE_COORDINATOR").orElseThrow();
        Role roleUser = roleRepository.findByName("ROLE_USER").orElseThrow();

        EstadoPrograma estProgActivo = getOrCreateEstadoPrograma("ACTIVO", "Activo");
        EstadoPrograma estProgBorrador = getOrCreateEstadoPrograma("BORRADOR", "Borrador");
        EstadoPrograma estProgCerrado = getOrCreateEstadoPrograma("CERRADO", "Cerrado");

        EstadoCapacitadoPrograma estCpAsignado = getOrCreateEstadoCP("ASIGNADO", "Asignado");
        EstadoCapacitadoPrograma estCpEnProgreso = getOrCreateEstadoCP("EN_PROGRESO", "En Progreso");
        EstadoCapacitadoPrograma estCpCompletado = getOrCreateEstadoCP("COMPLETADO", "Completado");
        EstadoCapacitadoPrograma estCpFallado = getOrCreateEstadoCP("FALLADO", "Fallado");

        EstadoIntentoCapacitacionCapacitado estIccAprobado = getOrCreateEstadoICC("APROBADO", "Aprobado");
        EstadoIntentoCapacitacionCapacitado estIccReprobado = getOrCreateEstadoICC("REPROBADO", "Reprobado");

        EstadoIntentoExamen estIeAprobado = getOrCreateEstadoIE("APROBADO", "Aprobado");
        EstadoIntentoExamen estIeReprobado = getOrCreateEstadoIE("REPROBADO", "Reprobado");

        List<Capacitacion> allCaps = capacitacionRepository.findAll();
        List<Examen> allExams = examenRepository.findAll();

        Random random = new Random();

        // 1. Crear 15 Empresas Extra
        for (int i = 1; i <= 15; i++) {
            String empName = "Empresa Ficticia " + i + " S.A.";
            Empresa emp = empresaRepository.save(Empresa.builder()
                    .razonSocialEmpresa(empName)
                    .nombreComercial("Ficticia " + i)
                    .cuitEmpresa("30-000000" + i + "-9")
                    .mailEmpresa("contacto@ficticia" + i + ".com")
                    .fechaAltaEmpresa(LocalDateTime.now().minusDays(random.nextInt(365)))
                    .build());

            // Crear 1 Admin Empresa
            AppUser adminUser = createUser("admin_empresa" + i, "Admin123@", emp, roleCompany);

            // Crear 2 Coordinadores
            for (int c = 1; c <= 2; c++) {
                AppUser coordUser = createUser("coord" + c + "_emp" + i, "Coord123@", emp, roleCoordinator);
                Coordinador coord = Coordinador.builder()
                        .nombreCoordinador("Coordinador " + c)
                        .apellidoCoordinador("Emp " + i)
                        .emailCoordinador(coordUser.getEmail())
                        .usuario(coordUser)
                        .empresa(emp)
                        .fechaAltaCoordinador(LocalDateTime.now().minusDays(random.nextInt(200)))
                        .build();
                coordinadorRepository.save(coord);
            }

            // Crear 20 Capacitados
            List<Capacitado> capacitados = new ArrayList<>();
            for (int u = 1; u <= 20; u++) {
                AppUser capUser = createUser("user" + u + "_emp" + i, "User123@", emp, roleUser);
                Capacitado cap = Capacitado.builder()
                        .nombreCapacitado("Usuario " + u)
                        .apellidoCapacitado("Empleado " + i)
                        .emailCapacitado(capUser.getEmail())
                        .usuario(capUser)
                        .empresa(emp)
                        .fechaAltaCapacitado(LocalDateTime.now().minusDays(random.nextInt(200)))
                        .build();
                capacitados.add(capacitadoRepository.save(cap));
            }

            // Crear 5 Programas
            for (int p = 1; p <= 5; p++) {
                EstadoPrograma ep = (p <= 3) ? estProgActivo : (p == 4 ? estProgBorrador : estProgCerrado);
                Programa prog = Programa.builder()
                        .nombrePrograma("Programa " + p + " - Empresa " + i)
                        .descripcionPrograma("Descripción del programa " + p)
                        .fechaInicioPrograma(LocalDate.now().minusDays(random.nextInt(100)))
                        .fechaFinEstimadaPrograma(LocalDate.now().plusDays(random.nextInt(100)))
                        .empresa(emp)
                        .estadoPrograma(ep)
                        .fechaAltaPrograma(LocalDateTime.now().minusDays(random.nextInt(150)))
                        .build();
                prog = programaRepository.save(prog);

                // Asignar Capacitaciones al Programa
                if (!allCaps.isEmpty()) {
                    ProgramaCapacitacion pc = ProgramaCapacitacion.builder()
                            .programa(prog)
                            .capacitacion(allCaps.get(random.nextInt(allCaps.size())))
                            .ordenPC(1)
                            .fechaAltaPC(LocalDateTime.now())
                            .build();
                    programaCapacitacionRepository.save(pc);
                }

                // Asignar Examenes al Programa
                if (!allExams.isEmpty()) {
                    ProgramaExamen pe = ProgramaExamen.builder()
                            .programa(prog)
                            .examen(allExams.get(random.nextInt(allExams.size())))
                            .ordenProgramaExamen(2)
                            .fechaAltaPE(LocalDateTime.now())
                            .build();
                    programaExamenRepository.save(pe);
                }

                // Asignar 15 Capacitados aleatorios al Programa
                Collections.shuffle(capacitados);
                for (int u = 0; u < 15; u++) {
                    Capacitado cap = capacitados.get(u);
                    EstadoCapacitadoPrograma ecp = estCpAsignado;
                    int r = random.nextInt(10);
                    if (r < 2) ecp = estCpEnProgreso;
                    else if (r < 7) ecp = estCpCompletado;
                    else if (r < 9) ecp = estCpFallado;

                    CapacitadoPrograma cp = CapacitadoPrograma.builder()
                            .programa(prog)
                            .capacitado(cap)
                            .estadoCapacitadoPrograma(ecp)
                            .fechaInicioCapacitadoP(LocalDateTime.now().minusDays(random.nextInt(50)))
                            .build();
                    cp = capacitadoProgramaRepository.save(cp);

                    // Generar Intentos de Capacitacion (VR)
                    if (!allCaps.isEmpty() && (ecp == estCpEnProgreso || ecp == estCpCompletado || ecp == estCpFallado)) {
                        int intentos = random.nextInt(3) + 1; // 1 to 3 attempts
                        for (int att = 1; att <= intentos; att++) {
                            boolean isAprobado = (att == intentos && ecp == estCpCompletado);
                            Float nota = isAprobado ? (70f + random.nextInt(30)) : (20f + random.nextInt(40));
                            
                            IntentoCapacitacionCapacitado icc = IntentoCapacitacionCapacitado.builder()
                                    .capacitado(cap)
                                    .capacitacion(allCaps.get(random.nextInt(allCaps.size())))
                                    .empresa(emp)
                                    .nroDeIntento(att)
                                    .notaIntento(nota)
                                    .estadoIntentoCapacitacionCapacitado(isAprobado ? estIccAprobado : estIccReprobado)
                                    .fechaInicioIntentoCC(LocalDateTime.now().minusDays(random.nextInt(30)))
                                    .fechaFinIntentoCC(LocalDateTime.now().minusDays(random.nextInt(30)).plusMinutes(15))
                                    .build();
                            intentoCCRepository.save(icc);
                        }
                    }

                    // Generar Intentos de Examen
                    if (!allExams.isEmpty() && (ecp == estCpEnProgreso || ecp == estCpCompletado || ecp == estCpFallado)) {
                        int intentos = random.nextInt(2) + 1;
                        for (int att = 1; att <= intentos; att++) {
                            boolean isAprobado = (att == intentos && ecp == estCpCompletado);
                            
                            IntentoExamenCapacitado iec = IntentoExamenCapacitado.builder()
                                    .capacitado(cap)
                                    .examen(allExams.get(random.nextInt(allExams.size())))
                                    .empresa(emp)
                                    .numeroIntentoExamen(att)
                                    .estadoIntentoExamen(isAprobado ? estIeAprobado : estIeReprobado)
                                    .fechaInicioIEC(LocalDateTime.now().minusDays(random.nextInt(30)))
                                    .fechaFinIEC(LocalDateTime.now().minusDays(random.nextInt(30)).plusMinutes(10))
                                    .build();
                            intentoExamenRepository.save(iec);
                        }
                    }
                }
            }
        }

        log.info("MockDataMassiveInitializer: Carga masiva completada exitosamente.");
    }

    private AppUser createUser(String username, String pass, Empresa emp, Role role) {
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(pass));
        user.setEmail(username + "@test.com");
        user.setEmpresa(emp);
        user.setFechaHoraBaja(null);
        user = userRepository.save(user);
        user.addRole(role, null);
        return userRepository.save(user);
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
