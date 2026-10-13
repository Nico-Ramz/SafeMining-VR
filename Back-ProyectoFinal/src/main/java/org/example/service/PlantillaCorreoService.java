package org.example.service;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.PlantillaCorreoDTO;
import org.example.entity.Empresa;
import org.example.entity.PlantillaCorreoBase;
import org.example.entity.PlantillaCorreoEmpresa;
import org.example.enums.TipoCorreo;
import org.example.repository.EmpresaRepository;
import org.example.repository.PlantillaCorreoBaseRepository;
import org.example.repository.PlantillaCorreoEmpresaRepository;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.example.security.tenant.TenantContext;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlantillaCorreoService {

    private final PlantillaCorreoBaseRepository baseRepository;
    private final PlantillaCorreoEmpresaRepository empresaRepository;
    private final UserRepository userRepository;
    private final EmpresaRepository empresaRepositoryGeneral;

    @PostConstruct
    @Transactional
    public void initDefaultTemplates() {
        try {
            for (TipoCorreo tipo : TipoCorreo.values()) {
                if (baseRepository.findByTipoCorreo(tipo).isEmpty()) {
                    PlantillaCorreoBase base = crearPlantillaBasePorDefecto(tipo);
                    baseRepository.save(base);
                    log.info("Plantilla base por defecto creada para tipo: {}", tipo);
                }
            }
        } catch (Exception e) {
            log.warn("No se pudieron inicializar plantillas base de correo en startup: {}", e.getMessage());
        }
    }

    // =========================================================================
    // ADMINISTRADOR DE SISTEMA: Plantillas Base Globales
    // =========================================================================

    @Transactional(readOnly = true)
    public List<PlantillaCorreoDTO> getPlantillasBase() {
        List<PlantillaCorreoBase> list = baseRepository.findAllByOrderByTipoCorreoAsc();
        if (list.isEmpty()) {
            initDefaultTemplates();
            list = baseRepository.findAllByOrderByTipoCorreoAsc();
        }
        return list.stream().map(this::mapBaseToDTO).toList();
    }

    @Transactional(readOnly = true)
    public PlantillaCorreoDTO getPlantillaBase(TipoCorreo tipo) {
        PlantillaCorreoBase base = baseRepository.findByTipoCorreo(tipo)
                .orElseGet(() -> baseRepository.save(crearPlantillaBasePorDefecto(tipo)));
        return mapBaseToDTO(base);
    }

    @Transactional
    public PlantillaCorreoDTO updatePlantillaBase(TipoCorreo tipo, PlantillaCorreoDTO dto) {
        PlantillaCorreoBase base = baseRepository.findByTipoCorreo(tipo)
                .orElseGet(() -> crearPlantillaBasePorDefecto(tipo));

        if (dto.getAsunto() != null && !dto.getAsunto().isBlank()) {
            base.setAsunto(dto.getAsunto().trim());
        }
        if (dto.getTituloEncabezado() != null && !dto.getTituloEncabezado().isBlank()) {
            base.setTituloEncabezado(dto.getTituloEncabezado().trim());
        }
        if (dto.getCuerpoHtml() != null && !dto.getCuerpoHtml().isBlank()) {
            base.setCuerpoHtml(dto.getCuerpoHtml().trim());
        }
        base.setFechaActualizacion(LocalDateTime.now());

        PlantillaCorreoBase guardada = baseRepository.save(base);
        log.info("Plantilla base de correo actualizada para tipo {} por administrador global.", tipo);
        return mapBaseToDTO(guardada);
    }

    // =========================================================================
    // ADMINISTRADOR DE EMPRESA: Personalización y Sugerencia Base
    // =========================================================================

    @Transactional(readOnly = true)
    public List<PlantillaCorreoDTO> getPlantillasEmpresa(Authentication authentication) {
        Empresa empresa = resolverEmpresa(authentication);
        List<PlantillaCorreoDTO> resultado = new ArrayList<>();

        Map<TipoCorreo, PlantillaCorreoEmpresa> mapEmpresa = new EnumMap<>(TipoCorreo.class);
        if (empresa != null) {
            List<PlantillaCorreoEmpresa> personalizadas = empresaRepository.findByEmpresaIdEmpresa(empresa.getIdEmpresa());
            personalizadas.forEach(p -> mapEmpresa.put(p.getTipoCorreo(), p));
        }

        for (TipoCorreo tipo : TipoCorreo.values()) {
            PlantillaCorreoBase base = baseRepository.findByTipoCorreo(tipo)
                    .orElseGet(() -> crearPlantillaBasePorDefecto(tipo));

            if (mapEmpresa.containsKey(tipo)) {
                PlantillaCorreoEmpresa pe = mapEmpresa.get(tipo);
                PlantillaCorreoDTO dto = mapEmpresaToDTO(pe, base, empresa);
                resultado.add(dto);
            } else {
                // Sugerencia base inicial (no personalizada todavía por la empresa)
                PlantillaCorreoDTO dto = mapBaseToDTO(base);
                dto.setEsPersonalizada(false);
                if (empresa != null) {
                    dto.setNombreEmpresa(empresa.getRazonSocialEmpresa());
                }
                resultado.add(dto);
            }
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public PlantillaCorreoDTO getPlantillaEmpresa(TipoCorreo tipo, Authentication authentication) {
        Empresa empresa = resolverEmpresa(authentication);
        PlantillaCorreoBase base = baseRepository.findByTipoCorreo(tipo)
                .orElseGet(() -> crearPlantillaBasePorDefecto(tipo));

        if (empresa != null) {
            Optional<PlantillaCorreoEmpresa> opt = empresaRepository.findByEmpresaIdEmpresaAndTipoCorreo(empresa.getIdEmpresa(), tipo);
            if (opt.isPresent()) {
                return mapEmpresaToDTO(opt.get(), base, empresa);
            }
        }

        PlantillaCorreoDTO dto = mapBaseToDTO(base);
        dto.setEsPersonalizada(false);
        if (empresa != null) {
            dto.setNombreEmpresa(empresa.getRazonSocialEmpresa());
        }
        return dto;
    }

    @Transactional
    public PlantillaCorreoDTO updatePlantillaEmpresa(TipoCorreo tipo, PlantillaCorreoDTO dto, Authentication authentication) {
        Empresa empresa = resolverEmpresa(authentication);
        if (empresa == null) {
            throw new IllegalStateException("No se pudo identificar la empresa para el usuario en sesión.");
        }

        PlantillaCorreoBase base = baseRepository.findByTipoCorreo(tipo)
                .orElseGet(() -> crearPlantillaBasePorDefecto(tipo));

        PlantillaCorreoEmpresa pe = empresaRepository.findByEmpresaIdEmpresaAndTipoCorreo(empresa.getIdEmpresa(), tipo)
                .orElseGet(() -> PlantillaCorreoEmpresa.builder()
                        .empresa(empresa)
                        .tipoCorreo(tipo)
                        .build());

        pe.setAsunto(dto.getAsunto() != null && !dto.getAsunto().isBlank() ? dto.getAsunto().trim() : base.getAsunto());
        pe.setTituloEncabezado(dto.getTituloEncabezado() != null && !dto.getTituloEncabezado().isBlank() ? dto.getTituloEncabezado().trim() : base.getTituloEncabezado());
        pe.setCuerpoHtml(dto.getCuerpoHtml() != null && !dto.getCuerpoHtml().isBlank() ? dto.getCuerpoHtml().trim() : base.getCuerpoHtml());
        pe.setFechaActualizacion(LocalDateTime.now());

        PlantillaCorreoEmpresa guardada = empresaRepository.save(pe);
        log.info("Plantilla de correo {} personalizada para empresa ID={}", tipo, empresa.getIdEmpresa());

        return mapEmpresaToDTO(guardada, base, empresa);
    }

    @Transactional
    public PlantillaCorreoDTO restaurarPlantillaEmpresa(TipoCorreo tipo, Authentication authentication) {
        Empresa empresa = resolverEmpresa(authentication);
        if (empresa != null) {
            empresaRepository.deleteByEmpresaIdEmpresaAndTipoCorreo(empresa.getIdEmpresa(), tipo);
            log.info("Plantilla de correo {} restaurada a modelo base sugerido para empresa ID={}", tipo, empresa.getIdEmpresa());
        }

        PlantillaCorreoBase base = baseRepository.findByTipoCorreo(tipo)
                .orElseGet(() -> crearPlantillaBasePorDefecto(tipo));

        PlantillaCorreoDTO dto = mapBaseToDTO(base);
        dto.setEsPersonalizada(false);
        if (empresa != null) {
            dto.setNombreEmpresa(empresa.getRazonSocialEmpresa());
        }
        return dto;
    }

    // =========================================================================
    // RESOLUCIÓN PARA ENVÍO REAL DE CORREOS
    // =========================================================================

    @Transactional(readOnly = true)
    public PlantillaCorreoDTO resolverPlantillaParaEnvio(TipoCorreo tipo, Empresa empresa) {
        PlantillaCorreoBase base = baseRepository.findByTipoCorreo(tipo)
                .orElseGet(() -> crearPlantillaBasePorDefecto(tipo));

        if (empresa != null) {
            Optional<PlantillaCorreoEmpresa> opt = empresaRepository.findByEmpresaIdEmpresaAndTipoCorreo(empresa.getIdEmpresa(), tipo);
            if (opt.isPresent()) {
                return mapEmpresaToDTO(opt.get(), base, empresa);
            }
        }

        return mapBaseToDTO(base);
    }

    // =========================================================================
    // MAPPERS Y RESOLUCIÓN DE EMPRESA
    // =========================================================================

    private Empresa resolverEmpresa(Authentication authentication) {
        if (authentication != null) {
            Optional<AppUser> userOpt = userRepository.findByUsername(authentication.getName());
            if (userOpt.isPresent() && userOpt.get().getEmpresa() != null) {
                return userOpt.get().getEmpresa();
            }
        }
        Long readTenant = TenantContext.getReadTenant();
        if (readTenant != null) {
            return empresaRepositoryGeneral.findById(readTenant).orElse(null);
        }
        var targets = TenantContext.getTargetTenants();
        if (targets != null && !targets.isEmpty()) {
            return empresaRepositoryGeneral.findById(targets.get(0)).orElse(null);
        }
        return empresaRepositoryGeneral.findAll().stream().findFirst().orElse(null);
    }

    private PlantillaCorreoDTO mapBaseToDTO(PlantillaCorreoBase b) {
        return PlantillaCorreoDTO.builder()
                .id(b.getId())
                .tipoCorreo(b.getTipoCorreo())
                .nombreDescriptivo(b.getNombreDescriptivo())
                .descripcion(b.getDescripcion())
                .asunto(b.getAsunto())
                .tituloEncabezado(b.getTituloEncabezado())
                .cuerpoHtml(b.getCuerpoHtml())
                .variablesDisponibles(b.getVariablesDisponibles())
                .esPersonalizada(false)
                .nombreEmpresa(null)
                .fechaActualizacion(b.getFechaActualizacion())
                .build();
    }

    private PlantillaCorreoDTO mapEmpresaToDTO(PlantillaCorreoEmpresa pe, PlantillaCorreoBase b, Empresa empresa) {
        return PlantillaCorreoDTO.builder()
                .id(pe.getId())
                .tipoCorreo(pe.getTipoCorreo())
                .nombreDescriptivo(b.getNombreDescriptivo())
                .descripcion(b.getDescripcion())
                .asunto(pe.getAsunto())
                .tituloEncabezado(pe.getTituloEncabezado())
                .cuerpoHtml(pe.getCuerpoHtml())
                .variablesDisponibles(b.getVariablesDisponibles())
                .esPersonalizada(true)
                .nombreEmpresa(empresa != null ? empresa.getRazonSocialEmpresa() : null)
                .fechaActualizacion(pe.getFechaActualizacion())
                .build();
    }

    private PlantillaCorreoBase crearPlantillaBasePorDefecto(TipoCorreo tipo) {
        LocalDateTime now = LocalDateTime.now();
        return switch (tipo) {
            case ASIGNACION_EMPLEADO -> PlantillaCorreoBase.builder()
                    .tipoCorreo(TipoCorreo.ASIGNACION_EMPLEADO)
                    .nombreDescriptivo("Asignación de Programa a Empleado")
                    .descripcion("Notificación enviada al empleado cuando es asignado o matriculado en un nuevo programa de capacitación.")
                    .asunto("Nuevo Programa Asignado: {{nombrePrograma}}")
                    .tituloEncabezado("Has sido asignado a un nuevo programa de capacitación")
                    .cuerpoHtml("<p>Hola <strong>{{nombreEmpleado}}</strong>,</p>\n" +
                            "<p>Se te ha asignado el programa de capacitación <strong>{{nombrePrograma}}</strong> en la plataforma <strong>{{empresa}}</strong>.</p>\n" +
                            "<ul>\n" +
                            "  <li><strong>Simulaciones VR:</strong> {{simulacionesCount}}</li>\n" +
                            "  <li><strong>Evaluaciones Teóricas:</strong> {{examenesCount}}</li>\n" +
                            "  <li><strong>Fecha Límite Estimada:</strong> {{fechaLimite}}</li>\n" +
                            "</ul>\n" +
                            "<p>Ingresa a la plataforma para iniciar tus actividades de formación y entrenamiento.</p>")
                    .variablesDisponibles("{{nombreEmpleado}}, {{nombrePrograma}}, {{empresa}}, {{simulacionesCount}}, {{examenesCount}}, {{fechaLimite}}")
                    .fechaActualizacion(now)
                    .build();

            case ASIGNACION_COORDINADOR -> PlantillaCorreoBase.builder()
                    .tipoCorreo(TipoCorreo.ASIGNACION_COORDINADOR)
                    .nombreDescriptivo("Asignación de Coordinador Responsable")
                    .descripcion("Notificación enviada al coordinador cuando se le asigna la supervisión y firma de un programa.")
                    .asunto("Asignación a Programa: {{nombrePrograma}}")
                    .tituloEncabezado("Asignación como Coordinador Responsable")
                    .cuerpoHtml("<p>Hola <strong>{{nombreCoordinador}}</strong>,</p>\n" +
                            "<p>Has sido asignado como coordinador responsable del programa de capacitación <strong>{{nombrePrograma}}</strong> en <strong>{{empresa}}</strong>.</p>\n" +
                            "<p><strong>Fecha de Inicio:</strong> {{fechaInicio}}<br/>\n" +
                            "<strong>Fecha Fin Estimada:</strong> {{fechaFin}}</p>\n" +
                            "<p>Puedes acceder a la plataforma para gestionar asignaciones, revisar contenidos y monitorear el progreso de los participantes.</p>")
                    .variablesDisponibles("{{nombreCoordinador}}, {{nombrePrograma}}, {{empresa}}, {{fechaInicio}}, {{fechaFin}}")
                    .fechaActualizacion(now)
                    .build();

            case PROGRAMA_APROBADO -> PlantillaCorreoBase.builder()
                    .tipoCorreo(TipoCorreo.PROGRAMA_APROBADO)
                    .nombreDescriptivo("Aprobación de Programa (Certificado Disponible)")
                    .descripcion("Felicitación enviada al empleado cuando aprueba con éxito todas las instancias del programa.")
                    .asunto("¡Felicitaciones! Has aprobado el programa: {{nombrePrograma}}")
                    .tituloEncabezado("¡Programa de Capacitación Aprobado con Éxito!")
                    .cuerpoHtml("<p>Hola <strong>{{nombreEmpleado}}</strong>,</p>\n" +
                            "<p>¡Felicitaciones! Has completado y aprobado satisfactoriamente todos los módulos del programa <strong>{{nombrePrograma}}</strong> en <strong>{{empresa}}</strong>.</p>\n" +
                            "<p>Tu calificación final es de <strong>{{notaFinal}}/100</strong>.</p>\n" +
                            "<p>Tu <strong>Certificado Oficial</strong> se encuentra disponible para su descarga en la sección <em>Mis Certificados</em>.</p>")
                    .variablesDisponibles("{{nombreEmpleado}}, {{nombrePrograma}}, {{empresa}}, {{notaFinal}}")
                    .fechaActualizacion(now)
                    .build();

            case PROGRAMA_FINALIZADO_COORDINADOR -> PlantillaCorreoBase.builder()
                    .tipoCorreo(TipoCorreo.PROGRAMA_FINALIZADO_COORDINADOR)
                    .nombreDescriptivo("Aviso de Aprobación al Coordinador")
                    .descripcion("Notificación enviada al coordinador cuando un alumno completa y aprueba el programa a su cargo.")
                    .asunto("Empleado Completó Programa: {{nombrePrograma}}")
                    .tituloEncabezado("Finalización de Programa de Capacitación")
                    .cuerpoHtml("<p>Hola <strong>{{nombreCoordinador}}</strong>,</p>\n" +
                            "<p>El empleado <strong>{{nombreEmpleado}}</strong> ha completado exitosamente el programa <strong>{{nombrePrograma}}</strong> con calificación final de <strong>{{notaFinal}}/100</strong>.</p>\n" +
                            "<p>El certificado oficial ha sido emitido con tu acreditación digital registrada.</p>")
                    .variablesDisponibles("{{nombreEmpleado}}, {{nombreCoordinador}}, {{nombrePrograma}}, {{empresa}}, {{notaFinal}}")
                    .fechaActualizacion(now)
                    .build();

            case PROGRAMA_REPROBADO -> PlantillaCorreoBase.builder()
                    .tipoCorreo(TipoCorreo.PROGRAMA_REPROBADO)
                    .nombreDescriptivo("Reprobación de Programa por Intentos Agotados")
                    .descripcion("Aviso enviado al empleado cuando consume todos los intentos permitidos sin alcanzar la aprobación.")
                    .asunto("Programa No Aprobado: {{nombrePrograma}}")
                    .tituloEncabezado("Programa Reprobado por Intentos Agotados")
                    .cuerpoHtml("<p>Hola <strong>{{nombreEmpleado}}</strong>,</p>\n" +
                            "<p>Has agotado los intentos máximos disponibles en el programa <strong>{{nombrePrograma}}</strong> en <strong>{{empresa}}</strong>.</p>\n" +
                            "<p>Puedes comunicarte con tu coordinador de faena para solicitar la habilitación de intentos adicionales.</p>")
                    .variablesDisponibles("{{nombreEmpleado}}, {{nombrePrograma}}, {{empresa}}")
                    .fechaActualizacion(now)
                    .build();

            case PROGRAMA_REPROBADO_COORDINADOR -> PlantillaCorreoBase.builder()
                    .tipoCorreo(TipoCorreo.PROGRAMA_REPROBADO_COORDINADOR)
                    .nombreDescriptivo("Aviso de Reprobación al Coordinador")
                    .descripcion("Aviso enviado al coordinador cuando un participante bajo su supervisión agota sus intentos.")
                    .asunto("Empleado Reprobó Programa: {{nombrePrograma}}")
                    .tituloEncabezado("Programa Reprobado por Intentos Agotados")
                    .cuerpoHtml("<p>Hola <strong>{{nombreCoordinador}}</strong>,</p>\n" +
                            "<p>El empleado <strong>{{nombreEmpleado}}</strong> ha agotado los intentos en el programa <strong>{{nombrePrograma}}</strong> sin alcanzar la aprobación de los módulos obligatorios.</p>\n" +
                            "<p>Puedes revisar su desempeño y habilitarle nuevos intentos desde el panel de seguimiento si corresponde.</p>")
                    .variablesDisponibles("{{nombreEmpleado}}, {{nombreCoordinador}}, {{nombrePrograma}}, {{empresa}}")
                    .fechaActualizacion(now)
                    .build();

            case INTENTOS_HABILITADOS -> PlantillaCorreoBase.builder()
                    .tipoCorreo(TipoCorreo.INTENTOS_HABILITADOS)
                    .nombreDescriptivo("Habilitación de Intentos Adicionales")
                    .descripcion("Notificación enviada al empleado cuando se le conceden nuevos intentos para reintentar el programa.")
                    .asunto("Intentos Adicionales Habilitados: {{nombrePrograma}}")
                    .tituloEncabezado("Nuevos Intentos Habilitados")
                    .cuerpoHtml("<p>Hola <strong>{{nombreEmpleado}}</strong>,</p>\n" +
                            "<p>El coordinador ha habilitado intentos adicionales en el programa <strong>{{nombrePrograma}}</strong> en <strong>{{empresa}}</strong> para que puedas volver a rendir y aprobar las actividades.</p>\n" +
                            "<p>Ingresa a la plataforma para reanudar tus módulos y evaluaciones pendientes.</p>")
                    .variablesDisponibles("{{nombreEmpleado}}, {{nombrePrograma}}, {{empresa}}")
                    .fechaActualizacion(now)
                    .build();

            case ASIGNACION_REVOCADA -> PlantillaCorreoBase.builder()
                    .tipoCorreo(TipoCorreo.ASIGNACION_REVOCADA)
                    .nombreDescriptivo("Revocación de Asignación a Programa")
                    .descripcion("Notificación enviada al empleado cuando se cancela o remueve su asignación a un programa.")
                    .asunto("Asignación Revocada: {{nombrePrograma}}")
                    .tituloEncabezado("Asignación de Capacitación Revocada")
                    .cuerpoHtml("<p>Hola <strong>{{nombreEmpleado}}</strong>,</p>\n" +
                            "<p>Tu asignación al programa de capacitación <strong>{{nombrePrograma}}</strong> en <strong>{{empresa}}</strong> ha sido revocada por la administración.</p>\n" +
                            "<p>Para cualquier duda o aclaración, consulta con tu coordinador de área.</p>")
                    .variablesDisponibles("{{nombreEmpleado}}, {{nombrePrograma}}, {{empresa}}")
                    .fechaActualizacion(now)
                    .build();

            case RECUPERACION_CONTRASENA -> PlantillaCorreoBase.builder()
                    .tipoCorreo(TipoCorreo.RECUPERACION_CONTRASENA)
                    .nombreDescriptivo("Recuperación de Contraseña")
                    .descripcion("Código de seguridad enviado a usuarios que solicitan restablecer su clave de acceso.")
                    .asunto("Recuperación de Contraseña - {{plataforma}}")
                    .tituloEncabezado("Restablecer Contraseña")
                    .cuerpoHtml("<p>Hemos recibido una solicitud para cambiar tu contraseña en la plataforma. Utiliza este código de seguridad para confirmar tu identidad:</p>\n" +
                            "<div style=\"margin: 0 auto 30px auto; padding: 20px; background-color: #FFF7ED; border-radius: 12px; border: 2px dashed #FDBA74; text-align: center; max-width: 280px;\">\n" +
                            "  <span style=\"font-size: 36px; font-weight: 900; letter-spacing: 12px; color: #F97316; display: block; margin-left: 12px;\">{{codigo}}</span>\n" +
                            "</div>\n" +
                            "<p style=\"font-size: 13px; color: #D4183D; font-weight: 600; text-align: center;\">⏳ Este código expirará en {{minutosExpiracion}} minutos.</p>")
                    .variablesDisponibles("{{codigo}}, {{minutosExpiracion}}, {{empresa}}, {{plataforma}}")
                    .fechaActualizacion(now)
                    .build();
        };
    }
}
