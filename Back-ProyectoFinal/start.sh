#!/bin/bash

if [ -z "$1" ]; then
    echo "¿Cómo deseas levantar los servicios?"
    echo "1) Todo en Docker (Base de datos + Backend en contenedores)"
    echo "2) Modo Local (Base de datos en Docker + Backend local con Gradle)"
    echo "3) Cancelar"
    read -p "Selecciona una opción [1-3]: " OPCION
else
    # Permite seguir usando argumentos si así lo prefiere ("local", "1", etc.)
    OPCION=$1
fi

case $OPCION in
    1|docker)
        echo "Levantando la base de datos (PostgreSQL) y el backend con Docker Compose..."
        docker compose up -d --build
        echo "¡Servicios levantados exitosamente!"
        echo "El backend estará disponible en http://localhost:8080"
        ;;
    2|local)
        echo "Levantando SOLO la base de datos (PostgreSQL) con Docker..."
        docker compose up -d db
        echo "Base de datos levantada exitosamente en localhost:5432."
        
        echo "Levantando el backend de forma local..."
        export DB_URL=jdbc:postgresql://localhost:5432/generic_db
        export DB_USER=admin
        export DB_PASSWORD=adminpassword
        export JWT_TOKEN=mi_clave_secreta_super_segura_para_el_template_12345
        export JWT_TIME=86400000
        
        if [ -f "./gradlew" ]; then
            ./gradlew bootRun
        else
            gradle bootRun
        fi
        ;;
    3|salir|cancelar)
        echo "Operación cancelada."
        exit 0
        ;;
    *)
        echo "Opción inválida. Por favor intenta de nuevo."
        exit 1
        ;;
esac
