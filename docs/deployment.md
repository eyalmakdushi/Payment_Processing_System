# 🚀 Deployment Guide

## Overview

This guide provides comprehensive instructions for deploying the Payment Processing System in various environments, from local development to production. It covers infrastructure setup, service deployment, configuration, and monitoring.

## Prerequisites

### System Requirements

#### Minimum Requirements
- **CPU**: 4 cores
- **RAM**: 8 GB
- **Storage**: 50 GB SSD
- **Network**: 100 Mbps

#### Recommended Requirements
- **CPU**: 8 cores
- **RAM**: 16 GB
- **Storage**: 100 GB SSD
- **Network**: 1 Gbps

### Software Requirements
- **Java 21** or higher
- **Maven 3.8+**
- **Docker Desktop** 4.0+
- **Docker Compose** 2.0+
- **Git** 2.30+

### Operating System Support
- **Windows 10/11** (Development)
- **macOS 10.15+** (Development)
- **Ubuntu 20.04+** (Production)
- **CentOS 8+** (Production)
- **RHEL 8+** (Production)

## Local Development Deployment

### Quick Start

#### 1. Clone Repository
```bash
git clone <repository-url>
cd Payment-Assessment
```

#### 2. Start Infrastructure
```bash
# Start all infrastructure services
docker-compose up -d

# Verify services are running
docker-compose ps
```

#### 3. Build Services
```bash
# Build Payment Service
cd payment-service
mvn clean package -DskipTests
java -jar target/payment-service-0.0.1-SNAPSHOT.jar

# Build Notification Service (new terminal)
cd ../notification-service
mvn clean package -DskipTests
java -jar target/notification-service-0.0.1-SNAPSHOT.jar
```

#### 4. Verify Deployment
```bash
# Check service health
curl http://localhost:8080/api/v1/actuator/health
curl http://localhost:8081/api/v1/actuator/health

# Access Swagger UI
open http://localhost:8080/api/v1/swagger-ui.html
open http://localhost:8081/api/v1/swagger-ui.html
```

### Development Environment Setup

#### Environment Variables
Create `.env` file in project root:
```bash
# Service Configuration
PAYMENT_SERVICE_PORT=8080
NOTIFICATION_SERVICE_PORT=8081

# Database Configuration
MONGODB_PAYMENT_PORT=27017
MONGODB_NOTIFICATION_PORT=27018
REDIS_PORT=6379

# Kafka Configuration
KAFKA_PORT=9092
ZOOKEEPER_PORT=2181
KAFKA_UI_PORT=8085

# Logging
LOG_LEVEL=DEBUG
```

#### Docker Compose Override
Create `docker-compose.override.yml` for development:
```yaml
version: '3.8'
services:
  mongo-payment:
    ports:
      - "27017:27017"
    volumes:
      - mongo-payment-data:/data/db
      - ./scripts/mongo-init.js:/docker-entrypoint-initdb.d/mongo-init.js:ro

  mongo-notification:
    ports:
      - "27018:27017"
    volumes:
      - mongo-notification-data:/data/db

  redis:
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data

  kafka:
    ports:
      - "9092:9092"
    environment:
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://localhost:9092

volumes:
  mongo-payment-data:
  mongo-notification-data:
  redis-data:
```

## Staging Environment Deployment

### Infrastructure Setup

#### 1. Server Preparation
```bash
# Update system
sudo apt update && sudo apt upgrade -y

# Install Java 21
sudo apt install openjdk-21-jdk -y

# Install Maven
sudo apt install maven -y

# Install Docker
curl -fsSL https://get.docker.com -o get-docker.sh
sudo sh get-docker.sh
sudo usermod -aG docker $USER

# Install Docker Compose
sudo curl -L "https://github.com/docker/compose/releases/download/v2.20.0/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
sudo chmod +x /usr/local/bin/docker-compose
```

#### 2. Network Configuration
```bash
# Create custom network
docker network create payment-network

# Configure firewall
sudo ufw allow 22/tcp
sudo ufw allow 8080/tcp
sudo ufw allow 8081/tcp
sudo ufw allow 8085/tcp
sudo ufw enable
```

#### 3. SSL/TLS Setup
```bash
# Install Certbot
sudo apt install certbot -y

# Generate SSL certificates
sudo certbot certonly --standalone -d staging.payment-system.com

# Configure Nginx
sudo apt install nginx -y
sudo systemctl enable nginx
sudo systemctl start nginx
```

### Service Deployment

#### 1. Build Production Images
```bash
# Build Payment Service
cd payment-service
docker build -t payment-service:staging .

# Build Notification Service
cd ../notification-service
docker build -t notification-service:staging .
```

#### 2. Docker Compose for Staging
Create `docker-compose.staging.yml`:
```yaml
version: '3.8'
services:
  payment-service:
    image: payment-service:staging
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=staging
      - MONGODB_URI=mongodb://mongo-payment:27017/paymentdb
      - REDIS_HOST=redis
      - KAFKA_BOOTSTRAP_SERVERS=kafka:9092
    depends_on:
      - mongo-payment
      - redis
      - kafka
    networks:
      - payment-network
    restart: unless-stopped

  notification-service:
    image: notification-service:staging
    ports:
      - "8081:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=staging
      - MONGODB_URI=mongodb://mongo-notification:27017/notificationdb
      - KAFKA_BOOTSTRAP_SERVERS=kafka:9092
    depends_on:
      - mongo-notification
      - kafka
    networks:
      - payment-network
    restart: unless-stopped

  mongo-payment:
    image: mongo:7.0
    ports:
      - "27017:27017"
    volumes:
      - mongo-payment-data:/data/db
    networks:
      - payment-network
    restart: unless-stopped

  mongo-notification:
    image: mongo:7.0
    ports:
      - "27018:27017"
    volumes:
      - mongo-notification-data:/data/db
    networks:
      - payment-network
    restart: unless-stopped

  redis:
    image: redis:7.2-alpine
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data
    networks:
      - payment-network
    restart: unless-stopped

  zookeeper:
    image: confluentinc/cp-zookeeper:7.4.0
    environment:
      ZOOKEEPER_CLIENT_PORT: 2181
      ZOOKEEPER_TICK_TIME: 2000
    networks:
      - payment-network
    restart: unless-stopped

  kafka:
    image: confluentinc/cp-kafka:7.4.0
    ports:
      - "9092:9092"
    environment:
      KAFKA_BROKER_ID: 1
      KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:9092
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
    depends_on:
      - zookeeper
    networks:
      - payment-network
    restart: unless-stopped

  kafka-ui:
    image: provectuslabs/kafka-ui:latest
    ports:
      - "8085:8080"
    environment:
      KAFKA_CLUSTERS_0_NAME: local
      KAFKA_CLUSTERS_0_BOOTSTRAPSERVERS: kafka:9092
    depends_on:
      - kafka
    networks:
      - payment-network
    restart: unless-stopped

volumes:
  mongo-payment-data:
  mongo-notification-data:
  redis-data:

networks:
  payment-network:
    external: true
```

#### 3. Deploy Services
```bash
# Deploy all services
docker-compose -f docker-compose.staging.yml up -d

# Verify deployment
docker-compose -f docker-compose.staging.yml ps
docker-compose -f docker-compose.staging.yml logs -f
```

## Production Environment Deployment

### Infrastructure Requirements

#### High Availability Setup
- **Load Balancer**: HAProxy or NGINX
- **Database**: MongoDB Replica Set
- **Cache**: Redis Cluster
- **Message Broker**: Kafka Cluster
- **Monitoring**: Prometheus + Grafana
- **Logging**: ELK Stack

#### Security Considerations
- **Network Segmentation**: VPC with private subnets
- **SSL/TLS**: End-to-end encryption
- **Secrets Management**: HashiCorp Vault
- **Access Control**: RBAC with least privilege
- **Audit Logging**: Comprehensive audit trail

### Kubernetes Deployment

#### 1. Cluster Setup
```bash
# Create Kubernetes cluster
kubectl create namespace payment-system

# Create secrets
kubectl create secret generic payment-secrets \
  --from-literal=mongodb-uri="mongodb://mongo-payment:27017/paymentdb" \
  --from-literal=redis-host="redis" \
  --from-literal=kafka-bootstrap-servers="kafka:9092"
```

#### 2. Deployment Manifests

**Payment Service Deployment**:
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: payment-service
  namespace: payment-system
spec:
  replicas: 3
  selector:
    matchLabels:
      app: payment-service
  template:
    metadata:
      labels:
        app: payment-service
    spec:
      containers:
      - name: payment-service
        image: payment-service:latest
        ports:
        - containerPort: 8080
        env:
        - name: SPRING_PROFILES_ACTIVE
          value: "production"
        - name: MONGODB_URI
          valueFrom:
            secretKeyRef:
              name: payment-secrets
              key: mongodb-uri
        - name: REDIS_HOST
          valueFrom:
            secretKeyRef:
              name: payment-secrets
              key: redis-host
        - name: KAFKA_BOOTSTRAP_SERVERS
          valueFrom:
            secretKeyRef:
              name: payment-secrets
              key: kafka-bootstrap-servers
        resources:
          requests:
            memory: "512Mi"
            cpu: "250m"
          limits:
            memory: "1Gi"
            cpu: "500m"
        livenessProbe:
          httpGet:
            path: /api/v1/actuator/health
            port: 8080
          initialDelaySeconds: 30
          periodSeconds: 10
        readinessProbe:
          httpGet:
            path: /api/v1/actuator/health
            port: 8080
          initialDelaySeconds: 5
          periodSeconds: 5
```

**Payment Service Service**:
```yaml
apiVersion: v1
kind: Service
metadata:
  name: payment-service
  namespace: payment-system
spec:
  selector:
    app: payment-service
  ports:
  - port: 80
    targetPort: 8080
  type: ClusterIP
```

#### 3. Ingress Configuration
```yaml
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: payment-system-ingress
  namespace: payment-system
  annotations:
    kubernetes.io/ingress.class: nginx
    cert-manager.io/cluster-issuer: letsencrypt-prod
    nginx.ingress.kubernetes.io/ssl-redirect: "true"
spec:
  tls:
  - hosts:
    - api.payment-system.com
    secretName: payment-system-tls
  rules:
  - host: api.payment-system.com
    http:
      paths:
      - path: /api/v1/payments
        pathType: Prefix
        backend:
          service:
            name: payment-service
            port:
              number: 80
      - path: /api/v1/notifications
        pathType: Prefix
        backend:
          service:
            name: notification-service
            port:
              number: 80
```

### CI/CD Pipeline

#### GitHub Actions Workflow
Create `.github/workflows/deploy.yml`:
```yaml
name: Deploy to Production

on:
  push:
    branches: [main]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v3
    - name: Set up JDK 21
      uses: actions/setup-java@v3
      with:
        java-version: '21'
        distribution: 'temurin'
    - name: Run tests
      run: |
        cd payment-service
        mvn test
        cd ../notification-service
        mvn test

  build:
    needs: test
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v3
    - name: Build Payment Service
      run: |
        cd payment-service
        docker build -t payment-service:${{ github.sha }} .
    - name: Build Notification Service
      run: |
        cd notification-service
        docker build -t notification-service:${{ github.sha }} .
    - name: Push to Registry
      run: |
        echo ${{ secrets.DOCKER_PASSWORD }} | docker login -u ${{ secrets.DOCKER_USERNAME }} --password-stdin
        docker push payment-service:${{ github.sha }}
        docker push notification-service:${{ github.sha }}

  deploy:
    needs: build
    runs-on: ubuntu-latest
    steps:
    - name: Deploy to Kubernetes
      run: |
        kubectl set image deployment/payment-service payment-service=payment-service:${{ github.sha }}
        kubectl set image deployment/notification-service notification-service=notification-service:${{ github.sha }}
        kubectl rollout status deployment/payment-service
        kubectl rollout status deployment/notification-service
```

## Configuration Management

### Environment-Specific Configuration

#### Development Configuration
`application-dev.yaml`:
```yaml
server:
  port: 8080

spring:
  data:
    mongodb:
      uri: mongodb://localhost:27017/paymentdb-dev
  redis:
    host: localhost
    port: 6379
  kafka:
    bootstrap-servers: localhost:9092

logging:
  level:
    root: DEBUG
    com.example.payment: DEBUG
```

#### Staging Configuration
`application-staging.yaml`:
```yaml
server:
  port: 8080

spring:
  data:
    mongodb:
      uri: mongodb://mongo-payment:27017/paymentdb
  redis:
    host: redis
    port: 6379
  kafka:
    bootstrap-servers: kafka:9092

logging:
  level:
    root: INFO
    com.example.payment: INFO
```

#### Production Configuration
`application-prod.yaml`:
```yaml
server:
  port: 8080

spring:
  data:
    mongodb:
      uri: ${MONGODB_URI}
  redis:
    host: ${REDIS_HOST}
    port: 6379
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS}

logging:
  level:
    root: WARN
    com.example.payment: INFO
```

### Secrets Management

#### Environment Variables
```bash
# Database
MONGODB_URI=mongodb://user:password@mongo-payment:27017/paymentdb
REDIS_HOST=redis
REDIS_PASSWORD=redis-password

# Kafka
KAFKA_BOOTSTRAP_SERVERS=kafka:9092
KAFKA_SECURITY_PROTOCOL=SASL_SSL
KAFKA_SASL_MECHANISM=PLAIN
KAFKA_SASL_JAAS_CONFIG=org.apache.kafka.common.security.plain.PlainLoginModule required username="kafka" password="kafka-password";

# Application
JWT_SECRET=your-jwt-secret
API_KEY=your-api-key
```

## Monitoring & Observability

### Health Checks

#### Service Health Endpoints
- **Payment Service**: `http://localhost:8080/api/v1/actuator/health`
- **Notification Service**: `http://localhost:8081/api/v1/actuator/health`

#### Health Check Configuration
```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
  endpoint:
    health:
      show-details: always
      show-components: always
  health:
    db:
      enabled: true
    redis:
      enabled: true
    kafka:
      enabled: true
```

### Metrics Collection

#### Prometheus Configuration
```yaml
management:
  endpoints:
    web:
      exposure:
        include: prometheus
  metrics:
    export:
      prometheus:
        enabled: true
```

#### Grafana Dashboard
```json
{
  "dashboard": {
    "title": "Payment System Metrics",
    "panels": [
      {
        "title": "Request Rate",
        "type": "graph",
        "targets": [
          {
            "expr": "rate(http_requests_total[5m])",
            "legendFormat": "{{method}} {{uri}}"
          }
        ]
      },
      {
        "title": "Response Time",
        "type": "graph",
        "targets": [
          {
            "expr": "histogram_quantile(0.95, rate(http_request_duration_seconds_bucket[5m]))",
            "legendFormat": "95th percentile"
          }
        ]
      }
    ]
  }
}
```

### Logging

#### Log Configuration
```yaml
logging:
  level:
    root: INFO
    com.example.payment: DEBUG
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n"
    file: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n"
  file:
    name: logs/payment-service.log
```

#### ELK Stack Integration
```yaml
logging:
  config: classpath:logback-spring.xml
```

`logback-spring.xml`:
```xml
<configuration>
    <appender name="STDOUT" class="ch.qos.logback.core.ConsoleAppender">
        <encoder class="net.logstash.logback.encoder.LoggingEventCompositeJsonEncoder">
            <providers>
                <timestamp/>
                <logLevel/>
                <loggerName/>
                <message/>
                <mdc/>
            </providers>
        </encoder>
    </appender>
    
    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>logs/payment-service.log</file>
        <rollingPolicy class="ch.qos.logback.core.rolling.TimeBasedRollingPolicy">
            <fileNamePattern>logs/payment-service.%d{yyyy-MM-dd}.log</fileNamePattern>
            <maxHistory>30</maxHistory>
        </rollingPolicy>
        <encoder class="net.logstash.logback.encoder.LoggingEventCompositeJsonEncoder">
            <providers>
                <timestamp/>
                <logLevel/>
                <loggerName/>
                <message/>
                <mdc/>
            </providers>
        </encoder>
    </appender>
    
    <root level="INFO">
        <appender-ref ref="STDOUT"/>
        <appender-ref ref="FILE"/>
    </root>
</configuration>
```

## Backup & Recovery

### Database Backup

#### MongoDB Backup
```bash
# Create backup
mongodump --host mongo-payment:27017 --db paymentdb --out /backup/$(date +%Y%m%d)

# Restore backup
mongorestore --host mongo-payment:27017 --db paymentdb /backup/20251012/paymentdb
```

#### Automated Backup Script
```bash
#!/bin/bash
# backup.sh

DATE=$(date +%Y%m%d_%H%M%S)
BACKUP_DIR="/backup/$DATE"

mkdir -p $BACKUP_DIR

# Backup Payment DB
mongodump --host mongo-payment:27017 --db paymentdb --out $BACKUP_DIR

# Backup Notification DB
mongodump --host mongo-notification:27017 --db notificationdb --out $BACKUP_DIR

# Compress backup
tar -czf $BACKUP_DIR.tar.gz $BACKUP_DIR
rm -rf $BACKUP_DIR

# Upload to S3
aws s3 cp $BACKUP_DIR.tar.gz s3://payment-system-backups/

# Cleanup old backups
find /backup -name "*.tar.gz" -mtime +7 -delete
```

### Redis Backup
```bash
# Create Redis backup
redis-cli -h redis BGSAVE

# Copy backup file
cp /data/dump.rdb /backup/redis_$(date +%Y%m%d).rdb
```

## Disaster Recovery

### Recovery Procedures

#### 1. Service Recovery
```bash
# Restart services
docker-compose restart payment-service
docker-compose restart notification-service

# Check service health
curl http://localhost:8080/api/v1/actuator/health
curl http://localhost:8081/api/v1/actuator/health
```

#### 2. Database Recovery
```bash
# Stop services
docker-compose stop payment-service notification-service

# Restore database
mongorestore --host mongo-payment:27017 --db paymentdb /backup/latest/paymentdb
mongorestore --host mongo-notification:27017 --db notificationdb /backup/latest/notificationdb

# Restart services
docker-compose start payment-service notification-service
```

#### 3. Full System Recovery
```bash
# Stop all services
docker-compose down

# Restore volumes
docker volume restore payment-system_mongo-payment-data /backup/mongo-payment-data
docker volume restore payment-system_redis-data /backup/redis-data

# Start services
docker-compose up -d
```

## Troubleshooting

### Common Issues

#### Service Won't Start
```bash
# Check logs
docker-compose logs payment-service
docker-compose logs notification-service

# Check resource usage
docker stats

# Check port conflicts
netstat -tulpn | grep :8080
netstat -tulpn | grep :8081
```

#### Database Connection Issues
```bash
# Test MongoDB connection
mongo --host mongo-payment:27017 --eval "db.runCommand({ ping: 1 })"

# Test Redis connection
redis-cli -h redis ping

# Check network connectivity
docker network ls
docker network inspect payment-system_default
```

#### Kafka Issues
```bash
# Check Kafka topics
docker exec kafka kafka-topics --bootstrap-server localhost:9092 --list

# Check consumer groups
docker exec kafka kafka-consumer-groups --bootstrap-server localhost:9092 --list

# Check messages
docker exec kafka kafka-console-consumer --bootstrap-server localhost:9092 --topic payment.completed --from-beginning
```

### Performance Tuning

#### JVM Tuning
```bash
# Production JVM options
JAVA_OPTS="-Xms1g -Xmx2g -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -XX:+UnlockExperimentalVMOptions -XX:+UseZGC"
```

#### Database Tuning
```yaml
# MongoDB configuration
storage:
  wiredTiger:
    engineConfig:
      cacheSizeGB: 2
    collectionConfig:
      blockCompressor: snappy
```

#### Redis Tuning
```bash
# Redis configuration
maxmemory 2gb
maxmemory-policy allkeys-lru
save 900 1
save 300 10
save 60 10000
```

## Security Hardening

### Network Security
```bash
# Configure firewall
sudo ufw default deny incoming
sudo ufw default allow outgoing
sudo ufw allow ssh
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw enable
```

### SSL/TLS Configuration
```yaml
# Nginx SSL configuration
server {
    listen 443 ssl http2;
    server_name api.payment-system.com;
    
    ssl_certificate /etc/ssl/certs/payment-system.crt;
    ssl_certificate_key /etc/ssl/private/payment-system.key;
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers ECDHE-RSA-AES256-GCM-SHA512:DHE-RSA-AES256-GCM-SHA512;
    ssl_prefer_server_ciphers off;
    
    location / {
        proxy_pass http://payment-service:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

---

This deployment guide provides comprehensive instructions for deploying the Payment Processing System across different environments. For additional support, refer to the troubleshooting section or contact the development team.
