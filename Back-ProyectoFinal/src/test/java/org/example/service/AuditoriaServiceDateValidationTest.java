package org.example.service;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class AuditoriaServiceDateValidationTest {

    @Mock
    private EntityManager entityManager;

    @Mock
    private ExportacionService exportacionService;

    @InjectMocks
    private AuditoriaService auditoriaService;

    @Test
    @DisplayName("Auditoría: Lanza excepción si fecha 'from' es posterior a 'to'")
    void testObtenerHistorial_FromAfterTo_ThrowsException() {
        String from = "2026-10-20";
        String to = "2026-10-10";

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                auditoriaService.obtenerHistorial(from, to, null, null, null)
        );
        assertTrue(ex.getMessage().contains("no puede ser posterior"));
    }

    @Test
    @DisplayName("Auditoría: Lanza excepción si formato de fecha es inválido")
    void testObtenerHistorial_InvalidDateFormat_ThrowsException() {
        String invalidFrom = "fecha-invalida";
        String to = "2026-10-10";

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                auditoriaService.obtenerHistorial(invalidFrom, to, null, null, null)
        );
        assertTrue(ex.getMessage().contains("inválido"));
    }

    @Test
    @DisplayName("Auditoría: Exportación CSV lanza excepción si fecha 'from' es posterior a 'to'")
    void testExportarAuditoriaCsv_FromAfterTo_ThrowsException() {
        String from = "2026-10-25";
        String to = "2026-10-15";

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                auditoriaService.exportarAuditoriaCsv(from, to, null, null, null)
        );
        assertTrue(ex.getMessage().contains("no puede ser posterior"));
    }
}
