package org.example.service;

import jakarta.persistence.EntityManager;
import org.example.security.entity.AppUser;
import org.example.entity.Empresa;
import org.example.security.audit.CustomRevisionEntity;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class AuditoriaService {

    private final EntityManager entityManager;

    public AuditoriaService(EntityManager entityManager) {
        this.entityManager = entityManager;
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
    public List<AuditRecordResponse> obtenerHistorial(String from, String to, String eventTypeFilter, String entityTypeFilter, String responsibleFilter) {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        List<AuditRecordResponse> records = new ArrayList<>();

        Long fromTimestamp = null;
        Long toTimestamp = null;
        try {
            if (from != null && !from.isEmpty()) {
                java.time.LocalDate fromDate = java.time.LocalDate.parse(from);
                fromTimestamp = fromDate.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
            }
            if (to != null && !to.isEmpty()) {
                java.time.LocalDate toDate = java.time.LocalDate.parse(to);
                toTimestamp = toDate.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() - 1;
            }
        } catch (Exception e) {
            // Ignorar formato incorrecto
        }
        
        boolean isAllEntities = entityTypeFilter == null || entityTypeFilter.isEmpty() || entityTypeFilter.equals("Todos") || entityTypeFilter.equals("all");
        boolean checkEventType = eventTypeFilter != null && !eventTypeFilter.isEmpty() && !eventTypeFilter.equals("Todos") && !eventTypeFilter.equals("all");
        boolean checkResponsible = responsibleFilter != null && !responsibleFilter.isEmpty();

        boolean dbLimitTo10 = (fromTimestamp == null && toTimestamp == null && !checkEventType && !checkResponsible);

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

        // Filter in memory
        List<AuditRecordResponse> filtered = new ArrayList<>();

        for (AuditRecordResponse r : records) {
            if (checkEventType && !r.eventType.equalsIgnoreCase(eventTypeFilter)) continue;
            if (checkResponsible && (r.responsible == null || !r.responsible.toLowerCase().contains(responsibleFilter.toLowerCase()))) continue;
            filtered.add(r);
        }

        filtered.sort(Comparator.comparing((AuditRecordResponse a) -> a.date).reversed());
        
        if (fromTimestamp == null && toTimestamp == null && filtered.size() > 10) {
            return filtered.subList(0, 10);
        }
        
        return filtered;
    }
    
    private Object getEntityId(Object entity, Class<?> entityClass) {
        try {
            for (java.lang.reflect.Field field : entityClass.getDeclaredFields()) {
                if (field.isAnnotationPresent(jakarta.persistence.Id.class)) {
                    field.setAccessible(true);
                    return field.get(entity);
                }
            }
            Class<?> superClass = entityClass.getSuperclass();
            if (superClass != null) {
                for (java.lang.reflect.Field field : superClass.getDeclaredFields()) {
                    if (field.isAnnotationPresent(jakarta.persistence.Id.class)) {
                        field.setAccessible(true);
                        return field.get(entity);
                    }
                }
            }
        } catch (Exception e) {}
        return null;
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
        for (java.lang.reflect.Field field : clazz.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            try {
                Object oldVal = field.get(oldObj);
                Object newVal = field.get(newObj);
                
                if (oldVal instanceof java.util.Collection || newVal instanceof java.util.Collection) continue;
                
                // Tratar entidades relacionadas (ManyToOne): comparar solo por su ID para evitar ciclos infinitos
                if (oldVal != null && oldVal.getClass().isAnnotationPresent(jakarta.persistence.Entity.class)) {
                    oldVal = getEntityId(oldVal, oldVal.getClass());
                }
                if (newVal != null && newVal.getClass().isAnnotationPresent(jakarta.persistence.Entity.class)) {
                    newVal = getEntityId(newVal, newVal.getClass());
                }
                
                if (!java.util.Objects.equals(oldVal, newVal)) {
                    attributes.add(field.getName());
                    oldValues.add(oldVal != null ? oldVal.toString() : "null");
                    newValues.add(newVal != null ? newVal.toString() : "null");
                }
            } catch (Exception e) {}
        }
        findDifferences(oldObj, newObj, clazz.getSuperclass(), attributes, oldValues, newValues);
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
        
        for (Object row : results) {
            Object[] array = (Object[]) row;
            Object entity = array[0];
            CustomRevisionEntity revision = (CustomRevisionEntity) array[1];
            RevisionType type = (RevisionType) array[2];

            Object id = getEntityId(entity, entityClass);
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

            String detailStr = (type == RevisionType.ADD ? "Creación de " : type == RevisionType.DEL ? "Eliminación de " : "Modificación en ") + entityType;
            if (eventTypeStr.equals("BAJA_LOGICA")) {
                detailStr = "Eliminación de " + entityType;
            }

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
    }

    public static class AuditDetailResponse {
        public String attribute;
        public String previousValue;
        public String newValue;
        public AuditDetailResponse(String attribute, String previousValue, String newValue) {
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
                
            if (currResult.isEmpty()) return null;
            Object currentEntity = ((Object[]) currResult.get(0))[0];

            List<?> prevResult = reader.createQuery().forRevisionsOfEntity(entityClass, false, true)
                .add(org.hibernate.envers.query.AuditEntity.id().eq(entityId))
                .add(org.hibernate.envers.query.AuditEntity.revisionNumber().lt(revId))
                .addOrder(org.hibernate.envers.query.AuditEntity.revisionNumber().desc())
                .setMaxResults(1)
                .getResultList();

            if (prevResult.isEmpty()) return null;
            Object prevEntity = ((Object[]) prevResult.get(0))[0];

            List<String> attrs = new ArrayList<>();
            List<String> olds = new ArrayList<>();
            List<String> news = new ArrayList<>();
            findDifferences(prevEntity, currentEntity, entityClass, attrs, olds, news);
            
            if (!attrs.isEmpty()) {
                return new AuditDetailResponse(
                    String.join(", ", attrs),
                    String.join(", ", olds),
                    String.join(", ", news)
                );
            }
        } catch (Exception e) {}
        return null;
    }

    private Class<?> findEntityClass(String simpleName) {
        Class<?>[] classes = {
            AppUser.class, org.example.security.entity.Role.class, org.example.security.entity.Permiso.class,
            Empresa.class, org.example.entity.Examen.class, org.example.entity.Pregunta.class,
            org.example.entity.Programa.class, org.example.entity.ProgramaExamen.class,
            org.example.entity.ProgramaCapacitacion.class, org.example.entity.Coordinador.class,
            org.example.entity.CoordinadorPrograma.class, org.example.entity.Capacitado.class,
            org.example.entity.CapacitadoPrograma.class, org.example.entity.IntentoExamenCapacitado.class
        };
        for (Class<?> c : classes) {
            if (c.getSimpleName().equals(simpleName)) return c;
        }
        return null;
    }
}
