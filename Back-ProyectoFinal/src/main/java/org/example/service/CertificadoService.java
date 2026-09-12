package org.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.EmpleadoCertificadoDTO;
import org.example.entity.*;
import org.example.repository.CapacitadoProgramaRepository;
import org.example.repository.CapacitadoRepository;
import org.example.repository.ProgramaRepository;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class CertificadoService {

    private final ProgramaRepository programaRepository;
    private final CapacitadoProgramaRepository capacitadoProgramaRepository;
    private final CapacitadoRepository capacitadoRepository;
    private final UserRepository userRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMM, yyyy", Locale.forLanguageTag("es-ES"));

    @Transactional(readOnly = true)
    public List<EmpleadoCertificadoDTO> obtenerMisCertificados(Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        Capacitado capacitado = getCapacitadoParaUsuario(currentUser);

        // Buscar todas las asignaciones del capacitado (incluso si fueron revocadas con posterioridad, si ya fue completado)
        List<CapacitadoPrograma> asignaciones = capacitadoProgramaRepository
                .findByCapacitadoIdCapacitado(capacitado.getIdCapacitado());

        List<EmpleadoCertificadoDTO> certificados = new ArrayList<>();

        if (asignaciones != null) {
            for (CapacitadoPrograma cp : asignaciones) {
                if (cp.getEstadoCapacitadoPrograma() != null &&
                        "COMPLETADO".equalsIgnoreCase(cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP())) {

                    Programa p = cp.getPrograma();
                    if (p == null || p.getFechaBajaPrograma() != null) continue;

                    String razonSocial = p.getEmpresa() != null && p.getEmpresa().getRazonSocialEmpresa() != null
                            ? p.getEmpresa().getRazonSocialEmpresa()
                            : (currentUser.getEmpresa() != null ? currentUser.getEmpresa().getRazonSocialEmpresa() : "SafeMining VR");

                    String coordinadorNombre = p.getCoordinadorProgramas() != null ? p.getCoordinadorProgramas().stream()
                            .filter(cprog -> cprog.getFechaBajaCP() == null && cprog.getCoordinador() != null)
                            .map(cprog -> {
                                Coordinador coord = cprog.getCoordinador();
                                String nom = coord.getNombreCoordinador() != null ? coord.getNombreCoordinador().trim() : "";
                                if (nom.toLowerCase().endsWith(" coordinador")) {
                                    nom = nom.substring(0, nom.length() - 12).trim();
                                }
                                if ("Coordinador".equalsIgnoreCase(nom)) nom = "";
                                String ape = (coord.getApellidoCoordinador() != null && !coord.getApellidoCoordinador().isBlank() && !"Coordinador".equalsIgnoreCase(coord.getApellidoCoordinador()))
                                        ? coord.getApellidoCoordinador().trim() : "";
                                String full = (nom + (ape.isEmpty() ? "" : " " + ape)).trim();
                                if (full.isEmpty() && coord.getUsuario() != null) {
                                    full = coord.getUsuario().getUsername();
                                }
                                return full;
                            })
                            .filter(s -> !s.isEmpty())
                            .findFirst()
                            .orElse("Sin asignar") : "Sin asignar";

                    String fechaFinStr = cp.getFechaFinCapacitadoP() != null
                            ? cp.getFechaFinCapacitadoP().format(DATE_FORMATTER)
                            : (p.getFechaFinEstimadaPrograma() != null ? p.getFechaFinEstimadaPrograma().format(DATE_FORMATTER) : "Completado");

                    Float notaFinal = cp.getNotaFinalCapacitadoP() != null ? cp.getNotaFinalCapacitadoP() : 100.0f;

                    certificados.add(EmpleadoCertificadoDTO.builder()
                            .idCapacitadoPrograma(cp.getIdCapacitadoPrograma())
                            .idPrograma(p.getIdPrograma())
                            .idCapacitado(capacitado.getIdCapacitado())
                            .nombrePrograma(p.getNombrePrograma())
                            .nombreEmpresa(razonSocial)
                            .fechaFinalizacion(fechaFinStr)
                            .puntuacionFinal(notaFinal)
                            .nombreCoordinador(coordinadorNombre)
                            .build());
                }
            }
        }

        // Ordenar por ID descendente
        certificados.sort((a, b) -> Long.compare(
                b.getIdCapacitadoPrograma() != null ? b.getIdCapacitadoPrograma() : 0L,
                a.getIdCapacitadoPrograma() != null ? a.getIdCapacitadoPrograma() : 0L
        ));

        return certificados;
    }

    @Transactional(readOnly = true)
    public byte[] generarCertificadoPDF(Long programaId, Long capacitadoId, Authentication authentication) {
        Programa programa = programaRepository.findById(programaId)
                .orElseThrow(() -> new IllegalArgumentException("Programa no encontrado con ID: " + programaId));

        CapacitadoPrograma cp = capacitadoProgramaRepository
                .findByProgramaIdProgramaAndCapacitadoIdCapacitado(programaId, capacitadoId)
                .orElseThrow(() -> new IllegalArgumentException("El empleado no posee asignación en este programa."));

        boolean completado = cp.getEstadoCapacitadoPrograma() != null &&
                "COMPLETADO".equalsIgnoreCase(cp.getEstadoCapacitadoPrograma().getCodigoEstadoCP());

        if (!completado) {
            throw new IllegalStateException("No se puede generar el certificado porque el empleado aún no ha completado el programa.");
        }

        AppUser currentUser = getCurrentUser(authentication);
        Capacitado c = cp.getCapacitado();
        String nom = c.getNombreCapacitado() != null ? c.getNombreCapacitado().trim() : "";
        if (nom.toLowerCase().endsWith(" empleado")) {
            nom = nom.substring(0, nom.length() - 9).trim();
        }
        if (nom.toLowerCase().endsWith(" coordinador")) {
            nom = nom.substring(0, nom.length() - 12).trim();
        }
        if ("Empleado".equalsIgnoreCase(nom)) nom = "";

        String ape = (c.getApellidoCapacitado() != null && !c.getApellidoCapacitado().isBlank()
                && !"Empleado".equalsIgnoreCase(c.getApellidoCapacitado().trim())
                && !"Coordinador".equalsIgnoreCase(c.getApellidoCapacitado().trim()))
                ? " " + c.getApellidoCapacitado().trim() : "";

        String nombreEmpleado = (nom + ape).trim();
        if (nombreEmpleado.isEmpty()) {
            nombreEmpleado = (c.getUsuario() != null && c.getUsuario().getUsername() != null)
                    ? c.getUsuario().getUsername()
                    : "Participante";
        }

        String nombrePrograma = programa.getNombrePrograma();
        String nombreEmpresa = programa.getEmpresa() != null && programa.getEmpresa().getRazonSocialEmpresa() != null
                ? programa.getEmpresa().getRazonSocialEmpresa() : "SafeMining VR";
        String fecha = cp.getFechaFinCapacitadoP() != null ? cp.getFechaFinCapacitadoP().format(DATE_FORMATTER) : LocalDate.now().format(DATE_FORMATTER);
        Float nota = cp.getNotaFinalCapacitadoP() != null ? cp.getNotaFinalCapacitadoP() : 100.0f;
        String coordinador = programa.getCoordinadorProgramas() != null ? programa.getCoordinadorProgramas().stream()
                .filter(cprog -> cprog.getFechaBajaCP() == null && cprog.getCoordinador() != null)
                .map(cprog -> {
                    Coordinador coord = cprog.getCoordinador();
                    String nomCoord = coord.getNombreCoordinador() != null ? coord.getNombreCoordinador().trim() : "";
                    if (nomCoord.toLowerCase().endsWith(" coordinador")) {
                        nomCoord = nomCoord.substring(0, nomCoord.length() - 12).trim();
                    }
                    if ("Coordinador".equalsIgnoreCase(nomCoord)) nomCoord = "";
                    String apeCoord = (coord.getApellidoCoordinador() != null && !coord.getApellidoCoordinador().isBlank()
                            && !"Coordinador".equalsIgnoreCase(coord.getApellidoCoordinador().trim()))
                            ? coord.getApellidoCoordinador().trim() : "";
                    String completoCoord = (nomCoord + (apeCoord.isEmpty() ? "" : " " + apeCoord)).trim();
                    if (completoCoord.isEmpty() && coord.getUsuario() != null) {
                        completoCoord = coord.getUsuario().getUsername();
                    }
                    return completoCoord.isEmpty() ? "Sin asignar" : completoCoord;
                })
                .findFirst()
                .orElse("Sin asignar") : "Sin asignar";

        log.info("HU-103 Auditoría: Evento DESCARGA_CERTIFICADO ejecutado por usuario [{}] para empleado [{}] en programa [{}]",
                currentUser.getUsername(), nombreEmpleado, nombrePrograma);

        return buildPdfCertificate(nombreEmpleado, nombrePrograma, nombreEmpresa, fecha, nota, coordinador, cp.getIdCapacitadoPrograma());
    }

    @Transactional(readOnly = true)
    public byte[] generarMiCertificadoPDF(Long programaId, Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        Capacitado capacitado = getCapacitadoParaUsuario(currentUser);
        return generarCertificadoPDF(programaId, capacitado.getIdCapacitado(), authentication);
    }

    private byte[] buildPdfCertificate(String alumno, String curso, String empresa, String fecha, Float nota, String coordinador, Long idCP) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        String notaStr = String.format(Locale.US, "%.1f/100", (nota != null ? nota : 100.0f));
        String validationCode = String.format(Locale.US, "%06d-%04d", (idCP != null ? idCP : 1L) * 3137 % 1000000, Math.abs(alumno.hashCode() % 10000));

        // Landscape 792 x 612
        StringBuilder cs = new StringBuilder();

        // 1. Fondos y Bordes
        cs.append("1 1 1 rg 0 0 792 612 re f\n");
        cs.append("0.10 0.21 0.36 RG 3.0 w 20 20 752 572 re S\n");
        cs.append("0.85 0.65 0.13 RG 1.5 w 28 28 736 556 re S\n");
        cs.append("0.88 0.90 0.94 RG 0.5 w 33 33 726 546 re S\n");

        // 2. Franja superior
        cs.append("0.10 0.21 0.36 rg 34 520 724 58 re f\n");
        cs.append("0.85 0.65 0.13 rg 34 516 724 4 re f\n");

        cs.append("BT\n");
        cs.append("/F1 17 Tf 1 1 1 rg 55 550 Td (SAFEMINING VR  -  PLATAFORMA DE ENTRENAMIENTO MINERO) Tj\n");
        cs.append("/F2 9.5 Tf 0.80 0.88 0.95 rg 0 -17 Td (Acreditacion Oficial de Competencias y Seguridad Operativa en Realidad Virtual) Tj\n");
        cs.append("ET\n");

        // 3. Título
        cs.append("BT\n");
        cs.append("/F1 22 Tf 0.10 0.21 0.36 rg 220 472 Td (CERTIFICADO DE FINALIZACION) Tj\n");
        cs.append("ET\n");

        cs.append("0.05 0.58 0.53 rg 260 462 272 2.5 re f\n");

        cs.append("BT\n");
        cs.append("/F2 11 Tf 0.35 0.40 0.45 rg 240 440 Td (Se hace constar por medio del presente documento que:) Tj\n");
        cs.append("ET\n");

        cs.append("BT\n");
        cs.append("/F1 20 Tf 0.07 0.13 0.25 rg 180 408 Td (" + escapePdfText(alumno.toUpperCase()) + ") Tj\n");
        cs.append("ET\n");

        cs.append("0.80 0.85 0.90 RG 0.75 w 160 398 472 0.5 re S\n");

        cs.append("BT\n");
        cs.append("/F2 11 Tf 0.35 0.40 0.45 rg 140 374 Td (Ha cumplido y aprobado satisfactoriamente todos los modulos y evaluaciones del programa de capacitacion:) Tj\n");
        cs.append("ET\n");

        cs.append("BT\n");
        cs.append("/F1 15 Tf 0.05 0.58 0.53 rg 180 350 Td (" + escapePdfText(curso) + ") Tj\n");
        cs.append("ET\n");

        // 4. Caja de Acreditación
        cs.append("0.96 0.97 0.99 rg 55 242 682 84 re f\n");
        cs.append("0.85 0.88 0.92 RG 0.75 w 55 242 682 84 re S\n");

        cs.append("BT\n");
        cs.append("/F2 9 Tf 0.45 0.50 0.55 rg 75 306 Td (EMPRESA PATROCINANTE:) Tj\n");
        cs.append("/F1 10.5 Tf 0.10 0.21 0.36 rg 0 -16 Td (" + escapePdfText(empresa) + ") Tj\n");
        cs.append("/F2 9 Tf 0.45 0.50 0.55 rg 0 -20 Td (FECHA DE EMISION:) Tj\n");
        cs.append("/F1 10.5 Tf 0.10 0.21 0.36 rg 0 -16 Td (" + escapePdfText(fecha) + ") Tj\n");
        cs.append("ET\n");

        cs.append("BT\n");
        cs.append("/F2 9 Tf 0.45 0.50 0.55 rg 420 306 Td (CALIFICACION FINAL:) Tj\n");
        cs.append("/F1 11 Tf 0.08 0.60 0.30 rg 0 -16 Td (" + escapePdfText(notaStr) + "  -  APROBADO) Tj\n");
        cs.append("/F2 9 Tf 0.45 0.50 0.55 rg 0 -20 Td (COORDINADOR RESPONSABLE:) Tj\n");
        cs.append("/F1 10.5 Tf 0.10 0.21 0.36 rg 0 -16 Td (" + escapePdfText(coordinador) + ") Tj\n");
        cs.append("ET\n");

        // 5. Firmas y Sello
        cs.append("0.40 0.45 0.50 RG 0.75 w 90 148 210 0.5 re S\n");
        cs.append("BT\n");
        cs.append("/F1 9.5 Tf 0.10 0.21 0.36 rg 125 133 Td (" + escapePdfText(coordinador) + ") Tj\n");
        cs.append("/F2 8 Tf 0.45 0.50 0.55 rg -15 -13 Td (Coordinador de Seguridad y Capacitacion) Tj\n");
        cs.append("ET\n");

        cs.append("0.98 0.96 0.90 rg 336 108 120 58 re f\n");
        cs.append("0.85 0.65 0.13 RG 1.5 w 336 108 120 58 re S\n");
        cs.append("BT\n");
        cs.append("/F1 8.5 Tf 0.70 0.50 0.05 rg 356 148 Td (SELLO OFICIAL) Tj\n");
        cs.append("/F1 10 Tf 0.10 0.21 0.36 rg -8 -15 Td (SAFEMINING VR) Tj\n");
        cs.append("/F2 7.5 Tf 0.40 0.45 0.50 rg 3 -13 Td (VALIDADO Y REGISTRADO) Tj\n");
        cs.append("ET\n");

        cs.append("0.40 0.45 0.50 RG 0.75 w 490 148 210 0.5 re S\n");
        cs.append("BT\n");
        cs.append("/F1 9.5 Tf 0.10 0.21 0.36 rg 530 133 Td (Direccion de Operaciones) Tj\n");
        cs.append("/F2 8 Tf 0.45 0.50 0.55 rg -15 -13 Td (" + escapePdfText(empresa) + ") Tj\n");
        cs.append("ET\n");

        // 6. Pie de Página
        cs.append("BT\n");
        cs.append("/F2 8 Tf 0.50 0.55 0.60 rg 175 50 Td (Codigo de Validacion Digital: SMVR-CERT-" + validationCode + "   |   Verificacion en linea: app.safemining.vr/verify) Tj\n");
        cs.append("ET\n");

        String contentStream = cs.toString();
        byte[] contentBytes = contentStream.getBytes(StandardCharsets.ISO_8859_1);

        String header = "%PDF-1.4\n";
        String obj1 = "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n";
        String obj2 = "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n";
        String obj3 = "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 792 612] /Contents 4 0 R /Resources << /Font << /F1 5 0 R /F2 6 0 R >> >> >>\nendobj\n";
        String obj4 = "4 0 obj\n<< /Length " + contentBytes.length + " >>\nstream\n" + contentStream + "endstream\nendobj\n";
        String obj5 = "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>\nendobj\n";
        String obj6 = "6 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>\nendobj\n";

        try {
            out.write(header.getBytes(StandardCharsets.ISO_8859_1));
            int offset1 = out.size();
            out.write(obj1.getBytes(StandardCharsets.ISO_8859_1));
            int offset2 = out.size();
            out.write(obj2.getBytes(StandardCharsets.ISO_8859_1));
            int offset3 = out.size();
            out.write(obj3.getBytes(StandardCharsets.ISO_8859_1));
            int offset4 = out.size();
            out.write(obj4.getBytes(StandardCharsets.ISO_8859_1));
            int offset5 = out.size();
            out.write(obj5.getBytes(StandardCharsets.ISO_8859_1));
            int offset6 = out.size();
            out.write(obj6.getBytes(StandardCharsets.ISO_8859_1));
            int xrefOffset = out.size();

            String xref = "xref\n0 7\n0000000000 65535 f \n" +
                    String.format("%010d 00000 n \n", offset1) +
                    String.format("%010d 00000 n \n", offset2) +
                    String.format("%010d 00000 n \n", offset3) +
                    String.format("%010d 00000 n \n", offset4) +
                    String.format("%010d 00000 n \n", offset5) +
                    String.format("%010d 00000 n \n", offset6) +
                    "trailer\n<< /Size 7 /Root 1 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF\n";

            out.write(xref.getBytes(StandardCharsets.ISO_8859_1));
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Error al generar PDF de certificado", e);
        }
    }

    private String escapePdfText(String text) {
        if (text == null) return "";
        return text
                .replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)")
                .replace("–", "-")
                .replace("—", "-")
                .replace("“", "\"")
                .replace("”", "\"")
                .replace("‘", "'")
                .replace("’", "'");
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
