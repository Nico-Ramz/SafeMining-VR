package org.example.repository;

import org.example.entity.Notificaciones;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificacionesRepository extends JpaRepository<Notificaciones, Long> {
    List<Notificaciones> findByUsuarioIdOrderByFechaNotificacionDesc(Long usuarioId);
    List<Notificaciones> findByProgramaIdProgramaOrderByFechaNotificacionDesc(Long idPrograma);
}
