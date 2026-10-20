package org.example.service;

import org.example.dto.SimulacionCreacionDTO;
import org.example.dto.SimulacionDetalleDTO;
import org.example.entity.Capacitacion;
import org.example.entity.Empresa;
import org.example.repository.CapacitacionRepository;
import org.example.repository.EmpresaRepository;
import org.example.repository.EntornoVRRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SimulacionSyncServiceTest {

    @Mock
    private CapacitacionRepository capacitacionRepository;

    @Mock
    private EntornoVRRepository entornoVRRepository;

    @Mock
    private EmpresaRepository empresaRepository;

    @Mock
    private SimulacionService simulacionService;

    @InjectMocks
    private SimulacionSyncService simulacionSyncService;

    @BeforeEach
    void setUp() {
        Empresa empresaMock = Empresa.builder().idEmpresa(1L).razonSocialEmpresa("Minera Andina").build();
        lenient().when(empresaRepository.findByFechaBajaEmpresaIsNull()).thenReturn(List.of(empresaMock));
    }

    @Test
    @DisplayName("Sincronización remota desde GitHub - Descarga y procesa catálogo real")
    void sincronizarCatalogoDesdeGitHub_ejecutaCorrectamente() {
        // Simular que loto_simulation ya existe y sim_prueba es nueva
        Capacitacion simExistente = Capacitacion.builder()
                .idCapacitacion(3L)
                .codCapacitacion("loto_simulation")
                .nombreCapacitacion("Inspeccion Pre-Uso de EPP y Bloqueo y Etiquetado (LOTO)")
                .versionTexto("1.0")
                .build();

        when(capacitacionRepository.findByCodCapacitacionIgnoreCaseAndFechaBajaCapacitacionIsNull("loto_simulation"))
                .thenReturn(Optional.of(simExistente));
        when(capacitacionRepository.findByCodCapacitacionIgnoreCaseAndFechaBajaCapacitacionIsNull("sim_prueba"))
                .thenReturn(Optional.empty());

        when(simulacionService.actualizarSimulacion(eq(3L), any(SimulacionCreacionDTO.class), eq("GITHUB_SYNC")))
                .thenReturn(SimulacionDetalleDTO.builder().id(3L).version("1.0").build());

        when(simulacionService.crearSimulacion(any(SimulacionCreacionDTO.class), eq("GITHUB_SYNC")))
                .thenReturn(SimulacionDetalleDTO.builder().id(99L).version("1.0").build());

        Map<String, Object> res = simulacionSyncService.sincronizarCatalogoDesdeGitHub();

        assertNotNull(res);
        assertTrue((int) res.get("total") >= 2);
        assertTrue((int) res.get("nuevas") >= 1);
        verify(simulacionService, atLeastOnce()).crearSimulacion(any(SimulacionCreacionDTO.class), eq("GITHUB_SYNC"));
        verify(simulacionService, atLeastOnce()).actualizarSimulacion(eq(3L), any(SimulacionCreacionDTO.class), eq("GITHUB_SYNC"));
    }
}
