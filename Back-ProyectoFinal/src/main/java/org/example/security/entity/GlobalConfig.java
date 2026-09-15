package org.example.security.entity;

import jakarta.persistence.*;
import org.example.entity.BaseTenantEntity;
import org.hibernate.envers.Audited;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "global_config")
@Audited
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GlobalConfig extends BaseTenantEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer jwtDurationMinutes;

    @Column(nullable = false)
    private Integer maxLoginAttempts;

    @Column(nullable = false)
    private Integer lockDurationMinutes;
}
