package org.example.security.audit;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.envers.DefaultRevisionEntity;
import org.hibernate.envers.RevisionEntity;

@Entity
@Table(name = "revinfo_custom") // Tabla global que guardará cada transacción de auditoría
@RevisionEntity(UserRevisionListener.class)
public class CustomRevisionEntity extends DefaultRevisionEntity {
    
    private String username;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
}
