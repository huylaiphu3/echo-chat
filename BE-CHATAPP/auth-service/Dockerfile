# syntax=docker/dockerfile:1.7

FROM maven:3.9.9-eclipse-temurin-17 AS build
MAINTAINER "> Huy Lai Phu <"
WORKDIR /build

COPY pom.xml .
COPY echo-chat-common/pom.xml echo-chat-common/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml

RUN mvn -B -ntp -pl auth-service -am dependency:go-offline

COPY echo-chat-common/src echo-chat-common/src
COPY auth-service/src auth-service/src

RUN mvn -B -ntp -pl auth-service -am clean package -DskipTests

FROM eclipse-temurin:17-jre-jammy AS runtime
WORKDIR /app

RUN groupadd --system spring && useradd --system --gid spring spring

COPY --from=build /build/auth-service/target/auth-service-0.0.1-SNAPSHOT.jar app.jar

ENV JAVA_OPTS=""

USER spring:spring

EXPOSE 8081

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Djava.security.egd=file:/dev/./urandom -jar /app/app.jar"]
