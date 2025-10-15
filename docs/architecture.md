# 🏗️ System Architecture

## Overview

The Payment Processing System is built using a microservices architecture with modern Java technologies, designed for high availability, scalability, and maintainability. This document provides a comprehensive overview of the system's architecture, design decisions, and technical implementation.

## Architecture Principles

### 1. Microservices Design
- **Service Independence**: Each service has its own database and can be deployed independently
- **Single Responsibility**: Each service has a well-defined, focused responsibility
- **Loose Coupling**: Services communicate through well-defined APIs and events
- **High Cohesion**: Related functionality is grouped within the same service

### 2. Event-Driven Architecture
- **Asynchronous Communication**: Services communicate through events for better scalability
- **Event Sourcing**: All state changes are captured as events
- **Eventual Consistency**: System maintains consistency through event processing
- **Resilience**: Services can continue operating even if other services are temporarily unavailable

### 3. Domain-Driven Design (DDD)
- **Bounded Contexts**: Clear boundaries between different business domains
- **Aggregates**: Business entities with well-defined consistency boundaries
- **Value Objects**: Immutable objects representing business concepts
- **Domain Services**: Business logic that doesn't belong to specific entities

## System Architecture Diagram

```mermaid
graph TB
    subgraph "Client Layer"
        WEB[Web Application]
        MOBILE[Mobile App]
        API_CLIENT[API Clients]
    end
    
    subgraph "API Gateway Layer"
        LB[Load Balancer]
        GATEWAY[API Gateway]
    end
    
    subgraph "Microservices Layer"
        PS[Payment Service<br/>:8080]
        NS[Notification Service<br/>:8081]
    end
    
    subgraph "Message Broker"
        KAFKA[Apache Kafka<br/>:9092]
        ZK[Zookeeper<br/>:2181]
    end
    
    subgraph "Data Layer"
        MP[(MongoDB Payment<br/>:27017)]
        MN[(MongoDB Notification<br/>:27018)]
        REDIS[(Redis Cache<br/>:6379)]
    end
    
    subgraph "Monitoring & Observability"
        ACTUATOR[Actuator Endpoints]
        SWAGGER[Swagger UI]
        KAFKA_UI[Kafka UI<br/>:8085]
        LOGS[Centralized Logging]
    end
    
    WEB --> LB
    MOBILE --> LB
    API_CLIENT --> LB
    
    LB --> GATEWAY
    GATEWAY --> PS
    GATEWAY --> NS
    
    PS --> MP
    PS --> REDIS
    PS --> KAFKA
    
    NS --> MN
    NS --> KAFKA
    
    KAFKA --> ZK
    
    PS --> ACTUATOR
    NS --> ACTUATOR
    PS --> SWAGGER
    NS --> SWAGGER
    
    KAFKA --> KAFKA_UI
    PS --> LOGS
    NS --> LOGS
```

## Service Architecture

### Payment Service

#### Responsibilities
- **Account Management**: CRUD operations for customer accounts
- **Payment Processing**: Create, validate, and process payments
- **Balance Management**: Update account balances and track transactions
- **Validation**: Business rule validation and compliance checks
- **Event Publishing**: Publish payment events to Kafka

#### Technology Stack
- **Framework**: Spring Boot 3.3.3
- **Language**: Java 21 with Virtual Threads
- **Database**: MongoDB 7.0+
- **Cache**: Redis 7.2+
- **Messaging**: Apache Kafka 3.x
- **Documentation**: Swagger/OpenAPI 3.0

#### Key Components

```mermaid
graph TB
    subgraph "Payment Service"
        PC[Payment Controller]
        AC[Account Controller]
        PS[Payment Service]
        AS[Account Service]
        VS[Validation Service]
        CS[Cache Service]
        EP[Event Publisher]
        
        PC --> PS
        AC --> AS
        PS --> VS
        PS --> CS
        PS --> EP
        AS --> CS
    end
    
    subgraph "External Systems"
        DB[(MongoDB)]
        CACHE[(Redis)]
        MSG[Kafka]
    end
    
    PS --> DB
    AS --> DB
    CS --> CACHE
    EP --> MSG
```

#### Data Models

**Account Model**:
```java
@Document(collection = "accounts")
public class Account {
    private String id;
    private String accountNumber;
    private String accountHolderName;
    private String accountHolderEmail;
    private String accountHolderPhone;
    private AccountType accountType;
    private BigDecimal balance;
    private String currency;
    private AccountStatus status;
    private BigDecimal dailyLimit;
    private Integer dailyTransactionLimit;
    private Instant createdAt;
}
```

**Payment Model**:
```java
@Document(collection = "payments")
public class Payment {
    private String id;
    private String sourceAccountId;
    private String destinationAccountId;
    private BigDecimal amount;
    private String currency;
    private String description;
    private PaymentStatus status;
    private String reference;
    private String failureReason;
    private BigDecimal sourceBalanceBefore;
    private BigDecimal sourceBalanceAfter;
    private BigDecimal destinationBalanceBefore;
    private BigDecimal destinationBalanceAfter;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant completedAt;
}
```

### Notification Service

#### Responsibilities
- **Event Consumption**: Consume payment events from Kafka
- **Notification Generation**: Generate email and SMS notifications
- **Template Management**: Manage notification templates
- **Delivery Tracking**: Track notification delivery status
- **Notification History**: Store notification records

#### Technology Stack
- **Framework**: Spring Boot 3.3.3
- **Language**: Java 21 with Virtual Threads
- **Database**: MongoDB 7.0+
- **Messaging**: Apache Kafka 3.x
- **Documentation**: Swagger/OpenAPI 3.0

#### Key Components

```mermaid
graph TB
    subgraph "Notification Service"
        NC[Notification Controller]
        NS[Notification Service]
        TS[Template Service]
        SS[Sender Service]
        KC[Kafka Consumer]
        
        NC --> NS
        NS --> TS
        NS --> SS
        KC --> NS
    end
    
    subgraph "External Systems"
        DB[(MongoDB)]
        MSG[Kafka]
        EMAIL[Email Service]
        SMS[SMS Service]
    end
    
    NS --> DB
    KC --> MSG
    SS --> EMAIL
    SS --> SMS
```

## Data Architecture

### Database Design

#### Payment Service Database (MongoDB)
- **Database**: `paymentdb`
- **Collections**:
  - `accounts`: Customer account information
  - `payments`: Payment transaction records
  - `daily_limits`: Daily transaction limits tracking

#### Notification Service Database (MongoDB)
- **Database**: `notificationdb`
- **Collections**:
  - `notifications`: Notification records
  - `templates`: Notification templates
  - `delivery_status`: Delivery tracking

### Caching Strategy

#### Redis Cache Structure
```
account:{accountId} -> Account JSON (TTL: 5 minutes)
account_balance:{accountId} -> Balance (TTL: 30 seconds)
daily_txn_count:{accountId}:{date} -> Count (TTL: 24 hours)
daily_txn_amount:{accountId}:{date} -> Amount (TTL: 24 hours)
```

#### Cache-Aside Pattern
1. **Read**: Check cache first, if miss, read from database and update cache
2. **Write**: Update database, then update or invalidate cache
3. **TTL**: Automatic expiration to ensure data freshness

## Event Architecture

### Kafka Topics

#### Payment Events
- **Topic**: `payment.completed`
  - **Event**: Payment successfully processed
  - **Consumers**: Notification Service
  - **Retention**: 7 days

- **Topic**: `payment.failed`
  - **Event**: Payment processing failed
  - **Consumers**: Notification Service
  - **Retention**: 7 days

- **Topic**: `payment.cancelled`
  - **Event**: Payment was cancelled
  - **Consumers**: Notification Service
  - **Retention**: 7 days

### Event Schema

```json
{
  "eventId": "EVT-123e4567-e89b-12d3-a456-426614174000",
  "eventType": "PAYMENT_COMPLETED",
  "timestamp": "2025-10-12T15:30:00.123Z",
  "paymentId": "PAY-550e8400-e29b-41d4-a716-446655440000",
  "sourceAccountId": "ACC123456",
  "sourceAccountHolderName": "John Doe",
  "sourceAccountHolderEmail": "john.doe@email.com",
  "sourceAccountHolderPhone": "+1234567890",
  "destinationAccountId": "ACC789012",
  "destinationAccountHolderName": "Jane Smith",
  "destinationAccountHolderEmail": "jane.smith@email.com",
  "amount": 100.50,
  "currency": "USD",
  "description": "Payment for invoice #12345",
  "status": "COMPLETED",
  "sourceBalanceAfter": 899.50,
  "destinationBalanceAfter": 600.50,
  "reference": "INV-12345"
}
```

## Security Architecture

### Authentication & Authorization
- **API Keys**: Service-to-service authentication
- **JWT Tokens**: User authentication (future implementation)
- **Role-Based Access Control**: Fine-grained permissions

### Data Protection
- **Encryption at Rest**: Database encryption
- **Encryption in Transit**: TLS/SSL for all communications
- **Data Masking**: PII protection in logs
- **Audit Trail**: Complete transaction logging

### Network Security
- **VPC**: Isolated network environment
- **Security Groups**: Firewall rules
- **WAF**: Web Application Firewall
- **DDoS Protection**: Distributed denial-of-service protection

## Scalability & Performance

### Horizontal Scaling
- **Stateless Services**: Services can be scaled horizontally
- **Load Balancing**: Distribute traffic across service instances
- **Auto Scaling**: Automatic scaling based on metrics
- **Database Sharding**: Distribute data across multiple databases

### Performance Optimizations
- **Virtual Threads**: Java 21 virtual threads for high concurrency
- **Connection Pooling**: Efficient database connection management
- **Caching**: Multi-level caching strategy
- **Async Processing**: Non-blocking I/O operations

### Monitoring & Observability
- **Health Checks**: Service health monitoring
- **Metrics**: Business and technical metrics
- **Logging**: Structured logging with correlation IDs
- **Tracing**: Distributed tracing for request flows
- **Alerting**: Proactive issue detection

## Deployment Architecture

### Container Strategy
- **Docker**: Containerized applications
- **Docker Compose**: Local development environment
- **Kubernetes**: Production orchestration (future)
- **Service Mesh**: Istio for service communication (future)

### CI/CD Pipeline
```mermaid
graph LR
    CODE[Source Code] --> BUILD[Build & Test]
    BUILD --> SECURITY[Security Scan]
    SECURITY --> PACKAGE[Package]
    PACKAGE --> DEPLOY[Deploy]
    DEPLOY --> MONITOR[Monitor]
    MONITOR --> FEEDBACK[Feedback]
    FEEDBACK --> CODE
```

### Environment Strategy
- **Development**: Local development with Docker Compose
- **Staging**: Production-like environment for testing
- **Production**: High-availability production environment

## Technology Decisions

### Why Java 21?
- **Virtual Threads**: High-performance concurrency
- **Pattern Matching**: Improved code readability
- **Records**: Immutable data structures
- **Long-term Support**: Enterprise-grade stability

### Why Spring Boot 3.3.3?
- **Native Support**: GraalVM native image support
- **Observability**: Built-in observability features
- **Reactive**: Reactive programming support
- **Ecosystem**: Rich ecosystem and community

### Why MongoDB?
- **Document Model**: Flexible schema for evolving requirements
- **Horizontal Scaling**: Built-in sharding and replication
- **Performance**: High-performance read/write operations
- **JSON Native**: Natural fit for JSON-based APIs

### Why Redis?
- **In-Memory**: Ultra-fast data access
- **Data Structures**: Rich data structure support
- **Persistence**: Optional persistence for durability
- **Clustering**: Built-in clustering support

### Why Kafka?
- **High Throughput**: Handle millions of messages per second
- **Durability**: Persistent message storage
- **Scalability**: Horizontal scaling capabilities
- **Ecosystem**: Rich ecosystem of connectors and tools

## Design Patterns

### Microservices Patterns
- **API Gateway**: Single entry point for all requests
- **Circuit Breaker**: Prevent cascading failures
- **Bulkhead**: Isolate resources to prevent failures
- **Saga**: Manage distributed transactions

### Data Patterns
- **Event Sourcing**: Store all changes as events
- **CQRS**: Separate read and write models
- **Database per Service**: Each service owns its data
- **Shared Database Anti-Pattern**: Avoided

### Integration Patterns
- **Event-Driven**: Asynchronous communication
- **Request/Response**: Synchronous communication for real-time needs
- **Message Queue**: Reliable message delivery
- **Publish/Subscribe**: One-to-many communication

## Quality Attributes

### Reliability
- **Fault Tolerance**: System continues operating despite failures
- **Graceful Degradation**: Reduced functionality during failures
- **Recovery**: Automatic recovery from failures
- **Testing**: Comprehensive test coverage

### Performance
- **Response Time**: Sub-second response times
- **Throughput**: High transaction processing capacity
- **Scalability**: Handle increasing load
- **Efficiency**: Optimal resource utilization

### Security
- **Confidentiality**: Protect sensitive data
- **Integrity**: Ensure data accuracy
- **Availability**: Ensure system availability
- **Authentication**: Verify user identity

### Maintainability
- **Modularity**: Well-structured code
- **Testability**: Easy to test components
- **Documentation**: Comprehensive documentation
- **Monitoring**: Visibility into system behavior

## Future Considerations

### Planned Enhancements
- **Kubernetes Deployment**: Container orchestration
- **Service Mesh**: Advanced service communication
- **GraphQL API**: Flexible data querying
- **Machine Learning**: Fraud detection and analytics

### Scalability Roadmap
- **Multi-Region**: Global deployment
- **Database Sharding**: Horizontal database scaling
- **Event Streaming**: Real-time analytics
- **Microservices Expansion**: Additional business services

### Technology Evolution
- **GraalVM**: Native image compilation
- **Project Loom**: Virtual threads optimization
- **Reactive Streams**: Reactive programming
- **Cloud Native**: Cloud-native technologies

---

This architecture provides a solid foundation for a scalable, maintainable, and high-performance payment processing system while maintaining flexibility for future enhancements and requirements.
