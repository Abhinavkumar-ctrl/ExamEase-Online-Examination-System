# ==============================================================================
# ExamEase Multi-Stage Dockerfile
# Stage 1: Build executable Spring Boot JAR with Maven + JDK 17
# Stage 2: Run JAR on a lightweight Alpine JRE 17 image as a non-root user
# ==============================================================================

# --- Stage 1: Build stage ---
FROM maven:3.9.9-eclipse-temurin-17 AS builder

# Set working directory inside the builder container
WORKDIR /app

# Copy Maven descriptor first to maximize Docker layer caching of dependencies
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Copy application source code and package JAR (tests run in CI pipeline)
COPY src ./src
RUN mvn -B clean package -DskipTests

# --- Stage 2: Lightweight runtime stage ---
FROM eclipse-temurin:17-jre-alpine AS runtime

# Metadata labels
LABEL maintainer="ExamEase Team (24BECSE533)"
LABEL description="ExamEase Online Examination and Quiz Management System"

# Create a dedicated non-root user and group for container security
RUN addgroup -S spring && adduser -S spring -G spring

# Set runtime working directory
WORKDIR /app

# Copy ONLY the packaged executable JAR from the builder stage
COPY --from=builder /app/target/examease.jar /app/examease.jar
RUN chown spring:spring /app/examease.jar

# Switch to non-root user
USER spring:spring

# Runtime environment defaults (override via Docker Compose or -e flags)
ENV SERVER_PORT=8080 \
    SPRING_PROFILES_ACTIVE=docker \
    DB_HOST=mysql \
    DB_PORT=3306 \
    DB_NAME=examease \
    JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

# Expose Spring Boot HTTP port
EXPOSE 8080

# Bonus Requirement (+3 Marks): Container Health Check via Spring Boot Actuator
HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:${SERVER_PORT}/actuator/health || exit 1

# Launch the Spring Boot application
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/examease.jar"]
