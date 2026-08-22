package org.example.security.tenant;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.hibernate.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class HibernateFilterAspect {
    private static final Logger logger = LoggerFactory.getLogger(HibernateFilterAspect.class);

    @PersistenceContext
    private EntityManager entityManager;

    @Before("execution(* org.springframework.data.repository.Repository+.*(..)) || execution(* org.example.service..*.*(..))")
    public void enableTenantFilter() {
        logger.debug("HibernateFilterAspect triggered.");
        Long tenantId = TenantContext.getReadTenant();
        if (tenantId != null) { // NO ES ADMIN
            logger.debug("Enabling tenant filters for tenantId: {}", tenantId);
            Session session = entityManager.unwrap(Session.class);
            session.enableFilter("tenantFilter").setParameter("tenantId", tenantId);
            session.enableFilter("empresaFilter").setParameter("tenantId", tenantId);
            session.enableFilter("tenantColumnFilter").setParameter("tenantId", tenantId);
        }
    }
}
