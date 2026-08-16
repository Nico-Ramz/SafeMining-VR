#!/bin/bash
echo "Levantando la base de datos (PostgreSQL) y el backend..."
docker compose up -d --build
echo "¡Servicios levantados exitosamente!"
echo "El backend estará disponible en http://localhost:8080"
