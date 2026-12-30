package org.example.security.tenant;

import jakarta.persistence.PrePersist;
import org.example.entity.Empresa;
import org.example.security.entity.AppUser;
import java.util.List;

public class SingleTenantEntityListener {

    @PrePersist
    public void prePersist(Object entity) {
        if (entity instanceof SingleTenant) {
            SingleTenant singleTenant = (SingleTenant) entity;
            Long readTenantId = TenantContext.getReadTenant();
            if (readTenantId != null) {
                // Forzar la empresa del contexto si no es ADMIN
                Empresa e = new Empresa();
                e.setIdEmpresa(readTenantId);
                singleTenant.setEmpresa(e);
            } else {
                // Es ADMIN: toma el primer target o nada (si viene seteada la empresa en el request, se respeta o se inyecta el target tenant)
                List<Long> targets = TenantContext.getTargetTenants();
                if (targets != null && !targets.isEmpty()) {
                    Empresa e = new Empresa();
                    e.setIdEmpresa(targets.get(0));
                    singleTenant.setEmpresa(e);
                }
            }
        } else if (entity instanceof AppUser) {
            AppUser user = (AppUser) entity;
            Long readTenantId = TenantContext.getReadTenant();
            if (readTenantId != null) {
                Empresa e = new Empresa();
                e.setIdEmpresa(readTenantId);
                user.setEmpresa(e);
            } else {
                List<Long> targets = TenantContext.getTargetTenants();
                if (targets != null && !targets.isEmpty()) {
                    Empresa e = new Empresa();
                    e.setIdEmpresa(targets.get(0));
                    user.setEmpresa(e);
                }
            }
        }
    }
}
