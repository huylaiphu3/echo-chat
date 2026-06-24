# Multi-service Spring Boot Dockerfile
# Usage: docker build --build-arg SERVICE_NAME=auth-service .

FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /workspace

# Copy all poms first to leverage layer caching
COPY pom.xml .
COPY echo-chat-common/pom.xml echo-chat-common/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY chat-service/pom.xml chat-service/pom.xml
COPY message-service/pom.xml message-service/pom.xml
COPY notification-service/pom.xml notification-service/pom.xml

# Resolve dependencies (fails silently if sources not yet present)
RUN mvn -B dependency:go-offline 2>/dev/null || true

# Copy all sources and build
COPY . .
RUN mvn clean package -DskipTests -B

# ─── Runtime stage ────────────────────────────────────────────────────────────
ARG SERVICE_NAME
FROM eclipse-temurin:17-jre-jammy
ARG SERVICE_NAME
COPY --from=builder /workspace/${SERVICE_NAME}/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
