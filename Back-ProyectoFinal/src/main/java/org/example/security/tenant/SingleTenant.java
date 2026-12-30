package org.example.security.tenant;

import org.example.entity.Empresa;

public interface SingleTenant {
    Empresa getEmpresa();
    void setEmpresa(Empresa empresa);
}
