# Multi-stage build for Java services
FROM openjdk:17-jdk-alpine AS builder

WORKDIR /app

# Copy Maven files
COPY java-backend/pom.xml java-backend/common/pom.xml ./
COPY java-backend/common/pom.xml common/
COPY java-backend/auth-service/pom.xml auth-service/
COPY java-backend/user-service/pom.xml user-service/
COPY java-backend/award-service/pom.xml award-service/
COPY java-backend/api-gateway/pom.xml api-gateway/
COPY java-backend/eureka-server/pom.xml eureka-server/

# Copy source code
COPY java-backend/common/src common/src
COPY java-backend/auth-service/src auth-service/src
COPY java-backend/user-service/src user-service/src
COPY java-backend/award-service/src award-service/src
COPY java-backend/api-gateway/src api-gateway/src
COPY java-backend/eureka-server/src eureka-server/src

# Build the application
RUN apk add --no-cache maven && \
    mvn clean package -DskipTests

# Runtime stage
FROM openjdk:17-jre-alpine

WORKDIR /app

# Create non-root user
RUN addgroup -g 1001 -S appuser && \
    adduser -S appuser -u 1001

# Copy the built JAR file
COPY --from=builder /app/auth-service/target/*.jar app.jar

# Create logs directory
RUN mkdir -p /app/logs && \
    chown -R appuser:appuser /app

USER appuser

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

EXPOSE 8080

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]