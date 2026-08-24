package org.example.security.tenant;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.hibernate.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Set;

@Aspect
@Component
public class HibernateFilterAspect {
    private static final Logger logger = LoggerFactory.getLogger(HibernateFilterAspect.class);

    @PersistenceContext
    private EntityManager entityManager;

    @Before("execution(* org.springframework.data.repository.Repository+.*(..)) || execution(* org.example.service..*.*(..))")
    public void enableTenantFilter() {
        Long tenantId = TenantContext.getReadTenant();
        if (tenantId != null) { // NO ES ADMIN
            try {
                Session session = entityManager.unwrap(Session.class);
                Set<String> definedFilters = session.getSessionFactory().getDefinedFilterNames();
                if (definedFilters != null) {
                    if (definedFilters.contains("tenantColumnFilter")) {
                        session.enableFilter("tenantColumnFilter").setParameter("tenantId", tenantId);
                    }
                    if (definedFilters.contains("empresaFilter")) {
                        session.enableFilter("empresaFilter").setParameter("tenantId", tenantId);
                    }
                    if (definedFilters.contains("tenantFilter")) {
                        session.enableFilter("tenantFilter").setParameter("tenantId", tenantId);
                    }
                }
            } catch (Exception e) {
                logger.warn("No se pudieron habilitar los filtros de tenencia en la sesión: {}", e.getMessage());
            }
        }
    }
}
