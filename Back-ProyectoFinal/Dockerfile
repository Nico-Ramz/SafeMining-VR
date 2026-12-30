# syntax=docker/dockerfile:1
# Etapa 1: Build (Compilación usando Gradle)
FROM gradle:8-jdk17 AS build
WORKDIR /app
# Copiamos la configuración y el código fuente
COPY settings.gradle build.gradle ./
COPY src ./src
# Usamos un volumen de caché de BuildKit para persistir ~/.gradle entre builds (¡igual que en local!)
RUN --mount=type=cache,target=/home/gradle/.gradle \
    gradle bootJar -x test --no-daemon --parallel --build-cache

# Etapa 2: Producción (Imagen final liviana)
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
# Copiamos el JAR generado en la etapa anterior
COPY --from=build /app/build/libs/app_safeMining.jar app_safeMining.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app_safeMining.jar"]
