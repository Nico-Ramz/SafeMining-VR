package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.dto.ExamenCreateRequestDTO;
import org.example.dto.ExamenResponseDTO;
import org.example.dto.PreguntaResponseDTO;
import org.example.entity.Examen;
import org.example.entity.ExamenPregunta;
import org.example.entity.Pregunta;
import org.example.entity.ProgramaExamen;
import org.example.repository.ExamenRepository;
import org.example.repository.PreguntaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExamenService {

    private final ExamenRepository examenRepository;
    private final PreguntaRepository preguntaRepository;
    private final PreguntaService preguntaService;

    @Transactional(readOnly = true)
    public List<ExamenResponseDTO> findAll() {
        return examenRepository.findByFechaBajaExamenIsNullOrderByNombreExamenAsc().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ExamenResponseDTO findById(Long id) {
        Examen examen = examenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Examen no encontrado con ID: " + id));
        return mapToDTO(examen);
    }

    @Transactional
    public ExamenResponseDTO createExamen(ExamenCreateRequestDTO dto) {
        validateExamenCreateRequest(dto);

        List<Pregunta> preguntas = preguntaRepository.findAllByIdPreguntaInAndFechaBajaPreguntaIsNull(dto.getPreguntasIds());
        if (preguntas.isEmpty() || preguntas.size() != dto.getPreguntasIds().size()) {
            throw new IllegalArgumentException("Una o más preguntas seleccionadas no son válidas o no existen.");
        }

        Map<Long, Pregunta> preguntaMap = preguntas.stream()
                .collect(Collectors.toMap(Pregunta::getIdPregunta, p -> p));

        Examen examen = Examen.builder()
                .nombreExamen(dto.getNombreExamen().trim())
                .descripcionExamen(dto.getDescripcionExamen().trim())
                .ordenAleatorio(Boolean.TRUE.equals(dto.getOrdenAleatorio()))
                .versionExamen(1)
                .examenPreguntas(new ArrayList<>())
                .build();

        float defaultPonderacion = 100.0f / dto.getPreguntasIds().size();

        for (int i = 0; i < dto.getPreguntasIds().size(); i++) {
            Long preguntaId = dto.getPreguntasIds().get(i);
            Pregunta pregunta = preguntaMap.get(preguntaId);

            ExamenPregunta examenPregunta = ExamenPregunta.builder()
                    .examen(examen)
                    .pregunta(pregunta)
                    .ordenExamenPregunta(i + 1)
                    .ponderacionExamenPregunta(defaultPonderacion)
                    .fechaInicioExamenPregunta(LocalDateTime.now())
                    .build();

            examen.getExamenPreguntas().add(examenPregunta);
        }

        Examen saved = examenRepository.save(examen);
        return mapToDTO(saved);
    }

    @Transactional
    public ExamenResponseDTO updateExamen(Long id, ExamenCreateRequestDTO dto) {
        validateExamenCreateRequest(dto);

        Examen examen = examenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Examen no encontrado con ID: " + id));

        if (examen.getFechaBajaExamen() != null) {
            throw new IllegalStateException("No se puede editar un examen dado de baja.");
        }

        examen.setNombreExamen(dto.getNombreExamen().trim());
        examen.setDescripcionExamen(dto.getDescripcionExamen().trim());
        examen.setOrdenAleatorio(Boolean.TRUE.equals(dto.getOrdenAleatorio()));

        List<Pregunta> preguntas = preguntaRepository.findAllByIdPreguntaInAndFechaBajaPreguntaIsNull(dto.getPreguntasIds());
        if (preguntas.isEmpty() || preguntas.size() != dto.getPreguntasIds().size()) {
            throw new IllegalArgumentException("Una o más preguntas seleccionadas no son válidas o no existen.");
        }

        Map<Long, Pregunta> preguntaMap = preguntas.stream()
                .collect(Collectors.toMap(Pregunta::getIdPregunta, p -> p));

        examen.getExamenPreguntas().clear();

        float defaultPonderacion = 100.0f / dto.getPreguntasIds().size();

        for (int i = 0; i < dto.getPreguntasIds().size(); i++) {
            Long preguntaId = dto.getPreguntasIds().get(i);
            Pregunta pregunta = preguntaMap.get(preguntaId);

            ExamenPregunta examenPregunta = ExamenPregunta.builder()
                    .examen(examen)
                    .pregunta(pregunta)
                    .ordenExamenPregunta(i + 1)
                    .ponderacionExamenPregunta(defaultPonderacion)
                    .fechaInicioExamenPregunta(LocalDateTime.now())
                    .build();

            examen.getExamenPreguntas().add(examenPregunta);
        }

        Examen saved = examenRepository.save(examen);
        return mapToDTO(saved);
    }

    @Transactional
    public ExamenResponseDTO deleteExamen(Long id) {
        Examen examen = examenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Examen no encontrado con ID: " + id));

        int usedIn = calculateUsedIn(examen);
        if (usedIn > 0) {
            throw new IllegalStateException("No se puede eliminar el examen porque está siendo utilizado en " + usedIn + " programa(s) de capacitación.");
        }

        examen.setFechaBajaExamen(LocalDateTime.now());
        Examen saved = examenRepository.save(examen);
        return mapToDTO(saved);
    }

    public ExamenResponseDTO mapToDTO(Examen examen) {
        if (examen == null) return null;

        int preguntasCount = calculatePreguntasCount(examen);
        int usedIn = calculateUsedIn(examen);
        int maxIntentos = calculateMaxIntentos(examen);
        String estado = determineEstado(examen, preguntasCount, usedIn);

        List<PreguntaResponseDTO> preguntasDetalle = new ArrayList<>();
        if (examen.getExamenPreguntas() != null) {
            Map<Long, PreguntaResponseDTO> uniquePreguntas = new java.util.LinkedHashMap<>();
            examen.getExamenPreguntas().stream()
                    .filter(ep -> ep.getFechaBajaExamenPregunta() == null && ep.getPregunta() != null && ep.getPregunta().getFechaBajaPregunta() == null)
                    .sorted(Comparator.comparingInt(ep -> ep.getOrdenExamenPregunta() != null ? ep.getOrdenExamenPregunta() : 0))
                    .forEach(ep -> {
                        if (!uniquePreguntas.containsKey(ep.getPregunta().getIdPregunta())) {
                            uniquePreguntas.put(ep.getPregunta().getIdPregunta(), preguntaService.mapToDTO(ep.getPregunta()));
                        }
                    });
            preguntasDetalle = new ArrayList<>(uniquePreguntas.values());
        }

        return ExamenResponseDTO.builder()
                .idExamen(examen.getIdExamen())
                .nombreExamen(examen.getNombreExamen())
                .descripcionExamen(examen.getDescripcionExamen())
                .preguntas(preguntasCount)
                .intentosMax(maxIntentos)
                .usedIn(usedIn)
                .estado(estado)
                .ordenAleatorio(examen.getOrdenAleatorio())
                .versionExamen(examen.getVersionExamen())
                .idEmpresa(examen.getEmpresa() != null ? examen.getEmpresa().getIdEmpresa() : null)
                .nombreEmpresa(examen.getEmpresa() != null ? examen.getEmpresa().getRazonSocialEmpresa() : null)
                .preguntasDetalle(preguntasDetalle)
                .build();
    }

    private void validateExamenCreateRequest(ExamenCreateRequestDTO dto) {
        if (dto.getNombreExamen() == null || dto.getNombreExamen().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del examen es obligatorio.");
        }
        if (dto.getDescripcionExamen() == null || dto.getDescripcionExamen().trim().isEmpty()) {
            throw new IllegalArgumentException("La descripción del examen es obligatoria.");
        }
        if (dto.getPreguntasIds() == null || dto.getPreguntasIds().isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar al menos 1 pregunta para el examen.");
        }
    }

    private int calculatePreguntasCount(Examen examen) {
        if (examen.getExamenPreguntas() == null) return 0;
        return (int) examen.getExamenPreguntas().stream()
                .filter(ep -> ep.getFechaBajaExamenPregunta() == null && ep.getPregunta() != null && ep.getPregunta().getFechaBajaPregunta() == null)
                .map(ep -> ep.getPregunta().getIdPregunta())
                .distinct()
                .count();
    }

    private int calculateUsedIn(Examen examen) {
        if (examen.getProgramaExamenes() == null) return 0;
        return (int) examen.getProgramaExamenes().stream()
                .filter(pe -> pe.getFechaBajaPE() == null)
                .count();
    }

    private int calculateMaxIntentos(Examen examen) {
        if (examen.getProgramaExamenes() == null || examen.getProgramaExamenes().isEmpty()) {
            return 3; // Intentos por defecto
        }
        return examen.getProgramaExamenes().stream()
                .filter(pe -> pe.getFechaBajaPE() == null && pe.getMaxIntentosProgramaExamen() != null)
                .mapToInt(ProgramaExamen::getMaxIntentosProgramaExamen)
                .max()
                .orElse(3);
    }

    private String determineEstado(Examen examen, int preguntasCount, int usedIn) {
        if (examen.getFechaBajaExamen() != null) {
            return "inactivo";
        }
        if (usedIn == 0) {
            return "borrador";
        }
        return "activo";
    }
}
