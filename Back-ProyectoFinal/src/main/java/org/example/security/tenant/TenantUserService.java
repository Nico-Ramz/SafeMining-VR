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
                .anyMatch(role -> "ROLE_ADMIN".equals(role.getName()));

        return new TenantInfo(username, user.getEmpresa() != null ? user.getEmpresa().getIdEmpresa() : null, isAdmin);
    }
}