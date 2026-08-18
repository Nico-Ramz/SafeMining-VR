#!/bin/bash
echo "Deteniendo los contenedores de Docker (Base de datos y/o backend)..."
docker compose down
echo "¡Servicios detenidos exitosamente!"
