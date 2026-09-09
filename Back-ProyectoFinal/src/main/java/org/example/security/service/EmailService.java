package org.example.security.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Value("${spring.mail.username}")
    private String senderEmail;

    // ----------------------------------------------------
    // MÉTODO 1: Enviar código del primer Administrador
    // ----------------------------------------------------
    public void sendFirstUserEmail(String toEmail, String code) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(senderEmail);
            helper.setTo(toEmail);
            helper.setSubject("Código de Configuración - SafeMining VR");

            String htmlContent = """
                    <!DOCTYPE html>
                    <html>
                    <body style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #F7F8F3; padding: 40px 20px; margin: 0;">
                        <div style="max-width: 520px; margin: 0 auto; background-color: #FFFFFF; border-radius: 16px; overflow: hidden; box-shadow: 0 20px 40px rgba(0,0,0,0.08);">

                            <!-- Header -->
                            <div style="background: linear-gradient(135deg, #18365F 0%, #0F233E 100%); padding: 40px 30px; text-align: center; position: relative;">
                                <div style="display: inline-flex; align-items: center; justify-content: center; background-color: #F97316; width: 64px; height: 64px; border-radius: 16px; box-shadow: 0 8px 16px rgba(249,115,22,0.3); margin-bottom: 20px;">
                                    <span style="font-size: 32px; color: white;">⛏</span>
                                </div>
                                <h1 style="color: #FFFFFF; margin: 0; font-size: 28px; letter-spacing: -0.5px; font-weight: 800;">
                                    SafeMining <span style="color: #F97316;">VR</span>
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

                                <!-- Code Box -->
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
                                    © 2025 SafeMining VR. Todos los derechos reservados.
                                </p>
                            </div>

                        </div>
                    </body>
                    </html>
                    """
                    .replace("%s", code); // cambie esto en el codigo .formatted(code);

            helper.setText(htmlContent, true);
            mailSender.send(message);

        } catch (MessagingException e) {
            throw new RuntimeException("Error al enviar el correo HTML", e);
        }
    }

    // ----------------------------------------------------
    // MÉTODO 2: Enviar código de Recuperación de Contraseña
    // ----------------------------------------------------
    public void sendPasswordResetEmail(String toEmail, String code) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(senderEmail);
            helper.setTo(toEmail);
            helper.setSubject("Recuperación de Contraseña - SafeMining VR");

            String htmlContent = """
                    <!DOCTYPE html>
                    <html>
                    <body style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #F7F8F3; padding: 40px 20px; margin: 0;">
                        <div style="max-width: 520px; margin: 0 auto; background-color: #FFFFFF; border-radius: 16px; overflow: hidden; box-shadow: 0 20px 40px rgba(0,0,0,0.08);">

                            <!-- Header -->
                            <div style="background: linear-gradient(135deg, #18365F 0%, #0F233E 100%); padding: 40px 30px; text-align: center; position: relative;">
                                <div style="display: inline-flex; align-items: center; justify-content: center; background-color: #F97316; width: 64px; height: 64px; border-radius: 16px; box-shadow: 0 8px 16px rgba(249,115,22,0.3); margin-bottom: 20px;">
                                    <span style="font-size: 32px; color: white;">⛏</span>
                                </div>
                                <h1 style="color: #FFFFFF; margin: 0; font-size: 28px; letter-spacing: -0.5px; font-weight: 800;">
                                    SafeMining <span style="color: #F97316;">VR</span>
                                </h1>
                            </div>

                            <!-- Body -->
                            <div style="padding: 40px 30px; text-align: center;">
                                <h2 style="margin: 0 0 15px 0; font-size: 22px; color: #0F172A; font-weight: 700;">
                                    Restablecer Contraseña
                                </h2>
                                <p style="font-size: 16px; line-height: 1.6; color: #667085; margin: 0 0 35px 0;">
                                    Hemos recibido una solicitud para cambiar tu contraseña en la plataforma. Utiliza este código de seguridad para confirmar tu identidad:
                                </p>

                                <!-- Code Box -->
                                <div style="margin: 0 auto 35px auto; padding: 25px 20px; background-color: #FFF7ED; border-radius: 12px; border: 2px dashed #FDBA74; max-width: 300px;">
                                    <span style="font-size: 42px; font-weight: 900; letter-spacing: 16px; color: #F97316; display: block; margin-left: 16px; text-shadow: 0px 2px 4px rgba(249,115,22,0.1);">
                                        %s
                                    </span>
                                </div>

                                <div style="display: inline-block; padding: 10px 20px; background-color: #FEE2E2; border-radius: 8px;">
                                    <p style="font-size: 14px; color: #D4183D; font-weight: 600; margin: 0; display: flex; align-items: center; justify-content: center; gap: 6px;">
                                        ⏳ Este código expirará en 10 minutos
                                    </p>
                                </div>
                            </div>

                            <!-- Footer -->
                            <div style="background-color: #F7F8F3; padding: 24px; text-align: center; border-top: 1px solid #D9E0E4;">
                                <p style="margin: 0; font-size: 13px; color: #667085; font-weight: 500;">
                                    © 2025 SafeMining VR. Todos los derechos reservados.
                                </p>
                            </div>

                        </div>
                    </body>
                    </html>
                    """
                    .replace("%s", code);

            helper.setText(htmlContent, true);
            mailSender.send(message);

        } catch (MessagingException e) {
            throw new RuntimeException("Error al enviar correo de recuperación", e);
        }
    }
    public void sendNotificationEmail(String toEmail, String subject, String title, String bodyHtml) {
        if (toEmail == null || toEmail.trim().isEmpty()) {
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(senderEmail);
            helper.setTo(toEmail.trim());
            helper.setSubject(subject);

            String template = """
                    <!DOCTYPE html>
                    <html>
                    <body style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #F7F8F3; padding: 40px 20px; margin: 0;">
                        <div style="max-width: 560px; margin: 0 auto; background-color: #FFFFFF; border-radius: 16px; overflow: hidden; box-shadow: 0 20px 40px rgba(0,0,0,0.08);">

                            <!-- Header -->
                            <div style="background: linear-gradient(135deg, #18365F 0%, #0F233E 100%); padding: 35px 30px; text-align: center;">
                                <div style="display: inline-flex; align-items: center; justify-content: center; background-color: #F97316; width: 56px; height: 56px; border-radius: 14px; box-shadow: 0 8px 16px rgba(249,115,22,0.3); margin-bottom: 15px;">
                                    <span style="font-size: 28px; color: white;">⛏</span>
                                </div>
                                <h1 style="color: #FFFFFF; margin: 0; font-size: 24px; letter-spacing: -0.5px; font-weight: 800;">
                                    SafeMining <span style="color: #F97316;">VR</span>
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
                                    © 2025 SafeMining VR. Plataforma de Capacitación y Evaluación en Minería Subterránea.
                                </p>
                            </div>

                        </div>
                    </body>
                    </html>
                    """
                    .replace("%TITLE%", title)
                    .replace("%BODY%", bodyHtml);

            helper.setText(template, true);
            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("No se pudo enviar correo a " + toEmail + ": " + e.getMessage());
        }
    }
}
