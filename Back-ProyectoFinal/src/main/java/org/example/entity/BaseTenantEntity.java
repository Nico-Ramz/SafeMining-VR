package org.example.entity;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;
import lombok.Getter;
import lombok.Setter;
import org.example.security.tenant.TenantEntityListener;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import java.util.HashSet;
import java.util.Set;

@MappedSuperclass
@Getter
@Setter
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "tenantId", type = Long.class))
@Filter(name = "tenantFilter", condition = "id IN (SELECT e.entity_id FROM entity_empresas e WHERE e.empresa_id = :tenantId)")
@EntityListeners(TenantEntityListener.class)
@Audited
public abstract class BaseTenantEntity {
    
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "entity_empresas", joinColumns = @JoinColumn(name = "entity_id"))
    @Column(name = "empresa_id")
    private Set<Long> empresasIds = new HashSet<>();
}