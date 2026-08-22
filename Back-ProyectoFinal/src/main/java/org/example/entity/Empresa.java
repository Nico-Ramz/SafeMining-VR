package org.example.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import java.util.Map;

@Entity
@Table(name = "empresas")
@Data
@FilterDef(name = "empresaFilter", parameters = @ParamDef(name = "tenantId", type = Long.class))
@Filter(name = "empresaFilter", condition = "id = :tenantId")
public class Empresa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String nombre;

    @Convert(converter = JsonToMapConverter.class)
    @Column(name = "configuracion", columnDefinition = "text")
    private Map<String, Object> configuracion;
}