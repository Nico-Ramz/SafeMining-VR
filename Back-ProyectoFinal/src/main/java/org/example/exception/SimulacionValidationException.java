package org.example.exception;

import lombok.Getter;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Getter
public class SimulacionValidationException extends RuntimeException {
    private final List<Map<String, String>> detalles;

    public SimulacionValidationException(List<Map<String, String>> detalles) {
        super(detalles.stream()
                .map(d -> d.get("mensaje"))
                .distinct()
                .collect(Collectors.joining(", ")));
        this.detalles = detalles;
    }
}
