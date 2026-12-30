package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.dto.CreateCompanyAdminDTO;
import org.example.dto.CreateCompanyUserDTO;
import org.example.dto.EmpresaRequestDTO;
import org.example.dto.EmpresaResponseDTO;
import org.example.entity.Capacitado;
import org.example.entity.Coordinador;
import org.example.entity.Empresa;
import org.example.repository.CapacitadoRepository;
import org.example.repository.CoordinadorRepository;
import org.example.repository.EmpresaRepository;
import org.example.security.dto.UserResponseDTO;
import org.example.security.entity.AppUser;
import org.example.security.entity.Role;
import org.example.security.repository.RoleRepository;
import org.example.security.repository.UserRepository;
import org.example.security.service.ValidationService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EmpresaService {

    private final EmpresaRepository empresaRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CapacitadoRepository capacitadoRepository;
    private final CoordinadorRepository coordinadorRepository;
    private final PasswordEncoder passwordEncoder;
    private final ValidationService validationService;

    @Transactional(readOnly = true)
    public List<EmpresaResponseDTO> findAll() {
        return empresaRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EmpresaResponseDTO findById(Long id) {
        Empresa empresa = empresaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Empresa no encontrada con ID: " + id));
        return mapToDTO(empresa);
    }

    @Transactional
    public EmpresaResponseDTO create(EmpresaRequestDTO dto) {
        String cuit = dto.getCuitEmpresa().trim();

        if (empresaRepository.existsByCuitEmpresa(cuit)) {
            throw new IllegalArgumentException("Ya existe una empresa registrada con el CUIT: " + cuit);
        }

        Empresa empresa = Empresa.builder()
                .razonSocialEmpresa(dto.getRazonSocialEmpresa().trim())
                .nombreComercial(dto.getNombreComercial() != null ? dto.getNombreComercial().trim() : null)
                .mailEmpresa(dto.getMailEmpresa().trim())
                .cuitEmpresa(cuit)
                .fechaAltaEmpresa(LocalDateTime.now())
                .fechaBajaEmpresa(Boolean.FALSE.equals(dto.getActivo()) ? LocalDateTime.now() : null)
                .build();

        Empresa saved = empresaRepository.save(empresa);
        return mapToDTO(saved);
    }

    @Transactional
    public EmpresaResponseDTO update(Long id, EmpresaRequestDTO dto) {
        Empresa empresa = empresaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Empresa no encontrada con ID: " + id));

        String cuit = dto.getCuitEmpresa().trim();
        empresaRepository.findByCuitEmpresa(cuit).ifPresent(existing -> {
            if (!existing.getIdEmpresa().equals(id)) {
                throw new IllegalArgumentException("Ya existe otra empresa registrada con el CUIT: " + cuit);
            }
        });

        empresa.setRazonSocialEmpresa(dto.getRazonSocialEmpresa().trim());
        if (dto.getNombreComercial() != null) {
            empresa.setNombreComercial(dto.getNombreComercial().trim());
        }
        empresa.setMailEmpresa(dto.getMailEmpresa().trim());
        empresa.setCuitEmpresa(cuit);

        Empresa updated = empresaRepository.save(empresa);
        return mapToDTO(updated);
    }

    @Transactional
    public EmpresaResponseDTO toggleStatus(Long id) {
        Empresa empresa = empresaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Empresa no encontrada con ID: " + id));

        boolean isDeactivating = (empresa.getFechaBajaEmpresa() == null);
        LocalDateTime now = LocalDateTime.now();

        if (isDeactivating) {
            empresa.setFechaBajaEmpresa(now);

            // Desactivar en cascada todas las cuentas asociadas a esta empresa
            List<AppUser> users = userRepository.findByEmpresaIdEmpresa(id);
            for (AppUser u : users) {
                if (u.getFechaHoraBaja() == null) {
                    u.setFechaHoraBaja(now);
                    userRepository.save(u);
                }
            }
        } else {
            // Reactivación de la empresa
            empresa.setFechaBajaEmpresa(null);

            // Reactivar en cascada todas las cuentas asociadas a esta empresa
            List<AppUser> users = userRepository.findByEmpresaIdEmpresa(id);
            for (AppUser u : users) {
                u.setFechaHoraBaja(null);
                userRepository.save(u);
            }
        }

        Empresa updated = empresaRepository.save(empresa);
        return mapToDTO(updated);
    }

    // ========================================================
    // GESTIÓN DE ADMINISTRADORES DE EMPRESA
    // ========================================================

    @Transactional(readOnly = true)
    public List<UserResponseDTO> getCompanyAdmins(Long empresaId) {
        empresaRepository.findById(empresaId)
                .orElseThrow(() -> new RuntimeException("Empresa no encontrada con ID: " + empresaId));

        return userRepository.findByEmpresaIdEmpresa(empresaId).stream()
                .filter(u -> u.getRoles().stream().anyMatch(r -> "ROLE_COMPANY".equals(r.getName())))
                .map(this::mapUserToDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public UserResponseDTO createCompanyAdmin(Long empresaId, CreateCompanyAdminDTO dto, String currentUsername) {
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new RuntimeException("Empresa no encontrada con ID: " + empresaId));

        Role roleCompany = roleRepository.findByName("ROLE_COMPANY")
                .orElseGet(() -> roleRepository.save(Role.builder()
                        .name("ROLE_COMPANY")
                        .descripcion("Administrador de Empresa")
                        .adminOnly(false)
                        .build()));

        AppUser currentUser = currentUsername != null ? userRepository.findByUsername(currentUsername).orElse(null) : null;

        // Caso 1: Se envía userId o el usuario ya existe en la empresa
        AppUser targetUser = null;
        if (dto.getUserId() != null) {
            targetUser = userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> new RuntimeException("Usuario no encontrado con ID: " + dto.getUserId()));
        } else if (dto.getUsername() != null && !dto.getUsername().trim().isEmpty()) {
            targetUser = userRepository.findByUsername(dto.getUsername().trim()).orElse(null);
        }

        if (targetUser != null) {
            // Validar que el usuario pertenezca a la empresa
            if (targetUser.getEmpresa() == null || !targetUser.getEmpresa().getIdEmpresa().equals(empresaId)) {
                throw new IllegalArgumentException("El usuario seleccionado no pertenece a esta empresa.");
            }

            // Asignar el rol de administrador de empresa
            targetUser.addRole(roleCompany, currentUser);
            AppUser saved = userRepository.save(targetUser);
            return mapUserToDTO(saved);
        }

        // Caso 2: Es un nuevo usuario a crear
        validationService.validateUserCreation(dto.getUsername().trim(), dto.getEmail().trim(), dto.getPassword());

        AppUser newAdmin = new AppUser();
        newAdmin.setUsername(dto.getUsername().trim());
        newAdmin.setEmail(dto.getEmail().trim());
        newAdmin.setPassword(passwordEncoder.encode(dto.getPassword()));
        newAdmin.setEmpresa(empresa);
        newAdmin.addRole(roleCompany, currentUser);

        AppUser saved = userRepository.save(newAdmin);

        return mapUserToDTO(saved);
    }

    @Transactional
    public UserResponseDTO toggleCompanyAdminStatus(Long empresaId, Long userId) {
        return toggleUserStatusInternal(empresaId, userId);
    }

    // ========================================================
    // GESTIÓN DE USUARIOS / EMPLEADOS DE LA EMPRESA
    // ========================================================

    @Transactional(readOnly = true)
    public List<UserResponseDTO> getCompanyUsers(Long empresaId) {
        empresaRepository.findById(empresaId)
                .orElseThrow(() -> new RuntimeException("Empresa no encontrada con ID: " + empresaId));

        // Retorna los usuarios de la empresa que NO son administradores (ROLE_COMPANY o ROLE_ADMIN)
        return userRepository.findByEmpresaIdEmpresa(empresaId).stream()
                .filter(u -> u.getRoles().stream().noneMatch(r -> "ROLE_COMPANY".equals(r.getName()) || "ROLE_ADMIN".equals(r.getName())))
                .map(this::mapUserToDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public UserResponseDTO createCompanyUser(Long empresaId, CreateCompanyUserDTO dto, String currentUsername) {
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new RuntimeException("Empresa no encontrada con ID: " + empresaId));

        validationService.validateUserCreation(dto.getUsername().trim(), dto.getEmail().trim(), dto.getPassword());

        AppUser currentUser = currentUsername != null ? userRepository.findByUsername(currentUsername).orElse(null) : null;

        AppUser newUser = new AppUser();
        newUser.setUsername(dto.getUsername().trim());
        newUser.setEmail(dto.getEmail().trim());
        newUser.setPassword(passwordEncoder.encode(dto.getPassword()));
        newUser.setEmpresa(empresa);

        if (dto.getRoles() != null) {
            for (String rName : dto.getRoles()) {
                Role role = roleRepository.findByName(rName)
                        .orElseThrow(() -> new RuntimeException("Rol no encontrado: " + rName));
                newUser.addRole(role, currentUser);
            }
        }

        AppUser saved = userRepository.save(newUser);

        // Crear automáticamente la entidad Capacitado para usuarios que tengan rol USER (empleados)
        boolean hasUserRole = saved.getRoles() != null && saved.getRoles().stream()
                .anyMatch(r -> "ROLE_USER".equalsIgnoreCase(r.getName()) || "USER".equalsIgnoreCase(r.getName()));
        if (hasUserRole) {
            Capacitado c = Capacitado.builder()
                    .nombreCapacitado(saved.getUsername())
                    .apellidoCapacitado("")
                    .emailCapacitado(saved.getEmail())
                    .fechaAltaCapacitado(LocalDateTime.now())
                    .usuario(saved)
                    .empresa(empresa)
                    .build();
            capacitadoRepository.save(c);
        }

        // Crear automáticamente la entidad Coordinador si el usuario tiene rol de coordinador
        boolean isCoordinator = saved.getRoles() != null && saved.getRoles().stream()
                .anyMatch(r -> "ROLE_COORDINATOR".equalsIgnoreCase(r.getName()) || "COORDINATOR".equalsIgnoreCase(r.getName()));
        if (isCoordinator) {
            Coordinador coord = Coordinador.builder()
                    .nombreCoordinador(saved.getUsername())
                    .apellidoCoordinador("")
                    .emailCoordinador(saved.getEmail())
                    .fechaAltaCoordinador(LocalDateTime.now())
                    .usuario(saved)
                    .empresa(empresa)
                    .build();
            coordinadorRepository.save(coord);
        }

        return mapUserToDTO(saved);
    }

    @Transactional
    public UserResponseDTO toggleCompanyUserStatus(Long empresaId, Long userId) {
        return toggleUserStatusInternal(empresaId, userId);
    }

    private UserResponseDTO toggleUserStatusInternal(Long empresaId, Long userId) {
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con ID: " + userId));

        if (user.getEmpresa() == null || !user.getEmpresa().getIdEmpresa().equals(empresaId)) {
            throw new IllegalArgumentException("El usuario no pertenece a esta empresa.");
        }

        // REGLA: No se puede dar de baja a un usuario coordinador si tiene un programa asignado
        validationService.validateUserDeactivation(user);

        user.setFechaHoraBaja(user.getFechaHoraBaja() == null ? LocalDateTime.now() : null);
        AppUser saved = userRepository.save(user);

        // Sincronizar estado de baja en la entidad Capacitado si existe
        capacitadoRepository.findByUsuario(saved).ifPresent(cap -> {
            cap.setFechaBajaCapacitado(saved.getFechaHoraBaja());
            capacitadoRepository.save(cap);
        });

        // Sincronizar estado de baja en la entidad Coordinador si existe
        coordinadorRepository.findByUsuarioId(saved.getId()).ifPresent(coord -> {
            coord.setFechaBajaCoordinador(saved.getFechaHoraBaja());
            coordinadorRepository.save(coord);
        });

        return mapUserToDTO(saved);
    }

    private UserResponseDTO mapUserToDTO(AppUser user) {
        return UserResponseDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .roles(user.getRoles().stream().map(Role::getName).collect(Collectors.toList()))
                .fechaHoraBaja(user.getFechaHoraBaja())
                .idEmpresa(user.getEmpresa() != null ? user.getEmpresa().getIdEmpresa() : null)
                .nombreEmpresa(user.getEmpresa() != null ? user.getEmpresa().getRazonSocialEmpresa() : null)
                .build();
    }

    @Transactional(readOnly = true)
    public EmpresaResponseDTO getMyCompany(String currentUsername) {
        AppUser user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado: " + currentUsername));
        if (user.getEmpresa() == null) {
            throw new RuntimeException("El usuario no tiene una empresa asignada.");
        }
        return mapToDTO(user.getEmpresa());
    }

    @Transactional(readOnly = true)
    public List<UserResponseDTO> getMyCompanyUsers(String currentUsername) {
        AppUser user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado: " + currentUsername));
        if (user.getEmpresa() == null) {
            throw new RuntimeException("El usuario no tiene una empresa asignada.");
        }
        return getCompanyUsers(user.getEmpresa().getIdEmpresa());
    }

    @Transactional
    public UserResponseDTO createMyCompanyUser(CreateCompanyUserDTO dto, String currentUsername) {
        AppUser user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado: " + currentUsername));
        if (user.getEmpresa() == null) {
            throw new RuntimeException("El usuario no tiene una empresa asignada.");
        }
        return createCompanyUser(user.getEmpresa().getIdEmpresa(), dto, currentUsername);
    }

    @Transactional
    public UserResponseDTO toggleMyCompanyUserStatus(Long userId, String currentUsername) {
        AppUser user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado: " + currentUsername));
        if (user.getEmpresa() == null) {
            throw new RuntimeException("El usuario no tiene una empresa asignada.");
        }
        return toggleCompanyUserStatus(user.getEmpresa().getIdEmpresa(), userId);
    }

    public EmpresaResponseDTO mapToDTO(Empresa empresa) {
        if (empresa == null) return null;
        return EmpresaResponseDTO.builder()
                .idEmpresa(empresa.getIdEmpresa())
                .razonSocialEmpresa(empresa.getRazonSocialEmpresa())
                .nombreComercial(empresa.getNombreComercial())
                .mailEmpresa(empresa.getMailEmpresa())
                .cuitEmpresa(empresa.getCuitEmpresa())
                .fechaAltaEmpresa(empresa.getFechaAltaEmpresa())
                .fechaBajaEmpresa(empresa.getFechaBajaEmpresa())
                .activo(empresa.getFechaBajaEmpresa() == null)
                .build();
    }
}
