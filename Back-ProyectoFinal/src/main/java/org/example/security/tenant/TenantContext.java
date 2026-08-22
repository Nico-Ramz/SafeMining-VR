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