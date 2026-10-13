package org.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.CoordinadorFirmaDTO;
import org.example.entity.Coordinador;
import org.example.entity.Empresa;
import org.example.repository.CoordinadorRepository;
import org.example.repository.EmpresaRepository;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CoordinadorFirmaService {

    private final CoordinadorRepository coordinadorRepository;
    private final UserRepository userRepository;
    private final EmpresaRepository empresaRepository;

    private AppUser getCurrentUser(Authentication authentication) {
        if (authentication == null) {
            throw new IllegalStateException("Usuario no autenticado");
        }
        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado: " + authentication.getName()));
    }

    private Long getEmpresaIdActual(Authentication authentication) {
        AppUser user = getCurrentUser(authentication);
        if (user.getEmpresa() != null) {
            return user.getEmpresa().getIdEmpresa();
        }
        return null;
    }

    @Transactional(readOnly = true)
    public List<CoordinadorFirmaDTO> listarCoordinadoresEmpresa(Authentication authentication) {
        Long empresaId = getEmpresaIdActual(authentication);
        log.info("Obteniendo coordinadores para gestión de firmas de empresa ID: {}", empresaId);

        // HibernateFilterAspect aplica automáticamente el filtro por empresa_id para ROLE_COMPANY
        List<Coordinador> coords = coordinadorRepository.findByFechaBajaCoordinadorIsNull();

        return coords.stream()
                .filter(c -> empresaId == null || (c.getEmpresa() != null && empresaId.equals(c.getEmpresa().getIdEmpresa())))
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public CoordinadorFirmaDTO actualizarFirmaCoordinador(Long idCoordinador, CoordinadorFirmaDTO dto, Authentication authentication) {
        Long empresaId = getEmpresaIdActual(authentication);
        Coordinador coordinador = coordinadorRepository.findById(idCoordinador)
                .orElseThrow(() -> new IllegalArgumentException("Coordinador no encontrado con ID: " + idCoordinador));

        if (empresaId != null && coordinador.getEmpresa() != null && !empresaId.equals(coordinador.getEmpresa().getIdEmpresa())) {
            throw new SecurityException("No tiene permisos para modificar un coordinador de otra empresa.");
        }

        if (dto.getFirmaDigital() != null) {
            coordinador.setFirmaDigital(dto.getFirmaDigital());
        }
        if (dto.getCargoFirmante() != null) {
            coordinador.setCargoFirmante(dto.getCargoFirmante().trim());
        }
        coordinador.setFechaModCoordinador(LocalDateTime.now());

        Coordinador saved = coordinadorRepository.save(coordinador);
        log.info("Firma/cargo actualizado para coordinador ID: {} por usuario: {}", idCoordinador, authentication.getName());
        return mapToDTO(saved);
    }

    @Transactional
    public void eliminarFirmaCoordinador(Long idCoordinador, Authentication authentication) {
        Long empresaId = getEmpresaIdActual(authentication);
        Coordinador coordinador = coordinadorRepository.findById(idCoordinador)
                .orElseThrow(() -> new IllegalArgumentException("Coordinador no encontrado con ID: " + idCoordinador));

        if (empresaId != null && coordinador.getEmpresa() != null && !empresaId.equals(coordinador.getEmpresa().getIdEmpresa())) {
            throw new SecurityException("No tiene permisos para modificar un coordinador de otra empresa.");
        }

        coordinador.setFirmaDigital(null);
        coordinador.setFechaModCoordinador(LocalDateTime.now());
        coordinadorRepository.save(coordinador);
        log.info("Firma digital eliminada para coordinador ID: {} por usuario: {}", idCoordinador, authentication.getName());
    }

    private CoordinadorFirmaDTO mapToDTO(Coordinador c) {
        String nom = c.getNombreCoordinador() != null ? c.getNombreCoordinador().trim() : "";
        if (nom.toLowerCase().endsWith(" coordinador")) {
            nom = nom.substring(0, nom.length() - 12).trim();
        }
        if ("Coordinador".equalsIgnoreCase(nom)) nom = "";

        String ape = (c.getApellidoCoordinador() != null && !"Coordinador".equalsIgnoreCase(c.getApellidoCoordinador().trim()))
                ? c.getApellidoCoordinador().trim() : "";

        boolean tieneFirma = c.getFirmaDigital() != null && !c.getFirmaDigital().isBlank();

        return CoordinadorFirmaDTO.builder()
                .idCoordinador(c.getIdCoordinador())
                .nombre(nom)
                .apellido(ape)
                .email(c.getEmailCoordinador())
                .username(c.getUsuario() != null ? c.getUsuario().getUsername() : null)
                .cargoFirmante(c.getCargoFirmante() != null ? c.getCargoFirmante() : "Coordinador de Seguridad y Capacitación")
                .tieneFirma(tieneFirma)
                .firmaDigital(c.getFirmaDigital())
                .build();
    }
}
