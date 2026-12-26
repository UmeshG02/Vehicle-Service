# Multi-stage Dockerfile for AutoCare360 Spring Boot Backend
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S autocare && adduser -S autocare -G autocare
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
USER autocare
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health | grep -q "UP" || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
