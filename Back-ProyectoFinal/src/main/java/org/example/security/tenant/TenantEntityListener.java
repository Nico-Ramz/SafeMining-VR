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