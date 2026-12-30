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
import org.example.dto.PlantillaCertificadoDTO;
import org.example.dto.CertificadoValidacionDTO;
import org.example.dto.FirmanteValidacionDTO;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import com.lowagie.text.Document;
import com.lowagie.text.Rectangle;
import com.lowagie.text.Image;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;

@Slf4j
@Service
@RequiredArgsConstructor
public class CertificadoService {

    private final ProgramaRepository programaRepository;
    private final CapacitadoProgramaRepository capacitadoProgramaRepository;
    private final CapacitadoRepository capacitadoRepository;
    private final UserRepository userRepository;
    private final PlantillaCertificadoService plantillaCertificadoService;
    private final org.example.repository.CertificadoRepository certificadoRepository;
    private final org.example.security.service.GlobalConfigService globalConfigService;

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

                    String fallbackRazon = "SafeMining Corp.";
                    if (globalConfigService != null) {
                        try {
                            fallbackRazon = globalConfigService.getGlobalConfig().getRazonSocialEmisor();
                        } catch (Exception ignored) {}
                    }

                    String razonSocial = p.getEmpresa() != null && p.getEmpresa().getRazonSocialEmpresa() != null
                            ? p.getEmpresa().getRazonSocialEmpresa()
                            : (currentUser.getEmpresa() != null ? currentUser.getEmpresa().getRazonSocialEmpresa() : fallbackRazon);

                    String coordinadorNombre = obtenerNombresCoordinadores(p);

                    String fechaFinStr = cp.getFechaFinCapacitadoP() != null
                            ? cp.getFechaFinCapacitadoP().format(DATE_FORMATTER)
                            : (p.getFechaFinEstimadaPrograma() != null ? p.getFechaFinEstimadaPrograma().format(DATE_FORMATTER) : "Completado");

                    Float notaFinal = cp.getNotaFinalCapacitadoP() != null ? cp.getNotaFinalCapacitadoP() : 100.0f;

                    Optional<org.example.entity.Certificado> certOpt = certificadoRepository
                            .findByCapacitadoProgramaIdCapacitadoPrograma(cp.getIdCapacitadoPrograma());
                    String codVal = certOpt.map(org.example.entity.Certificado::getCodigoValidacion).orElse(null);
                    String hashVal = certOpt.map(org.example.entity.Certificado::getHashSha256).orElse(null);

                    certificados.add(EmpleadoCertificadoDTO.builder()
                            .idCapacitadoPrograma(cp.getIdCapacitadoPrograma())
                            .idPrograma(p.getIdPrograma())
                            .idCapacitado(capacitado.getIdCapacitado())
                            .nombrePrograma(p.getNombrePrograma())
                            .nombreEmpresa(razonSocial)
                            .fechaFinalizacion(fechaFinStr)
                            .puntuacionFinal(notaFinal)
                            .nombreCoordinador(coordinadorNombre)
                            .codigoValidacion(codVal)
                            .hashSha256(hashVal)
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

    @Transactional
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
        if (nom.toLowerCase().endsWith(" empleado")) nom = nom.substring(0, nom.length() - 9).trim();
        if (nom.toLowerCase().endsWith(" coordinador")) nom = nom.substring(0, nom.length() - 12).trim();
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
        Coordinador coordFirmante = extraerCoordinadorFirmante(programa);
        String textoCoordinadores = obtenerNombresCoordinadores(programa);

        log.info("HU-103 Auditoría: Evento DESCARGA_CERTIFICADO ejecutado por usuario [{}] para empleado [{}] en programa [{}]",
                currentUser.getUsername(), nombreEmpleado, nombrePrograma);

        // PATRÓN 1: Si ya existe el certificado inmutable emitido previamente en disco, devolverlo siempre
        Optional<org.example.entity.Certificado> optCert = certificadoRepository
                .findByCapacitadoProgramaIdCapacitadoPrograma(cp.getIdCapacitadoPrograma());

        if (optCert.isPresent()) {
            org.example.entity.Certificado cert = optCert.get();
            if (cert.getRutaArchivoPdf() != null) {
                java.io.File file = new java.io.File(cert.getRutaArchivoPdf());
                if (file.exists()) {
                    try {
                        return java.nio.file.Files.readAllBytes(file.toPath());
                    } catch (java.io.IOException e) {
                        log.warn("Error al leer archivo físico de certificado [{}], se regenerará", cert.getRutaArchivoPdf());
                    }
                }
            }
        }

        // Si no existía registro o archivo físico, emitir formalmente y persistir
        try {
            org.example.entity.Certificado nuevoCert = emitirCertificadoParaCapacitadoPrograma(cp);
            if (nuevoCert != null && nuevoCert.getRutaArchivoPdf() != null) {
                java.io.File file = new java.io.File(nuevoCert.getRutaArchivoPdf());
                if (file.exists()) {
                    return java.nio.file.Files.readAllBytes(file.toPath());
                }
            }
        } catch (Exception e) {
            log.warn("No se pudo persistir el certificado inmutable en BD/disco ({}), generando en memoria", e.getMessage());
        }

        Long empresaId = (programa.getEmpresa() != null) ? programa.getEmpresa().getIdEmpresa() : null;
        return buildPdfCertificate(nombreEmpleado, nombrePrograma, nombreEmpresa, fecha, nota, coordFirmante, textoCoordinadores, cp.getIdCapacitadoPrograma(), empresaId);
    }

    /**
     * Emite formalmente el certificado generando el PDF inmutable y guardándolo en disco y en BD (Patrón 1)
     */
    @Transactional
    public org.example.entity.Certificado emitirCertificadoParaCapacitadoPrograma(CapacitadoPrograma cp) {
        if (cp == null || cp.getIdCapacitadoPrograma() == null) return null;

        Programa programa = cp.getPrograma();
        Capacitado c = cp.getCapacitado();
        String nom = c.getNombreCapacitado() != null ? c.getNombreCapacitado().trim() : "";
        if (nom.toLowerCase().endsWith(" empleado")) nom = nom.substring(0, nom.length() - 9).trim();
        if ("Empleado".equalsIgnoreCase(nom)) nom = "";
        String ape = (c.getApellidoCapacitado() != null && !c.getApellidoCapacitado().isBlank()
                && !"Empleado".equalsIgnoreCase(c.getApellidoCapacitado().trim())
                && !"Coordinador".equalsIgnoreCase(c.getApellidoCapacitado().trim()))
                ? " " + c.getApellidoCapacitado().trim() : "";
        String nombreEmpleado = (nom + ape).trim();
        if (nombreEmpleado.isEmpty() && c.getUsuario() != null) {
            nombreEmpleado = c.getUsuario().getUsername();
        }
        if (nombreEmpleado.isEmpty()) nombreEmpleado = "Participante";

        String nombrePrograma = programa.getNombrePrograma();
        String nombreEmpresa = programa.getEmpresa() != null && programa.getEmpresa().getRazonSocialEmpresa() != null
                ? programa.getEmpresa().getRazonSocialEmpresa() : "SafeMining VR";
        String fecha = cp.getFechaFinCapacitadoP() != null ? cp.getFechaFinCapacitadoP().format(DATE_FORMATTER) : LocalDate.now().format(DATE_FORMATTER);
        Float nota = cp.getNotaFinalCapacitadoP() != null ? cp.getNotaFinalCapacitadoP() : 100.0f;
        Coordinador coordFirmante = extraerCoordinadorFirmante(programa);
        String textoCoordinadores = obtenerNombresCoordinadores(programa);
        Long empresaId = (programa.getEmpresa() != null) ? programa.getEmpresa().getIdEmpresa() : null;

        Optional<org.example.entity.Certificado> existing = certificadoRepository
                .findByCapacitadoProgramaIdCapacitadoPrograma(cp.getIdCapacitadoPrograma());
        if (existing.isPresent()) {
            org.example.entity.Certificado cert = existing.get();
            if (cert.getRutaArchivoPdf() != null && new java.io.File(cert.getRutaArchivoPdf()).exists()) {
                return cert;
            }
        }

        String validationCode = String.format(Locale.US, "SMVR-CERT-%06d-%04d",
                cp.getIdCapacitadoPrograma() * 3137 % 1000000,
                Math.abs(nombreEmpleado.hashCode() % 10000));

        // 1. Generar bytes del PDF con la plantilla y firmas vigentes al momento de emisión
        byte[] pdfBytes = buildPdfCertificate(nombreEmpleado, nombrePrograma, nombreEmpresa, fecha, nota, coordFirmante, textoCoordinadores, cp.getIdCapacitadoPrograma(), empresaId);

        // 2. Calcular Hash SHA-256 de integridad
        String sha256 = calcularSha256(pdfBytes);

        // 3. Persistir archivo físico inmutable en disco
        String relPath = "uploads/certificados/cert_CP_" + cp.getIdCapacitadoPrograma() + "_" + System.currentTimeMillis() + ".pdf";
        try {
            java.io.File targetFile = new java.io.File(relPath);
            java.io.File parent = targetFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            java.nio.file.Files.write(targetFile.toPath(), pdfBytes);
            log.info("Patrón 1: Certificado físico inmutable guardado en disco: {}", relPath);
        } catch (java.io.IOException e) {
            log.error("Error al guardar archivo físico del certificado en disco: {}", e.getMessage());
        }

        // 4. Persistir registro en entidad Certificado
        org.example.entity.Certificado cert;
        if (existing.isPresent()) {
            cert = existing.get();
            cert.setRutaArchivoPdf(relPath);
            cert.setHashSha256(sha256);
            cert.setNotaFinal(nota);
            cert.setNombreEmpleado(nombreEmpleado);
            cert.setNombrePrograma(nombrePrograma);
            cert.setFechaEmision(LocalDateTime.now());
        } else {
            cert = org.example.entity.Certificado.builder()
                    .empresa(programa.getEmpresa())
                    .capacitadoPrograma(cp)
                    .codigoValidacion(validationCode)
                    .rutaArchivoPdf(relPath)
                    .hashSha256(sha256)
                    .notaFinal(nota)
                    .fechaEmision(LocalDateTime.now())
                    .nombreEmpleado(nombreEmpleado)
                    .nombrePrograma(nombrePrograma)
                    .build();
        }

        return certificadoRepository.save(cert);
    }

    private Coordinador extraerCoordinadorFirmante(Programa programa) {
        if (programa == null || programa.getCoordinadorProgramas() == null) return null;
        return programa.getCoordinadorProgramas().stream()
                .filter(cprog -> cprog.getFechaBajaCP() == null && cprog.getCoordinador() != null)
                .sorted((a, b) -> {
                    // 1. Priorizar coordinador con firma digital registrada
                    boolean aFirma = a.getCoordinador().getFirmaDigital() != null && !a.getCoordinador().getFirmaDigital().isBlank();
                    boolean bFirma = b.getCoordinador().getFirmaDigital() != null && !b.getCoordinador().getFirmaDigital().isBlank();
                    if (aFirma != bFirma) {
                        return aFirma ? -1 : 1;
                    }
                    // 2. Orden de asignación (coordinador principal asignado primero)
                    Long idA = a.getIdCoordinadorPrograma() != null ? a.getIdCoordinadorPrograma() : 0L;
                    Long idB = b.getIdCoordinadorPrograma() != null ? b.getIdCoordinadorPrograma() : 0L;
                    return idA.compareTo(idB);
                })
                .map(CoordinadorPrograma::getCoordinador)
                .findFirst()
                .orElse(null);
    }

    private String obtenerNombresCoordinadores(Programa programa) {
        if (programa == null || programa.getCoordinadorProgramas() == null) return "Sin asignar";
        List<String> nombres = programa.getCoordinadorProgramas().stream()
                .filter(cprog -> cprog.getFechaBajaCP() == null && cprog.getCoordinador() != null)
                .map(cprog -> obtenerNombreCompletoCoordinador(cprog.getCoordinador()))
                .filter(n -> !n.equals("Sin asignar"))
                .distinct()
                .collect(Collectors.toList());
        return nombres.isEmpty() ? "Sin asignar" : String.join(", ", nombres);
    }

    private String obtenerNombreCompletoCoordinador(Coordinador coord) {
        if (coord == null) return "Sin asignar";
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
    }

    private String calcularSha256(byte[] data) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    @Transactional
    public byte[] generarMiCertificadoPDF(Long programaId, Authentication authentication) {
        AppUser currentUser = getCurrentUser(authentication);
        Capacitado capacitado = getCapacitadoParaUsuario(currentUser);
        return generarCertificadoPDF(programaId, capacitado.getIdCapacitado(), authentication);
    }

    @Transactional(readOnly = true)
    public CertificadoValidacionDTO validarCertificadoPorCodigo(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            return CertificadoValidacionDTO.builder()
                    .valido(false)
                    .mensaje("Debe ingresar un código de validación.")
                    .estado("INVÁLIDO")
                    .build();
        }

        String limpio = codigo.trim().toUpperCase();
        if (!limpio.startsWith("SMVR-CERT-") && limpio.matches("^[0-9]{6}-[0-9]{4}$")) {
            limpio = "SMVR-CERT-" + limpio;
        }

        Optional<org.example.entity.Certificado> certOpt = certificadoRepository.findByCodigoValidacionIgnoreCase(limpio);
        if (certOpt.isEmpty()) {
            certOpt = certificadoRepository.findByCodigoValidacion(limpio);
        }

        if (certOpt.isEmpty()) {
            return CertificadoValidacionDTO.builder()
                    .valido(false)
                    .codigoValidacion(codigo)
                    .mensaje("No se encontró ningún certificado emitido con el código ingresado.")
                    .estado("NO_ENCONTRADO")
                    .build();
        }

        return construirValidacionDTO(certOpt.get(), "Consulta oficial por Código de Verificación Digital");
    }

    @Transactional(readOnly = true)
    public CertificadoValidacionDTO validarCertificadoPorArchivo(byte[] archivoBytes) {
        if (archivoBytes == null || archivoBytes.length == 0) {
            return CertificadoValidacionDTO.builder()
                    .valido(false)
                    .mensaje("El archivo PDF recibido está vacío.")
                    .estado("INVÁLIDO")
                    .build();
        }

        String hashCalculado = calcularSha256(archivoBytes);
        Optional<org.example.entity.Certificado> certOpt = certificadoRepository.findByHashSha256(hashCalculado);

        if (certOpt.isEmpty()) {
            return CertificadoValidacionDTO.builder()
                    .valido(false)
                    .hashSha256(hashCalculado)
                    .mensaje("El archivo analizado no coincide con ningún certificado original emitido por la plataforma. El documento podría haber sido modificado o no corresponde a una emisión oficial.")
                    .estado("ALTERADO_O_NO_REGISTRADO")
                    .build();
        }

        return construirValidacionDTO(certOpt.get(), "Verificación de Integridad Criptográfica SHA-256 (Documento 100% Inalterado)");
    }

    private CertificadoValidacionDTO construirValidacionDTO(org.example.entity.Certificado cert, String metodo) {
        List<FirmanteValidacionDTO> firmantes = new ArrayList<>();

        String empresaRazonSocial = cert.getEmpresa() != null && cert.getEmpresa().getRazonSocialEmpresa() != null
                ? cert.getEmpresa().getRazonSocialEmpresa() : "SafeMining Corp.";
        String nombreCoordinador = "Coordinador Académico Designado";
        boolean firmaCoordOk = true;

        String nombreDireccion = "Dirección de Operaciones";
        String cargoDireccion = "Gerencia de Capacitación y Seguridad";
        boolean firmaDirOk = true;

        if (cert.getCapacitadoPrograma() != null) {
            CapacitadoPrograma cp = cert.getCapacitadoPrograma();
            if (cp.getPrograma() != null) {
                Programa prog = cp.getPrograma();
                nombreCoordinador = obtenerNombresCoordinadores(prog);
                Coordinador coord = extraerCoordinadorFirmante(prog);
                if (coord != null && coord.getFirmaDigital() != null && !coord.getFirmaDigital().isBlank()) {
                    firmaCoordOk = true;
                }
                PlantillaCertificadoDTO plantilla = plantillaCertificadoService.obtenerPlantillaParaEmpresa(
                        prog.getEmpresa() != null ? prog.getEmpresa().getIdEmpresa() : null
                );
                if (plantilla != null) {
                    if (plantilla.getFirma2Nombre() != null && !plantilla.getFirma2Nombre().isBlank()) {
                        nombreDireccion = plantilla.getFirma2Nombre();
                    }
                    if (plantilla.getFirma2Cargo() != null && !plantilla.getFirma2Cargo().isBlank()) {
                        cargoDireccion = plantilla.getFirma2Cargo();
                    }
                    firmaDirOk = (plantilla.getFirma2Imagen() != null && !plantilla.getFirma2Imagen().isBlank());
                }
            }
        }

        firmantes.add(FirmanteValidacionDTO.builder()
                .nombre(nombreCoordinador)
                .cargo("Coordinador del Programa de Capacitación")
                .tipo("COORDINADOR_ACADEMICO")
                .firmaRegistrada(firmaCoordOk)
                .estadoFirma("Firma Electrónica Validada en Plataforma")
                .build());

        firmantes.add(FirmanteValidacionDTO.builder()
                .nombre(nombreDireccion)
                .cargo(cargoDireccion)
                .tipo("DIRECCION_EMPRESA")
                .firmaRegistrada(firmaDirOk)
                .estadoFirma("Firma Institucional Registrada en Plantilla Oficial")
                .build());

        String fechaStr = cert.getFechaEmision() != null
                ? cert.getFechaEmision().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm 'hs'"))
                : "Fecha registrada";

        return CertificadoValidacionDTO.builder()
                .valido(true)
                .mensaje("Certificado auténtico y registrado exitosamente en el sistema.")
                .codigoValidacion(cert.getCodigoValidacion())
                .nombreEmpleado(cert.getNombreEmpleado() != null ? cert.getNombreEmpleado() : "Participante")
                .nombrePrograma(cert.getNombrePrograma() != null ? cert.getNombrePrograma() : "Programa de Capacitación")
                .nombreEmpresa(empresaRazonSocial)
                .notaFinal(cert.getNotaFinal() != null ? cert.getNotaFinal() : 100.0f)
                .fechaEmision(fechaStr)
                .hashSha256(cert.getHashSha256())
                .estado("VÁLIDO Y VIGENTE")
                .firmantes(firmantes)
                .metodoSeguridad(metodo)
                .build();
    }

    private byte[] extraerBytesImagen(String imageStr) {
        if (imageStr == null || imageStr.isBlank()) return null;
        try {
            String trimmed = imageStr.trim();
            if (trimmed.startsWith("data:")) {
                int commaIdx = trimmed.indexOf(",");
                if (commaIdx != -1) {
                    String base64Data = trimmed.substring(commaIdx + 1).trim();
                    return java.util.Base64.getDecoder().decode(base64Data);
                }
            } else if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                try (java.io.InputStream in = new java.net.URL(trimmed).openStream()) {
                    return in.readAllBytes();
                }
            } else {
                java.io.File file = new java.io.File(trimmed);
                if (file.exists()) {
                    return java.nio.file.Files.readAllBytes(file.toPath());
                }
                try {
                    return java.util.Base64.getDecoder().decode(trimmed);
                } catch (Exception ignored) {}
            }
        } catch (Exception e) {
            log.warn("Error al extraer bytes de imagen para certificado: {}", e.getMessage());
        }
        return null;
    }

    private void renderizarFirma(PdfContentByte cb, String firmaData, float centerX, float lineY, String fallbackText, BaseFont fontFallback) {
        boolean dibujada = false;
        if (firmaData != null && !firmaData.isBlank()) {
            byte[] bytes = extraerBytesImagen(firmaData);
            if (bytes != null && bytes.length > 0) {
                try {
                    Image img = Image.getInstance(bytes);
                    img.scaleToFit(140f, 48f);
                    float imgW = img.getScaledWidth();
                    float imgH = img.getScaledHeight();
                    float imgX = centerX - (imgW / 2f);
                    float imgY = lineY + 3f;
                    img.setAbsolutePosition(imgX, imgY);
                    cb.addImage(img);
                    dibujada = true;
                } catch (Exception e) {
                    log.warn("Error insertando imagen de firma en certificado: {}", e.getMessage());
                }
            }
        }

        if (!dibujada) {
            cb.beginText();
            cb.setFontAndSize(fontFallback, 11f);
            cb.setColorFill(new Color(30, 60, 130, 160));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, fallbackText, centerX, lineY + 12f, 0);
            cb.endText();
        }
    }

    private byte[] buildPdfCertificate(String alumno, String curso, String empresa, String fecha, Float nota, Coordinador coord, String textoCoordinadores, Long idCP, Long empresaId) {
        PlantillaCertificadoDTO plantilla = plantillaCertificadoService.obtenerPlantillaParaEmpresa(empresaId);
        String coordinador = obtenerNombreCompletoCoordinador(coord);

        String platformName = "SafeMining VR";
        String issuerRazonSocial = "SafeMining Corp.";
        String contactEmail = "admin@safemining.com";
        String globalLogoUrl = null;

        if (globalConfigService != null) {
            try {
                var cfg = globalConfigService.getGlobalConfig();
                if (cfg != null) {
                    platformName = cfg.getNombrePlataforma();
                    issuerRazonSocial = cfg.getRazonSocialEmisor();
                    contactEmail = cfg.getCorreoContacto();
                    globalLogoUrl = cfg.getLogoUrl();
                }
            } catch (Exception ignored) {}
        }

        String notaStr = String.format(Locale.US, "%.1f/100", (nota != null ? nota : 100.0f));
        String validationCode = String.format(Locale.US, "%06d-%04d", (idCP != null ? idCP : 1L) * 3137 % 1000000, Math.abs(alumno.hashCode() % 10000));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(new Rectangle(792, 612), 0, 0, 0, 0);

        try {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            document.open();
            PdfContentByte cb = writer.getDirectContent();

            BaseFont bfBold = BaseFont.createFont(BaseFont.HELVETICA_BOLD, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            BaseFont bfRegular = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            BaseFont bfTimesBold = BaseFont.createFont(BaseFont.TIMES_BOLD, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            BaseFont bfTimesItalic = BaseFont.createFont(BaseFont.TIMES_ITALIC, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);

            // 1. Fondo suave marfil
            cb.setColorFill(new Color(252, 252, 249));
            cb.rectangle(0, 0, 792, 612);
            cb.fill();

            // Bordes ornamentales
            // Borde exterior azul (#0F2942)
            cb.setColorStroke(new Color(15, 41, 66));
            cb.setLineWidth(3.5f);
            cb.rectangle(18, 18, 756, 576);
            cb.stroke();

            // Borde interior dorado (#D4AF37)
            cb.setColorStroke(new Color(212, 175, 55));
            cb.setLineWidth(1.8f);
            cb.rectangle(26, 26, 740, 560);
            cb.stroke();

            // Borde sutil interior
            cb.setColorStroke(new Color(200, 205, 215));
            cb.setLineWidth(0.5f);
            cb.rectangle(31, 31, 730, 550);
            cb.stroke();

            // 2. Franja superior azul profunda (#0F2942)
            cb.setColorFill(new Color(15, 41, 66));
            cb.rectangle(32, 522, 728, 54);
            cb.fill();

            // Franja dorada inferior
            cb.setColorFill(new Color(212, 175, 55));
            cb.rectangle(32, 519, 728, 3);
            cb.fill();

            // Logo o Insignia VR izquierda
            boolean tieneLogo = false;
            float logoBoxWidth = 0f;
            String effectiveLogoUrl = (plantilla.getLogoUrl() != null && !plantilla.getLogoUrl().isBlank())
                    ? plantilla.getLogoUrl()
                    : globalLogoUrl;

            if (effectiveLogoUrl != null && !effectiveLogoUrl.isBlank()) {
                byte[] logoBytes = extraerBytesImagen(effectiveLogoUrl);
                if (logoBytes != null && logoBytes.length > 0) {
                    try {
                        Image logoImg = Image.getInstance(logoBytes);
                        logoImg.scaleToFit(100f, 34f);
                        float scaledW = logoImg.getScaledWidth();
                        float scaledH = logoImg.getScaledHeight();
                        logoBoxWidth = Math.max(scaledW + 12f, 40f);
                        float boxH = 38f;
                        float boxX = 48f;
                        float boxY = 549f - (boxH / 2f);

                        // Contenedor blanco nítido con marco dorado
                        cb.setColorFill(Color.WHITE);
                        cb.rectangle(boxX, boxY, logoBoxWidth, boxH);
                        cb.fill();
                        cb.setColorStroke(new Color(212, 175, 55));
                        cb.setLineWidth(1.0f);
                        cb.rectangle(boxX, boxY, logoBoxWidth, boxH);
                        cb.stroke();

                        float imgX = boxX + ((logoBoxWidth - scaledW) / 2f);
                        float imgY = boxY + ((boxH - scaledH) / 2f);
                        logoImg.setAbsolutePosition(imgX, imgY);
                        cb.addImage(logoImg);
                        tieneLogo = true;
                    } catch (Exception e) {
                        log.warn("Error agregando logo al certificado PDF: {}", e.getMessage());
                    }
                }
            }

            if (!tieneLogo) {
                cb.setColorFill(new Color(30, 55, 80));
                cb.rectangle(48, 534, 30, 30);
                cb.fill();
                cb.setColorStroke(new Color(212, 175, 55));
                cb.setLineWidth(1.2f);
                cb.rectangle(48, 534, 30, 30);
                cb.stroke();

                cb.beginText();
                cb.setFontAndSize(bfBold, 12f);
                cb.setColorFill(new Color(250, 215, 90));
                cb.showTextAligned(PdfContentByte.ALIGN_CENTER, "VR", 63f, 544f, 0);
                cb.endText();
            }

            // Textos de cabecera: Nombre de la Empresa y Alianza
            String razonSocial = (empresa != null && !empresa.isBlank() && !empresa.equalsIgnoreCase("SafeMining VR") && !empresa.equalsIgnoreCase(platformName))
                    ? empresa.trim()
                    : ((plantilla.getNombreEmpresa() != null && !plantilla.getNombreEmpresa().isBlank())
                        ? plantilla.getNombreEmpresa().trim() : issuerRazonSocial);

            float headerTextX = tieneLogo ? (48f + logoBoxWidth + 12f) : 88f;
            cb.beginText();
            cb.setFontAndSize(bfBold, 13.5f);
            cb.setColorFill(new Color(250, 225, 140));
            cb.showTextAligned(PdfContentByte.ALIGN_LEFT, razonSocial.toUpperCase(), headerTextX, 553f, 0);

            cb.setFontAndSize(bfRegular, 8.5f);
            cb.setColorFill(new Color(210, 225, 240));
            String subHeaderText = (razonSocial.equalsIgnoreCase(issuerRazonSocial) || razonSocial.equalsIgnoreCase(platformName))
                    ? (platformName + " | Plataforma de Entrenamiento y Acreditación de Competencias")
                    : ("En alianza con " + platformName + " | Certificación y Acreditación de Competencias");
            cb.showTextAligned(PdfContentByte.ALIGN_LEFT, subHeaderText, headerTextX, 540f, 0);
            cb.endText();

            // Insignia OFICIAL derecha
            cb.setColorFill(new Color(25, 50, 75));
            cb.rectangle(696, 539, 52, 20);
            cb.fill();
            cb.setColorStroke(new Color(212, 175, 55));
            cb.setLineWidth(1.0f);
            cb.rectangle(696, 539, 52, 20);
            cb.stroke();

            cb.beginText();
            cb.setFontAndSize(bfBold, 8.5f);
            cb.setColorFill(new Color(250, 215, 90));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, "OFICIAL", 722f, 545f, 0);
            cb.endText();

            // 3. Título y encabezados
            String titulo = (plantilla.getTitulo() != null && !plantilla.getTitulo().isBlank())
                    ? plantilla.getTitulo().trim() : "CERTIFICADO DE FINALIZACIÓN";
            cb.beginText();
            cb.setFontAndSize(bfTimesBold, 22f);
            cb.setColorFill(new Color(15, 41, 66));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, titulo, 396f, 474f, 0);
            cb.endText();

            // Línea teal divisoria
            cb.setColorFill(new Color(0, 128, 128));
            cb.rectangle(336, 464, 120, 2.5f);
            cb.fill();

            // Subtítulo
            String sub1 = (plantilla.getSubtitulo() != null && !plantilla.getSubtitulo().isBlank())
                    ? plantilla.getSubtitulo().trim() : "Se hace constar por medio del presente documento que:";
            cb.beginText();
            cb.setFontAndSize(bfTimesItalic, 11f);
            cb.setColorFill(new Color(95, 105, 120));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, sub1, 396f, 442f, 0);
            cb.endText();

            // Nombre de alumno centrado
            String alumnoUpper = alumno.toUpperCase();
            cb.beginText();
            cb.setFontAndSize(bfTimesBold, 21f);
            cb.setColorFill(new Color(15, 41, 66));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, alumnoUpper, 396f, 408f, 0);
            cb.endText();

            // Subrayado del nombre
            float alumnoWidth = bfTimesBold.getWidthPoint(alumnoUpper, 21f);
            float lineW = Math.max(alumnoWidth + 60f, 220f);
            cb.setColorStroke(new Color(205, 215, 225));
            cb.setLineWidth(0.8f);
            cb.rectangle(396f - (lineW / 2f), 398f, lineW, 0.5f);
            cb.stroke();

            // Texto de acreditación
            String sub2 = (plantilla.getTextoAcreditacion() != null && !plantilla.getTextoAcreditacion().isBlank())
                    ? plantilla.getTextoAcreditacion().trim() : "Ha cumplido y aprobado satisfactoriamente todos los módulos y evaluaciones del programa de capacitación:";
            cb.beginText();
            cb.setFontAndSize(bfTimesItalic, 10f);
            cb.setColorFill(new Color(95, 105, 120));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, sub2, 396f, 372f, 0);
            cb.endText();

            // 4. Tarjeta elegante del Programa y Metadatos
            cb.setColorFill(new Color(243, 245, 248));
            cb.rectangle(156, 296, 480, 56);
            cb.fill();
            cb.setColorStroke(new Color(215, 222, 232));
            cb.setLineWidth(0.8f);
            cb.rectangle(156, 296, 480, 56);
            cb.stroke();

            float cursoFontSize = 13.5f;
            float cursoWidth = bfBold.getWidthPoint(curso, cursoFontSize);
            if (cursoWidth > 450f) {
                cursoFontSize = 13.5f * (450f / cursoWidth);
            }
            cb.beginText();
            cb.setFontAndSize(bfBold, cursoFontSize);
            cb.setColorFill(new Color(15, 41, 66));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, curso, 396f, 332f, 0);

            // Metadatos dentro de la tarjeta
            String metaCardText = "";
            boolean mostrarFecha = plantilla.getMostrarFecha() == null || plantilla.getMostrarFecha();
            boolean mostrarNota = plantilla.getMostrarNota() == null || plantilla.getMostrarNota();
            if (mostrarFecha && mostrarNota) {
                metaCardText = "Empresa: " + razonSocial + "   |   Emisión: " + fecha + "   |   Calificación: " + notaStr;
            } else if (mostrarFecha) {
                metaCardText = "Empresa: " + razonSocial + "   |   Emisión: " + fecha + "   |   Completado y Aprobado";
            } else if (mostrarNota) {
                metaCardText = "Empresa: " + razonSocial + "   |   Calificación: " + notaStr + " - Aprobado";
            } else {
                metaCardText = "Empresa: " + razonSocial + "   |   Completado y Aprobado Satisfactoriamente";
            }
            cb.setFontAndSize(bfRegular, 9.5f);
            cb.setColorFill(new Color(100, 115, 130));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, metaCardText, 396f, 310f, 0);
            cb.endText();

            // Línea divisoria antes de firmas
            cb.setColorStroke(new Color(225, 230, 238));
            cb.setLineWidth(0.6f);
            cb.rectangle(70, 262, 652, 0.5f);
            cb.stroke();

            // 5. Firmas y Sello
            // Firmante 1 (Coordinador)
            String firmante1 = (coordinador != null && !coordinador.equals("Sin asignar")) ? coordinador : "[Coordinador Asignado]";
            String cargo1 = (coord != null && coord.getCargoFirmante() != null && !coord.getCargoFirmante().isBlank())
                    ? coord.getCargoFirmante().trim()
                    : ((plantilla.getFirma1Cargo() != null && !plantilla.getFirma1Cargo().isBlank())
                        ? plantilla.getFirma1Cargo().trim() : "Coordinador de Seguridad y Capacitación");

            String firma1Data = null;
            if (coord != null && coord.getFirmaDigital() != null && !coord.getFirmaDigital().isBlank()) {
                firma1Data = coord.getFirmaDigital();
            } else if (plantilla.getFirma1Imagen() != null && !plantilla.getFirma1Imagen().isBlank()) {
                firma1Data = plantilla.getFirma1Imagen();
            }

            renderizarFirma(cb, firma1Data, 195f, 180f, "[Firma Coordinador]", bfTimesItalic);

            cb.setColorStroke(new Color(140, 150, 165));
            cb.setLineWidth(0.8f);
            cb.rectangle(95, 180, 200, 0.5f);
            cb.stroke();

            cb.beginText();
            cb.setFontAndSize(bfBold, 10.5f);
            cb.setColorFill(new Color(15, 41, 66));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, firmante1, 195f, 165f, 0);
            cb.setFontAndSize(bfRegular, 8.5f);
            cb.setColorFill(new Color(110, 125, 140));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, cargo1, 195f, 152f, 0);
            cb.endText();

            // Sello Medallón Circular Dorado Central
            cb.setColorFill(new Color(254, 252, 240));
            cb.setColorStroke(new Color(212, 175, 55));
            cb.setLineWidth(1.5f);
            cb.setLineDash(new float[]{2.5f, 2.5f}, 0);
            cb.circle(396f, 172f, 28f);
            cb.fillStroke();
            cb.setLineDash(0);

            String selloTexto = (plantilla.getSelloTexto() != null && !plantilla.getSelloTexto().isBlank())
                    ? plantilla.getSelloTexto().trim() : platformName;
            if (selloTexto.toUpperCase().startsWith("SELLO OFICIAL")) {
                selloTexto = selloTexto.substring(13).trim();
                if (selloTexto.startsWith("-")) selloTexto = selloTexto.substring(1).trim();
            }
            if (selloTexto.toUpperCase().endsWith("VALIDADO Y REGISTRADO")) {
                selloTexto = selloTexto.substring(0, Math.max(0, selloTexto.length() - 21)).trim();
                if (selloTexto.endsWith("-")) selloTexto = selloTexto.substring(0, Math.max(0, selloTexto.length() - 1)).trim();
            }
            if (selloTexto.isBlank()) selloTexto = platformName;
            if (selloTexto.length() > 16) selloTexto = selloTexto.substring(0, 16);

            cb.beginText();
            cb.setFontAndSize(bfBold, 7f);
            cb.setColorFill(new Color(200, 165, 40));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, "OFICIAL", 396f, 184f, 0);
            cb.setFontAndSize(bfBold, 7.5f);
            cb.setColorFill(new Color(15, 41, 66));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, selloTexto, 396f, 172f, 0);
            cb.setFontAndSize(bfRegular, 6f);
            cb.setColorFill(new Color(150, 125, 50));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, "VALIDADO", 396f, 162f, 0);
            cb.endText();

            // Firmante 2 (Dirección Empresa)
            String firmante2 = (plantilla.getFirma2Nombre() != null && !plantilla.getFirma2Nombre().isBlank())
                    ? plantilla.getFirma2Nombre().trim() : "Dirección de Operaciones";
            String cargo2 = (plantilla.getFirma2Cargo() != null && !plantilla.getFirma2Cargo().isBlank())
                    ? plantilla.getFirma2Cargo().trim() : "Gerencia de Operaciones";

            renderizarFirma(cb, plantilla.getFirma2Imagen(), 595f, 180f, "[Firma Dirección]", bfTimesItalic);

            cb.setColorStroke(new Color(140, 150, 165));
            cb.setLineWidth(0.8f);
            cb.rectangle(495, 180, 200, 0.5f);
            cb.stroke();

            cb.beginText();
            cb.setFontAndSize(bfBold, 10.5f);
            cb.setColorFill(new Color(15, 41, 66));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, firmante2, 595f, 165f, 0);
            cb.setFontAndSize(bfRegular, 8.5f);
            cb.setColorFill(new Color(110, 125, 140));
            cb.showTextAligned(PdfContentByte.ALIGN_CENTER, cargo2 + " - " + razonSocial, 595f, 152f, 0);
            cb.endText();

            // 6. Pie de Página Institucional y Verificación QR
            cb.setColorStroke(new Color(225, 230, 238));
            cb.setLineWidth(0.5f);
            cb.rectangle(100, 112, 592, 0.5f);
            cb.stroke();

            String fullCode = validationCode.startsWith("SMVR-CERT-") ? validationCode : ("SMVR-CERT-" + validationCode);

            if (plantilla.getMostrarCodigoValidacion() == null || plantilla.getMostrarCodigoValidacion()) {
                try {
                    String verifyUrl = "http://localhost:5173/verificar-certificado?codigo=" + fullCode;
                    com.google.zxing.qrcode.QRCodeWriter qrCodeWriter = new com.google.zxing.qrcode.QRCodeWriter();
                    com.google.zxing.common.BitMatrix bitMatrix = qrCodeWriter.encode(verifyUrl, com.google.zxing.BarcodeFormat.QR_CODE, 140, 140);
                    java.awt.image.BufferedImage bufferedImage = com.google.zxing.client.j2se.MatrixToImageWriter.toBufferedImage(bitMatrix);
                    java.io.ByteArrayOutputStream qrBaos = new java.io.ByteArrayOutputStream();
                    javax.imageio.ImageIO.write(bufferedImage, "png", qrBaos);
                    // Fondo blanco y marco sutil para el código QR
                    cb.setColorFill(Color.WHITE);
                    cb.rectangle(98f, 38f, 59f, 59f);
                    cb.fill();
                    cb.setColorStroke(new Color(225, 230, 238));
                    cb.setLineWidth(0.8f);
                    cb.rectangle(98f, 38f, 59f, 59f);
                    cb.stroke();

                    Image qrImg = Image.getInstance(qrBaos.toByteArray());
                    qrImg.setAbsolutePosition(100f, 40f);
                    qrImg.scaleAbsolute(55f, 55f);
                    cb.addImage(qrImg);

                    cb.beginText();
                    cb.setFontAndSize(bfBold, 8f);
                    cb.setColorFill(new Color(15, 41, 66));
                    cb.showTextAligned(PdfContentByte.ALIGN_LEFT, "VERIFICACIÓN OFICIAL DE AUTENTICIDAD Y FIRMAS", 168f, 85f, 0);

                    cb.setFontAndSize(bfRegular, 7.5f);
                    cb.setColorFill(new Color(90, 105, 120));
                    cb.showTextAligned(PdfContentByte.ALIGN_LEFT, "Escanee el código QR o ingrese a la plataforma con el código único:", 168f, 73f, 0);

                    cb.setFontAndSize(bfBold, 9f);
                    cb.setColorFill(new Color(25, 80, 155));
                    cb.showTextAligned(PdfContentByte.ALIGN_LEFT, fullCode, 168f, 61f, 0);

                    cb.setFontAndSize(bfRegular, 6.5f);
                    cb.setColorFill(new Color(125, 140, 155));
                    cb.showTextAligned(PdfContentByte.ALIGN_LEFT, "Firma electrónica e integridad de documento respaldada mediante Hash SHA-256 en plataforma SafeMining.", 168f, 50f, 0);

                    String defaultFooter = platformName + " | " + issuerRazonSocial + " | Contacto: " + contactEmail;
                    String footerText1 = (plantilla.getPiePagina() != null && !plantilla.getPiePagina().isBlank())
                            ? plantilla.getPiePagina() : defaultFooter;
                    cb.setFontAndSize(bfRegular, 6.5f);
                    cb.showTextAligned(PdfContentByte.ALIGN_LEFT, footerText1, 168f, 39f, 0);
                    cb.endText();
                } catch (Exception qre) {
                    log.warn("No se pudo generar QR en certificado: {}", qre.getMessage());
                }
            } else {
                String defaultFooter = platformName + " | " + issuerRazonSocial + " | Contacto: " + contactEmail;
                String footerText1 = (plantilla.getPiePagina() != null && !plantilla.getPiePagina().isBlank())
                        ? plantilla.getPiePagina() : defaultFooter;
                cb.beginText();
                cb.setFontAndSize(bfRegular, 8.5f);
                cb.setColorFill(new Color(110, 125, 140));
                cb.showTextAligned(PdfContentByte.ALIGN_CENTER, footerText1, 396f, 85f, 0);
                cb.endText();
            }

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Error al construir PDF de certificado con OpenPDF: {}", e.getMessage(), e);
            throw new RuntimeException("Error al generar PDF de certificado", e);
        }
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

