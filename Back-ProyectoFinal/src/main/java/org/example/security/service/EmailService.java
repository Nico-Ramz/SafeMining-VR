package org.example.security.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.PlantillaCorreoDTO;
import org.example.entity.Empresa;
import org.example.enums.TipoCorreo;
import org.example.service.PlantillaCorreoService;
import org.example.security.entity.GlobalConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final PlantillaCorreoService plantillaCorreoService;
    private final GlobalConfigService globalConfigService;

    public EmailService(JavaMailSender mailSender, 
                        @Lazy PlantillaCorreoService plantillaCorreoService,
                        @Lazy GlobalConfigService globalConfigService) {
        this.mailSender = mailSender;
        this.plantillaCorreoService = plantillaCorreoService;
        this.globalConfigService = globalConfigService;
    }

    @Value("${spring.mail.username}")
    private String senderEmail;

    // -------------------------------------------------------------------------
    // ENVÍO DE CORREO BASADO EN PLANTILLAS (BASE O PERSONALIZADA POR EMPRESA)
    // -------------------------------------------------------------------------
    public void sendTemplatedEmail(TipoCorreo tipo, Empresa empresa, String toEmail, Map<String, String> variables) {
        if (toEmail == null || toEmail.trim().isEmpty()) {
            return;
        }
        try {
            Map<String, String> vars = variables != null ? new java.util.HashMap<>(variables) : new java.util.HashMap<>();
            vars.putIfAbsent("fechaActual", java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            vars.putIfAbsent("horaActual", java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")));
            vars.putIfAbsent("anioActual", String.valueOf(java.time.LocalDate.now().getYear()));
            if (globalConfigService != null) {
                try {
                    var cfg = globalConfigService.getGlobalConfig();
                    vars.putIfAbsent("plataforma", cfg.getNombrePlataforma());
                    vars.putIfAbsent("empresaEmisora", cfg.getRazonSocialEmisor());
                    vars.putIfAbsent("correoContacto", cfg.getCorreoContacto());
                } catch (Exception ignored) {}
            }

            PlantillaCorreoDTO template = plantillaCorreoService.resolverPlantillaParaEnvio(tipo, empresa);
            String subject = aplicarVariables(template.getAsunto(), vars);
            String title = aplicarVariables(template.getTituloEncabezado(), vars);
            String bodyHtml = aplicarVariables(template.getCuerpoHtml(), vars);

            sendNotificationEmail(toEmail.trim(), subject, title, bodyHtml);
            log.info("Correo templado [{}] enviado exitosamente a {}", tipo, toEmail);
        } catch (Exception e) {
            log.error("Error al procesar plantilla de correo [{}] para {}: {}", tipo, toEmail, e.getMessage(), e);
        }
    }

    private String aplicarVariables(String texto, Map<String, String> variables) {
        if (texto == null) return "";
        if (variables == null || variables.isEmpty()) return texto;

        String resultado = texto;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            String valor = entry.getValue() != null ? entry.getValue() : "";
            resultado = resultado.replace("{{" + entry.getKey() + "}}", valor);
        }
        return resultado;
    }

    private String buildLogoOrIconHtml(String logoUrl, String platformName) {
        if (logoUrl != null && !logoUrl.isBlank()) {
            return "<div style=\"margin-bottom: 15px;\"><img src=\"" + logoUrl + "\" alt=\"" + platformName + "\" style=\"max-height: 52px; max-width: 200px; object-fit: contain; border-radius: 8px;\" /></div>";
        }
        String initial = (platformName != null && !platformName.isBlank()) 
                ? (platformName.trim().length() >= 2 ? platformName.trim().substring(0, 2).toUpperCase() : platformName.trim().substring(0, 1).toUpperCase())
                : "VR";
        return """
            <div style="display: inline-flex; align-items: center; justify-content: center; background: linear-gradient(135deg, #2563EB 0%, #1D4ED8 100%); width: 56px; height: 56px; border-radius: 14px; box-shadow: 0 8px 16px rgba(37,99,235,0.3); margin-bottom: 15px;">
                <span style="font-size: 22px; font-weight: 800; color: #FFFFFF; letter-spacing: -0.5px;">%s</span>
            </div>
            """.formatted(initial);
    }

    private JavaMailSender getEffectiveMailSender(GlobalConfig cfg) {
        if (cfg != null && cfg.getMailPassword() != null && !cfg.getMailPassword().isBlank()
                && cfg.getCorreoContacto() != null && !cfg.getCorreoContacto().isBlank()) {
            org.springframework.mail.javamail.JavaMailSenderImpl dynamicSender = new org.springframework.mail.javamail.JavaMailSenderImpl();
            dynamicSender.setHost(resolveSmtpHost(cfg.getCorreoContacto()));
            dynamicSender.setPort(587);
            dynamicSender.setUsername(cfg.getCorreoContacto().trim());
            dynamicSender.setPassword(cfg.getMailPassword().trim());

            java.util.Properties props = dynamicSender.getJavaMailProperties();
            props.put("mail.transport.protocol", "smtp");
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.starttls.required", "true");
            props.put("mail.smtp.ssl.protocols", "TLSv1.2");
            props.put("mail.smtp.connectiontimeout", "5000");
            props.put("mail.smtp.timeout", "5000");
            props.put("mail.smtp.writetimeout", "5000");
            props.put("mail.debug", "false");
            return dynamicSender;
        }
        return this.mailSender;
    }

    private String resolveSmtpHost(String email) {
        if (email == null) return "smtp.gmail.com";
        String lower = email.toLowerCase().trim();
        if (lower.endsWith("@outlook.com") || lower.endsWith("@hotmail.com") || lower.endsWith("@live.com")) {
            return "smtp-mail.outlook.com";
        }
        if (lower.endsWith("@yahoo.com")) {
            return "smtp.mail.yahoo.com";
        }
        return "smtp.gmail.com";
    }

    // ----------------------------------------------------
    // MÉTODO 1: Enviar código del primer Administrador
    // ----------------------------------------------------
    public void sendFirstUserEmail(String toEmail, String code) {
        try {
            GlobalConfig cfg = null;
            String platformName = "SafeMining VR";
            String issuerName = "SafeMining Corp.";
            String contactEmail = "admin@safemining.com";
            String logoUrl = null;

            if (globalConfigService != null) {
                try {
                    cfg = globalConfigService.getGlobalConfig();
                    if (cfg != null) {
                        platformName = cfg.getNombrePlataforma();
                        issuerName = cfg.getRazonSocialEmisor();
                        contactEmail = cfg.getCorreoContacto();
                        logoUrl = cfg.getLogoUrl();
                    }
                } catch (Exception ignored) {}
            }

            JavaMailSender activeSender = getEffectiveMailSender(cfg);
            MimeMessage message = activeSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            String fromEmail = (cfg != null && cfg.getCorreoContacto() != null && !cfg.getCorreoContacto().isBlank())
                    ? cfg.getCorreoContacto().trim()
                    : senderEmail;

            helper.setFrom(fromEmail, platformName);
            helper.setTo(toEmail);
            helper.setSubject("Código de Configuración - " + platformName);

            String logoHtml = buildLogoOrIconHtml(logoUrl, platformName);
            int year = java.time.Year.now().getValue();

            String htmlContent = """
                    <!DOCTYPE html>
                    <html>
                    <body style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #F7F8F3; padding: 40px 20px; margin: 0;">
                        <div style="max-width: 520px; margin: 0 auto; background-color: #FFFFFF; border-radius: 16px; overflow: hidden; box-shadow: 0 20px 40px rgba(0,0,0,0.08);">
                            <!-- Header -->
                            <div style="background: linear-gradient(135deg, #18365F 0%, #0F233E 100%); padding: 40px 30px; text-align: center; position: relative;">
                                %LOGO_HTML%
                                <h1 style="color: #FFFFFF; margin: 0; font-size: 26px; letter-spacing: -0.5px; font-weight: 800;">
                                    %PLATFORM_NAME%
                                </h1>
                            </div>
                            <!-- Body -->
                            <div style="padding: 40px 30px; text-align: center;">
                                <h2 style="margin: 0 0 15px 0; font-size: 22px; color: #0F172A; font-weight: 700;">
                                    Configuración Inicial
                                </h2>
                                <p style="font-size: 16px; line-height: 1.6; color: #667085; margin: 0 0 35px 0;">
                                    Has solicitado el acceso maestro para inicializar el sistema. Por favor, utiliza el siguiente código de seguridad exclusivo para continuar:
                                </p>
                                <div style="margin: 0 auto 35px auto; padding: 25px 20px; background-color: #FFF7ED; border-radius: 12px; border: 2px dashed #FDBA74; max-width: 300px;">
                                    <span style="font-size: 42px; font-weight: 900; letter-spacing: 16px; color: #F97316; display: block; margin-left: 16px; text-shadow: 0px 2px 4px rgba(249,115,22,0.1);">
                                        %s
                                    </span>
                                </div>
                                <div style="display: inline-block; padding: 10px 20px; background-color: #FEE2E2; border-radius: 8px;">
                                    <p style="font-size: 14px; color: #D4183D; font-weight: 600; margin: 0; display: flex; align-items: center; justify-content: center; gap: 6px;">
                                        ⏳ Este código expirará en 5 minutos
                                    </p>
                                </div>
                            </div>
                            <!-- Footer -->
                            <div style="background-color: #F7F8F3; padding: 24px; text-align: center; border-top: 1px solid #D9E0E4;">
                                <p style="margin: 0; font-size: 13px; color: #667085; font-weight: 500;">
                                    © %YEAR% %ISSUER% - %PLATFORM_NAME%. Todos los derechos reservados.
                                </p>
                                <p style="margin: 6px 0 0 0; font-size: 12px; color: #94A3B8;">
                                    Contacto: %CONTACT%
                                </p>
                            </div>
                        </div>
                    </body>
                    </html>
                    """
                    .replace("%LOGO_HTML%", logoHtml)
                    .replace("%PLATFORM_NAME%", platformName)
                    .replace("%ISSUER%", issuerName)
                    .replace("%CONTACT%", contactEmail)
                    .replace("%YEAR%", String.valueOf(year))
                    .replace("%s", code);

            helper.setText(htmlContent, true);
            activeSender.send(message);
        } catch (MessagingException | java.io.UnsupportedEncodingException e) {
            throw new RuntimeException("Error al enviar el correo HTML", e);
        }
    }

    // ----------------------------------------------------
    // MÉTODO 2: Enviar código de Recuperación de Contraseña
    // ----------------------------------------------------
    public void sendPasswordResetEmail(String toEmail, String code) {
        String platformName = "SafeMining VR";
        String issuerName = "SafeMining Corp.";
        if (globalConfigService != null) {
            try {
                var cfg = globalConfigService.getGlobalConfig();
                platformName = cfg.getNombrePlataforma();
                issuerName = cfg.getRazonSocialEmisor();
            } catch (Exception ignored) {}
        }
        Map<String, String> vars = Map.of(
                "codigo", code,
                "minutosExpiracion", "10",
                "plataforma", platformName,
                "empresa", issuerName
        );
        sendTemplatedEmail(TipoCorreo.RECUPERACION_CONTRASENA, null, toEmail, vars);
    }

    // ----------------------------------------------------
    // MÉTODO 3: Envío genérico de notificaciones
    // ----------------------------------------------------
    public void sendNotificationEmail(String toEmail, String subject, String title, String bodyHtml) {
        if (toEmail == null || toEmail.trim().isEmpty()) {
            return;
        }
        try {
            GlobalConfig cfg = null;
            String platformName = "SafeMining VR";
            String issuerName = "SafeMining Corp.";
            String contactEmail = "admin@safemining.com";
            String logoUrl = null;

            if (globalConfigService != null) {
                try {
                    cfg = globalConfigService.getGlobalConfig();
                    if (cfg != null) {
                        platformName = cfg.getNombrePlataforma();
                        issuerName = cfg.getRazonSocialEmisor();
                        contactEmail = cfg.getCorreoContacto();
                        logoUrl = cfg.getLogoUrl();
                    }
                } catch (Exception ignored) {}
            }

            JavaMailSender activeSender = getEffectiveMailSender(cfg);
            MimeMessage message = activeSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            String fromEmail = (cfg != null && cfg.getCorreoContacto() != null && !cfg.getCorreoContacto().isBlank())
                    ? cfg.getCorreoContacto().trim()
                    : senderEmail;

            helper.setFrom(fromEmail, platformName);
            helper.setTo(toEmail.trim());
            helper.setSubject(subject);

            String logoHtml = buildLogoOrIconHtml(logoUrl, platformName);
            int year = java.time.Year.now().getValue();

            String template = """
                    <!DOCTYPE html>
                    <html>
                    <body style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #F7F8F3; padding: 40px 20px; margin: 0;">
                        <div style="max-width: 560px; margin: 0 auto; background-color: #FFFFFF; border-radius: 16px; overflow: hidden; box-shadow: 0 20px 40px rgba(0,0,0,0.08);">
                            <!-- Header -->
                            <div style="background: linear-gradient(135deg, #18365F 0%, #0F233E 100%); padding: 35px 30px; text-align: center;">
                                %LOGO_HTML%
                                <h1 style="color: #FFFFFF; margin: 0; font-size: 24px; letter-spacing: -0.5px; font-weight: 800;">
                                    %PLATFORM_NAME%
                                </h1>
                            </div>
                            <!-- Body -->
                            <div style="padding: 35px 30px;">
                                <h2 style="margin: 0 0 16px 0; font-size: 20px; color: #0F172A; font-weight: 700;">
                                    %TITLE%
                                </h2>
                                <div style="font-size: 15px; line-height: 1.6; color: #475569; margin: 0 0 25px 0;">
                                    %BODY%
                                </div>
                            </div>
                            <!-- Footer -->
                            <div style="background-color: #F7F8F3; padding: 20px; text-align: center; border-top: 1px solid #D9E0E4;">
                                <p style="margin: 0; font-size: 12px; color: #667085; font-weight: 500;">
                                    © %YEAR% %ISSUER% - %PLATFORM_NAME%. Todos los derechos reservados.
                                </p>
                                <p style="margin: 5px 0 0 0; font-size: 11px; color: #94A3B8;">
                                    Contacto: <a href="mailto:%CONTACT%" style="color: #F97316; text-decoration: none;">%CONTACT%</a>
                                </p>
                            </div>
                        </div>
                    </body>
                    </html>
                    """
                    .replace("%LOGO_HTML%", logoHtml)
                    .replace("%PLATFORM_NAME%", platformName)
                    .replace("%ISSUER%", issuerName)
                    .replace("%CONTACT%", contactEmail)
                    .replace("%YEAR%", String.valueOf(year))
                    .replace("%TITLE%", title != null ? title : "")
                    .replace("%BODY%", bodyHtml != null ? bodyHtml : "");

            helper.setText(template, true);
            activeSender.send(message);
            log.info("Correo enviado exitosamente a {} desde {} con asunto '{}'", toEmail, fromEmail, subject);
        } catch (Exception e) {
            log.error("No se pudo enviar correo a {}: {}", toEmail, e.getMessage());
            throw new RuntimeException("Fallo al enviar correo a " + toEmail + ": " + e.getMessage(), e);
        }
    }

    // ----------------------------------------------------
    // MÉTODO 4: Envío de prueba para verificar configuración SMTP
    // ----------------------------------------------------
    public void sendTestEmail(String targetEmail) {
        sendTestEmail(targetEmail, null, null, null, null, null);
    }

    public void sendTestEmail(String targetEmail, String overrideSenderEmail, String overridePassword) {
        sendTestEmail(targetEmail, overrideSenderEmail, overridePassword, null, null, null);
    }

    public void sendTestEmail(String targetEmail, String overrideSenderEmail, String overridePassword,
                              String overridePlatformName, String overrideIssuerName, String overrideLogoUrl) {
        GlobalConfig cfg = null;
        String platformName = "SafeMining VR";
        String issuerName = "SafeMining Corp.";
        String contactEmail = senderEmail;
        String logoUrl = null;

        if (globalConfigService != null) {
            try {
                cfg = globalConfigService.getGlobalConfig();
                if (cfg != null) {
                    if (cfg.getNombrePlataforma() != null) platformName = cfg.getNombrePlataforma();
                    if (cfg.getRazonSocialEmisor() != null) issuerName = cfg.getRazonSocialEmisor();
                    if (cfg.getCorreoContacto() != null) contactEmail = cfg.getCorreoContacto();
                    logoUrl = cfg.getLogoUrl();
                }
            } catch (Exception ignored) {}
        }

        if (overridePlatformName != null && !overridePlatformName.isBlank()) {
            platformName = overridePlatformName.trim();
        }
        if (overrideIssuerName != null && !overrideIssuerName.isBlank()) {
            issuerName = overrideIssuerName.trim();
        }
        if (overrideLogoUrl != null) {
            logoUrl = overrideLogoUrl.trim().isEmpty() ? null : overrideLogoUrl.trim();
        }

        String effectiveSender = (overrideSenderEmail != null && !overrideSenderEmail.isBlank())
                ? overrideSenderEmail.trim()
                : ((cfg != null && cfg.getCorreoContacto() != null && !cfg.getCorreoContacto().isBlank()) ? cfg.getCorreoContacto().trim() : senderEmail);

        String effectivePassword = (overridePassword != null && !overridePassword.isBlank() && !overridePassword.equals("••••••••"))
                ? overridePassword.trim()
                : (cfg != null ? cfg.getMailPassword() : null);

        String recipient = (targetEmail != null && !targetEmail.isBlank()) ? targetEmail.trim() : effectiveSender;
        if (recipient == null || recipient.isBlank()) {
            throw new IllegalArgumentException("No hay una dirección de correo destinatario para realizar la prueba.");
        }

        JavaMailSender activeSender;
        if (effectivePassword != null && !effectivePassword.isBlank()) {
            org.springframework.mail.javamail.JavaMailSenderImpl dynamicSender = new org.springframework.mail.javamail.JavaMailSenderImpl();
            dynamicSender.setHost(resolveSmtpHost(effectiveSender));
            dynamicSender.setPort(587);
            dynamicSender.setUsername(effectiveSender);
            dynamicSender.setPassword(effectivePassword);

            java.util.Properties props = dynamicSender.getJavaMailProperties();
            props.put("mail.transport.protocol", "smtp");
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.starttls.required", "true");
            props.put("mail.smtp.ssl.protocols", "TLSv1.2");
            props.put("mail.smtp.connectiontimeout", "5000");
            props.put("mail.smtp.timeout", "5000");
            props.put("mail.smtp.writetimeout", "5000");
            props.put("mail.debug", "false");
            activeSender = dynamicSender;
        } else {
            activeSender = getEffectiveMailSender(cfg);
        }

        try {
            MimeMessage message = activeSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(effectiveSender, platformName);
            helper.setTo(recipient);
            helper.setSubject("✅ Prueba de Conexión de Correo - " + platformName);

            String logoHtml = buildLogoOrIconHtml(logoUrl, platformName);
            int year = java.time.Year.now().getValue();

            String testBody = """
                <p style="margin: 0 0 15px 0;">¡Hola Administrador!</p>
                <p style="margin: 0 0 20px 0;">Este es un correo de prueba generado automáticamente desde el panel de Configuración de <strong>%PLATFORM%</strong>.</p>
                <div style="background-color: #ECFDF5; border-left: 4px solid #10B981; padding: 16px; margin: 20px 0; border-radius: 8px;">
                    <p style="color: #065F46; margin: 0; font-weight: 700; font-size: 15px;">✓ Conexión SMTP verificada con éxito</p>
                    <p style="color: #047857; margin: 6px 0 0 0; font-size: 13px;">La cuenta emisora <strong>%FROM%</strong> se ha autenticado correctamente y está lista para notificar a los usuarios.</p>
                </div>
                """
                .replace("%PLATFORM%", platformName)
                .replace("%FROM%", effectiveSender);

            String template = """
                    <!DOCTYPE html>
                    <html>
                    <body style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #F7F8F3; padding: 40px 20px; margin: 0;">
                        <div style="max-width: 560px; margin: 0 auto; background-color: #FFFFFF; border-radius: 16px; overflow: hidden; box-shadow: 0 20px 40px rgba(0,0,0,0.08);">
                            <div style="background: linear-gradient(135deg, #18365F 0%, #0F233E 100%); padding: 35px 30px; text-align: center;">
                                %LOGO_HTML%
                                <h1 style="color: #FFFFFF; margin: 0; font-size: 24px; letter-spacing: -0.5px; font-weight: 800;">
                                    %PLATFORM_NAME%
                                </h1>
                            </div>
                            <div style="padding: 35px 30px;">
                                <h2 style="margin: 0 0 16px 0; font-size: 20px; color: #0F172A; font-weight: 700;">
                                    Prueba de Notificaciones
                                </h2>
                                <div style="font-size: 15px; line-height: 1.6; color: #475569; margin: 0 0 25px 0;">
                                    %BODY%
                                </div>
                            </div>
                            <div style="background-color: #F7F8F3; padding: 20px; text-align: center; border-top: 1px solid #D9E0E4;">
                                <p style="margin: 0; font-size: 12px; color: #667085; font-weight: 500;">
                                    © %YEAR% %ISSUER% - %PLATFORM_NAME%. Todos los derechos reservados.
                                </p>
                            </div>
                        </div>
                    </body>
                    </html>
                    """
                    .replace("%LOGO_HTML%", logoHtml)
                    .replace("%PLATFORM_NAME%", platformName)
                    .replace("%ISSUER%", issuerName)
                    .replace("%YEAR%", String.valueOf(year))
                    .replace("%BODY%", testBody);

            helper.setText(template, true);
            activeSender.send(message);
            log.info("Correo de prueba enviado con éxito a {} desde {}", recipient, effectiveSender);
        } catch (Exception e) {
            log.error("Fallo al enviar correo de prueba a {}: {}", recipient, e.getMessage());
            throw new RuntimeException("No se pudo enviar el correo de prueba: " + e.getMessage(), e);
        }
    }
}
