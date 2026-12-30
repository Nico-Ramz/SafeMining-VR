package org.example.service;

import jakarta.persistence.EntityManager;
import org.example.security.entity.AppUser;
import org.example.entity.Empresa;
import org.example.security.audit.CustomRevisionEntity;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class AuditoriaService {

    private final EntityManager entityManager;
    private final ExportacionService exportacionService;

    @Autowired
    public AuditoriaService(EntityManager entityManager, ExportacionService exportacionService) {
        this.entityManager = entityManager;
        this.exportacionService = exportacionService;
    }

    public AuditoriaService(EntityManager entityManager) {
        this(entityManager, null);
    }

    public static class AuditRecordResponse {
        public String id;
        public String date;
        public String eventType;
        public String entityType;
        public String entityName;
        public String company;
        public String responsible;
        public String detail;
        public String attribute;
        public String previousValue;
        public String newValue;
        
        public AuditRecordResponse(String id, String date, String eventType, String entityType, String entityName, String company, String responsible, String detail, String attribute, String previousValue, String newValue) {
            this.id = id;
            this.date = date;
            this.eventType = eventType;
            this.entityType = entityType;
            this.entityName = entityName;
            this.company = company;
            this.responsible = responsible;
            this.detail = detail;
            this.attribute = attribute;
            this.previousValue = previousValue;
            this.newValue = newValue;
        }
    }

    @Transactional(readOnly = true)
    public Page<AuditRecordResponse> obtenerHistorial(String from, String to, String eventTypeFilter, String entityTypeFilter, String responsibleFilter, int page, int size) {
        List<AuditRecordResponse> deduplicated = obtenerHistorialList(from, to, eventTypeFilter, entityTypeFilter, responsibleFilter, false);
        int pageSize = Math.max(1, size);
        int pageIndex = Math.max(0, page);
        Pageable pageable = PageRequest.of(pageIndex, pageSize);
        int start = Math.min((int) pageable.getOffset(), deduplicated.size());
        int end = Math.min((start + pageable.getPageSize()), deduplicated.size());
        List<AuditRecordResponse> pageList = deduplicated.subList(start, end);
        return new PageImpl<>(pageList, pageable, deduplicated.size());
    }

    @Transactional(readOnly = true)
    public List<AuditRecordResponse> obtenerHistorialCompleto(String from, String to, String eventTypeFilter, String entityTypeFilter, String responsibleFilter) {
        return obtenerHistorialList(from, to, eventTypeFilter, entityTypeFilter, responsibleFilter, true);
    }

    @Transactional(readOnly = true)
    public byte[] exportarAuditoriaCsv(String from, String to, String eventTypeFilter, String entityTypeFilter, String responsibleFilter) {
        List<AuditRecordResponse> records = obtenerHistorialCompleto(from, to, eventTypeFilter, entityTypeFilter, responsibleFilter);
        if (exportacionService == null) {
            throw new IllegalStateException("ExportacionService no está inicializado");
        }
        return exportacionService.exportarAuditoriaCsv(records);
    }

    private List<AuditRecordResponse> obtenerHistorialList(String from, String to, String eventTypeFilter, String entityTypeFilter, String responsibleFilter, boolean forceNoLimit) {
        java.time.LocalDate fromDate = null;
        java.time.LocalDate toDate = null;
        if (from != null && !from.trim().isEmpty()) {
            try {
                fromDate = java.time.LocalDate.parse(from.trim());
            } catch (Exception e) {
                throw new IllegalArgumentException("Formato de fecha 'desde' inválido. Se espera YYYY-MM-DD");
            }
        }
        if (to != null && !to.trim().isEmpty()) {
            try {
                toDate = java.time.LocalDate.parse(to.trim());
            } catch (Exception e) {
                throw new IllegalArgumentException("Formato de fecha 'hasta' inválido. Se espera YYYY-MM-DD");
            }
        }
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'");
        }

        AuditReader reader = AuditReaderFactory.get(entityManager);
        List<AuditRecordResponse> records = new ArrayList<>();

        Long fromTimestamp = (fromDate != null)
                ? fromDate.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                : null;
        Long toTimestamp = (toDate != null)
                ? toDate.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
                : null;
        
        boolean isAllEntities = entityTypeFilter == null || entityTypeFilter.isEmpty() || entityTypeFilter.equals("Todos") || entityTypeFilter.equals("all");
        boolean checkEventType = eventTypeFilter != null && !eventTypeFilter.isEmpty() && !eventTypeFilter.equals("Todos") && !eventTypeFilter.equals("all");
        boolean checkResponsible = responsibleFilter != null && !responsibleFilter.isEmpty();

        boolean dbLimitTo10 = !forceNoLimit && (fromTimestamp == null && toTimestamp == null && !checkEventType && !checkResponsible);

        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Usuario")) aggregateEntityAudits(reader, AppUser.class, "Usuario", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Rol")) aggregateEntityAudits(reader, org.example.security.entity.Role.class, "Rol", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Permiso")) aggregateEntityAudits(reader, org.example.security.entity.Permiso.class, "Permiso", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Empresa")) aggregateEntityAudits(reader, Empresa.class, "Empresa", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Examen")) aggregateEntityAudits(reader, org.example.entity.Examen.class, "Examen", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Pregunta")) aggregateEntityAudits(reader, org.example.entity.Pregunta.class, "Pregunta", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Programa")) aggregateEntityAudits(reader, org.example.entity.Programa.class, "Programa", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Programa Examen")) aggregateEntityAudits(reader, org.example.entity.ProgramaExamen.class, "Programa Examen", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Programa Capacitación") || entityTypeFilter.equalsIgnoreCase("Programa Capacitacion")) aggregateEntityAudits(reader, org.example.entity.ProgramaCapacitacion.class, "Programa Capacitación", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Coordinador")) aggregateEntityAudits(reader, org.example.entity.Coordinador.class, "Coordinador", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Asignación Coordinador")) aggregateEntityAudits(reader, org.example.entity.CoordinadorPrograma.class, "Asignación Coordinador", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Capacitado")) aggregateEntityAudits(reader, org.example.entity.Capacitado.class, "Capacitado", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Asignación Empleado Programa")) aggregateEntityAudits(reader, org.example.entity.CapacitadoPrograma.class, "Asignación Empleado Programa", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Intento Examen")) aggregateEntityAudits(reader, org.example.entity.IntentoExamenCapacitado.class, "Intento Examen", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Configuración Global")) aggregateEntityAudits(reader, org.example.security.entity.GlobalConfig.class, "Configuración Global", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Plantilla Certificado Base")) aggregateEntityAudits(reader, org.example.entity.PlantillaCertificadoBase.class, "Plantilla Certificado Base", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Plantilla Certificado Empresa")) aggregateEntityAudits(reader, org.example.entity.PlantillaCertificadoEmpresa.class, "Plantilla Certificado Empresa", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Certificado")) aggregateEntityAudits(reader, org.example.entity.Certificado.class, "Certificado", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Capacitación") || entityTypeFilter.equalsIgnoreCase("Capacitacion")) aggregateEntityAudits(reader, org.example.entity.Capacitacion.class, "Capacitación", records, fromTimestamp, toTimestamp, dbLimitTo10);
        if (isAllEntities || entityTypeFilter.equalsIgnoreCase("Entorno VR") || entityTypeFilter.equalsIgnoreCase("EntornoVR")) aggregateEntityAudits(reader, org.example.entity.EntornoVR.class, "Entorno VR", records, fromTimestamp, toTimestamp, dbLimitTo10);

        // Filter in memory
        List<AuditRecordResponse> filtered = new ArrayList<>();

        for (AuditRecordResponse r : records) {
            if (checkEventType && !r.eventType.equalsIgnoreCase(eventTypeFilter)) continue;
            if (checkResponsible && (r.responsible == null || !r.responsible.toLowerCase().contains(responsibleFilter.toLowerCase()))) continue;
            filtered.add(r);
        }

        filtered.sort(Comparator.comparing((AuditRecordResponse a) -> a.date).reversed());

        // Eliminar duplicidad de MODIFICACION si existe una BAJA_LOGICA para la misma entidad en la misma transacción o muy cerca
        List<AuditRecordResponse> deduplicated = new ArrayList<>();
        java.util.Set<String> seenBajas = new java.util.HashSet<>();
        
        for (AuditRecordResponse r : filtered) {
            if (r.eventType.equals("BAJA_LOGICA")) {
                seenBajas.add(r.entityType + "-" + r.entityName + "-" + r.date.substring(0, 16));
            }
        }
        
        for (AuditRecordResponse r : filtered) {
            if (r.eventType.equals("MODIFICACION")) {
                if (!seenBajas.contains(r.entityType + "-" + r.entityName + "-" + r.date.substring(0, 16))) {
                    deduplicated.add(r);
                }
            } else {
                deduplicated.add(r);
            }
        }
        
        return deduplicated;
    }

    @Transactional(readOnly = true)
    public List<AuditRecordResponse> obtenerHistorial(String from, String to, String eventTypeFilter, String entityTypeFilter, String responsibleFilter) {
        Page<AuditRecordResponse> page = obtenerHistorial(from, to, eventTypeFilter, entityTypeFilter, responsibleFilter, 0, 100);
        return page.getContent();
    }
    
    public static Object unproxy(Object obj) {
        if (obj == null) return null;
        if (obj instanceof org.hibernate.proxy.HibernateProxy) {
            return ((org.hibernate.proxy.HibernateProxy) obj).getHibernateLazyInitializer().getImplementation();
        }
        return obj;
    }

    private Object extractEntityId(Object entity) {
        if (entity == null) return null;
        if (entity instanceof org.hibernate.proxy.HibernateProxy) {
            Object id = ((org.hibernate.proxy.HibernateProxy) entity).getHibernateLazyInitializer().getIdentifier();
            if (id != null) return id;
        }
        Object real = unproxy(entity);
        if (real == null) return null;
        Class<?> current = real.getClass();

        String[] getterNames = {
            "getId", "getId" + current.getSimpleName(),
            "getIdPrograma", "getIdCapacitacion", "getIdEmpresa", "getIdExamen",
            "getIdPregunta", "getIdCoordinador", "getIdCapacitado", "getIdCertificado",
            "getIdEntornoVR", "getIdProgramaCapacitacion", "getIdProgramaExamen",
            "getIdCoordinadorPrograma", "getIdCapacitadoPrograma", "getIdIntentoExamen"
        };
        for (String getter : getterNames) {
            try {
                java.lang.reflect.Method m = current.getMethod(getter);
                Object val = m.invoke(real);
                if (val != null) return val;
            } catch (Exception ignored) {}
        }

        while (current != null && current != Object.class) {
            for (java.lang.reflect.Field field : current.getDeclaredFields()) {
                if (field.isAnnotationPresent(jakarta.persistence.Id.class) || field.isAnnotationPresent(jakarta.persistence.EmbeddedId.class)) {
                    field.setAccessible(true);
                    try {
                        Object val = field.get(real);
                        if (val != null) return val;
                    } catch (Exception ignored) {}
                }
            }
            current = current.getSuperclass();
        }
        return null;
    }

    private String getEntityDisplayName(Object entity) {
        if (entity == null) return null;
        Object real = unproxy(entity);
        if (real == null) return null;

        Class<?> current = real.getClass();
        String[] possibleGetters = {
            "getNombre", "getNombrePrograma", "getNombreCapacitacion",
            "getRazonSocialEmpresa", "getUsername", "getName",
            "getTitulo", "getDescripcion", "getCodCapacitacion", "getCodigo"
        };
        for (String g : possibleGetters) {
            try {
                java.lang.reflect.Method m = current.getMethod(g);
                Object val = m.invoke(real);
                if (val != null && !val.toString().trim().isEmpty()) {
                    return val.toString().trim();
                }
            } catch (Exception ignored) {}
        }

        String[] possibleNames = {"nombre", "username", "razonsocial", "name", "titulo", "descripcion", "codigo"};
        while (current != null && current != Object.class) {
            for (java.lang.reflect.Field field : current.getDeclaredFields()) {
                String fieldName = field.getName().toLowerCase();
                for (String possible : possibleNames) {
                    if (fieldName.contains(possible)) {
                        field.setAccessible(true);
                        try {
                            Object val = field.get(real);
                            if (val != null && !val.toString().trim().isEmpty()) {
                                return val.toString().trim();
                            }
                        } catch (Exception ignored) {}
                    }
                }
            }
            current = current.getSuperclass();
        }

        Object id = extractEntityId(real);
        return id != null ? "ID " + id : "Entidad Desconocida";
    }

    private String formatEntityValue(Object entity) {
        if (entity == null) return "null";
        Object real = unproxy(entity);
        if (real == null) return "null";

        Object id = extractEntityId(entity);
        String displayName = getEntityDisplayName(real);
        if (displayName != null && !displayName.startsWith("ID ") && !displayName.equals("Entidad Desconocida")) {
            return id != null ? displayName + " (ID: " + id + ")" : displayName;
        }

        String typeName = getEntityTypeName(real.getClass());
        return id != null ? typeName + " #" + id : typeName;
    }

    private String getHumanReadableFieldName(String fieldName) {
        if (fieldName == null) return "";
        switch (fieldName) {
            case "programa": return "Programa";
            case "capacitacion": return "Capacitación";
            case "examen": return "Examen";
            case "pregunta": return "Pregunta";
            case "empresa": return "Empresa";
            case "coordinador": return "Coordinador";
            case "capacitado": return "Capacitado";
            case "maxIntentosPC": return "Máx. Intentos";
            case "ordenPC": return "Orden";
            case "obligatoriaPC": return "Obligatoria";
            case "ponderacionCapacitacion": return "Ponderación";
            case "umbralCapacitacion": return "Umbral de Aprobación";
            case "fechaAltaPC": return "Fecha de Alta";
            case "fechaBajaPC": return "Fecha de Baja";
            case "nombrePrograma": return "Nombre de Programa";
            case "descripcionPrograma": return "Descripción de Programa";
            case "nombreCapacitacion": return "Nombre de Capacitación";
            case "descripcionCapacitacion": return "Descripción de Capacitación";
            case "tiempoLimiteCapacitacion": return "Tiempo Límite";
            case "umbralAprobacionCapacitacion": return "Umbral de Aprobación";
            case "razonSocialEmpresa": return "Razón Social";
            case "rutEmpresa": return "RUT Empresa";
            case "email": return "Correo Electrónico";
            case "username": return "Usuario";
            case "enabled": return "Habilitado";
            case "accountNonLocked": return "Cuenta No Bloqueada";
            default:
                String formatted = fieldName.replaceAll("([a-z])([A-Z])", "$1 $2");
                return Character.toUpperCase(formatted.charAt(0)) + formatted.substring(1);
        }
    }

    public static String formatRoleName(String rawRole) {
        if (rawRole == null) return "Desconocido";
        String norm = rawRole.toUpperCase().trim();
        switch (norm) {
            case "ROLE_ADMIN":
            case "ADMIN":
                return "Administrador";
            case "ROLE_COORDINATOR":
            case "COORDINATOR":
            case "COORDINADOR":
                return "Coordinador";
            case "ROLE_COMPANY":
            case "COMPANY":
            case "EMPRESA":
                return "Empresa";
            case "ROLE_USER":
            case "USER":
            case "CAPACITADO":
                return "Capacitado";
            default:
                if (norm.startsWith("ROLE_")) {
                    norm = norm.substring(5);
                }
                return Character.toUpperCase(norm.charAt(0)) + norm.substring(1).toLowerCase();
        }
    }

    private List<String> getRolesForUserRevision(AuditReader reader, AppUser user, Number revId) {
        java.util.Set<String> roleNames = new java.util.LinkedHashSet<>();
        Long userId = user != null ? user.getId() : null;

        // 1. Consultar prioritariamente el historial real en Envers para la revisión específica
        if (userId != null && revId != null) {
            try {
                AppUser userRef = new AppUser();
                userRef.setId(userId);
                List<?> list = reader.createQuery()
                    .forEntitiesAtRevision(org.example.security.entity.UsuarioRol.class, revId)
                    .add(org.hibernate.envers.query.AuditEntity.property("usuario").eq(userRef))
                    .getResultList();
                for (Object item : list) {
                    org.example.security.entity.UsuarioRol ur = (org.example.security.entity.UsuarioRol) unproxy(item);
                    if (ur.getFechaBaja() == null && ur.getRole() != null) {
                        org.example.security.entity.Role r = (org.example.security.entity.Role) unproxy(ur.getRole());
                        if (r != null && r.getName() != null) {
                            roleNames.add(formatRoleName(r.getName()));
                        }
                    }
                }
            } catch (Exception ignored) {}
        }

        // 2. Si no se halló en Envers (ej. registros previos a auditoría), consultar roles del objeto
        if (roleNames.isEmpty() && user != null && user.getUsuarioRoles() != null && !user.getUsuarioRoles().isEmpty()) {
            try {
                for (org.example.security.entity.UsuarioRol ur : user.getUsuarioRoles()) {
                    if (ur.getFechaBaja() == null && ur.getRole() != null) {
                        org.example.security.entity.Role r = (org.example.security.entity.Role) unproxy(ur.getRole());
                        if (r != null && r.getName() != null) {
                            roleNames.add(formatRoleName(r.getName()));
                        }
                    }
                }
            } catch (Exception ignored) {}
        }

        List<String> sorted = new ArrayList<>(roleNames);
        java.util.Collections.sort(sorted);
        return sorted;
    }

    private void checkUserRoleDifferences(AuditReader reader, AppUser prevUser, Number prevRevId, AppUser currUser, Number currRevId, List<String> attrs, List<String> olds, List<String> news, List<String> addedList, List<String> removedList) {
        List<String> prevRoles = getRolesForUserRevision(reader, prevUser, prevRevId);
        List<String> currRoles = getRolesForUserRevision(reader, currUser, currRevId);

        List<String> addedRoles = new ArrayList<>(currRoles);
        addedRoles.removeAll(prevRoles);

        List<String> removedRoles = new ArrayList<>(prevRoles);
        removedRoles.removeAll(currRoles);

        if (addedList != null) addedList.addAll(addedRoles);
        if (removedList != null) removedList.addAll(removedRoles);

        if (!addedRoles.isEmpty()) {
            attrs.add("Rol Asignado");
            olds.add("-");
            news.add(String.join(", ", addedRoles));
        }

        if (!removedRoles.isEmpty()) {
            attrs.add("Rol Desasignado");
            olds.add(String.join(", ", removedRoles));
            news.add("-");
        }
    }

    private boolean isSoftDeleted(Object entity, Class<?> entityClass) {
        try {
            for (java.lang.reflect.Field field : entityClass.getDeclaredFields()) {
                String name = field.getName().toLowerCase();
                if (name.contains("fechabaja") || name.contains("fechahorabaja")) {
                    field.setAccessible(true);
                    return field.get(entity) != null;
                }
            }
            Class<?> superClass = entityClass.getSuperclass();
            if (superClass != null) {
                for (java.lang.reflect.Field field : superClass.getDeclaredFields()) {
                    String name = field.getName().toLowerCase();
                    if (name.contains("fechabaja") || name.contains("fechahorabaja")) {
                        field.setAccessible(true);
                        return field.get(entity) != null;
                    }
                }
            }
        } catch (Exception e) {}
        return false;
    }

    private void findDifferences(Object oldObj, Object newObj, Class<?> clazz, java.util.List<String> attributes, java.util.List<String> oldValues, java.util.List<String> newValues) {
        if (oldObj == null || newObj == null || clazz == null || clazz == Object.class) return;

        Object realOld = unproxy(oldObj);
        Object realNew = unproxy(newObj);

        for (java.lang.reflect.Field field : clazz.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            try {
                Object oldVal = field.get(realOld);
                Object newVal = field.get(realNew);

                if (oldVal instanceof java.util.Collection || newVal instanceof java.util.Collection) continue;
                String fNameLower = field.getName().toLowerCase();
                if (fNameLower.contains("fechamodificacion") || fNameLower.contains("fechahoramodificacion")) continue;

                Object unproxiedOld = unproxy(oldVal);
                Object unproxiedNew = unproxy(newVal);

                Object oldId = extractEntityId(unproxiedOld);
                Object newId = extractEntityId(unproxiedNew);

                // Si alguno de los valores tiene ID de entidad, es una relación JPA
                if (oldId != null || newId != null) {
                    if (java.util.Objects.equals(oldId, newId)) {
                        // El ID de la relación es el mismo: NO hubo cambio en la clave foránea
                        continue;
                    }
                    String fieldLabel = getHumanReadableFieldName(field.getName());
                    attributes.add(fieldLabel);
                    oldValues.add(unproxiedOld != null ? formatEntityValue(unproxiedOld) : "null");
                    newValues.add(unproxiedNew != null ? formatEntityValue(unproxiedNew) : "null");
                    continue;
                }

                // Campos escalares estándar
                if (!java.util.Objects.equals(oldVal, newVal)) {
                    String fieldName = field.getName();
                    String oldStr = oldVal != null ? oldVal.toString() : "null";
                    String newStr = newVal != null ? newVal.toString() : "null";

                    if (fieldName.toLowerCase().contains("password")) {
                        oldStr = "********";
                        newStr = "********";
                    }

                    attributes.add(getHumanReadableFieldName(fieldName));
                    oldValues.add(oldStr);
                    newValues.add(newStr);
                }
            } catch (Exception e) {}
        }
        findDifferences(realOld, realNew, clazz.getSuperclass(), attributes, oldValues, newValues);
    }

    private void aggregateEntityAudits(AuditReader reader, Class<?> entityClass, String entityType, List<AuditRecordResponse> records, Long fromTimestamp, Long toTimestamp, boolean limitTo10) {
        org.hibernate.envers.query.AuditQuery query = reader.createQuery().forRevisionsOfEntity(entityClass, false, true);

        if (limitTo10) {
            query.addOrder(org.hibernate.envers.query.AuditEntity.revisionProperty("timestamp").desc());
            query.setMaxResults(10);
        } else {
            query.addOrder(org.hibernate.envers.query.AuditEntity.revisionProperty("timestamp").asc());
            if (fromTimestamp != null) {
                query.add(org.hibernate.envers.query.AuditEntity.revisionProperty("timestamp").ge(fromTimestamp));
            }
            if (toTimestamp != null) {
                query.add(org.hibernate.envers.query.AuditEntity.revisionProperty("timestamp").le(toTimestamp));
            }
        }
        
        // Envers requiere construir la consulta usando su propia API para relaciones
        Long tenantId = org.example.security.tenant.TenantContext.getReadTenant();
        if (tenantId != null) {
            if (entityClass == Empresa.class) {
                query.add(org.hibernate.envers.query.AuditEntity.property("idEmpresa").eq(tenantId));
            } else {
                boolean hasEmpresa = false;
                try {
                    entityClass.getDeclaredField("empresa");
                    hasEmpresa = true;
                } catch (NoSuchFieldException e) {
                    try {
                        entityClass.getMethod("getEmpresa");
                        hasEmpresa = true;
                    } catch (NoSuchMethodException ignored) {}
                }
                
                if (hasEmpresa) {
                    // En Hibernate 6 / Envers, usar .relatedId() puede dar error de Map. 
                    // Lo más seguro es pasar una referencia de la entidad al .property().eq()
                    Empresa empresaRef = new Empresa();
                    empresaRef.setIdEmpresa(tenantId);
                    query.add(org.hibernate.envers.query.AuditEntity.property("empresa").eq(empresaRef));
                } else {
                    return; 
                }
            }
        }

        List<?> rawResults = query.getResultList();
        List<Object> results = new ArrayList<>(rawResults);
        if (limitTo10) {
            java.util.Collections.reverse(results);
        }
        java.util.Map<Object, Boolean> softDeletedMap = new java.util.HashMap<>();
        java.util.Map<Long, Number> lastUserRevMap = new java.util.HashMap<>();
        
        for (Object row : results) {
            Object[] array = (Object[]) row;
            Object entity = array[0];
            CustomRevisionEntity revision = (CustomRevisionEntity) array[1];
            RevisionType type = (RevisionType) array[2];

            Object id = extractEntityId(entity);
            boolean currentlyDeleted = isSoftDeleted(entity, entityClass);
            boolean previouslyDeleted = false;
            if (id != null) {
                previouslyDeleted = softDeletedMap.getOrDefault(id, false);
                softDeletedMap.put(id, currentlyDeleted);
            }

            // Mapeo de tipos de Envers a Frontend
            String eventTypeStr = "MODIFICACION";
            if (type == RevisionType.ADD) {
                eventTypeStr = "ALTA";
            } else if (type == RevisionType.DEL) {
                eventTypeStr = "BAJA_LOGICA";
            } else if (type == RevisionType.MOD) {
                if (!previouslyDeleted && currentlyDeleted) {
                    eventTypeStr = "BAJA_LOGICA";
                }
            }

            String detailStr = (type == RevisionType.ADD ? "Creación de " : type == RevisionType.DEL ? "Eliminación de " : "Modificación en ") + entityType;
            if (eventTypeStr.equals("BAJA_LOGICA")) {
                detailStr = "Eliminación de " + entityType;
            }

            if (entityClass == AppUser.class && eventTypeStr.equals("MODIFICACION")) {
                try {
                    Long uId = id != null ? ((Number) id).longValue() : null;
                    Number prevRevId = uId != null ? lastUserRevMap.get(uId) : null;
                    if (prevRevId == null && uId != null) {
                        List<?> prevList = reader.createQuery().forRevisionsOfEntity(AppUser.class, false, true)
                            .add(org.hibernate.envers.query.AuditEntity.id().eq(uId))
                            .add(org.hibernate.envers.query.AuditEntity.revisionNumber().lt(revision.getId()))
                            .addOrder(org.hibernate.envers.query.AuditEntity.revisionNumber().desc())
                            .setMaxResults(1)
                            .getResultList();
                        if (!prevList.isEmpty()) {
                            prevRevId = ((CustomRevisionEntity) ((Object[]) prevList.get(0))[1]).getId();
                        }
                    }

                    if (prevRevId != null) {
                        List<String> prevRoles = getRolesForUserRevision(reader, (AppUser) entity, prevRevId);
                        List<String> currRoles = getRolesForUserRevision(reader, (AppUser) entity, revision.getId());
                        List<String> added = new ArrayList<>(currRoles);
                        added.removeAll(prevRoles);
                        List<String> removed = new ArrayList<>(prevRoles);
                        removed.removeAll(currRoles);
                        if (!added.isEmpty() && removed.isEmpty()) {
                            eventTypeStr = "ASIGNACION";
                            detailStr = "Asignación de Rol: " + String.join(", ", added);
                        } else if (!removed.isEmpty() && added.isEmpty()) {
                            eventTypeStr = "REVOCACION";
                            detailStr = "Revocación de Rol: " + String.join(", ", removed);
                        }
                    }
                } catch (Exception ignored) {}
            }
            if (entityClass == AppUser.class && id != null) {
                lastUserRevMap.put(((Number) id).longValue(), revision.getId());
            }

            // Extracción segura del nombre de la entidad (evita imprimir contraseñas)
            String entityName = "Desconocido";
            if (entity instanceof AppUser) {
                entityName = ((AppUser) entity).getUsername();
            } else {
                try {
                    // Try getting 'name' or 'nombre' generic properties
                    java.lang.reflect.Method getName = entityClass.getMethod("getName");
                    entityName = (String) getName.invoke(entity);
                } catch (Exception e1) {
                    try {
                        java.lang.reflect.Method getNombre = entityClass.getMethod("getNombre");
                        entityName = (String) getNombre.invoke(entity);
                    } catch (Exception e2) {
                        entityName = entityType + " #" + revision.getId(); // Fallback genérico seguro
                    }
                }
            }
            
            String companyName = "Global"; 
            if (entity instanceof Empresa) {
                companyName = ((Empresa) entity).getRazonSocialEmpresa();
            } else {
                try {
                    java.lang.reflect.Method getEmpresa = entityClass.getMethod("getEmpresa");
                    Empresa empresa = (Empresa) getEmpresa.invoke(entity);
                    if (empresa != null) {
                        companyName = empresa.getRazonSocialEmpresa();
                    }
                } catch (Exception ignored) { }
            }

            // Fecha en formato ISO para el frontend
            String isoDate = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new java.util.Date(revision.getTimestamp()));

            String uniqueId = "REV-" + revision.getId() + "-" + entityClass.getSimpleName();
            if (id != null) {
                uniqueId += "-" + id.toString();
            } else {
                uniqueId += "-" + java.util.UUID.randomUUID().toString().substring(0, 5);
            }

            records.add(new AuditRecordResponse(
                uniqueId,
                isoDate,
                eventTypeStr,
                entityType,
                entityName,
                companyName,
                revision.getUsername(),
                detailStr,
                null, null, null // Atributos detallados removidos de la carga inicial
            ));
        }

        if (entityClass == AppUser.class) {
            try {
                // Consultar revisiones de UsuarioRol para capturar asignaciones y revocaciones
                // que no hayan generado una fila en users_aud (ej. desasignaciones puras anteriores)
                org.hibernate.envers.query.AuditQuery urQuery = reader.createQuery()
                    .forRevisionsOfEntity(org.example.security.entity.UsuarioRol.class, false, true);
                if (fromTimestamp != null) {
                    urQuery.add(org.hibernate.envers.query.AuditEntity.revisionProperty("timestamp").ge(fromTimestamp));
                }
                if (toTimestamp != null) {
                    urQuery.add(org.hibernate.envers.query.AuditEntity.revisionProperty("timestamp").le(toTimestamp));
                }
                urQuery.addOrder(org.hibernate.envers.query.AuditEntity.revisionProperty("timestamp").asc());
                
                List<?> urResults = urQuery.getResultList();
                java.util.Set<String> existingKeys = new java.util.HashSet<>();
                for (AuditRecordResponse r : records) {
                    existingKeys.add(r.id);
                }

                for (Object rowObj : urResults) {
                    Object[] array = (Object[]) rowObj;
                    org.example.security.entity.UsuarioRol ur = (org.example.security.entity.UsuarioRol) unproxy(array[0]);
                    CustomRevisionEntity rev = (CustomRevisionEntity) array[1];

                    if (ur == null || ur.getUsuario() == null) continue;
                    AppUser u = (AppUser) unproxy(ur.getUsuario());
                    if (u == null || u.getId() == null) continue;

                    String uniqueKey = "REV-" + rev.getId() + "-AppUser-" + u.getId();
                    if (existingKeys.contains(uniqueKey)) continue;

                    if (tenantId != null && u.getEmpresa() != null && !tenantId.equals(u.getEmpresa().getIdEmpresa())) {
                        continue;
                    }

                    List<String> currRoles = getRolesForUserRevision(reader, u, rev.getId());
                    List<String> prevRoles = getRolesForUserRevision(reader, u, rev.getId() - 1);

                    List<String> added = new ArrayList<>(currRoles);
                    added.removeAll(prevRoles);
                    List<String> removed = new ArrayList<>(prevRoles);
                    removed.removeAll(currRoles);

                    String evType = "MODIFICACION";
                    String detStr = "Modificación de Rol en Usuario";
                    if (!removed.isEmpty() && added.isEmpty()) {
                        evType = "REVOCACION";
                        detStr = "Revocación de Rol: " + String.join(", ", removed);
                    } else if (!added.isEmpty() && removed.isEmpty()) {
                        evType = "ASIGNACION";
                        detStr = "Asignación de Rol: " + String.join(", ", added);
                    } else if (ur.getFechaBaja() != null) {
                        evType = "REVOCACION";
                        String rName = ur.getRole() != null ? formatRoleName(ur.getRole().getName()) : "Rol";
                        detStr = "Revocación de Rol: " + rName;
                    } else {
                        evType = "ASIGNACION";
                        String rName = ur.getRole() != null ? formatRoleName(ur.getRole().getName()) : "Rol";
                        detStr = "Asignación de Rol: " + rName;
                    }

                    String uName = u.getUsername() != null ? u.getUsername() : ("Usuario #" + u.getId());
                    String compName = u.getEmpresa() != null ? u.getEmpresa().getRazonSocialEmpresa() : "Global";
                    String isoD = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new java.util.Date(rev.getTimestamp()));

                    records.add(new AuditRecordResponse(
                        uniqueKey,
                        isoD,
                        evType,
                        "Usuario",
                        uName,
                        compName,
                        rev.getUsername(),
                        detStr,
                        null, null, null
                    ));
                    existingKeys.add(uniqueKey);
                }
            } catch (Exception ignored) {}
        }
    }

    public static class AuditDiffItem {
        public String attribute;
        public String previousValue;
        public String newValue;

        public AuditDiffItem() {}
        public AuditDiffItem(String attribute, String previousValue, String newValue) {
            this.attribute = attribute;
            this.previousValue = previousValue;
            this.newValue = newValue;
        }
    }

    public static class AuditDetailResponse {
        public String recordId;
        public String date;
        public String eventType;
        public String entityType;
        public String entityName;
        public String responsible;
        public String detail;
        public String attribute;
        public String previousValue;
        public String newValue;
        public List<AuditDiffItem> differences;

        public AuditDetailResponse() {}

        public AuditDetailResponse(String attribute, String previousValue, String newValue) {
            this.attribute = attribute;
            this.previousValue = previousValue;
            this.newValue = newValue;
        }

        public AuditDetailResponse(String recordId, String date, String eventType, String entityType, String entityName, String responsible, String detail, String attribute, String previousValue, String newValue) {
            this.recordId = recordId;
            this.date = date;
            this.eventType = eventType;
            this.entityType = entityType;
            this.entityName = entityName;
            this.responsible = responsible;
            this.detail = detail;
            this.attribute = attribute;
            this.previousValue = previousValue;
            this.newValue = newValue;
        }
    }

    @Transactional(readOnly = true)
    public AuditDetailResponse obtenerDetalleAuditoria(String recordId) {
        if (recordId == null || !recordId.startsWith("REV-")) return null;
        String[] parts = recordId.split("-");
        if (parts.length < 4) return null;
        
        try {
            Long revId = Long.parseLong(parts[1]);
            String simpleName = parts[2];
            Long entityId = Long.parseLong(parts[3]);

            Class<?> entityClass = findEntityClass(simpleName);
            if (entityClass == null) return null;

            AuditReader reader = AuditReaderFactory.get(entityManager);
            
            List<?> currResult = reader.createQuery().forRevisionsOfEntity(entityClass, false, true)
                .add(org.hibernate.envers.query.AuditEntity.id().eq(entityId))
                .add(org.hibernate.envers.query.AuditEntity.revisionNumber().eq(revId))
                .getResultList();
                
            Object currentEntity = null;
            CustomRevisionEntity revision = null;
            RevisionType type = null;

            if (!currResult.isEmpty()) {
                Object[] currentArray = (Object[]) currResult.get(0);
                currentEntity = currentArray[0];
                revision = (CustomRevisionEntity) currentArray[1];
                type = (RevisionType) currentArray[2];
            } else if (entityClass == AppUser.class) {
                AppUser userRef = new AppUser();
                userRef.setId(entityId);
                List<?> urList = reader.createQuery().forRevisionsOfEntity(org.example.security.entity.UsuarioRol.class, false, true)
                    .add(org.hibernate.envers.query.AuditEntity.property("usuario").eq(userRef))
                    .add(org.hibernate.envers.query.AuditEntity.revisionNumber().eq(revId))
                    .getResultList();
                if (!urList.isEmpty()) {
                    Object[] urArray = (Object[]) urList.get(0);
                    revision = (CustomRevisionEntity) urArray[1];
                    type = (RevisionType) urArray[2];
                    currentEntity = entityManager.find(AppUser.class, entityId);
                } else {
                    return null;
                }
            } else {
                return null;
            }

            String isoDate = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new java.util.Date(revision.getTimestamp()));
            String entityType = getEntityTypeName(entityClass);
            String entityName = getEntityDisplayName(currentEntity);
            String responsible = revision.getUsername();

            List<?> prevResult = reader.createQuery().forRevisionsOfEntity(entityClass, false, true)
                .add(org.hibernate.envers.query.AuditEntity.id().eq(entityId))
                .add(org.hibernate.envers.query.AuditEntity.revisionNumber().lt(revId))
                .addOrder(org.hibernate.envers.query.AuditEntity.revisionNumber().desc())
                .setMaxResults(1)
                .getResultList();

            if (prevResult.isEmpty() && entityClass != AppUser.class) {
                AuditDetailResponse resp = new AuditDetailResponse(
                    recordId,
                    isoDate,
                    "ALTA",
                    entityType,
                    entityName,
                    responsible,
                    "Creación de " + entityType,
                    "Registro inicial",
                    "-",
                    "Creado"
                );
                resp.differences = new ArrayList<>();
                resp.differences.add(new AuditDiffItem("Registro inicial", "-", "Creado"));
                return resp;
            }
            Object prevEntity = !prevResult.isEmpty() ? ((Object[]) prevResult.get(0))[0] : currentEntity;

            List<String> attrs = new ArrayList<>();
            List<String> olds = new ArrayList<>();
            List<String> news = new ArrayList<>();
            if (!prevResult.isEmpty()) {
                findDifferences(prevEntity, currentEntity, entityClass, attrs, olds, news);
            }

            boolean onlyRolesAdded = false;
            boolean onlyRolesRemoved = false;
            List<String> roleAddedNames = new ArrayList<>();
            List<String> roleRemovedNames = new ArrayList<>();

            if (entityClass == AppUser.class) {
                int scalarDiffCount = attrs.size();
                Number prevRevIdNum = !prevResult.isEmpty() ? ((CustomRevisionEntity) ((Object[]) prevResult.get(0))[1]).getId() : (revId - 1);
                checkUserRoleDifferences(reader, (AppUser) prevEntity, prevRevIdNum, (AppUser) currentEntity, revId, attrs, olds, news, roleAddedNames, roleRemovedNames);
                if (scalarDiffCount == 0 && attrs.size() > 0) {
                    if (!roleAddedNames.isEmpty() && roleRemovedNames.isEmpty()) {
                        onlyRolesAdded = true;
                    } else if (!roleRemovedNames.isEmpty() && roleAddedNames.isEmpty()) {
                        onlyRolesRemoved = true;
                    }
                }
            }
            
            String eventTypeStr = isSoftDeleted(currentEntity, entityClass) ? "BAJA_LOGICA" : "MODIFICACION";
            String detailStr = (eventTypeStr.equals("BAJA_LOGICA") ? "Eliminación de " : "Modificación en ") + entityType;

            if (onlyRolesAdded) {
                eventTypeStr = "ASIGNACION";
                detailStr = "Asignación de Rol: " + String.join(", ", roleAddedNames);
            } else if (onlyRolesRemoved) {
                eventTypeStr = "REVOCACION";
                detailStr = "Revocación de Rol: " + String.join(", ", roleRemovedNames);
            }

            List<AuditDiffItem> differences = new ArrayList<>();
            for (int i = 0; i < attrs.size(); i++) {
                String a = attrs.get(i);
                String o = i < olds.size() ? olds.get(i) : "-";
                String n = i < news.size() ? news.get(i) : "-";
                differences.add(new AuditDiffItem(a, o, n));
            }

            AuditDetailResponse resp = new AuditDetailResponse(
                recordId,
                isoDate,
                eventTypeStr,
                entityType,
                entityName,
                responsible,
                detailStr,
                !attrs.isEmpty() ? String.join(", ", attrs) : "Sin cambios detectables",
                !olds.isEmpty() ? String.join(", ", olds) : "-",
                !news.isEmpty() ? String.join(", ", news) : "-"
            );
            resp.differences = differences;
            return resp;
        } catch (Exception e) {}
        return null;
    }

    private String getEntityTypeName(Class<?> entityClass) {
        if (entityClass == null) return "Entidad";
        if (entityClass == AppUser.class) return "Usuario";
        if (entityClass == org.example.security.entity.Role.class) return "Rol";
        if (entityClass == org.example.security.entity.Permiso.class) return "Permiso";
        if (entityClass == Empresa.class) return "Empresa";
        if (entityClass == org.example.entity.Examen.class) return "Examen";
        if (entityClass == org.example.entity.Pregunta.class) return "Pregunta";
        if (entityClass == org.example.entity.Programa.class) return "Programa";
        if (entityClass == org.example.entity.ProgramaExamen.class) return "Programa Examen";
        if (entityClass == org.example.entity.ProgramaCapacitacion.class) return "Programa Capacitación";
        if (entityClass == org.example.entity.Coordinador.class) return "Coordinador";
        if (entityClass == org.example.entity.CoordinadorPrograma.class) return "Asignación Coordinador";
        if (entityClass == org.example.entity.Capacitado.class) return "Capacitado";
        if (entityClass == org.example.entity.CapacitadoPrograma.class) return "Asignación Empleado Programa";
        if (entityClass == org.example.entity.IntentoExamenCapacitado.class) return "Intento Examen";
        if (entityClass == org.example.security.entity.GlobalConfig.class) return "Configuración Global";
        if (entityClass == org.example.entity.PlantillaCertificadoBase.class) return "Plantilla Certificado Base";
        if (entityClass == org.example.entity.PlantillaCertificadoEmpresa.class) return "Plantilla Certificado Empresa";
        if (entityClass == org.example.entity.Certificado.class) return "Certificado";
        if (entityClass == org.example.entity.Capacitacion.class) return "Capacitación";
        if (entityClass == org.example.entity.EntornoVR.class) return "Entorno VR";
        return entityClass.getSimpleName();
    }

    private Class<?> findEntityClass(String simpleName) {
        Class<?>[] classes = {
            AppUser.class, org.example.security.entity.Role.class, org.example.security.entity.Permiso.class,
            Empresa.class, org.example.entity.Examen.class, org.example.entity.Pregunta.class,
            org.example.entity.Programa.class, org.example.entity.ProgramaExamen.class,
            org.example.entity.ProgramaCapacitacion.class, org.example.entity.Coordinador.class,
            org.example.entity.CoordinadorPrograma.class, org.example.entity.Capacitado.class,
            org.example.entity.CapacitadoPrograma.class, org.example.entity.IntentoExamenCapacitado.class,
            org.example.security.entity.GlobalConfig.class,
            org.example.entity.PlantillaCertificadoBase.class,
            org.example.entity.PlantillaCertificadoEmpresa.class,
            org.example.entity.Certificado.class,
            org.example.entity.Capacitacion.class,
            org.example.entity.EntornoVR.class
        };
        for (Class<?> c : classes) {
            if (c.getSimpleName().equals(simpleName)) return c;
        }
        return null;
    }

    @Transactional(readOnly = true)
    public List<String> obtenerEntidadesAuditables() {
        Long tenantId = org.example.security.tenant.TenantContext.getReadTenant();
        List<String> list = new ArrayList<>();

        list.add("Usuario");
        list.add("Programa");
        list.add("Capacitación");
        list.add("Programa Capacitación");
        list.add("Examen");
        list.add("Pregunta");
        list.add("Programa Examen");
        list.add("Coordinador");
        list.add("Asignación Coordinador");
        list.add("Capacitado");
        list.add("Asignación Empleado Programa");
        list.add("Intento Examen");
        list.add("Certificado");
        list.add("Plantilla Certificado Empresa");

        if (tenantId == null) {
            list.add("Empresa");
            list.add("Rol");
            list.add("Permiso");
            list.add("Entorno VR");
            list.add("Configuración Global");
            list.add("Plantilla Certificado Base");
        }

        java.util.Collections.sort(list);
        return list;
    }
}
