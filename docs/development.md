# 👨‍💻 Development Guide

## Overview

This guide provides comprehensive instructions for developers to set up, develop, test, and contribute to the Payment Processing System. It covers development environment setup, coding standards, testing practices, and contribution guidelines.

## Development Environment Setup

### Prerequisites

#### Required Software
- **Java 21** or higher
- **Maven 3.8+**
- **Docker Desktop** 4.0+
- **Docker Compose** 2.0+
- **Git** 2.30+
- **IDE** (IntelliJ IDEA, Eclipse, VS Code)

#### Optional Tools
- **Postman** - API testing
- **MongoDB Compass** - Database management
- **Redis CLI** - Cache management
- **Kafka UI** - Message broker management

### Initial Setup

#### 1. Clone Repository
```bash
git clone <repository-url>
cd Payment-Assessment
```

#### 2. IDE Configuration

**IntelliJ IDEA Setup**:
1. Open project in IntelliJ IDEA
2. Configure JDK 21 as project SDK
3. Enable annotation processing
4. Install Lombok plugin
5. Configure code style (import `intellij-java-google-style.xml`)

**VS Code Setup**:
```json
// .vscode/settings.json
{
    "java.configuration.runtimes": [
        {
            "name": "JavaSE-21",
            "path": "/path/to/java-21"
        }
    ],
    "java.compile.nullAnalysis.mode": "automatic",
    "java.format.settings.url": "https://raw.githubusercontent.com/google/styleguide/gh-pages/eclipse-java-google-style.xml"
}
```

#### 3. Development Database Setup
```bash
# Start development infrastructure
docker-compose up -d

# Verify services
docker-compose ps
```

#### 4. Build and Run
```bash
# Build Payment Service
cd payment-service
mvn clean compile

# Build Notification Service
cd ../notification-service
mvn clean compile

# Run Payment Service
mvn spring-boot:run

# Run Notification Service (new terminal)
mvn spring-boot:run
```

## Project Structure

### Directory Layout
```
Payment-Assessment/
├── payment-service/                 # Payment processing microservice
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── com/example/payment/
│   │   │   │       ├── PaymentServiceApplication.java
│   │   │   │       ├── config/          # Configuration classes
│   │   │   │       ├── controller/      # REST controllers
│   │   │   │       ├── model/           # Data models
│   │   │   │       ├── repository/      # Data repositories
│   │   │   │       ├── service/         # Business logic
│   │   │   │       ├── kafka/           # Kafka integration
│   │   │   │       └── advice/          # Exception handling
│   │   │   └── resources/
│   │   │       ├── application.yaml     # Configuration
│   │   │       └── logback-spring.xml   # Logging configuration
│   │   └── test/
│   │       ├── java/                    # Test classes
│   │       └── resources/
│   │           └── application-test.yaml # Test configuration
│   └── pom.xml                         # Maven configuration
├── notification-service/             # Notification microservice
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── com/example/notification/
│   │   │   │       ├── NotificationServiceApplication.java
│   │   │   │       ├── config/          # Configuration classes
│   │   │   │       ├── controller/      # REST controllers
│   │   │   │       ├── model/           # Data models
│   │   │   │       ├── repository/      # Data repositories
│   │   │   │       ├── service/         # Business logic
│   │   │   │       └── kafka/           # Kafka integration
│   │   │   └── resources/
│   │   │       └── application.yaml     # Configuration
│   │   └── test/
│   │       └── java/                    # Test classes
│   └── pom.xml                         # Maven configuration
├── docs/                              # Documentation
├── docker-compose.yml                 # Infrastructure setup
├── test-suite.ps1                     # Automated test suite
├── run-tests.ps1                      # Test runner
└── Payment-Assessment.postman_collection.json
```

### Package Structure

#### Payment Service Packages
- **`com.example.payment.config`** - Configuration classes
- **`com.example.payment.controller`** - REST API controllers
- **`com.example.payment.model`** - Data models and DTOs
- **`com.example.payment.repository`** - Data access layer
- **`com.example.payment.service`** - Business logic services
- **`com.example.payment.kafka`** - Kafka event handling
- **`com.example.payment.advice`** - Global exception handling

#### Notification Service Packages
- **`com.example.notification.config`** - Configuration classes
- **`com.example.notification.controller`** - REST API controllers
- **`com.example.notification.model`** - Data models and DTOs
- **`com.example.notification.repository`** - Data access layer
- **`com.example.notification.service`** - Business logic services
- **`com.example.notification.kafka`** - Kafka event handling

## Coding Standards

### Java Code Style

#### Naming Conventions
```java
// Classes - PascalCase
public class PaymentService { }

// Methods - camelCase
public void processPayment() { }

// Variables - camelCase
private String accountId;

// Constants - UPPER_SNAKE_CASE
private static final String DEFAULT_CURRENCY = "USD";

// Packages - lowercase
package com.example.payment.service;
```

#### Code Organization
```java
// Class structure order
public class PaymentService {
    // 1. Constants
    private static final String DEFAULT_CURRENCY = "USD";
    
    // 2. Fields
    private final PaymentRepository paymentRepository;
    private final AccountService accountService;
    
    // 3. Constructors
    public PaymentService(PaymentRepository paymentRepository, AccountService accountService) {
        this.paymentRepository = paymentRepository;
        this.accountService = accountService;
    }
    
    // 4. Public methods
    public PaymentResponse createPayment(PaymentRequest request) {
        // Implementation
    }
    
    // 5. Private methods
    private void validatePayment(PaymentRequest request) {
        // Implementation
    }
}
```

#### Documentation Standards
```java
/**
 * Processes a payment between two accounts.
 * 
 * This method validates the payment request, checks account balances,
 * processes the transaction, and publishes events.
 * 
 * @param request the payment request containing source, destination, and amount
 * @return the payment response with transaction details
 * @throws InsufficientBalanceException if source account has insufficient funds
 * @throws AccountNotFoundException if account doesn't exist
 * @throws ValidationException if request validation fails
 * 
 * @since 1.0.0
 * @author Development Team
 */
public PaymentResponse createPayment(PaymentRequest request) {
    // Implementation
}
```

### Spring Boot Best Practices

#### Dependency Injection
```java
// Use constructor injection
@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final AccountService accountService;
    private final EventPublisher eventPublisher;
}

// Avoid field injection
@Service
public class PaymentService {
    @Autowired
    private PaymentRepository paymentRepository; // Avoid this
}
```

#### Configuration
```java
// Use @ConfigurationProperties for complex configuration
@ConfigurationProperties(prefix = "payment")
@Data
public class PaymentProperties {
    private Set<String> supportedCurrencies = Set.of("USD", "EUR", "ILS", "GBP");
    private BigDecimal maxAmount = new BigDecimal("1000000");
    private Duration cacheTimeout = Duration.ofMinutes(5);
}

// Use @Value for simple properties
@Component
public class PaymentService {
    @Value("${payment.max-amount:1000000}")
    private BigDecimal maxAmount;
}
```

#### Exception Handling
```java
// Use specific exception types
public class InsufficientBalanceException extends BusinessException {
    public InsufficientBalanceException(String message) {
        super(message);
    }
}

// Global exception handling
@ControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(InsufficientBalanceException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientBalance(InsufficientBalanceException ex) {
        return ResponseEntity.badRequest()
            .body(ErrorResponse.builder()
                .code("INSUFFICIENT_BALANCE")
                .message(ex.getMessage())
                .timestamp(Instant.now())
                .build());
    }
}
```

### Database Best Practices

#### Repository Pattern
```java
// Use Spring Data repositories
@Repository
public interface PaymentRepository extends MongoRepository<Payment, String> {
    List<Payment> findBySourceAccountIdAndStatus(String accountId, PaymentStatus status);
    List<Payment> findByCreatedAtBetween(Instant startDate, Instant endDate);
    
    @Query("{ 'sourceAccountId': ?0, 'status': ?1, 'createdAt': { $gte: ?2, $lte: ?3 } }")
    List<Payment> findPaymentsByAccountAndDateRange(String accountId, PaymentStatus status, 
                                                   Instant startDate, Instant endDate);
}
```

#### Transaction Management
```java
// Use @Transactional for database operations
@Service
@Transactional
public class PaymentService {
    public PaymentResponse createPayment(PaymentRequest request) {
        // All database operations in this method are transactional
        Account sourceAccount = accountService.getAccount(request.getSourceAccountId());
        Account destinationAccount = accountService.getAccount(request.getDestinationAccountId());
        
        // Process payment
        Payment payment = processPayment(request, sourceAccount, destinationAccount);
        
        // Save payment
        Payment savedPayment = paymentRepository.save(payment);
        
        // Update account balances
        accountService.updateBalance(sourceAccount.getId(), request.getAmount().negate());
        accountService.updateBalance(destinationAccount.getId(), request.getAmount());
        
        return mapToResponse(savedPayment);
    }
}
```

### Testing Best Practices

#### Unit Testing
```java
@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    @Mock
    private PaymentRepository paymentRepository;
    
    @Mock
    private AccountService accountService;
    
    @InjectMocks
    private PaymentService paymentService;
    
    @Test
    void createPayment_ValidRequest_ReturnsPaymentResponse() {
        // Given
        PaymentRequest request = PaymentRequest.builder()
            .sourceAccountId("ACC1")
            .destinationAccountId("ACC2")
            .amount(new BigDecimal("100.00"))
            .currency("USD")
            .build();
            
        Account sourceAccount = Account.builder()
            .id("ACC1")
            .balance(new BigDecimal("1000.00"))
            .build();
            
        when(accountService.getAccount("ACC1")).thenReturn(sourceAccount);
        when(paymentRepository.save(any(Payment.class))).thenReturn(savedPayment);
        
        // When
        PaymentResponse response = paymentService.createPayment(request);
        
        // Then
        assertThat(response.getPaymentId()).isNotNull();
        assertThat(response.getStatus()).isEqualTo("COMPLETED");
        verify(accountService).getAccount("ACC1");
        verify(paymentRepository).save(any(Payment.class));
    }
}
```

#### Integration Testing
```java
@SpringBootTest
@AutoConfigureTestDatabase
@TestPropertySource(properties = {
    "spring.data.mongodb.uri=mongodb://localhost:27017/paymentdb-test",
    "spring.kafka.bootstrap-servers=localhost:9092"
})
class PaymentIntegrationTest {
    @Autowired
    private TestRestTemplate restTemplate;
    
    @Autowired
    private PaymentRepository paymentRepository;
    
    @Test
    void createPayment_IntegrationTest() {
        // Given
        PaymentRequest request = PaymentRequest.builder()
            .sourceAccountId("ACC1")
            .destinationAccountId("ACC2")
            .amount(new BigDecimal("100.00"))
            .currency("USD")
            .build();
        
        // When
        ResponseEntity<PaymentResponse> response = restTemplate.postForEntity(
            "/api/v1/payments", request, PaymentResponse.class);
        
        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().getPaymentId()).isNotNull();
        
        // Verify database
        Optional<Payment> savedPayment = paymentRepository.findById(response.getBody().getPaymentId());
        assertThat(savedPayment).isPresent();
    }
}
```

## Development Workflow

### Git Workflow

#### Branch Strategy
```bash
# Main branches
main                    # Production-ready code
develop                 # Integration branch

# Feature branches
feature/payment-validation
feature/notification-templates
feature/kafka-integration

# Hotfix branches
hotfix/critical-bug-fix
```

#### Commit Messages
```bash
# Format: <type>(<scope>): <description>
feat(payment): add multi-currency support
fix(notification): resolve email template issue
docs(api): update payment endpoint documentation
test(service): add integration tests for payment flow
refactor(model): simplify payment model structure
```

#### Pull Request Process
1. **Create Feature Branch**
   ```bash
   git checkout -b feature/new-feature
   ```

2. **Develop and Test**
   ```bash
   # Make changes
   git add .
   git commit -m "feat(payment): implement new feature"
   
   # Run tests
   mvn test
   ```

3. **Create Pull Request**
   - Fill out PR template
   - Add reviewers
   - Link related issues

4. **Code Review**
   - Address reviewer feedback
   - Update tests if needed
   - Ensure CI passes

5. **Merge**
   - Squash and merge
   - Delete feature branch

### Development Commands

#### Build Commands
```bash
# Clean build
mvn clean compile

# Run tests
mvn test

# Package application
mvn package -DskipTests

# Install to local repository
mvn install
```

#### Docker Commands
```bash
# Start infrastructure
docker-compose up -d

# View logs
docker-compose logs -f payment-service

# Stop services
docker-compose down

# Rebuild services
docker-compose up -d --build
```

#### Testing Commands
```bash
# Run unit tests
mvn test

# Run integration tests
mvn test -Dtest=*IntegrationTest

# Run specific test class
mvn test -Dtest=PaymentServiceTest

# Run automated test suite
.\test-suite.ps1 -Verbose

# Run all tests with report
.\run-tests.ps1 -All -GenerateReport
```

## Debugging

### Local Debugging

#### IDE Debugging
1. **Set Breakpoints** in IDE
2. **Run in Debug Mode**
   ```bash
   mvn spring-boot:run -Dspring-boot.run.jvmArguments="-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5005"
   ```
3. **Attach Debugger** on port 5005

#### Logging
```java
// Use structured logging
@Slf4j
@Service
public class PaymentService {
    public PaymentResponse createPayment(PaymentRequest request) {
        log.info("Creating payment: sourceAccountId={}, destinationAccountId={}, amount={}", 
                request.getSourceAccountId(), request.getDestinationAccountId(), request.getAmount());
        
        try {
            // Process payment
            PaymentResponse response = processPayment(request);
            
            log.info("Payment created successfully: paymentId={}, status={}", 
                    response.getPaymentId(), response.getStatus());
            return response;
        } catch (Exception e) {
            log.error("Failed to create payment: sourceAccountId={}, error={}", 
                     request.getSourceAccountId(), e.getMessage(), e);
            throw e;
        }
    }
}
```

### Remote Debugging

#### Docker Debugging
```yaml
# docker-compose.debug.yml
version: '3.8'
services:
  payment-service:
    build: ./payment-service
    ports:
      - "8080:8080"
      - "5005:5005"  # Debug port
    environment:
      - JAVA_OPTS=-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=*:5005
```

#### Kubernetes Debugging
```yaml
# deployment-debug.yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: payment-service-debug
spec:
  template:
    spec:
      containers:
      - name: payment-service
        image: payment-service:debug
        ports:
        - containerPort: 8080
        - containerPort: 5005  # Debug port
        env:
        - name: JAVA_OPTS
          value: "-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=*:5005"
```

## Performance Optimization

### JVM Tuning
```bash
# Development JVM options
JAVA_OPTS="-Xms512m -Xmx1g -XX:+UseG1GC -XX:MaxGCPauseMillis=200"

# Production JVM options
JAVA_OPTS="-Xms2g -Xmx4g -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -XX:+UnlockExperimentalVMOptions -XX:+UseZGC"
```

### Database Optimization
```java
// Use indexes for frequently queried fields
@Document(collection = "payments")
@CompoundIndex(name = "account_status_date", def = "{'sourceAccountId': 1, 'status': 1, 'createdAt': -1}")
public class Payment {
    @Indexed
    private String sourceAccountId;
    
    @Indexed
    private String destinationAccountId;
    
    @Indexed
    private PaymentStatus status;
}
```

### Caching Strategy
```java
// Use Spring Cache
@Service
public class AccountService {
    @Cacheable(value = "accounts", key = "#accountId")
    public Account getAccount(String accountId) {
        return accountRepository.findById(accountId)
            .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountId));
    }
    
    @CacheEvict(value = "accounts", key = "#account.id")
    public Account updateAccount(Account account) {
        return accountRepository.save(account);
    }
}
```

## Code Quality

### Static Analysis

#### Checkstyle Configuration
```xml
<!-- checkstyle.xml -->
<?xml version="1.0"?>
<!DOCTYPE module PUBLIC
    "-//Checkstyle//DTD Checkstyle Configuration 1.3//EN"
    "https://checkstyle.org/dtds/configuration_1_3.dtd">
<module name="Checker">
    <module name="TreeWalker">
        <module name="JavadocMethod"/>
        <module name="JavadocType"/>
        <module name="JavadocVariable"/>
        <module name="JavadocStyle"/>
        <module name="ConstantName"/>
        <module name="LocalFinalVariableName"/>
        <module name="LocalVariableName"/>
        <module name="MemberName"/>
        <module name="MethodName"/>
        <module name="PackageName"/>
        <module name="ParameterName"/>
        <module name="StaticVariableName"/>
        <module name="TypeName"/>
    </module>
</module>
```

#### SpotBugs Configuration
```xml
<!-- pom.xml -->
<plugin>
    <groupId>com.github.spotbugs</groupId>
    <artifactId>spotbugs-maven-plugin</artifactId>
    <version>4.7.3.0</version>
    <configuration>
        <effort>Max</effort>
        <threshold>Low</threshold>
        <xmlOutput>true</xmlOutput>
    </configuration>
</plugin>
```

### Code Coverage

#### JaCoCo Configuration
```xml
<!-- pom.xml -->
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.8</version>
    <executions>
        <execution>
            <goals>
                <goal>prepare-agent</goal>
            </goals>
        </execution>
        <execution>
            <id>report</id>
            <phase>test</phase>
            <goals>
                <goal>report</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

#### Coverage Goals
- **Line Coverage**: > 80%
- **Branch Coverage**: > 70%
- **Method Coverage**: > 90%

## Contributing

### Contribution Guidelines

#### Before Contributing
1. **Read Documentation** - Understand the system architecture
2. **Check Issues** - Look for existing issues or create new ones
3. **Discuss Changes** - Talk to the team before major changes
4. **Follow Standards** - Adhere to coding standards and conventions

#### Contribution Process
1. **Fork Repository**
2. **Create Feature Branch**
3. **Make Changes**
4. **Add Tests**
5. **Update Documentation**
6. **Submit Pull Request**

#### Pull Request Template
```markdown
## Description
Brief description of changes

## Type of Change
- [ ] Bug fix
- [ ] New feature
- [ ] Breaking change
- [ ] Documentation update

## Testing
- [ ] Unit tests added/updated
- [ ] Integration tests added/updated
- [ ] Manual testing completed

## Checklist
- [ ] Code follows style guidelines
- [ ] Self-review completed
- [ ] Documentation updated
- [ ] Tests pass
```

### Code Review Guidelines

#### For Authors
- **Small PRs** - Keep changes focused and small
- **Clear Description** - Explain what and why
- **Test Coverage** - Include tests for new functionality
- **Documentation** - Update relevant documentation

#### For Reviewers
- **Be Constructive** - Provide helpful feedback
- **Check Logic** - Verify business logic is correct
- **Test Coverage** - Ensure adequate test coverage
- **Performance** - Consider performance implications

## Troubleshooting

### Common Issues

#### Build Issues
```bash
# Clean and rebuild
mvn clean install

# Check Java version
java -version

# Check Maven version
mvn -version
```

#### Docker Issues
```bash
# Clean Docker
docker system prune -a

# Rebuild images
docker-compose build --no-cache

# Check logs
docker-compose logs -f
```

#### Database Issues
```bash
# Check MongoDB connection
mongo --host localhost:27017 --eval "db.runCommand({ ping: 1 })"

# Check Redis connection
redis-cli -h localhost ping

# Reset databases
docker-compose down -v
docker-compose up -d
```

### Getting Help

#### Resources
- **Documentation**: `/docs` directory
- **API Reference**: Swagger UI
- **Issues**: GitHub Issues
- **Discussions**: GitHub Discussions

#### Contact
- **Team Lead**: [team-lead@company.com]
- **Backend Team**: [backend-team@company.com]
- **DevOps Team**: [devops-team@company.com]

---

This development guide provides comprehensive information for developers working on the Payment Processing System. For additional support, refer to the troubleshooting section or contact the development team.
