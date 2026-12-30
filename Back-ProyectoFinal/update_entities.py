import os
import re

files = [
    "src/main/java/org/example/entity/Examen.java",
    "src/main/java/org/example/entity/IntentoExamenCapacitado.java",
    "src/main/java/org/example/entity/OpcionPregunta.java",
    "src/main/java/org/example/entity/BaseTenantEntity.java",
    "src/main/java/org/example/entity/ProgramaExamen.java",
    "src/main/java/org/example/entity/Empresa.java",
    "src/main/java/org/example/entity/ExamenPregunta.java",
    "src/main/java/org/example/entity/Pregunta.java",
    "src/main/java/org/example/security/entity/UsuarioRol.java",
    "src/main/java/org/example/security/entity/RolPermiso.java",
    "src/main/java/org/example/security/entity/FrontendPath.java",
    "src/main/java/org/example/security/entity/Endpoint.java",
    "src/main/java/org/example/security/entity/Role.java",
    "src/main/java/org/example/security/entity/PermisoEndpoint.java",
    "src/main/java/org/example/security/entity/Permiso.java",
    "src/main/java/org/example/security/entity/AppUser.java"
]

for filepath in files:
    with open(filepath, 'r') as f:
        content = f.read()

    # Skip if already audited
    if '@Audited' in content:
        continue

    # Insert import
    import_statement = "import org.hibernate.envers.Audited;\n"
    content = re.sub(r'(import .*;\n)', r'\1' + import_statement, content, count=1)

    # Insert @Audited annotation before public class or public abstract class
    content = re.sub(r'(public (abstract )?class )', r'@Audited\n\1', content)

    with open(filepath, 'w') as f:
        f.write(content)

print("Entities updated successfully.")
