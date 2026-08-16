package org.example.security.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "roles")
@Data
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Se recomienda guardar el rol con el prefijo "ROLE_", ej: "ROLE_ADMIN"
    @Column(unique = true, nullable = false)
    private String name;
    // Agrega la importación: import java.time.LocalDateTime;

    @Column(name = "fecha_hora_baja")
    private LocalDateTime fechaHoraBaja;
}