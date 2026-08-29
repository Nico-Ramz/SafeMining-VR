---
name: multi-tenant-architecture
description: Instrucciones y contexto arquitectónico para que la IA entienda y replique la arquitectura Multi-Tenancy al crear o modificar módulos en este proyecto.
---

# Arquitectura Multi-Tenancy (Guía para IA y Desarrolladores)

Este proyecto implementa una estricta arquitectura de **Multi-Tenancy a nivel de base de datos** utilizando Filtros de Hibernate (`@Filter`), Spring AOP y `EntityListeners` de JPA. 
El objetivo es garantizar la correcta segregación de datos por empresa (`Empresa`) de forma transparente. **Nunca se debe filtrar por empresa manualmente en los Controladores o Servicios.**

## ¿Cómo funciona el Core bajo el capó?

La seguridad y los filtros se aplican automáticamente en 4 capas:

1. **Intercepción HTTP y Caché (`TenantInterceptor` & `TenantUserService`)**
   - Un filtro intercepta cada petición tras el JWT.
   - Extrae el usuario y consulta la BD (con caché) para obtener su `Empresa` y verificar si tiene el rol `ROLE_ADMIN`.
   - **Regla de Roles**: Solo los usuarios con el rol exacto `"ROLE_ADMIN"` son administradores globales. 
   - Guarda el `empresaId` en el `TenantContext`.

2. **Orden de Transacciones (Spring AOP)**
   - Garantizado en `SecurityConfig` usando `@EnableTransactionManagement(order = 0)` para que la transacción inicie antes de encender el filtro.

3. **Inyección Dinámica de Filtros (`HibernateFilterAspect`)**
   - Si el usuario **NO es ROLE_ADMIN**, un aspecto extrae la sesión actual de Hibernate y enciende los filtros de tenencia pasando el ID de su empresa.

4. **Inyección en Inserciones (`TenantEntityListener` & `SingleTenantEntityListener`)**
   - Si un usuario normal crea un registro, se le inyecta automáticamente su `empresaId`.
   - Si un `ROLE_ADMIN` lo crea, se asigna según los headers recibidos (`X-Target-Tenants`).

---

## 🤖 INSTRUCCIONES PARA LA IA: Creación de Nuevos Módulos

Cuando el usuario solicite crear un nuevo módulo, entidad, repositorio o servicio, **DEBES** seguir estrictamente estas reglas:

### PASO 0 (OBLIGATORIO): Preguntar al Usuario
Antes de generar código para una nueva entidad, debes preguntarle al usuario de forma simple y directa:
**"¿Este dato pertenece a una sola empresa exclusivamente, o es genérico/común y puede asignarse a varias?"**
Espera su respuesta para decidir si aplicar la Regla 1 (Única Empresa) o la Regla 2 (Común/Genérico).

### Regla 1: Entidades de Única Empresa (Ej: Usuarios, Configuraciones Locales)
Incluso en configuraciones, se crea una instancia física por cada empresa.
Si el dato pertenece estrictamente a una sola empresa, debe tener una relación `@ManyToOne` a `Empresa`.

**Plantilla Obligatoria:**
```java
import jakarta.persistence.*;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;
import org.example.security.tenant.SingleTenantEntityListener;
import org.example.entity.Empresa;

@Entity
@FilterDef(name = "tenantColumnFilter", parameters = @ParamDef(name = "tenantId", type = Long.class))
@Filter(name = "tenantColumnFilter", condition = "empresa_id = :tenantId")
@EntityListeners(SingleTenantEntityListener.class)
public class NuevaEntidadLocal {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;
    // ...
}
```

### Regla 2: Entidades Comunes / Genéricas (Ej: Exámenes)
**Lógica de Arquitectura**: Si el administrador crea, por ejemplo, un examen, la idea es que sea genérico. Debe estar disponible para todas las empresas que el administrador quiera (N empresas o ninguna). **Si no está seteado en ninguna empresa, solo el administrador puede verlo.**
Para lograr esto, la entidad **DEBE** heredar de `BaseTenantEntity`.

**Plantilla Obligatoria:**
```java
import jakarta.persistence.*;
import org.example.entity.BaseTenantEntity;

@Entity
public class NuevaEntidadGenerica extends BaseTenantEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    // ... otros campos
}
```
*(Nota: `BaseTenantEntity` ya resuelve la colección de empresas, filtros y listeners. No agregues nada más).*

### Regla 3: Capa de Servicio y Repositorio (Código Limpio)
**PROHIBIDO** añadir lógica de seguridad o filtrado por empresa en los Controladores, Servicios o Repositorios. Programa como si no existieran múltiples empresas; Hibernate se encarga solo.

### Regla 4: Verificación de Transacciones
Al crear métodos personalizados en servicios que no usen los métodos por defecto de Spring Data (como `findAll`), asegúrate de que el método tenga `@Transactional` para garantizar que el aspecto inyecte los filtros correctamente en la sesión.

### Regla 5: Inicialización de Seguridad Dinámica (`DataInitializer`)
El control de acceso a los endpoints en controladores **jamás debe estar hardcodeado** con roles específicos (ej. `@PreAuthorize("hasRole('ADMIN')")`). Todo acceso debe validarse exclusivamente mediante:
`@PreAuthorize("@securityAccessService.hasAccess(authentication)")` a nivel de clase del `@RestController`.

Para hacer esto posible, el `DataInitializer.java` es el encargado de:
1. Asegurar que los endpoints sean descubiertos y registrados en la base de datos de manera dinámica (`EndpointAutoDiscoveryService`).
2. Vincular automáticamente dichos endpoints a los roles predeterminados (Ej. `ROLE_ADMIN` recibe todo el set de endpoints por defecto) usando la tabla intermedia de permisos.

**Si modificas o creas un nuevo Controlador:** Simplemente añade la validación de `securityAccessService` y deja que el `DataInitializer` (o la configuración desde Frontend) dictamine el acceso en base de datos.

### Regla 6: Módulo de Auditoría Integral (Hibernate Envers)
Para garantizar la trazabilidad de todos los movimientos en el sistema sin importar quién los realice, se ha implementado un módulo integrador con Hibernate Envers. 

Cuando crees una nueva entidad o módulo que deba ser auditado, sigue estos **2 pasos OBLIGATORIOS**:

1. **Anotar la Entidad (`@Audited`)**:
   En la nueva clase `@Entity`, agrega siempre la anotación a nivel de clase:
   ```java
   import org.hibernate.envers.Audited;

   @Entity
   @Audited
   public class MiNuevaEntidad extends BaseTenantEntity { ... }
   ```
   Esto generará automáticamente en base de datos la tabla `mi_nueva_entidad_AUD` y registrará quién hizo qué, cuándo, y los valores exactos, gracias a `UserRevisionListener`.

2. **Registrar la Entidad en `AuditoriaService`**:
   Para que el frontend pueda visualizar los cambios de esta nueva entidad en las pantallas de auditoría globales y de empresa, debes decirle al servicio integrador que la escanee.
   Abre `src/main/java/org/example/service/AuditoriaService.java` y en el método `obtenerHistorial()`, agrega la línea de agregación apuntando a tu nueva clase:
   ```java
   public List<AuditRecordResponse> obtenerHistorial() {
       // ...
       aggregateEntityAudits(reader, AppUser.class, "Usuario", records);
       aggregateEntityAudits(reader, Role.class, "Rol", records);
       // --> TU NUEVA ENTIDAD AQUI:
       aggregateEntityAudits(reader, MiNuevaEntidad.class, "Mi Nueva Entidad", records); 
       // ...
   }
   ```
   *Nota técnica sobre Multi-Tenancy:* Dado que Hibernate Envers genera sus propias consultas nativas (`AuditQuery`), los filtros AOP (`@Filter`) no se aplican automáticamente a las tablas `_AUD`. Por esto, el `AuditoriaService` aplica la condición de multitenencia de forma programática usando `AuditEntity.relatedId("empresa").eq(tenantId)`. Esto cumple perfectamente la arquitectura: los administradores ven todo (tenant nulo) y las empresas solo ven su propia información.
