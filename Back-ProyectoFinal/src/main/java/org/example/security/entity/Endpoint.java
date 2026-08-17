package org.example.security.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "endpoints")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Endpoint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "metodo", length = 10, nullable = false)
    private String metodo;

    @Column(name = "path", nullable = false)
    private String path;

    @Column(name = "admin_only")
    private Boolean adminOnly;

    @Column(name = "descripcion")
    private String descripcion;
}
