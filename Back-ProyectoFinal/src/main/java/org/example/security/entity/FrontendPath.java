package org.example.security.entity;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "frontend_paths")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Audited
public class FrontendPath {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String label;

    @Column(nullable = false, unique = true)
    private String url;

    @Column(name = "icon_name")
    private String iconName;

    @Column(nullable = false)
    private Integer orden;
}
