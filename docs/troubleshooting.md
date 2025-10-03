# Troubleshooting Guide

## Common Issues and Solutions

### 1. Service Startup Issues

#### Eureka Server Won't Start
**Symptoms**:
- Eureka server fails to start
- Port 8761 already in use
- Configuration errors

**Solutions**:
```bash
# Check if port is in use
netstat -tlnp | grep 8761
lsof -i :8761

# Kill process if necessary
kill -9 <PID>

# Check Eureka configuration
cat java-backend/eureka-server/src/main/resources/application.yml

# Verify Java version
java -version  # Should be 17+
```

**Prevention**:
- Use proper port management in docker-compose
- Implement health checks before starting dependent services

#### Microservices Fail to Register with Eureka
**Symptoms**:
- Services start but don't appear in Eureka dashboard
- Health check URLs return errors

**Solutions**:
```bash
# Check service logs
docker-compose logs auth-service

# Verify Eureka URL configuration
curl http://localhost:8761/eureka/apps

# Check service health endpoints
curl http://localhost:8081/actuator/health

# Verify network connectivity
docker network ls
docker network inspect award-platform_award-network
```

### 2. Database Connection Issues

#### MySQL Connection Failures
**Symptoms**:
- Services fail to start with database errors
- Connection timeout errors
- Authentication failures

**Solutions**:
```bash
# Check MySQL container status
docker-compose ps mysql

# View MySQL logs
docker-compose logs mysql

# Test database connectivity
docker-compose exec mysql mysql -u award_user -p award_platform

# Check database configuration in services
docker-compose exec auth-service env | grep DB_
```

**Common Fixes**:
- Ensure MySQL container is fully started before other services
- Verify database credentials in environment variables
- Check network connectivity between containers

#### Database Migration Issues
**Symptoms**:
- JPA/Hibernate errors during startup
- Table creation failures

**Solutions**:
```bash
# Check JPA configuration
cat java-backend/auth-service/src/main/resources/application.yml

# Verify database user permissions
docker-compose exec mysql mysql -u root -p -e "GRANT ALL PRIVILEGES ON award_platform.* TO 'award_user'@'%';"

# Manual schema validation
docker-compose exec mysql mysql -u award_user -p award_platform -e "SHOW TABLES;"
```

### 3. Authentication and JWT Issues

#### Token Generation Failures
**Symptoms**:
- Login requests fail
- JWT token creation errors

**Solutions**:
```bash
# Check JWT configuration
docker-compose exec auth-service env | grep JWT

# Verify JWT secret length (must be > 256 bits)
echo "your-secret-key" | wc -c  # Should be > 32

# Check user credentials
docker-compose exec mysql mysql -u award_user -p award_platform -e "SELECT id, username, enabled FROM users;"
```

#### Token Validation Errors
**Symptoms**:
- API requests fail with 401 Unauthorized
- Token expiration issues

**Solutions**:
```bash
# Test token validation
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/users/health

# Check token expiration
docker-compose exec auth-service env | grep JWT_EXPIRATION

# Verify API Gateway JWT filter configuration
cat java-backend/api-gateway/src/main/resources/application.yml
```

### 4. Service Discovery Issues

#### Services Cannot Find Each Other
**Symptoms**:
- Inter-service calls fail with connection errors
- Load balancer cannot resolve service names

**Solutions**:
```bash
# Check Eureka dashboard
open http://localhost:8761

# Verify service registration
curl http://localhost:8761/eureka/apps

# Check service-to-service communication
docker-compose exec auth-service curl http://user-service:8082/api/users/health

# Verify network aliases in docker-compose
docker-compose exec auth-service nslookup user-service
```

### 5. Redis Connection Issues

#### Cache Connection Failures
**Symptoms**:
- Redis connection timeout
- Session storage failures

**Solutions**:
```bash
# Check Redis container
docker-compose ps redis
docker-compose logs redis

# Test Redis connectivity
docker-compose exec redis redis-cli ping

# Verify Redis configuration
docker-compose exec auth-service env | grep REDIS
```

### 6. Docker and Container Issues

#### Container Startup Failures
**Symptoms**:
- Containers exit immediately after starting
- Port binding conflicts

**Solutions**:
```bash
# Check container logs
docker-compose logs <service-name>

# Verify port availability
docker-compose ps

# Check resource constraints
docker system df
docker stats

# Clean up unused resources
docker system prune -a
docker volume prune
```

#### Volume Permission Issues
**Symptoms**:
- File permission errors in containers
- Data persistence problems

**Solutions**:
```bash
# Check volume permissions
docker volume inspect award-platform_mysql_data

# Fix permission issues
docker-compose down
sudo chmod -R 755 ./data/mysql
docker-compose up -d mysql
```

### 7. Kubernetes Deployment Issues

#### Pod Scheduling Problems
**Symptoms**:
- Pods stuck in Pending state
- Resource quota exceeded

**Solutions**:
```bash
# Check pod status
kubectl get pods -n award-platform

# Describe pod for detailed error information
kubectl describe pod <pod-name> -n award-platform

# Check resource quotas
kubectl describe resourcequota -n award-platform

# Check node resources
kubectl describe nodes
```

#### Service Discovery in Kubernetes
**Symptoms**:
- Services cannot resolve each other
- DNS resolution failures

**Solutions**:
```bash
# Check service endpoints
kubectl get endpoints -n award-platform

# Test DNS resolution from pod
kubectl exec -it <pod-name> -n award-platform -- nslookup mysql-service

# Verify service selectors
kubectl get service <service-name> -n award-platform -o yaml
```

### 8. Performance Issues

#### High Memory Usage
**Symptoms**:
- Containers being killed by OOM killer
- Slow response times

**Solutions**:
```bash
# Monitor resource usage
docker stats

# Check JVM memory settings
docker-compose exec auth-service java -XX:+PrintFlagsFinal -version | grep -E "HeapSize|MaxHeapSize"

# Analyze garbage collection
docker-compose exec auth-service jcmd 1 GC.heap_info
```

#### Slow Database Queries
**Symptoms**:
- API responses are slow
- Database connection pool exhaustion

**Solutions**:
```bash
# Enable slow query logging
docker-compose exec mysql mysql -u root -p -e "SET GLOBAL slow_query_log = 'ON';"

# Check slow queries
docker-compose exec mysql tail -f /var/lib/mysql/mysql-slow.log

# Monitor connection pool
curl http://localhost:8081/actuator/metrics/spring.datasource.connections
```

### 9. Logging and Monitoring Issues

#### Missing Logs
**Symptoms**:
- No logs appearing in containers
- Log files not being created

**Solutions**:
```bash
# Check log file permissions
docker-compose exec auth-service ls -la /app/logs/

# Verify logging configuration
docker-compose exec auth-service cat /app/src/main/resources/logback-spring.xml

# View container logs
docker-compose logs -f auth-service
```

#### Metrics Not Available
**Symptoms**:
- Prometheus cannot scrape metrics
- Grafana dashboards show no data

**Solutions**:
```bash
# Check actuator endpoints
curl http://localhost:8081/actuator

# Verify Prometheus configuration
cat deployment/docker/prometheus.yml

# Test Prometheus scraping
curl http://localhost:9090/targets
```

## Debugging Tools and Commands

### Service Health Checks
```bash
# Check all service health
curl http://localhost:8080/actuator/health
curl http://localhost:8081/api/auth/health
curl http://localhost:8082/api/users/health
curl http://localhost:8083/api/awards/health

# Database health
docker-compose exec mysql mysqladmin ping -u award_user -p

# Redis health
docker-compose exec redis redis-cli ping
```

### Network Debugging
```bash
# Check inter-container communication
docker-compose exec auth-service wget --timeout=5 http://user-service:8082/api/users/health

# View network configuration
docker network ls
docker network inspect award-platform_award-network

# Test DNS resolution
docker-compose exec auth-service nslookup user-service
```

### Database Debugging
```bash
# Connect to database
docker-compose exec mysql mysql -u award_user -p award_platform

# Show tables
SHOW TABLES;

# Check user data
SELECT id, username, email, enabled FROM users;

# View recent awards
SELECT id, name, status, created_at FROM awards ORDER BY created_at DESC LIMIT 10;
```

## Environment-Specific Issues

### Development Environment
- **Hot Reload Issues**: Check file watching configuration
- **Debug Port Conflicts**: Ensure debug ports are not conflicting
- **Resource Constraints**: Increase Docker memory limits

### Production Environment
- **Security**: Verify all secrets are properly configured
- **SSL/TLS**: Ensure certificates are valid and properly mounted
- **Resource Limits**: Monitor and adjust resource allocations
- **Backup Strategy**: Verify backup procedures are working

## Getting Help

### Logs Collection
When reporting issues, include:
1. Service logs (`docker-compose logs <service>`)
2. Container status (`docker-compose ps`)
3. Configuration files
4. Error messages and stack traces

### Diagnostic Script
```bash
#!/bin/bash
# Run diagnostics
echo "=== Docker Status ==="
docker-compose ps

echo "=== Service Health ==="
curl -s http://localhost:8080/actuator/health

echo "=== Database Status ==="
docker-compose exec mysql mysqladmin ping -u award_user -pAward@123

echo "=== Network Status ==="
docker network ls | grep award
```

## Prevention Best Practices

1. **Health Checks**: Implement comprehensive health checks for all services
2. **Resource Limits**: Set appropriate resource requests and limits
3. **Configuration Management**: Use environment variables and ConfigMaps
4. **Monitoring**: Implement proper logging and metrics collection
5. **Testing**: Regular integration and load testing
6. **Documentation**: Keep troubleshooting guides updated

## Emergency Procedures

### Service Recovery
```bash
# Restart all services
docker-compose down
docker-compose up -d

# Restart specific service
docker-compose restart auth-service

# Emergency database backup
docker-compose exec mysql mysqldump -u root -p award_platform > backup.sql
```

### Data Recovery
```bash
# Restore from backup
docker-compose exec -T mysql mysql -u root -p award_platform < backup.sql

# Check data integrity
docker-compose exec mysql mysql -u award_user -p award_platform -e "SELECT COUNT(*) FROM users;"
```

For additional support, please contact the development team or create an issue in the project repository.