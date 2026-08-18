package org.example.security.service;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.security.dto.EndpointRequestDTO;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class EndpointAutoDiscoveryService {

    private final RequestMappingHandlerMapping requestMappingHandlerMapping;
    private final EndpointService endpointService;

    @EventListener(ApplicationReadyEvent.class)
    public void discoverEndpoints() {
        log.info("Iniciando descubrimiento automático de endpoints para guardar en BD...");

        Map<RequestMappingInfo, HandlerMethod> handlerMethods = requestMappingHandlerMapping.getHandlerMethods();
        List<EndpointRequestDTO> endpointsToCreate = new ArrayList<>();

        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : handlerMethods.entrySet()) {
            RequestMappingInfo mappingInfo = entry.getKey();
            HandlerMethod handlerMethod = entry.getValue();

            // Evitar endpoints internos de Spring Boot y Swagger
            String className = handlerMethod.getBeanType().getName();
            if (className.startsWith("org.springframework") ||
                className.startsWith("org.springdoc") ||
                className.startsWith("io.swagger")) {
                continue;
            }

            // Obtener rutas
            Set<String> patterns = new HashSet<>();
            if (mappingInfo.getPathPatternsCondition() != null) {
                mappingInfo.getPathPatternsCondition().getPatterns().forEach(pattern -> patterns.add(pattern.getPatternString()));
            } else if (mappingInfo.getPatternsCondition() != null) {
                patterns.addAll(mappingInfo.getPatternsCondition().getPatterns());
            }

            // Obtener métodos HTTP (GET, POST, etc)
            Set<String> methods = new HashSet<>();
            mappingInfo.getMethodsCondition().getMethods().forEach(requestMethod -> methods.add(requestMethod.name()));
            if (methods.isEmpty()) {
                // Si no se especifica método, a veces aplica a GET o a todos, asumimos GET por defecto para tener registro
                methods.add("GET");
            }

            for (String pattern : patterns) {
                for (String method : methods) {
                    // Extraer descripción de Swagger si existe
                    String description = "Endpoint: " + handlerMethod.getMethod().getName();
                    if (handlerMethod.hasMethodAnnotation(Operation.class)) {
                        Operation operation = handlerMethod.getMethodAnnotation(Operation.class);
                        if (operation != null && !operation.summary().isEmpty()) {
                            description = operation.summary();
                        } else if (operation != null && !operation.description().isEmpty()) {
                            description = operation.description();
                        }
                    }

                    EndpointRequestDTO dto = EndpointRequestDTO.builder()
                            .metodo(method)
                            .path(pattern)
                            .adminOnly(false) // Por defecto
                            .descripcion(description)
                            .build();
                            
                    endpointsToCreate.add(dto);
                }
            }
        }

        if (!endpointsToCreate.isEmpty()) {
            endpointService.createEndpointsBatch(endpointsToCreate);
            log.info("Se han registrado o verificado {} endpoints encontrados.", endpointsToCreate.size());
        }
    }
}
