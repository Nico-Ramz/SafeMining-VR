package org.example.security.service;

import lombok.RequiredArgsConstructor;
import org.example.security.dto.FrontendPathDto;
import org.example.security.entity.FrontendPath;
import org.example.security.entity.Role;
import org.example.security.repository.FrontendPathRepository;
import org.example.security.repository.RoleRepository;
import org.example.security.repository.RolPermisoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FrontendPathService {

    private final RoleRepository roleRepository;
    private final FrontendPathRepository frontendPathRepository;
    private final RolPermisoRepository rolPermisoRepository;

    @Transactional(readOnly = true)
    public List<FrontendPathDto> getPathsByRole(String roleName) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));

        List<org.example.security.entity.RolPermiso> rolPermisos = rolPermisoRepository.findByRoleIdAndFechaBajaRolPermisoIsNull(role.getId());

        return rolPermisos.stream()
                .map(org.example.security.entity.RolPermiso::getPermiso)
                .filter(p -> p != null && p.getFechaBajaPermiso() == null)
                .flatMap(p -> p.getFrontendPaths().stream())
                .distinct()
                .sorted(Comparator.comparingInt(FrontendPath::getOrden))
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FrontendPathDto> getAllPaths() {
        return frontendPathRepository.findAll().stream()
                .sorted(Comparator.comparingInt(FrontendPath::getOrden))
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public void syncPaths(List<String> urls) {
        int nextOrden = 100;
        for (String url : urls) {
            if (frontendPathRepository.findByUrl(url).isEmpty()) {
                FrontendPath newPath = FrontendPath.builder()
                        .url(url)
                        .label("Ruta Autogenerada")
                        .iconName("Circle")
                        .orden(nextOrden++)
                        .build();
                frontendPathRepository.save(newPath);
            }
        }
    }

    private FrontendPathDto mapToDto(FrontendPath path) {
        return FrontendPathDto.builder()
                .id(path.getId())
                .label(path.getLabel())
                .url(path.getUrl())
                .iconName(path.getIconName())
                .orden(path.getOrden())
                .build();
    }
}
