# Award Platform

A comprehensive, production-ready microservices-based award management platform built with Spring Boot, Spring Cloud, and modern DevOps practices.

## 🚀 Features

- **Microservices Architecture**: Modular, scalable services with independent deployment
- **Service Discovery**: Eureka server for dynamic service registration and discovery
- **API Gateway**: Spring Cloud Gateway with JWT authentication and rate limiting
- **Authentication & Authorization**: JWT-based security with role-based access control
- **Award Management**: Complete CRUD operations for awards with multiple types (monetary, points, physical, digital)
- **User Management**: Comprehensive user management with roles and permissions
- **Email Notifications**: Automated email notifications for awards and claims
- **Monitoring & Observability**: Prometheus metrics, Grafana dashboards, and structured logging
- **Containerization**: Docker support with multi-stage builds and security best practices
- **Orchestration**: Kubernetes deployment configurations with health checks and auto-scaling
- **Service Mesh Ready**: Compatible with Istio and other service mesh solutions

## 🏗️ Architecture

```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   API Gateway   │    │   Eureka Server │    │     Consul      │
│   (Port: 8080)  │◄──►│  (Port: 8761)   │    │   (Port: 8500)  │
└─────────────────┘    └─────────────────┘    └─────────────────┘
         │                        │
         ▼                        ▼
┌─────────────────┐    ┌─────────────────┐
│   Auth Service  │    │   User Service  │
│   (Port: 8081)  │    │   (Port: 8082)  │
└─────────────────┘    └─────────────────┘
         │                        │
         ▼                        ▼
┌─────────────────┐    ┌─────────────────┐
│  Award Service  │    │     Redis       │
│   (Port: 8083)  │    │   (Port: 6379)  │
└─────────────────┘    └─────────────────┘
         │
         ▼
┌─────────────────┐
│     MySQL       │
│  (Port: 3306)   │
└─────────────────┘
```

## 🛠️ Technology Stack

### Backend
- **Java 17**: Modern Java LTS version
- **Spring Boot 3.2+**: Latest Spring Boot with virtual threads support
- **Spring Cloud 2023.0.0**: Microservices ecosystem
- **Spring Security**: Authentication and authorization
- **JWT**: Token-based authentication
- **MyBatis**: Database mapping (Award Service)
- **JPA/Hibernate**: ORM for other services

### Infrastructure & DevOps
- **Docker**: Containerization
- **Kubernetes**: Container orchestration
- **MySQL 8.0**: Primary database
- **Redis 7**: Caching and session storage
- **Eureka**: Service discovery (Java services)
- **Consul**: Service discovery (Node.js/Python examples)

### Monitoring & Observability
- **Prometheus**: Metrics collection
- **Grafana**: Visualization and dashboards
- **Spring Boot Actuator**: Application monitoring
- **Structured Logging**: JSON logging with correlation IDs

### Development Tools
- **Maven**: Dependency management
- **Git**: Version control
- **Docker Compose**: Local development environment

## 🚀 Quick Start

### Prerequisites

- **Java 17+**
- **Docker & Docker Compose**
- **Maven 3.8+**
- **Node.js 18+** (for Node.js examples)
- **Python 3.9+** (for Python examples)
- **kubectl** (for Kubernetes deployment)

### Local Development with Docker Compose

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd award-platform
   ```

2. **Start the infrastructure services**
   ```bash
   cd deployment/docker
   docker-compose up -d mysql redis eureka-server consul
   ```

3. **Build and start the Java services**
   ```bash
   # Build the services
   mvn clean package -DskipTests

   # Start the services
   docker-compose up -d api-gateway auth-service user-service award-service
   ```

4. **Verify the deployment**
   - API Gateway: http://localhost:8080
   - Eureka Dashboard: http://localhost:8761 (admin/admin123)
   - Consul UI: http://localhost:8500

### API Endpoints

#### Authentication
```bash
# Register a new user
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "email": "test@example.com",
    "password": "password123",
    "firstName": "Test",
    "lastName": "User"
  }'

# Login
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "password123"
  }'
```

#### Users
```bash
# Get all users (requires authentication)
curl -X GET http://localhost:8080/api/users \
  -H "Authorization: Bearer <your-jwt-token>"
```

#### Awards
```bash
# Create an award (requires authentication)
curl -X POST http://localhost:8080/api/awards \
  -H "Authorization: Bearer <your-jwt-token>" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Employee of the Month",
    "description": "Outstanding performance award",
    "type": "POINTS",
    "pointsValue": 100,
    "category": "Performance",
    "userId": 1
  }'
```

## 📁 Project Structure

```
AwardPlatform/
├── README.md                          # Project overview and documentation
├── docs/                              # Detailed documentation
│   ├── architecture.md               # Architecture decisions and diagrams
│   ├── troubleshooting.md            # Common issues and solutions
│   └── monitoring-setup.md           # Monitoring and alerting setup
├── java-backend/                      # Java microservices
│   ├── pom.xml                       # Parent POM configuration
│   ├── common/                       # Shared module (DTOs, entities, utils)
│   ├── auth-service/                 # Authentication microservice
│   ├── user-service/                 # User management microservice
│   ├── award-service/                # Award management microservice
│   ├── api-gateway/                  # API Gateway with routing and security
│   └── eureka-server/                # Service discovery server
├── node-consul/                      # Node.js Consul example
├── python-consul/                    # Python Consul example
├── deployment/                       # Deployment configurations
│   ├── k8s/                         # Kubernetes manifests
│   ├── docker/                      # Docker files and compose
│   └── scripts/                     # Deployment and utility scripts
└── tests/                           # Test suites
    ├── unit/                        # Unit tests
    ├── integration/                 # Integration tests
    └── e2e/                         # End-to-end tests
```

## 🔧 Configuration

### Environment Variables

Create a `.env` file in the root directory:

```bash
# Database Configuration
DB_HOST=localhost
DB_PORT=3306
DB_NAME=award_platform
DB_USERNAME=award_user
DB_PASSWORD=Award@123

# Redis Configuration
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_PASSWORD=AwardRedis@123

# JWT Configuration
JWT_SECRET=your-super-secret-jwt-key-here
JWT_EXPIRATION=86400

# Eureka Configuration
EUREKA_URL=http://localhost:8761/eureka
EUREKA_USERNAME=admin
EUREKA_PASSWORD=admin123

# Email Configuration (for notifications)
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your-email@gmail.com
MAIL_PASSWORD=your-app-password
```

### Application Profiles

- **docker**: Optimized for Docker deployment
- **kubernetes**: Optimized for Kubernetes deployment
- **development**: Development with hot reload
- **production**: Production-ready configuration

## 🔒 Security

- **JWT Authentication**: Stateless token-based authentication
- **Role-Based Access Control**: Admin, Manager, User roles
- **Rate Limiting**: Prevents API abuse
- **CORS Configuration**: Secure cross-origin requests
- **Input Validation**: Comprehensive input sanitization
- **SQL Injection Prevention**: Parameterized queries and JPA

## 📊 Monitoring

### Metrics Collection
- **Spring Boot Actuator**: Application metrics and health checks
- **Prometheus**: Metrics collection and storage
- **Grafana**: Visualization dashboards

### Logging
- **Structured Logging**: JSON format with correlation IDs
- **Log Aggregation**: Centralized logging setup
- **Error Tracking**: Comprehensive error reporting

### Health Checks
All services include health check endpoints:
- `/actuator/health` - Overall health
- `/api/*/health` - Service-specific health

## 🚢 Deployment

### Local Development
```bash
# Start all services
cd deployment/docker
docker-compose up -d

# View logs
docker-compose logs -f

# Stop services
docker-compose down
```

### Kubernetes Deployment
```bash
# Deploy to Kubernetes
kubectl apply -f deployment/k8s/namespace.yaml
kubectl apply -f deployment/k8s/mysql-deployment.yaml
kubectl apply -f deployment/k8s/redis-deployment.yaml
kubectl apply -f deployment/k8s/eureka-deployment.yaml
kubectl apply -f deployment/k8s/services-deployment.yaml
kubectl apply -f deployment/k8s/api-gateway-deployment.yaml

# Check deployment status
kubectl get pods -n award-platform
kubectl get services -n award-platform
```

### Production Considerations

1. **Security**: Update all default passwords and secrets
2. **SSL/TLS**: Configure proper certificates for production
3. **Scaling**: Adjust resource limits and replica counts
4. **Backup**: Setup database and persistent volume backups
5. **Monitoring**: Configure alerting and notification channels

## 🧪 Testing

### Unit Tests
```bash
mvn test
```

### Integration Tests
```bash
mvn verify -Pintegration-tests
```

### End-to-End Tests
```bash
# Using bash scripts
./tests/e2e/run-tests.sh

# Using Docker
docker run --network award-network award-e2e-tests
```

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

### Development Guidelines

- Follow the existing code style and conventions
- Write tests for new functionality
- Update documentation for API changes
- Ensure all tests pass before submitting PR
- Use meaningful commit messages

## 📚 Documentation

- [Architecture Guide](docs/architecture.md) - Detailed architecture decisions
- [API Documentation](docs/api-docs/) - OpenAPI/Swagger specifications
- [Troubleshooting Guide](docs/troubleshooting.md) - Common issues and solutions
- [Monitoring Setup](docs/monitoring-setup.md) - Prometheus/Grafana configuration

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🙏 Acknowledgments

- Spring Boot and Spring Cloud communities
- Netflix OSS for Eureka
- HashiCorp for Consul
- Docker and Kubernetes communities

## 📞 Support

For support and questions:
- Create an issue in the repository
- Contact the development team
- Check the troubleshooting guide

---

**Happy coding! 🎉**