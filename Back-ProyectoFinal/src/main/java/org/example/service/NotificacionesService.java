package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.dto.NotificacionResponseDTO;
import org.example.entity.Notificaciones;
import org.example.entity.Programa;
import org.example.security.entity.AppUser;
import org.example.repository.NotificacionesRepository;
import org.example.security.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificacionesService {

    private final NotificacionesRepository notificacionesRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<NotificacionResponseDTO> obtenerMisNotificaciones(String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado: " + username));

        List<Notificaciones> lista = notificacionesRepository.findByUsuarioIdOrderByFechaNotificacionDesc(user.getId());
        return lista.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public long contarNoLeidas(String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado: " + username));
        return notificacionesRepository.countByUsuarioIdAndLeidaFalse(user.getId());
    }

    @Transactional
    public NotificacionResponseDTO marcarComoLeida(Long idNotificacion, String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado: " + username));

        Notificaciones notif = notificacionesRepository.findById(idNotificacion)
                .orElseThrow(() -> new IllegalArgumentException("Notificación no encontrada: " + idNotificacion));

        boolean isAdmin = user.getRoles().stream().anyMatch(r -> "ROLE_ADMIN".equalsIgnoreCase(r.getName()));
        if (!isAdmin && !notif.getUsuario().getId().equals(user.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("No tiene permisos para modificar esta notificación");
        }

        notif.setLeida(true);
        Notificaciones guardada = notificacionesRepository.save(notif);
        return mapToDTO(guardada);
    }

    @Transactional
    public void marcarTodasComoLeidas(String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado: " + username));
        notificacionesRepository.marcarTodasComoLeidas(user.getId());
    }

    @Transactional
    public Notificaciones crearNotificacion(AppUser usuario, Programa programa, String titulo, String descripcion, String link) {
        Notificaciones notif = Notificaciones.builder()
                .usuario(usuario)
                .programa(programa)
                .tituloN(titulo)
                .descripcionN(descripcion)
                .link(link)
                .fechaNotificacion(LocalDateTime.now())
                .leida(false)
                .build();
        return notificacionesRepository.save(notif);
    }

    private NotificacionResponseDTO mapToDTO(Notificaciones n) {
        return NotificacionResponseDTO.builder()
                .id(n.getIdNotificacion())
                .titulo(n.getTituloN())
                .descripcion(n.getDescripcionN())
                .fechaNotificacion(n.getFechaNotificacion())
                .leida(n.getLeida() != null ? n.getLeida() : false)
                .link(n.getLink())
                .programaId(n.getPrograma() != null ? n.getPrograma().getIdPrograma() : null)
                .programaNombre(n.getPrograma() != null ? n.getPrograma().getNombrePrograma() : null)
                .build();
    }
}

