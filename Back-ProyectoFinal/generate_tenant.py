import os

def write_file(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        f.write(content.strip())
        print(f"Created {path}")

# 1. TenantContext
write_file("src/main/java/org/example/security/tenant/TenantContext.java", """
package org.example.security.tenant;

import java.util.List;

public class TenantContext {
    private static final ThreadLocal<Long> readTenant = new ThreadLocal<>();
    private static final ThreadLocal<List<Long>> targetTenants = new ThreadLocal<>();

    public static void setReadTenant(Long tenantId) {
        readTenant.set(tenantId);
    }

    public static Long getReadTenant() {
        return readTenant.get();
    }

    public static void setTargetTenants(List<Long> tenants) {
        targetTenants.set(tenants);
    }

    public static List<Long> getTargetTenants() {
        return targetTenants.get();
    }

    public static void clear() {
        readTenant.remove();
        targetTenants.remove();
    }
}
""")

# 2. TenantInfo
write_file("src/main/java/org/example/security/tenant/TenantInfo.java", """
package org.example.security.tenant;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TenantInfo implements Serializable {
    private String username;
    private Long empresaId;
    private boolean isAdmin;
}
""")

# 3. TenantUserService
write_file("src/main/java/org/example/security/tenant/TenantUserService.java", """
package org.example.security.tenant;

import lombok.RequiredArgsConstructor;
import org.example.security.entity.AppUser;
import org.example.security.repository.UserRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TenantUserService {

    private final UserRepository userRepository;

    @Cacheable("userTenantCache")
    public TenantInfo getUserTenantInfo(String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
        
        boolean isAdmin = user.getRoles().stream()
                .anyMatch(role -> role.getAdminOnly() != null && role.getAdminOnly());

        return new TenantInfo(username, user.getEmpresaId(), isAdmin);
    }
}
""")

# 4. TenantInterceptor
write_file("src/main/java/org/example/security/tenant/TenantInterceptor.java", """
package org.example.security.tenant;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class TenantInterceptor extends OncePerRequestFilter {

    private final TenantUserService tenantUserService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                String username = auth.getName();
                TenantInfo tenantInfo = tenantUserService.getUserTenantInfo(username);

                if (tenantInfo.isAdmin()) {
                    // Es ADMIN: dejamos readTenant vacío y leemos el header para escritura
                    TenantContext.setReadTenant(null);
                    
                    String targetHeader = request.getHeader("X-Target-Tenants");
                    if (targetHeader != null && !targetHeader.isEmpty()) {
                        List<Long> targetTenants = new ArrayList<>();
                        for (String id : targetHeader.split(",")) {
                            targetTenants.add(Long.parseLong(id.trim()));
                        }
                        TenantContext.setTargetTenants(targetTenants);
                    } else {
                        TenantContext.setTargetTenants(null);
                    }
                } else {
                    // No es ADMIN: forzamos su empresa y limpiamos targets
                    TenantContext.setReadTenant(tenantInfo.getEmpresaId());
                    TenantContext.setTargetTenants(null);
                }
            } else {
                TenantContext.clear();
            }
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }
}
""")

# 5. JsonToMapConverter
write_file("src/main/java/org/example/entity/JsonToMapConverter.java", """
package org.example.entity;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.io.IOException;
import java.util.Map;

@Converter(autoApply = true)
public class JsonToMapConverter implements AttributeConverter<Map<String, Object>, String> {

    private static final ObjectMapper mapper = new ObjectMapper();

    @Override
    public String convertToDatabaseColumn(Map<String, Object> attribute) {
        if (attribute == null) {
            return null;
        }
        try {
            return mapper.writeValueAsString(attribute);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Error converting Map to JSON", e);
        }
    }

    @Override
    public Map<String, Object> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isEmpty()) {
            return null;
        }
        try {
            return mapper.readValue(dbData, new TypeReference<Map<String, Object>>() {});
        } catch (IOException e) {
            throw new IllegalArgumentException("Error converting JSON to Map", e);
        }
    }
}
""")

# 6. Empresa
write_file("src/main/java/org/example/entity/Empresa.java", """
package org.example.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import java.util.Map;

@Entity
@Table(name = "empresas")
@Data
@FilterDef(name = "empresaFilter", parameters = @ParamDef(name = "tenantId", type = Long.class))
@Filter(name = "empresaFilter", condition = "id = :tenantId")
public class Empresa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String nombre;

    @Convert(converter = JsonToMapConverter.class)
    @Column(name = "configuracion", columnDefinition = "text")
    private Map<String, Object> configuracion;
}
""")

# 7. TenantEntityListener
write_file("src/main/java/org/example/security/tenant/TenantEntityListener.java", """
package org.example.security.tenant;

import jakarta.persistence.PrePersist;
import org.example.entity.BaseTenantEntity;

import java.util.List;

public class TenantEntityListener {

    @PrePersist
    public void prePersist(BaseTenantEntity entity) {
        Long readTenantId = TenantContext.getReadTenant();
        if (readTenantId != null) {
            // Es distinto a ADMIN: Forzar su empresa
            entity.getEmpresasIds().add(readTenantId);
        } else {
            // Es ADMIN: Leer de los headers de escritura (si existen)
            List<Long> targets = TenantContext.getTargetTenants();
            if (targets != null && !targets.isEmpty()) {
                entity.getEmpresasIds().addAll(targets);
            }
        }
    }
}
""")

# 8. BaseTenantEntity
write_file("src/main/java/org/example/entity/BaseTenantEntity.java", """
package org.example.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.example.security.tenant.TenantEntityListener;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import java.util.HashSet;
import java.util.Set;

@MappedSuperclass
@Getter
@Setter
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "tenantId", type = Long.class))
@Filter(name = "tenantFilter", condition = "id IN (SELECT e.entity_id FROM entity_empresas e WHERE e.empresa_id = :tenantId)")
@EntityListeners(TenantEntityListener.class)
public abstract class BaseTenantEntity {
    
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "entity_empresas", joinColumns = @JoinColumn(name = "entity_id"))
    @Column(name = "empresa_id")
    private Set<Long> empresasIds = new HashSet<>();
}
""")

# 9. HibernateFilterAspect
write_file("src/main/java/org/example/security/tenant/HibernateFilterAspect.java", """
package org.example.security.tenant;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.hibernate.Session;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class HibernateFilterAspect {

    @PersistenceContext
    private EntityManager entityManager;

    @Before("execution(* org.springframework.data.repository.Repository+.*(..))")
    public void enableTenantFilter() {
        Long tenantId = TenantContext.getReadTenant();
        if (tenantId != null) { // NO ES ADMIN
            Session session = entityManager.unwrap(Session.class);
            session.enableFilter("tenantFilter").setParameter("tenantId", tenantId);
            session.enableFilter("empresaFilter").setParameter("tenantId", tenantId);
        }
    }
}
""")

# 10. ProgramaExamen
write_file("src/main/java/org/example/entity/ProgramaExamen.java", """
package org.example.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Table(name = "programa_examen")
@Data
@EqualsAndHashCode(callSuper = true)
public class ProgramaExamen extends BaseTenantEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String titulo;
}
""")

# 11. ProgramaExamenRepository
write_file("src/main/java/org/example/repository/ProgramaExamenRepository.java", """
package org.example.repository;

import org.example.entity.ProgramaExamen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProgramaExamenRepository extends JpaRepository<ProgramaExamen, Long> {
}
""")

# 12. ProgramaExamenService
write_file("src/main/java/org/example/service/ProgramaExamenService.java", """
package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.entity.ProgramaExamen;
import org.example.repository.ProgramaExamenRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProgramaExamenService {

    private final ProgramaExamenRepository repository;

    public List<ProgramaExamen> findAll() {
        return repository.findAll(); // Filtro automático aplicado por AOP
    }
    
    public ProgramaExamen create(ProgramaExamen programa) {
        return repository.save(programa); // IDs inyectados por @PrePersist
    }
}
""")

# 13. ProgramaExamenController
write_file("src/main/java/org/example/controller/ProgramaExamenController.java", """
package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.entity.ProgramaExamen;
import org.example.service.ProgramaExamenService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/programa-examen")
@RequiredArgsConstructor
public class ProgramaExamenController {

    private final ProgramaExamenService service;

    @GetMapping
    public ResponseEntity<List<ProgramaExamen>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @PostMapping
    public ResponseEntity<ProgramaExamen> create(@RequestBody ProgramaExamen programa) {
        return ResponseEntity.ok(service.create(programa));
    }
}
""")
