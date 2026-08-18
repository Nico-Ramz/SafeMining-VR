#!/bin/bash
if [ -z "$1" ]; then
    echo "¿Qué deseas detener?"
    echo "1) Todo (Base de datos y/o backend en contenedores)"
    echo "2) Solo la Base de Datos"
    echo "3) Cancelar"
    read -p "Selecciona una opción [1-3]: " OPCION
else
    OPCION=$1
fi

case $OPCION in
    1|todo|all)
        echo "Deteniendo todos los contenedores de Docker (Base de datos y/o backend)..."
        docker compose down
        echo "¡Servicios detenidos exitosamente!"
        ;;
    2|db|database)
        echo "Deteniendo SOLO el contenedor de la base de datos..."
        docker compose stop db
        echo "¡Base de datos detenida exitosamente!"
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
