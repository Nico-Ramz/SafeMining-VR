package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.dto.OpcionPreguntaDTO;
import org.example.dto.PreguntaRequestDTO;
import org.example.dto.PreguntaResponseDTO;
import org.example.entity.OpcionPregunta;
import org.example.entity.Pregunta;
import org.example.repository.IntentoExamenCapacitadoRepository;
import org.example.repository.PreguntaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PreguntaService {

    private final PreguntaRepository preguntaRepository;
    private final IntentoExamenCapacitadoRepository intentoExamenCapacitadoRepository;

    @Transactional(readOnly = true)
    public List<PreguntaResponseDTO> findAllActive() {
        return preguntaRepository.findByFechaBajaPreguntaIsNullOrderByEnunciadoPreguntaAsc().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PreguntaResponseDTO findById(Long id) {
        Pregunta pregunta = preguntaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Pregunta no encontrada con ID: " + id));
        return mapToDTO(pregunta);
    }

    @Transactional
    public PreguntaResponseDTO createPregunta(PreguntaRequestDTO dto) {
        validatePreguntaRequest(dto);

        Pregunta pregunta = Pregunta.builder()
                .enunciadoPregunta(dto.getEnunciadoPregunta().trim())
                .categoria(dto.getCategoria() != null ? dto.getCategoria().trim() : null)
                .opciones(new ArrayList<>())
                .build();

        for (int i = 0; i < dto.getOpciones().size(); i++) {
            OpcionPreguntaDTO optDTO = dto.getOpciones().get(i);
            OpcionPregunta opcion = OpcionPregunta.builder()
                    .textoOpcionPregunta(optDTO.getTextoOpcionPregunta().trim())
                    .esCorrecta(Boolean.TRUE.equals(optDTO.getEsCorrecta()))
                    .ordenOpcionPregunta(optDTO.getOrdenOpcionPregunta() != null ? optDTO.getOrdenOpcionPregunta() : i + 1)
                    .pregunta(pregunta)
                    .build();
            pregunta.getOpciones().add(opcion);
        }

        Pregunta saved = preguntaRepository.save(pregunta);
        return mapToDTO(saved);
    }

    @Transactional
    public PreguntaResponseDTO updatePregunta(Long id, PreguntaRequestDTO dto) {
        Pregunta pregunta = preguntaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Pregunta no encontrada con ID: " + id));

        int usedIn = calculateUsedIn(pregunta);
        if (usedIn > 0) {
            throw new IllegalStateException("No se puede editar la pregunta porque está siendo utilizada en " + usedIn + " examen(es).");
        }

        boolean hasAttempts = hasAttempts(pregunta);
        if (hasAttempts) {
            throw new IllegalStateException("No se puede editar la pregunta porque cuenta con intentos de examen registrados.");
        }

        validatePreguntaRequest(dto);
        pregunta.setEnunciadoPregunta(dto.getEnunciadoPregunta().trim());
        pregunta.setCategoria(dto.getCategoria() != null ? dto.getCategoria().trim() : null);

        pregunta.getOpciones().clear();
        for (int i = 0; i < dto.getOpciones().size(); i++) {
            OpcionPreguntaDTO optDTO = dto.getOpciones().get(i);
            OpcionPregunta opcion = OpcionPregunta.builder()
                    .textoOpcionPregunta(optDTO.getTextoOpcionPregunta().trim())
                    .esCorrecta(Boolean.TRUE.equals(optDTO.getEsCorrecta()))
                    .ordenOpcionPregunta(optDTO.getOrdenOpcionPregunta() != null ? optDTO.getOrdenOpcionPregunta() : i + 1)
                    .pregunta(pregunta)
                    .build();
            pregunta.getOpciones().add(opcion);
        }

        Pregunta saved = preguntaRepository.save(pregunta);
        return mapToDTO(saved);
    }

    @Transactional
    public PreguntaResponseDTO deletePregunta(Long id) {
        Pregunta pregunta = preguntaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Pregunta no encontrada con ID: " + id));

        int usedIn = calculateUsedIn(pregunta);
        if (usedIn > 0) {
            throw new IllegalStateException("No se puede eliminar la pregunta porque está siendo utilizada en " + usedIn + " examen(es) activo(s).");
        }

        boolean hasAttempts = hasAttempts(pregunta);
        if (hasAttempts) {
            throw new IllegalStateException("No se puede eliminar la pregunta porque cuenta con intentos de examen registrados.");
        }

        pregunta.setFechaBajaPregunta(LocalDateTime.now());
        Pregunta saved = preguntaRepository.save(pregunta);
        return mapToDTO(saved);
    }

    public PreguntaResponseDTO mapToDTO(Pregunta pregunta) {
        if (pregunta == null) return null;

        List<OpcionPreguntaDTO> opcionesDTO = pregunta.getOpciones() != null ?
                pregunta.getOpciones().stream()
                        .filter(o -> o.getFechaBajaOpcionPregunta() == null)
                        .map(o -> OpcionPreguntaDTO.builder()
                                .idOpcionPregunta(o.getIdOpcionPregunta())
                                .textoOpcionPregunta(o.getTextoOpcionPregunta())
                                .esCorrecta(o.getEsCorrecta())
                                .ordenOpcionPregunta(o.getOrdenOpcionPregunta())
                                .build())
                        .collect(Collectors.toList()) : new ArrayList<>();

        int usedIn = calculateUsedIn(pregunta);
        boolean hasAttempts = hasAttempts(pregunta);

        return PreguntaResponseDTO.builder()
                .idPregunta(pregunta.getIdPregunta())
                .enunciadoPregunta(pregunta.getEnunciadoPregunta())
                .categoria(pregunta.getCategoria())
                .opcionesCount(opcionesDTO.size())
                .usedIn(usedIn)
                .hasAttempts(hasAttempts)
                .opciones(opcionesDTO)
                .build();
    }

    private void validatePreguntaRequest(PreguntaRequestDTO dto) {
        if (dto.getEnunciadoPregunta() == null || dto.getEnunciadoPregunta().trim().isEmpty()) {
            throw new IllegalArgumentException("El enunciado de la pregunta es obligatorio.");
        }

        if (dto.getOpciones() == null || dto.getOpciones().size() < 2 || dto.getOpciones().size() > 5) {
            throw new IllegalArgumentException("La pregunta debe tener entre 2 y 5 opciones de respuesta.");
        }

        long correctCount = 0;
        for (OpcionPreguntaDTO opt : dto.getOpciones()) {
            if (opt.getTextoOpcionPregunta() == null || opt.getTextoOpcionPregunta().trim().isEmpty()) {
                throw new IllegalArgumentException("Todas las opciones de respuesta deben tener un texto válido.");
            }
            if (Boolean.TRUE.equals(opt.getEsCorrecta())) {
                correctCount++;
            }
        }

        if (correctCount != 1) {
            throw new IllegalArgumentException("Debe marcar exactamente UNA opción como respuesta correcta.");
        }
    }

    private int calculateUsedIn(Pregunta pregunta) {
        if (pregunta.getExamenPreguntas() == null) return 0;
        return (int) pregunta.getExamenPreguntas().stream()
                .filter(ep -> ep.getFechaBajaExamenPregunta() == null &&
                              ep.getExamen() != null &&
                              ep.getExamen().getFechaBajaExamen() == null)
                .count();
    }

    private boolean hasAttempts(Pregunta pregunta) {
        if (pregunta.getIdPregunta() == null) return false;
        return intentoExamenCapacitadoRepository.existsByExamenExamenPreguntasPreguntaIdPreguntaAndFechaBajaIECIsNullAndExamenExamenPreguntasFechaBajaExamenPreguntaIsNull(pregunta.getIdPregunta());
    }
}
