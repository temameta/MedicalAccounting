# syntax=docker/dockerfile:1

# Build stage: backend + React frontend (frontend-maven-plugin builds the web module).
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY . .
RUN mvn -B -DskipTests clean package

# Runtime stage: only the JRE and the executable jar.
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

RUN groupadd --system app \
    && useradd --system --gid app --home-dir /app --shell /usr/sbin/nologin app

COPY --from=build --chown=app:app \
    /workspace/medical-accounting-app/target/medical-accounting-app-0.0.1-SNAPSHOT.jar \
    /app/app.jar

USER app
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
