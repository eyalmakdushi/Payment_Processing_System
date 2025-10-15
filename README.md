# 💳 Payment Processing System - Backend Engineering Assessment

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.java.net/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.3-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![MongoDB](https://img.shields.io/badge/MongoDB-7.0+-green.svg)](https://www.mongodb.com/)
[![Redis](https://img.shields.io/badge/Redis-7.2+-red.svg)](https://redis.io/)
[![Kafka](https://img.shields.io/badge/Kafka-3.x-blue.svg)](https://kafka.apache.org/)
[![Docker](https://img.shields.io/badge/Docker-Desktop-blue.svg)](https://www.docker.com/)

> **A production-ready microservices-based payment processing system for digital banking platforms**

## 🎯 Overview

This project implements a comprehensive payment processing system using modern Java technologies and microservices architecture. The system handles payment validation, processing, notifications, and provides comprehensive monitoring and testing capabilities.

### ✨ Key Features

- **🔄 Microservices Architecture** - Payment Service & Notification Service
- **💾 Database per Service** - Separate MongoDB instances for each service
- **⚡ High Performance** - Java 21 Virtual Threads for high throughput
- **🔄 Event-Driven** - Apache Kafka for asynchronous communication
- **💨 Caching Layer** - Redis for performance optimization
- **📊 Comprehensive Monitoring** - Actuator endpoints & health checks
- **📚 API Documentation** - Swagger/OpenAPI 3.0
- **🧪 Full Test Coverage** - Unit, Integration & E2E tests
- **🐳 Containerized** - Docker Compose for local development
- **🌍 Multi-Currency** - USD, EUR, ILS, GBP support

## 🏗️ Architecture

```mermaid
graph TB
    subgraph "Client Layer"
        UI[Web UI]
        API[API Clients]
    end
    
    subgraph "API Gateway"
        GW[Load Balancer]
    end
    
    subgraph "Microservices"
        PS[Payment Service<br/>:8080]
        NS[Notification Service<br/>:8081]
    end
    
    subgraph "Message Broker"
        K[Apache Kafka<br/>:9092]
        ZK[Zookeeper<br/>:2181]
    end
    
    subgraph "Data Layer"
        MP[(MongoDB Payment<br/>:27017)]
        MN[(MongoDB Notification<br/>:27018)]
        R[(Redis Cache<br/>:6379)]
    end
    
    subgraph "Monitoring"
        KU[Kafka UI<br/>:8085]
        SW[Swagger UI]
    end
    
    UI --> GW
    API --> GW
    GW --> PS
    GW --> NS
    
    PS --> MP
    PS --> R
    PS --> K
    
    NS --> MN
    NS --> K
    
    K --> ZK
    K --> KU
    
    PS --> SW
    NS --> SW
```

## 🚀 Quick Start

### Prerequisites

- **Java 21** or higher
- **Maven 3.8+**
- **Docker Desktop** with Docker Compose
- **Git**

### 1. Clone & Setup

```bash
git clone <repository-url>
cd Payment-Assessment
```

### 2. Start Infrastructure

```bash
# Start all infrastructure services
docker-compose up -d

# Verify services are running
docker-compose ps
```

### 3. Build & Run Services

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

### 4. Verify Installation

```bash
# Check service health
curl http://localhost:8080/api/v1/actuator/health
curl http://localhost:8081/api/v1/actuator/health

# Access Swagger UI
open http://localhost:8080/api/v1/swagger-ui.html
open http://localhost:8081/api/v1/swagger-ui.html
```

## 🧪 Testing

### Automated Test Suite

```bash
# Run comprehensive test suite
.\test-suite.ps1 -Verbose

# Run all tests with detailed report
.\run-tests.ps1 -All -GenerateReport

# Run specific test types
.\run-tests.ps1 -Unit      # Unit tests only
.\run-tests.ps1 -Integration # Integration tests only
.\run-tests.ps1 -Api        # API tests only
```

### Manual Testing

1. **Import Postman Collection**: `Payment-Assessment.postman_collection.json`
2. **Set Environment Variables**:
   - `payment_service_url`: `http://localhost:8080/api/v1`
   - `notification_service_url`: `http://localhost:8081/api/v1`
3. **Run Test Collection**

### Test Coverage

- ✅ **Unit Tests** - Service & Controller layer
- ✅ **Integration Tests** - Full payment flow
- ✅ **API Tests** - End-to-end validation
- ✅ **Infrastructure Tests** - Database, Cache, Kafka
- ✅ **Validation Tests** - Error scenarios
- ✅ **Performance Tests** - Load & stress testing

## 📊 API Documentation

### Payment Service APIs

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/v1/accounts` | Create new account |
| `GET` | `/api/v1/accounts/{id}` | Get account details |
| `GET` | `/api/v1/accounts` | List all accounts |
| `POST` | `/api/v1/payments` | Create payment |
| `GET` | `/api/v1/payments/{id}` | Get payment details |
| `GET` | `/api/v1/payments/account/{id}` | Get account payments |
| `GET` | `/api/v1/payments/account/{id}/statistics` | Get payment statistics |
| `POST` | `/api/v1/payments/{id}/cancel` | Cancel payment |

### Notification Service APIs

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/v1/health` | Health check |
| `GET` | `/api/v1/notifications/{id}` | Get notification |
| `GET` | `/api/v1/notifications/payment/{id}` | Get payment notifications |
| `GET` | `/api/v1/notifications/account/{id}` | Get account notifications |
| `GET` | `/api/v1/notifications/statistics` | Get notification statistics |

## 🏛️ System Architecture

### Microservices Design

#### Payment Service (`:8080`)
- **Responsibility**: Payment processing, validation, account management
- **Database**: MongoDB (`paymentdb`)
- **Cache**: Redis (account data, balances)
- **Events**: Publishes payment events to Kafka

#### Notification Service (`:8081`)
- **Responsibility**: Notification generation and delivery
- **Database**: MongoDB (`notificationdb`)
- **Events**: Consumes payment events from Kafka

### Data Flow

```mermaid
sequenceDiagram
    participant C as Client
    participant PS as Payment Service
    participant DB as MongoDB
    participant R as Redis
    participant K as Kafka
    participant NS as Notification Service
    
    C->>PS: Create Payment
    PS->>DB: Validate Accounts
    PS->>R: Check Cache
    PS->>DB: Process Payment
    PS->>R: Update Cache
    PS->>K: Publish Event
    PS->>C: Return Response
    
    K->>NS: Payment Event
    NS->>DB: Store Notification
    NS->>NS: Send Notification
```

## 🔧 Configuration

### Environment Variables

```bash
# Payment Service
SPRING_PROFILES_ACTIVE=default
SERVER_PORT=8080
MONGODB_URI=mongodb://localhost:27017/paymentdb
REDIS_HOST=localhost
REDIS_PORT=6379
KAFKA_BOOTSTRAP_SERVERS=localhost:9092

# Notification Service
SPRING_PROFILES_ACTIVE=default
SERVER_PORT=8081
MONGODB_URI=mongodb://localhost:27018/notificationdb
KAFKA_BOOTSTRAP_SERVERS=localhost:9092
```

### Application Properties

See individual service configuration files:
- `payment-service/src/main/resources/application.yaml`
- `notification-service/src/main/resources/application.yaml`

## 🐳 Docker Services

| Service | Port | Description |
|---------|------|-------------|
| `mongo-payment` | 27017 | Payment Service Database |
| `mongo-notification` | 27018 | Notification Service Database |
| `redis` | 6379 | Cache Layer |
| `zookeeper` | 2181 | Kafka Coordination |
| `kafka` | 9092 | Message Broker |
| `kafka-ui` | 8085 | Kafka Management UI |

## 📈 Monitoring & Observability

### Health Checks
- **Payment Service**: `http://localhost:8080/api/v1/actuator/health`
- **Notification Service**: `http://localhost:8081/api/v1/actuator/health`

### Metrics
- **Actuator Endpoints**: `/actuator/metrics`
- **Application Metrics**: Custom business metrics
- **Infrastructure Metrics**: Database, Cache, Kafka

### Logging
- **Structured Logging**: JSON format
- **Log Levels**: DEBUG, INFO, WARN, ERROR
- **Log Aggregation**: Centralized logging setup

## 🔒 Security

### Authentication & Authorization
- **API Keys**: For service-to-service communication
- **Rate Limiting**: Per-account transaction limits
- **Input Validation**: Comprehensive request validation

### Data Protection
- **Encryption**: Sensitive data encryption
- **Audit Trail**: Complete transaction logging
- **Data Masking**: PII protection in logs

## 🚀 Deployment

### Local Development
```bash
# Start infrastructure
docker-compose up -d

# Run services
./start-services.sh
```

### Production Deployment
```bash
# Build production images
docker build -t payment-service:latest ./payment-service
docker build -t notification-service:latest ./notification-service

# Deploy with Docker Compose
docker-compose -f docker-compose.prod.yml up -d
```

## 🧪 Development

### Project Structure
```
Payment-Assessment/
├── payment-service/          # Payment processing microservice
│   ├── src/main/java/       # Source code
│   ├── src/test/java/       # Test code
│   └── pom.xml             # Maven configuration
├── notification-service/     # Notification microservice
│   ├── src/main/java/       # Source code
│   ├── src/test/java/       # Test code
│   └── pom.xml             # Maven configuration
├── docker-compose.yml       # Infrastructure setup
├── test-suite.ps1          # Automated test suite
├── run-tests.ps1           # Test runner
└── Payment-Assessment.postman_collection.json
```

### Code Quality
- **Lombok**: Boilerplate code reduction
- **Validation**: Bean Validation (JSR-303)
- **Error Handling**: Global exception handling
- **Logging**: SLF4J with structured logging

### Testing Strategy
- **Unit Tests**: JUnit 5 + Mockito
- **Integration Tests**: Spring Boot Test
- **API Tests**: PowerShell automation
- **Load Tests**: Performance validation

## 📚 Additional Documentation

- [API Documentation](docs/api.md) - Detailed API reference
- [Architecture Guide](docs/architecture.md) - System design details
- [Deployment Guide](docs/deployment.md) - Production deployment
- [Development Guide](docs/development.md) - Developer setup
- [Testing Guide](docs/testing.md) - Testing strategies

