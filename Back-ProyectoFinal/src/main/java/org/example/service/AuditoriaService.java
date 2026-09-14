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
        
        public AuditRecordResponse(String id, String date, String eventType, String entityType, String entityName, String company, String responsible, String detail) {
            this.id = id;
            this.date = date;
            this.eventType = eventType;
            this.entityType = entityType;
            this.entityName = entityName;
            this.company = company;
            this.responsible = responsible;
            this.detail = detail;
        }
    }

    @Transactional(readOnly = true)
    public List<AuditRecordResponse> obtenerHistorial(String from, String to) {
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

        aggregateEntityAudits(reader, AppUser.class, "Usuario", records, fromTimestamp, toTimestamp);
        aggregateEntityAudits(reader, org.example.security.entity.Role.class, "Rol", records, fromTimestamp, toTimestamp);
        aggregateEntityAudits(reader, org.example.security.entity.Permiso.class, "Permiso", records, fromTimestamp, toTimestamp);
        aggregateEntityAudits(reader, Empresa.class, "Empresa", records, fromTimestamp, toTimestamp);
        aggregateEntityAudits(reader, org.example.entity.Examen.class, "Examen", records, fromTimestamp, toTimestamp);
        aggregateEntityAudits(reader, org.example.entity.Pregunta.class, "Pregunta", records, fromTimestamp, toTimestamp);
        aggregateEntityAudits(reader, org.example.entity.Programa.class, "Programa", records, fromTimestamp, toTimestamp);
        aggregateEntityAudits(reader, org.example.entity.ProgramaExamen.class, "Programa Examen", records, fromTimestamp, toTimestamp);
        aggregateEntityAudits(reader, org.example.entity.ProgramaCapacitacion.class, "Programa Capacitación", records, fromTimestamp, toTimestamp);
        aggregateEntityAudits(reader, org.example.entity.Coordinador.class, "Coordinador", records, fromTimestamp, toTimestamp);
        aggregateEntityAudits(reader, org.example.entity.CoordinadorPrograma.class, "Asignación Coordinador", records, fromTimestamp, toTimestamp);
        aggregateEntityAudits(reader, org.example.entity.Capacitado.class, "Capacitado", records, fromTimestamp, toTimestamp);
        aggregateEntityAudits(reader, org.example.entity.CapacitadoPrograma.class, "Asignación Empleado Programa", records, fromTimestamp, toTimestamp);
        aggregateEntityAudits(reader, org.example.entity.IntentoExamenCapacitado.class, "Intento Examen", records, fromTimestamp, toTimestamp);

        records.sort(Comparator.comparing((AuditRecordResponse a) -> a.date).reversed());
        return records;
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

    private void aggregateEntityAudits(AuditReader reader, Class<?> entityClass, String entityType, List<AuditRecordResponse> records, Long fromTimestamp, Long toTimestamp) {
        org.hibernate.envers.query.AuditQuery query = reader.createQuery().forRevisionsOfEntity(entityClass, false, true);
        
        if (fromTimestamp != null) {
            query.add(org.hibernate.envers.query.AuditEntity.revisionProperty("timestamp").ge(fromTimestamp));
        }
        if (toTimestamp != null) {
            query.add(org.hibernate.envers.query.AuditEntity.revisionProperty("timestamp").le(toTimestamp));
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

        List<?> results = query.getResultList();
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

            records.add(new AuditRecordResponse(
                "REV-" + revision.getId(),
                isoDate,
                eventTypeStr,
                entityType,
                entityName,
                companyName,
                revision.getUsername(),
                detailStr
            ));
        }
    }
}
