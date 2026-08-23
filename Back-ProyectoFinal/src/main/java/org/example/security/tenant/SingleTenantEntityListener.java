package org.example.security.tenant;

import jakarta.persistence.PrePersist;
import org.example.security.entity.AppUser;
import java.util.List;

public class SingleTenantEntityListener {

    @PrePersist
    public void prePersist(Object entity) {
        if (entity instanceof AppUser) {
            AppUser user = (AppUser) entity;
            Long readTenantId = TenantContext.getReadTenant();
            if (readTenantId != null) {
                // Forzar la empresa del contexto si no es ADMIN
                org.example.entity.Empresa e = new org.example.entity.Empresa();
                e.setIdEmpresa(readTenantId);
                user.setEmpresa(e);
            } else {
                // Es ADMIN: toma el primer target o nada (ya que AppUser solo tiene 1 empresaId)
                List<Long> targets = TenantContext.getTargetTenants();
                if (targets != null && !targets.isEmpty()) {
                    org.example.entity.Empresa e = new org.example.entity.Empresa();
                    e.setIdEmpresa(targets.get(0));
                    user.setEmpresa(e);
                }
            }
        }
    }
}
