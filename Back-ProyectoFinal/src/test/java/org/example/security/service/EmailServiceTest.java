package org.example.security.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;

import jakarta.mail.internet.MimeMessage;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
public class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private org.example.service.PlantillaCorreoService plantillaCorreoService;

    @Mock
    private GlobalConfigService globalConfigService;

    @InjectMocks
    private EmailService emailService;

    @Test
    void testSendPasswordResetEmailDoesNotThrowException() {
        org.springframework.test.util.ReflectionTestUtils.setField(emailService, "senderEmail", "noreply@example.com");
        
        MimeMessage mimeMessage = mock(MimeMessage.class);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        assertDoesNotThrow(() -> {
            emailService.sendPasswordResetEmail("test@example.com", "123456");
        });
    }
}
