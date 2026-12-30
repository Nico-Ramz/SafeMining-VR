package org.example.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.security.entity.AppUser;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Entity
@Table(name = "usuario_programa_archivado", uniqueConstraints = {
        @UniqueConstraint(name = "uk_usuario_programa_archivado", columnNames = {"usuario_id", "programa_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class UsuarioProgramaArchivado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario_programa_archivado")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private AppUser usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "programa_id", nullable = false)
    private Programa programa;

    @Column(name = "fecha_archivado", nullable = false)
    private LocalDateTime fechaArchivado;
}
