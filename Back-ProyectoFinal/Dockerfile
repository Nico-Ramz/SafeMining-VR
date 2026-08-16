# Etapa 1: Build (Compilación usando Gradle)
FROM gradle:8-jdk17-alpine AS build
WORKDIR /app
# Copiamos los archivos de configuración de Gradle para aprovechar la caché de capas
COPY settings.gradle build.gradle ./
# Descargamos dependencias
RUN gradle dependencies --no-daemon

# Copiamos el código fuente y compilamos el proyecto
COPY src ./src
RUN gradle build -x test --no-daemon

# Etapa 2: Producción (Imagen final liviana)
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
# Copiamos el JAR generado en la etapa anterior
COPY --from=build /app/build/libs/*.jar app_safeMining.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app_safeMining.jar"]
