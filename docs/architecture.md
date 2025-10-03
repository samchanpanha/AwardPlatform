# Award Platform Architecture Guide

## Overview

The Award Platform is a microservices-based application designed to manage employee awards, recognition, and points systems. This document outlines the architectural decisions, design patterns, and implementation details.

## System Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                          API Gateway                            │
│                    (Spring Cloud Gateway)                      │
├─────────────────────────────────────────────────────────────────┤
│  ┌───────────────┐ ┌───────────────┐ ┌───────────────┐         │
│  │  Auth Service │ │  User Service │ │ Award Service │         │
│  │   (Port 8081) │ │   (Port 8082) │ │   (Port 8083) │         │
│  └───────────────┘ └───────────────┘ └───────────────┘         │
├─────────────────────────────────────────────────────────────────┤
│              Service Discovery (Eureka Server)                  │
├─────────────────────────────────────────────────────────────────┤
│  ┌───────────────┐ ┌───────────────┐ ┌───────────────┐         │
│  │     MySQL     │ │     Redis     │ │    Consul     │         │
│  │   Database    │ │     Cache     │ │   Examples    │         │
│  └───────────────┘ └───────────────┘ └───────────────┘         │
└─────────────────────────────────────────────────────────────────┘
```

### Microservices Design

#### 1. API Gateway Service
- **Technology**: Spring Cloud Gateway
- **Port**: 8080
- **Responsibilities**:
  - Request routing and load balancing
  - JWT authentication and authorization
  - Rate limiting and request throttling
  - CORS handling
  - Request/response transformation
  - Circuit breaking

#### 2. Auth Service
- **Technology**: Spring Boot 3.2+
- **Port**: 8081
- **Responsibilities**:
  - User authentication (JWT)
  - User registration
  - Password management
  - Token refresh and validation
  - Role-based access control

#### 3. User Service
- **Technology**: Spring Boot 3.2+
- **Port**: 8082
- **Responsibilities**:
  - User CRUD operations
  - Role and permission management
  - User search and filtering
  - User statistics and reporting
  - Department and organization management

#### 4. Award Service
- **Technology**: Spring Boot 3.2+
- **Port**: 8083
- **Responsibilities**:
  - Award CRUD operations
  - Award claiming and redemption
  - Points management
  - Email notifications
  - Award expiration handling
  - Award analytics

#### 5. Eureka Server
- **Technology**: Spring Cloud Netflix Eureka
- **Port**: 8761
- **Responsibilities**:
  - Service registration and discovery
  - Health monitoring
  - Load balancer integration

## Data Architecture

### Database Design

#### User Management Schema
```sql
-- Users table (Auth Service)
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    first_name VARCHAR(50) NOT NULL,
    last_name VARCHAR(50) NOT NULL,
    phone_number VARCHAR(20),
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- User roles and permissions (User Service)
CREATE TABLE user_roles (
    user_id BIGINT,
    role VARCHAR(50),
    PRIMARY KEY (user_id, role),
    FOREIGN KEY (user_id) REFERENCES users(id)
);
```

#### Award Management Schema
```sql
-- Awards table (Award Service)
CREATE TABLE awards (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    award_type ENUM('MONETARY', 'POINTS', 'PHYSICAL_ITEM', 'DIGITAL_ITEM', 'RECOGNITION') NOT NULL,
    monetary_value DECIMAL(15,2),
    currency VARCHAR(3),
    points_value INT,
    category VARCHAR(50) NOT NULL,
    user_id BIGINT NOT NULL,
    status ENUM('ACTIVE', 'CLAIMED', 'EXPIRED', 'CANCELLED') NOT NULL,
    awarded_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP,
    claimed_at TIMESTAMP,
    awarded_by VARCHAR(100),
    claimed_by VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
```

### Caching Strategy

#### Redis Usage
- **Session Storage**: JWT tokens and user sessions
- **Service Discovery Cache**: Eureka service instances
- **Application Cache**: Frequently accessed data
- **Rate Limiting**: Request throttling data

#### Cache Configuration
```yaml
spring:
  redis:
    host: ${REDIS_HOST:localhost}
    port: ${REDIS_PORT:6379}
    password: ${REDIS_PASSWORD:}
    database: 0
    timeout: 2000ms
    jedis:
      pool:
        max-active: 20
        max-idle: 10
        min-idle: 5
```

## Security Architecture

### Authentication Flow

```
┌─────────────┐    ┌─────────────┐    ┌─────────────┐
│   Client    │───▶│ API Gateway │───▶│ Auth Service│
│             │    │             │    │             │
│  Request    │◀───│   Validate  │◀───│  Generate   │
│  + Token     │    │   JWT Token │    │   JWT Token │
└─────────────┘    └─────────────┘    └─────────────┘
```

### JWT Token Structure
```json
{
  "iss": "award-platform",
  "sub": "username",
  "aud": "award-platform-users",
  "exp": 1640995200,
  "iat": 1640991600,
  "role": "USER",
  "userId": 123
}
```

### Security Measures
- **Password Hashing**: BCrypt with salt rounds
- **Token Expiration**: Configurable JWT expiration
- **Rate Limiting**: Per-client request throttling
- **Input Validation**: JSR-303 Bean Validation
- **CORS Protection**: Configurable cross-origin policies

## Service Communication

### Inter-Service Communication

#### RESTful APIs
- **Protocol**: HTTP/1.1 and HTTP/2
- **Format**: JSON (application/json)
- **Authentication**: Service-to-service tokens
- **Timeout**: 5 seconds default

#### Service Discovery
- **Primary**: Netflix Eureka (Java services)
- **Alternative**: HashiCorp Consul (examples)
- **Health Checks**: HTTP-based health endpoints

### Circuit Breaker Pattern

#### Resilience4j Configuration
```yaml
resilience4j:
  circuitbreaker:
    instances:
      user-service:
        failure-rate-threshold: 50
        wait-duration-in-open-state: 10000ms
        sliding-window-size: 10
        minimum-number-of-calls: 5
```

## Deployment Architecture

### Container Strategy

#### Multi-Stage Docker Builds
```dockerfile
# Build stage
FROM openjdk:17-jdk-alpine AS builder
WORKDIR /app
COPY . .
RUN mvn clean package -DskipTests

# Runtime stage
FROM openjdk:17-jre-alpine
RUN addgroup -g 1001 appuser && adduser -S appuser -u 1001
COPY --from=builder /app/target/*.jar app.jar
USER appuser
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
```

### Kubernetes Deployment

#### Namespace Organization
```yaml
apiVersion: v1
kind: Namespace
metadata:
  name: award-platform
  labels:
    app: award-platform
    environment: production
```

#### Resource Management
- **Requests/Limits**: CPU and memory allocation
- **Health Checks**: Liveness and readiness probes
- **Horizontal Pod Autoscaling**: Based on CPU/memory metrics
- **Persistent Volumes**: Database and logs storage

## Monitoring and Observability

### Metrics Collection

#### Prometheus Metrics
- **JVM Metrics**: Memory, GC, threads
- **HTTP Metrics**: Request duration, status codes
- **Business Metrics**: Awards created, users registered
- **Custom Metrics**: Service-specific KPIs

#### Grafana Dashboards
- **Service Health**: Overall system status
- **Performance**: Response times and throughput
- **Business Metrics**: Award statistics and trends
- **Error Tracking**: Error rates and patterns

### Logging Strategy

#### Structured Logging
```json
{
  "timestamp": "2023-12-07T10:30:00Z",
  "level": "INFO",
  "service": "auth-service",
  "correlationId": "abc-123-def-456",
  "message": "User login successful",
  "userId": 123,
  "username": "testuser",
  "ip": "192.168.1.1",
  "userAgent": "Mozilla/5.0...",
  "duration": 150
}
```

#### Log Aggregation
- **Centralized Logging**: ELK Stack or similar
- **Log Rotation**: Daily rotation with retention policies
- **Log Levels**: Configurable per environment

## Scalability Considerations

### Horizontal Scaling
- **Stateless Services**: All services are stateless
- **Load Balancing**: Kubernetes services and ingress
- **Database Scaling**: Read replicas for read-heavy operations
- **Cache Clustering**: Redis cluster for high availability

### Performance Optimization
- **Database Indexing**: Optimized queries and indexes
- **Caching Strategy**: Multi-level caching (CDN, Redis, Application)
- **Connection Pooling**: HikariCP for database connections
- **Asynchronous Processing**: Event-driven architecture where applicable

## Development Workflow

### Code Organization

#### Package Structure
```
com.award.platform
├── common/              # Shared DTOs, entities, utilities
├── auth/               # Authentication service
├── user/               # User management service
├── award/              # Award management service
├── gateway/            # API gateway
└── eureka/             # Service discovery
```

### Testing Strategy

#### Unit Tests
- **Coverage**: >80% code coverage
- **Mocking**: Mockito for external dependencies
- **Isolation**: Independent test execution

#### Integration Tests
- **TestContainers**: MySQL and Redis containers
- **Service Integration**: End-to-end service testing
- **Database Tests**: Repository and service layer testing

#### Performance Tests
- **Load Testing**: JMeter or Artillery
- **Stress Testing**: Maximum capacity validation
- **Volume Testing**: Large dataset handling

## Technology Choices and Rationale

### Spring Boot 3.2+
- **Latest Features**: Virtual threads, improved performance
- **Long-term Support**: LTS version stability
- **Ecosystem**: Rich plugin and starter ecosystem

### Spring Cloud 2023.0.0
- **Microservices Tools**: Complete microservices toolkit
- **Cloud Native**: Kubernetes-native configurations
- **Standardization**: Industry-standard patterns

### MySQL 8.0
- **ACID Compliance**: Transactional consistency
- **Performance**: Optimized for read/write workloads
- **Ecosystem**: Rich tooling and community support

### Redis 7
- **Performance**: In-memory data structures
- **Persistence**: Data durability options
- **Scalability**: Clustering and replication support

## Future Enhancements

### Planned Features
1. **Event-Driven Architecture**: Apache Kafka integration
2. **API Rate Limiting**: Advanced throttling strategies
3. **Multi-tenancy**: Organization-based data isolation
4. **Real-time Notifications**: WebSocket integration
5. **Mobile API**: Dedicated mobile endpoints

### Scalability Improvements
1. **Service Mesh**: Istio implementation
2. **Database Sharding**: Horizontal database partitioning
3. **CDN Integration**: Static asset optimization
4. **Edge Computing**: Global traffic distribution

## Troubleshooting

### Common Issues

#### Service Discovery Problems
- **Symptom**: Services cannot find each other
- **Solution**: Check Eureka server logs and service registration status
- **Prevention**: Implement proper health checks and startup dependencies

#### Database Connection Issues
- **Symptom**: Services fail to start or respond slowly
- **Solution**: Verify database credentials and network connectivity
- **Prevention**: Use connection pooling and retry logic

#### JWT Token Issues
- **Symptom**: Authentication failures
- **Solution**: Check token expiration and secret key consistency
- **Prevention**: Implement token refresh mechanisms

## Conclusion

This architecture provides a solid foundation for a scalable, maintainable, and reliable award management platform. The microservices design allows for independent deployment and scaling, while the comprehensive monitoring and security measures ensure production readiness.

For questions or contributions, please refer to the main README.md file or contact the development team.