import os
import re

# 1. Update AppUser to have ManyToOne with Empresa
app_user_path = "src/main/java/org/example/security/entity/AppUser.java"
with open(app_user_path, "r") as f:
    content = f.read()

# Replace Long empresaId with Empresa empresa
content = re.sub(r'@Column\(name = "empresa_id"\)\n\s*private Long empresaId;', 
                 '@ManyToOne(fetch = jakarta.persistence.FetchType.EAGER)\n    @JoinColumn(name = "empresa_id")\n    private org.example.entity.Empresa empresa;', 
                 content)

with open(app_user_path, "w") as f:
    f.write(content)

# 2. Update TenantUserService to use user.getEmpresa().getId()
tenant_user_service_path = "src/main/java/org/example/security/tenant/TenantUserService.java"
with open(tenant_user_service_path, "r") as f:
    content = f.read()

content = content.replace("user.getEmpresaId()", "user.getEmpresa() != null ? user.getEmpresa().getId() : null")

with open(tenant_user_service_path, "w") as f:
    f.write(content)

# 3. Update SingleTenantEntityListener to use setEmpresa
single_tenant_listener_path = "src/main/java/org/example/security/tenant/SingleTenantEntityListener.java"
with open(single_tenant_listener_path, "r") as f:
    content = f.read()

content = content.replace("user.setEmpresaId(readTenantId);", "org.example.entity.Empresa e = new org.example.entity.Empresa();\n                e.setId(readTenantId);\n                user.setEmpresa(e);")
content = content.replace("user.setEmpresaId(targets.get(0));", "org.example.entity.Empresa e = new org.example.entity.Empresa();\n                    e.setId(targets.get(0));\n                    user.setEmpresa(e);")

with open(single_tenant_listener_path, "w") as f:
    f.write(content)

# 4. Update HibernateFilterAspect to intercept at the service level AND repository level, 
# and use @Transactional to ensure a session exists if it intercepts a controller? No, better to 
# make the aspect apply inside the transaction. Or just enable it directly.
aspect_path = "src/main/java/org/example/security/tenant/HibernateFilterAspect.java"
with open(aspect_path, "r") as f:
    content = f.read()

# Change pointcut to intercept anything in repository or service
content = content.replace('"execution(* org.springframework.data.repository.Repository+.*(..))"', 
                          '"execution(* org.springframework.data.repository.Repository+.*(..)) || execution(* org.example.service..*.*(..))"')

# Also add a log to check if it's running
if "import org.slf4j.Logger;" not in content:
    content = content.replace("public class HibernateFilterAspect {", 
                              "import org.slf4j.Logger;\nimport org.slf4j.LoggerFactory;\n\npublic class HibernateFilterAspect {\n    private static final Logger logger = LoggerFactory.getLogger(HibernateFilterAspect.class);")
    content = content.replace("if (tenantId != null) { // NO ES ADMIN", 
                              "if (tenantId != null) { // NO ES ADMIN\n            logger.debug(\"Enabling tenant filters for tenantId: {}\", tenantId);")
    content = content.replace("public void enableTenantFilter() {", 
                              "public void enableTenantFilter() {\n        logger.debug(\"HibernateFilterAspect triggered.\");")

with open(aspect_path, "w") as f:
    f.write(content)

print("Fixes applied.")
