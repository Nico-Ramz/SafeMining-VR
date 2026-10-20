package org.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.PlantillaCertificadoDTO;
import org.example.entity.PlantillaCertificadoBase;
import org.example.entity.PlantillaCertificadoEmpresa;
import org.example.repository.PlantillaCertificadoBaseRepository;
import org.example.repository.PlantillaCertificadoEmpresaRepository;
import org.example.entity.Empresa;
import org.example.repository.EmpresaRepository;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.example.security.tenant.TenantContext;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlantillaCertificadoService {

    private final PlantillaCertificadoBaseRepository baseRepository;
    private final PlantillaCertificadoEmpresaRepository empresaRepository;
    private final UserRepository userRepository;
    private final EmpresaRepository empresaRealRepository;

    @Transactional(readOnly = true)
    public PlantillaCertificadoDTO getPlantillaBase() {
        PlantillaCertificadoBase base = baseRepository.findAll().stream().findFirst()
                .orElseGet(this::crearValoresPorDefectoBase);
        return mapBaseToDTO(base);
    }

    @Transactional
    public PlantillaCertificadoDTO updatePlantillaBase(PlantillaCertificadoDTO dto) {
        PlantillaCertificadoBase base = baseRepository.findAll().stream().findFirst()
                .orElseGet(PlantillaCertificadoBase::new);

        aplicarCambiosABase(base, dto);
        base.setFechaActualizacion(LocalDateTime.now());
        PlantillaCertificadoBase guardada = baseRepository.save(base);
        log.info("Plantilla base de certificados actualizada por administrador global.");
        return mapBaseToDTO(guardada);
    }

    private Empresa resolverEmpresa(Authentication authentication) {
        if (authentication != null) {
            Optional<AppUser> userOpt = userRepository.findByUsername(authentication.getName());
            if (userOpt.isPresent() && userOpt.get().getEmpresa() != null) {
                return userOpt.get().getEmpresa();
            }
        }
        Long readTenant = TenantContext.getReadTenant();
        if (readTenant != null) {
            return empresaRealRepository.findById(readTenant).orElse(null);
        }
        var targets = TenantContext.getTargetTenants();
        if (targets != null && !targets.isEmpty()) {
            return empresaRealRepository.findById(targets.get(0)).orElse(null);
        }
        return null;
    }

    @Transactional(readOnly = true)
    public PlantillaCertificadoDTO getPlantillaEmpresa(Authentication authentication) {
        Empresa empresa = resolverEmpresa(authentication);
        if (empresa != null) {
            Optional<PlantillaCertificadoEmpresa> opt = empresaRepository.findByEmpresaIdEmpresa(empresa.getIdEmpresa());
            if (opt.isPresent()) {
                PlantillaCertificadoDTO dto = mapEmpresaToDTO(opt.get());
                dto.setEsPersonalizada(true);
                dto.setEmpresaId(empresa.getIdEmpresa());
                dto.setNombreEmpresa(empresa.getRazonSocialEmpresa());
                return dto;
            }
        }

        // Si la empresa no ha personalizado aún su certificado, sugerir la plantilla base del sistema
        PlantillaCertificadoDTO baseDto = getPlantillaBase();
        baseDto.setId(null);
        baseDto.setEsPersonalizada(false);
        if (empresa != null) {
            baseDto.setEmpresaId(empresa.getIdEmpresa());
            baseDto.setNombreEmpresa(empresa.getRazonSocialEmpresa());
        }
        return baseDto;
    }

    @Transactional
    public PlantillaCertificadoDTO updatePlantillaEmpresa(PlantillaCertificadoDTO dto, Authentication authentication) {
        Empresa empresa = resolverEmpresa(authentication);
        if (empresa == null) {
            throw new IllegalStateException("No se pudo identificar la empresa correspondiente al usuario en sesión.");
        }

        PlantillaCertificadoEmpresa entity = empresaRepository.findByEmpresaIdEmpresa(empresa.getIdEmpresa())
                .orElseGet(() -> {
                    PlantillaCertificadoEmpresa nueva = new PlantillaCertificadoEmpresa();
                    nueva.setEmpresa(empresa);
                    return nueva;
                });

        aplicarCambiosAEmpresa(entity, dto);
        entity.setEmpresa(empresa);
        entity.setFechaActualizacion(LocalDateTime.now());

        PlantillaCertificadoEmpresa guardada = empresaRepository.save(entity);
        log.info("Plantilla de certificado personalizada guardada para la empresa id=[{}].", empresa.getIdEmpresa());

        PlantillaCertificadoDTO result = mapEmpresaToDTO(guardada);
        result.setEsPersonalizada(true);
        result.setEmpresaId(empresa.getIdEmpresa());
        result.setNombreEmpresa(empresa.getRazonSocialEmpresa());
        return result;
    }

    @Transactional
    public PlantillaCertificadoDTO restaurarPlantillaEmpresa(Authentication authentication) {
        Empresa empresa = resolverEmpresa(authentication);
        if (empresa != null) {
            Optional<PlantillaCertificadoEmpresa> opt = empresaRepository.findByEmpresaIdEmpresa(empresa.getIdEmpresa());
            opt.ifPresent(empresaRepository::delete);
            log.info("Plantilla de certificado de empresa id=[{}] restaurada al modelo base.", empresa.getIdEmpresa());
        }

        PlantillaCertificadoDTO baseDto = getPlantillaBase();
        baseDto.setId(null);
        baseDto.setEsPersonalizada(false);
        if (empresa != null) {
            baseDto.setEmpresaId(empresa.getIdEmpresa());
            baseDto.setNombreEmpresa(empresa.getRazonSocialEmpresa());
        }
        return baseDto;
    }

    @Transactional(readOnly = true)
    public PlantillaCertificadoDTO obtenerPlantillaParaEmpresa(Long empresaId) {
        if (empresaId != null) {
            Optional<Empresa> empOpt = empresaRealRepository.findById(empresaId);
            Optional<PlantillaCertificadoEmpresa> opt = empresaRepository.findByEmpresaIdEmpresa(empresaId);
            if (opt.isPresent()) {
                PlantillaCertificadoDTO dto = mapEmpresaToDTO(opt.get());
                dto.setEsPersonalizada(true);
                dto.setEmpresaId(empresaId);
                empOpt.ifPresent(e -> dto.setNombreEmpresa(e.getRazonSocialEmpresa()));
                return dto;
            } else if (empOpt.isPresent()) {
                PlantillaCertificadoDTO baseDto = getPlantillaBase();
                baseDto.setEmpresaId(empresaId);
                baseDto.setNombreEmpresa(empOpt.get().getRazonSocialEmpresa());
                return baseDto;
            }
        }
        return getPlantillaBase();
    }

    private PlantillaCertificadoBase crearValoresPorDefectoBase() {
        return PlantillaCertificadoBase.builder()
                .titulo("CERTIFICADO DE FINALIZACIÓN")
                .subtitulo("Se hace constar por medio del presente documento que:")
                .textoAcreditacion("Ha cumplido y aprobado satisfactoriamente todos los módulos y evaluaciones del programa de capacitación:")
                .piePagina("SafeMining VR | Plataforma de Entrenamiento de Seguridad Minera | www.safemining.vr")
                .firma1Nombre("Carlos Mendoza")
                .firma1Cargo("Coordinador de Seguridad y Capacitación")
                .firma2Nombre("Dirección de Operaciones")
                .firma2Cargo("Gerencia de Operaciones y Minería")
                .selloTexto("SAFEMINING VR")
                .mostrarNota(true)
                .mostrarFecha(true)
                .mostrarCodigoValidacion(true)
                .fechaActualizacion(LocalDateTime.now())
                .build();
    }

    private void aplicarCambiosABase(PlantillaCertificadoBase base, PlantillaCertificadoDTO dto) {
        if (dto.getTitulo() != null) base.setTitulo(dto.getTitulo());
        base.setSubtitulo(dto.getSubtitulo());
        base.setTextoAcreditacion(dto.getTextoAcreditacion());
        base.setPiePagina(dto.getPiePagina());
        base.setLogoUrl(dto.getLogoUrl());
        base.setFirma1Nombre(dto.getFirma1Nombre());
        base.setFirma1Cargo(dto.getFirma1Cargo());
        base.setFirma1Imagen(dto.getFirma1Imagen());
        base.setFirma2Nombre(dto.getFirma2Nombre());
        base.setFirma2Cargo(dto.getFirma2Cargo());
        base.setFirma2Imagen(dto.getFirma2Imagen());
        base.setSelloTexto(dto.getSelloTexto());
        base.setMostrarNota(dto.getMostrarNota() != null ? dto.getMostrarNota() : true);
        base.setMostrarFecha(dto.getMostrarFecha() != null ? dto.getMostrarFecha() : true);
        base.setMostrarCodigoValidacion(dto.getMostrarCodigoValidacion() != null ? dto.getMostrarCodigoValidacion() : true);
    }

    private void aplicarCambiosAEmpresa(PlantillaCertificadoEmpresa entity, PlantillaCertificadoDTO dto) {
        if (dto.getTitulo() != null) entity.setTitulo(dto.getTitulo());
        entity.setSubtitulo(dto.getSubtitulo());
        entity.setTextoAcreditacion(dto.getTextoAcreditacion());
        entity.setPiePagina(dto.getPiePagina());
        entity.setLogoUrl(dto.getLogoUrl());
        entity.setFirma1Nombre(dto.getFirma1Nombre());
        entity.setFirma1Cargo(dto.getFirma1Cargo());
        entity.setFirma1Imagen(dto.getFirma1Imagen());
        entity.setFirma2Nombre(dto.getFirma2Nombre());
        entity.setFirma2Cargo(dto.getFirma2Cargo());
        entity.setFirma2Imagen(dto.getFirma2Imagen());
        entity.setSelloTexto(dto.getSelloTexto());
        entity.setMostrarNota(dto.getMostrarNota() != null ? dto.getMostrarNota() : true);
        entity.setMostrarFecha(dto.getMostrarFecha() != null ? dto.getMostrarFecha() : true);
        entity.setMostrarCodigoValidacion(dto.getMostrarCodigoValidacion() != null ? dto.getMostrarCodigoValidacion() : true);
    }

    private PlantillaCertificadoDTO mapBaseToDTO(PlantillaCertificadoBase b) {
        return PlantillaCertificadoDTO.builder()
                .id(b.getId())
                .titulo(b.getTitulo())
                .subtitulo(b.getSubtitulo())
                .textoAcreditacion(b.getTextoAcreditacion())
                .piePagina(b.getPiePagina())
                .logoUrl(b.getLogoUrl())
                .firma1Nombre(b.getFirma1Nombre())
                .firma1Cargo(b.getFirma1Cargo())
                .firma1Imagen(b.getFirma1Imagen())
                .firma2Nombre(b.getFirma2Nombre())
                .firma2Cargo(b.getFirma2Cargo())
                .firma2Imagen(b.getFirma2Imagen())
                .selloTexto(b.getSelloTexto())
                .mostrarNota(b.getMostrarNota())
                .mostrarFecha(b.getMostrarFecha())
                .mostrarCodigoValidacion(b.getMostrarCodigoValidacion())
                .esPersonalizada(false)
                .fechaActualizacion(b.getFechaActualizacion())
                .build();
    }

    private PlantillaCertificadoDTO mapEmpresaToDTO(PlantillaCertificadoEmpresa e) {
        return PlantillaCertificadoDTO.builder()
                .id(e.getId())
                .titulo(e.getTitulo())
                .subtitulo(e.getSubtitulo())
                .textoAcreditacion(e.getTextoAcreditacion())
                .piePagina(e.getPiePagina())
                .logoUrl(e.getLogoUrl())
                .firma1Nombre(e.getFirma1Nombre())
                .firma1Cargo(e.getFirma1Cargo())
                .firma1Imagen(e.getFirma1Imagen())
                .firma2Nombre(e.getFirma2Nombre())
                .firma2Cargo(e.getFirma2Cargo())
                .firma2Imagen(e.getFirma2Imagen())
                .selloTexto(e.getSelloTexto())
                .mostrarNota(e.getMostrarNota())
                .mostrarFecha(e.getMostrarFecha())
                .mostrarCodigoValidacion(e.getMostrarCodigoValidacion())
                .esPersonalizada(true)
                .empresaId(e.getEmpresa() != null ? e.getEmpresa().getIdEmpresa() : null)
                .nombreEmpresa(e.getEmpresa() != null ? e.getEmpresa().getRazonSocialEmpresa() : null)
                .fechaActualizacion(e.getFechaActualizacion())
                .build();
    }
}
