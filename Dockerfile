##
# Multi-stage Dockerfile for building and running the IDaaS + S3 integration
# application. The first stage uses Maven to build the Spring Boot JAR,
# and the second stage packages the JAR into a slim JRE image.
##

# ----------- Build Stage -----------
FROM maven:3.9.6-eclipse-temurin-17 AS builder
WORKDIR /workspace

COPY pom.xml .
# Preload dependencies (optional, speeds up builds in CI)
RUN mvn -q -B dependency:go-offline

COPY src ./src
RUN mvn -q -B package -DskipTests

# ----------- Runtime Stage -----------
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

# Copy the JAR from the builder stage
COPY --from=builder /workspace/target/idass-s3-project-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

# Default command; relies on the issuer and AWS configuration to be provided
# via environment variables or application.yml
ENTRYPOINT ["java", "-jar", "app.jar"]