package org.example.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.example.dto.*;
import org.example.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ProgramaControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private ProgramaService programaService;

    @Mock
    private CapacitadoProgramaService capacitadoProgramaService;

    @Mock
    private ProgresoProgramaService progresoProgramaService;

    @Mock
    private CertificadoService certificadoService;

    @InjectMocks
    private ProgramaController programaController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(programaController).build();
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
    }

    @Test
    @DisplayName("GET /api/v1/programas retorna lista paginada con HTTP 200")
    void testListarProgramas() throws Exception {
        ProgramaCardResponseDTO card = ProgramaCardResponseDTO.builder()
                .id(1L)
                .name("Programa Minería Segura")
                .status("activo")
                .completion(75)
                .build();

        when(programaService.listarProgramas(any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(card)));

        mockMvc.perform(get("/api/v1/programas")
                        .param("statusFilter", "activo")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Programa Minería Segura"))
                .andExpect(jsonPath("$.content[0].status").value("activo"));
    }

    @Test
    @DisplayName("GET /api/v1/programas/{id} retorna detalle con HTTP 200")
    void testObtenerProgramaPorId() throws Exception {
        ProgramaResponseDTO dto = ProgramaResponseDTO.builder()
                .idPrograma(1L)
                .nombrePrograma("Seguridad LOTO")
                .estado("borrador")
                .build();

        when(programaService.obtenerProgramaPorId(eq(1L), any()))
                .thenReturn(dto);

        mockMvc.perform(get("/api/v1/programas/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombrePrograma").value("Seguridad LOTO"))
                .andExpect(jsonPath("$.estado").value("borrador"));
    }

    @Test
    @DisplayName("POST /api/v1/programas crea programa y retorna HTTP 201")
    void testCrearPrograma() throws Exception {
        ProgramaCreateRequestDTO request = ProgramaCreateRequestDTO.builder()
                .nombrePrograma("Evacuación Subterránea")
                .fechaInicioPrograma(LocalDate.now().plusDays(1))
                .activar(false)
                .build();

        ProgramaResponseDTO response = ProgramaResponseDTO.builder()
                .idPrograma(10L)
                .nombrePrograma("Evacuación Subterránea")
                .estado("borrador")
                .build();

        when(programaService.crearPrograma(any(ProgramaCreateRequestDTO.class), any()))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/programas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idPrograma").value(10))
                .andExpect(jsonPath("$.nombrePrograma").value("Evacuación Subterránea"));
    }

    @Test
    @DisplayName("POST /api/v1/programas/{id}/cerrar cierra programa y retorna HTTP 200")
    void testCerrarPrograma() throws Exception {
        ProgramaResponseDTO response = ProgramaResponseDTO.builder()
                .idPrograma(1L)
                .nombrePrograma("Programa Finalizado")
                .estado("cerrado")
                .build();

        when(programaService.cerrarPrograma(eq(1L), any()))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/programas/1/cerrar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("cerrado"));
    }

    @Test
    @DisplayName("POST /api/v1/programas/{id}/clonar duplica programa y retorna HTTP 201")
    void testClonarPrograma() throws Exception {
        ProgramaResponseDTO response = ProgramaResponseDTO.builder()
                .idPrograma(20L)
                .nombrePrograma("Programa Original (Copia)")
                .estado("borrador")
                .build();

        when(programaService.clonarPrograma(eq(1L), any()))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/programas/1/clonar"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idPrograma").value(20))
                .andExpect(jsonPath("$.nombrePrograma").value("Programa Original (Copia)"));
    }

    @Test
    @DisplayName("GET /api/v1/programas/{id}/progreso retorna lista de progreso con HTTP 200")
    void testObtenerProgresoPrograma() throws Exception {
        EmpleadoProgresoDTO emp = EmpleadoProgresoDTO.builder()
                .idEmpleado(1L)
                .nombreCompleto("Juan Pérez")
                .estado("En progreso")
                .porcentajeProgreso(60)
                .build();

        when(progresoProgramaService.obtenerProgresoPrograma(eq(1L), any()))
                .thenReturn(List.of(emp));

        mockMvc.perform(get("/api/v1/programas/1/progreso"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreCompleto").value("Juan Pérez"))
                .andExpect(jsonPath("$[0].porcentajeProgreso").value(60));
    }
}
