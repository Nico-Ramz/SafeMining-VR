package org.example.security.repository;

import org.example.security.entity.RolPermiso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RolPermisoRepository extends JpaRepository<RolPermiso, Long> {

    Optional<RolPermiso> findByRoleIdAndPermisoId(Long roleId, Long permisoId);

    List<RolPermiso> findByRoleIdAndFechaBajaRolPermisoIsNull(Long roleId);
    
    List<RolPermiso> findByRoleIdInAndFechaBajaRolPermisoIsNull(List<Long> roleIds);

    List<RolPermiso> findByRoleId(Long roleId);

    List<RolPermiso> findByPermisoIdAndFechaBajaRolPermisoIsNull(Long permisoId);

    List<RolPermiso> findByPermisoId(Long permisoId);

    boolean existsByPermisoIdAndFechaBajaRolPermisoIsNull(Long permisoId);
}
