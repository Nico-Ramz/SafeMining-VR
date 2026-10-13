package org.example.service;

import org.example.repository.*;
import org.example.security.repository.UserRepository;
import org.example.service.impl.DashboardServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class DashboardServiceDateValidationTest {

    @Mock private EmpresaRepository empresaRepository;
    @Mock private UserRepository userRepository;
    @Mock private CapacitadoRepository capacitadoRepository;
    @Mock private CoordinadorRepository coordinadorRepository;
    @Mock private ProgramaRepository programaRepository;
    @Mock private CapacitacionRepository capacitacionRepository;
    @Mock private CapacitadoProgramaRepository capacitadoProgramaRepository;
    @Mock private IntentoCapacitacionCapacitadoRepository intentoCapacitacionCapacitadoRepository;
    @Mock private IntentoExamenCapacitadoRepository intentoExamenCapacitadoRepository;
    @Mock private CoordinadorProgramaRepository coordinadorProgramaRepository;
    @Mock private Authentication authentication;

    @InjectMocks
    private DashboardServiceImpl dashboardService;

    @Test
    @DisplayName("SysAdmin Dashboard: Lanza excepción si startDate > endDate")
    void testGetSysAdminDashboard_StartDateAfterEndDate_ThrowsException() {
        LocalDate start = LocalDate.of(2026, 10, 15);
        LocalDate end = LocalDate.of(2026, 10, 10);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                dashboardService.getSysAdminDashboard(start, end)
        );
        assertTrue(ex.getMessage().contains("no puede ser posterior"));
    }

    @Test
    @DisplayName("Company Dashboard: Lanza excepción si startDate > endDate")
    void testGetCompanyDashboard_StartDateAfterEndDate_ThrowsException() {
        LocalDate start = LocalDate.of(2026, 10, 15);
        LocalDate end = LocalDate.of(2026, 10, 10);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                dashboardService.getCompanyDashboard(start, end, 1L, authentication)
        );
        assertTrue(ex.getMessage().contains("no puede ser posterior"));
    }

    @Test
    @DisplayName("Coordinator Dashboard: Lanza excepción si startDate > endDate")
    void testGetCoordinatorDashboard_StartDateAfterEndDate_ThrowsException() {
        LocalDate start = LocalDate.of(2026, 10, 15);
        LocalDate end = LocalDate.of(2026, 10, 10);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                dashboardService.getCoordinatorDashboard(start, end, authentication)
        );
        assertTrue(ex.getMessage().contains("no puede ser posterior"));
    }
}
