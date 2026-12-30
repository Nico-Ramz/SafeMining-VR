package org.example.security.tenant;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TenantInfo implements Serializable {
    private String username;
    private Long empresaId;
    private boolean isAdmin;
}