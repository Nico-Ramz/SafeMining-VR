package org.example.security.service;

import lombok.RequiredArgsConstructor;
import org.example.security.repository.UserRepository;
import org.example.security.entity.AppUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    @Autowired
    private UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        AppUser appUser = userRepository.findByUsernameOrEmailIgnoreCase(identifier.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + identifier));

        // ⚡ El usuario está habilitado si no tiene fecha de baja y su empresa tampoco tiene fecha de baja
        boolean isEnabled = appUser.getFechaHoraBaja() == null &&
                (appUser.getEmpresa() == null || appUser.getEmpresa().getFechaBajaEmpresa() == null);

        // ⚡ Convertimos el Set de roles en GrantedAuthorities
        var authorities = appUser.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority(role.getName()))
                .collect(Collectors.toList());

        return new org.springframework.security.core.userdetails.User(
                appUser.getUsername(),
                appUser.getPassword(),
                isEnabled,
                true,
                true,
                true,
                authorities
        );
    }
}
