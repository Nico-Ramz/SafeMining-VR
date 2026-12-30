package org.example.repository;

import org.example.entity.Notificaciones;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificacionesRepository extends JpaRepository<Notificaciones, Long> {
    List<Notificaciones> findByUsuarioIdOrderByFechaNotificacionDesc(Long usuarioId);
    List<Notificaciones> findByProgramaIdProgramaOrderByFechaNotificacionDesc(Long idPrograma);
    
    long countByUsuarioIdAndLeidaFalse(Long usuarioId);

    @Modifying
    @Query("UPDATE Notificaciones n SET n.leida = true WHERE n.usuario.id = :usuarioId")
    void marcarTodasComoLeidas(@Param("usuarioId") Long usuarioId);
}
