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