# Etapa 1: compilación y empaquetado de la aplicación.
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn -B -ntp -DskipTests package

# Etapa 2: ejecución de la aplicación.
FROM eclipse-temurin:17-jre

WORKDIR /app

# Copia únicamente el artefacto ejecutable.
COPY --from=build /app/target/*.jar app.jar

# Ejecuta la aplicación sin privilegios de administrador.
USER 10001:10001

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]