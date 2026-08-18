package org.example.security.service;

import lombok.RequiredArgsConstructor;
import org.example.security.dto.FrontendPathDto;
import org.example.security.entity.FrontendPath;
import org.example.security.entity.Role;
import org.example.security.repository.RoleRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FrontendPathService {

    private final RoleRepository roleRepository;

    public List<FrontendPathDto> getPathsByRole(String roleName) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));

        return role.getFrontendPaths().stream()
                .sorted(Comparator.comparingInt(FrontendPath::getOrden))
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    private FrontendPathDto mapToDto(FrontendPath path) {
        return FrontendPathDto.builder()
                .label(path.getLabel())
                .url(path.getUrl())
                .iconName(path.getIconName())
                .orden(path.getOrden())
                .build();
    }
}
