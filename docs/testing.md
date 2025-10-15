# 🧪 Testing Guide

## Overview

This guide provides comprehensive information about testing strategies, practices, and tools used in the Payment Processing System. It covers unit testing, integration testing, API testing, and automated test suites.

## Testing Strategy

### Testing Pyramid

```mermaid
graph TB
    subgraph "Testing Pyramid"
        E2E[End-to-End Tests<br/>Few, Slow, Expensive]
        INT[Integration Tests<br/>Some, Medium, Medium]
        UNIT[Unit Tests<br/>Many, Fast, Cheap]
    end
    
    E2E --> INT
    INT --> UNIT
```

### Test Types

#### 1. Unit Tests
- **Purpose**: Test individual components in isolation
- **Scope**: Single class or method
- **Speed**: Fast (< 1 second per test)
- **Coverage**: High (80%+ line coverage)

#### 2. Integration Tests
- **Purpose**: Test component interactions
- **Scope**: Multiple components working together
- **Speed**: Medium (1-10 seconds per test)
- **Coverage**: Medium (key integration points)

#### 3. API Tests
- **Purpose**: Test API endpoints end-to-end
- **Scope**: Full request/response cycle
- **Speed**: Slow (10+ seconds per test)
- **Coverage**: Critical user journeys

#### 4. Performance Tests
- **Purpose**: Test system performance under load
- **Scope**: Full system
- **Speed**: Very slow (minutes to hours)
- **Coverage**: Performance characteristics

## Unit Testing

### Framework Setup

#### Dependencies
```xml
<!-- pom.xml -->
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.mockito</groupId>
        <artifactId>mockito-core</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.mockito</groupId>
        <artifactId>mockito-junit-jupiter</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.assertj</groupId>
        <artifactId>assertj-core</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

#### Test Configuration
```java
// Base test class
@ExtendWith(MockitoExtension.class)
abstract class BaseUnitTest {
    @Mock
    protected PaymentRepository paymentRepository;
    
    @Mock
    protected AccountService accountService;
    
    @Mock
    protected EventPublisher eventPublisher;
    
    @BeforeEach
    void setUp() {
        // Common setup for all tests
    }
}
```

### Service Layer Testing

#### Payment Service Tests
```java
@ExtendWith(MockitoExtension.class)
class PaymentServiceTest extends BaseUnitTest {
    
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
            .description("Test payment")
            .build();
            
        Account sourceAccount = Account.builder()
            .id("ACC1")
            .balance(new BigDecimal("1000.00"))
            .currency("USD")
            .status(AccountStatus.ACTIVE)
            .build();
            
        Account destinationAccount = Account.builder()
            .id("ACC2")
            .balance(new BigDecimal("500.00"))
            .currency("USD")
            .status(AccountStatus.ACTIVE)
            .build();
            
        Payment savedPayment = Payment.builder()
            .id("PAY1")
            .sourceAccountId("ACC1")
            .destinationAccountId("ACC2")
            .amount(new BigDecimal("100.00"))
            .currency("USD")
            .status(PaymentStatus.COMPLETED)
            .build();
        
        when(accountService.getAccount("ACC1")).thenReturn(sourceAccount);
        when(accountService.getAccount("ACC2")).thenReturn(destinationAccount);
        when(paymentRepository.save(any(Payment.class))).thenReturn(savedPayment);
        
        // When
        PaymentResponse response = paymentService.createPayment(request);
        
        // Then
        assertThat(response.getPaymentId()).isEqualTo("PAY1");
        assertThat(response.getStatus()).isEqualTo("COMPLETED");
        assertThat(response.getAmount()).isEqualTo(new BigDecimal("100.00"));
        
        verify(accountService).getAccount("ACC1");
        verify(accountService).getAccount("ACC2");
        verify(paymentRepository).save(any(Payment.class));
        verify(eventPublisher).publishPaymentCompleted(any(PaymentCompletedEvent.class));
    }
    
    @Test
    void createPayment_InsufficientBalance_ThrowsException() {
        // Given
        PaymentRequest request = PaymentRequest.builder()
            .sourceAccountId("ACC1")
            .destinationAccountId("ACC2")
            .amount(new BigDecimal("2000.00"))
            .currency("USD")
            .build();
            
        Account sourceAccount = Account.builder()
            .id("ACC1")
            .balance(new BigDecimal("1000.00"))
            .currency("USD")
            .status(AccountStatus.ACTIVE)
            .build();
            
        when(accountService.getAccount("ACC1")).thenReturn(sourceAccount);
        
        // When & Then
        assertThatThrownBy(() -> paymentService.createPayment(request))
            .isInstanceOf(InsufficientBalanceException.class)
            .hasMessage("Insufficient balance. Available: 1000.00, Required: 2000.00");
            
        verify(accountService).getAccount("ACC1");
        verifyNoInteractions(paymentRepository);
        verifyNoInteractions(eventPublisher);
    }
    
    @Test
    void createPayment_SameAccount_ThrowsException() {
        // Given
        PaymentRequest request = PaymentRequest.builder()
            .sourceAccountId("ACC1")
            .destinationAccountId("ACC1")
            .amount(new BigDecimal("100.00"))
            .currency("USD")
            .build();
        
        // When & Then
        assertThatThrownBy(() -> paymentService.createPayment(request))
            .isInstanceOf(SameAccountException.class)
            .hasMessage("Source and destination accounts cannot be the same");
            
        verifyNoInteractions(accountService);
        verifyNoInteractions(paymentRepository);
        verifyNoInteractions(eventPublisher);
    }
}
```

#### Account Service Tests
```java
@ExtendWith(MockitoExtension.class)
class AccountServiceTest extends BaseUnitTest {
    
    @InjectMocks
    private AccountService accountService;
    
    @Test
    void updateAccountBalance_ValidAmount_UpdatesBalance() {
        // Given
        String accountId = "ACC1";
        BigDecimal amount = new BigDecimal("100.00");
        
        Account account = Account.builder()
            .id(accountId)
            .balance(new BigDecimal("1000.00"))
            .build();
            
        Account updatedAccount = Account.builder()
            .id(accountId)
            .balance(new BigDecimal("1100.00"))
            .build();
        
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(accountRepository.save(any(Account.class))).thenReturn(updatedAccount);
        
        // When
        Account result = accountService.updateAccountBalance(accountId, amount);
        
        // Then
        assertThat(result.getBalance()).isEqualTo(new BigDecimal("1100.00"));
        verify(accountRepository).findById(accountId);
        verify(accountRepository).save(account);
    }
    
    @Test
    void updateAccountBalance_NegativeAmount_ThrowsException() {
        // Given
        String accountId = "ACC1";
        BigDecimal amount = new BigDecimal("-100.00");
        
        Account account = Account.builder()
            .id(accountId)
            .balance(new BigDecimal("50.00"))
            .build();
            
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        
        // When & Then
        assertThatThrownBy(() -> accountService.updateAccountBalance(accountId, amount))
            .isInstanceOf(InsufficientBalanceException.class)
            .hasMessage("Insufficient balance. Available: 50.00, Required: 100.00");
            
        verify(accountRepository).findById(accountId);
        verify(accountRepository, never()).save(any(Account.class));
    }
}
```

### Controller Layer Testing

#### Payment Controller Tests
```java
@WebMvcTest(PaymentController.class)
class PaymentControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private PaymentService paymentService;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Test
    void createPayment_ValidRequest_ReturnsCreated() throws Exception {
        // Given
        PaymentRequest request = PaymentRequest.builder()
            .sourceAccountId("ACC1")
            .destinationAccountId("ACC2")
            .amount(new BigDecimal("100.00"))
            .currency("USD")
            .description("Test payment")
            .build();
            
        PaymentResponse response = PaymentResponse.builder()
            .paymentId("PAY1")
            .status("COMPLETED")
            .amount(new BigDecimal("100.00"))
            .currency("USD")
            .build();
            
        when(paymentService.createPayment(any(PaymentRequest.class))).thenReturn(response);
        
        // When & Then
        mockMvc.perform(post("/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.paymentId").value("PAY1"))
            .andExpect(jsonPath("$.status").value("COMPLETED"))
            .andExpect(jsonPath("$.amount").value(100.00))
            .andExpect(jsonPath("$.currency").value("USD"));
            
        verify(paymentService).createPayment(any(PaymentRequest.class));
    }
    
    @Test
    void createPayment_InvalidRequest_ReturnsBadRequest() throws Exception {
        // Given
        PaymentRequest request = PaymentRequest.builder()
            .sourceAccountId("")
            .destinationAccountId("ACC2")
            .amount(new BigDecimal("-100.00"))
            .currency("USD")
            .build();
        
        // When & Then
        mockMvc.perform(post("/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
            
        verifyNoInteractions(paymentService);
    }
    
    @Test
    void getPayment_ValidId_ReturnsPayment() throws Exception {
        // Given
        String paymentId = "PAY1";
        PaymentResponse response = PaymentResponse.builder()
            .paymentId(paymentId)
            .status("COMPLETED")
            .amount(new BigDecimal("100.00"))
            .build();
            
        when(paymentService.getPaymentById(paymentId)).thenReturn(response);
        
        // When & Then
        mockMvc.perform(get("/payments/{id}", paymentId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.paymentId").value(paymentId))
            .andExpect(jsonPath("$.status").value("COMPLETED"))
            .andExpect(jsonPath("$.amount").value(100.00));
            
        verify(paymentService).getPaymentById(paymentId);
    }
}
```

## Integration Testing

### Test Configuration

#### Test Properties
```yaml
# application-test.yaml
server:
  port: 0  # Random port for tests

spring:
  data:
    mongodb:
      uri: mongodb://localhost:27017/paymentdb-test
  redis:
    host: localhost
    port: 6379
  kafka:
    bootstrap-servers: localhost:9092
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
    consumer:
      group-id: payment-service-test-group
      auto-offset-reset: earliest

logging:
  level:
    root: WARN
    com.example.payment: DEBUG
```

#### Test Containers Setup
```java
@Testcontainers
@SpringBootTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PaymentIntegrationTest {
    
    @Container
    static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:7.0")
            .withReuse(true);
    
    @Container
    static GenericContainer<?> redisContainer = new GenericContainer<>("redis:7.2-alpine")
            .withExposedPorts(6379)
            .withReuse(true);
    
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongoDBContainer::getReplicaSetUrl);
        registry.add("spring.redis.host", redisContainer::getHost);
        registry.add("spring.redis.port", redisContainer::getFirstMappedPort);
    }
}
```

### Full Integration Tests

#### Payment Flow Integration Test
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
    
    @Autowired
    private AccountRepository accountRepository;
    
    @BeforeEach
    void setUp() {
        // Clean up test data
        paymentRepository.deleteAll();
        accountRepository.deleteAll();
        
        // Create test accounts
        Account sourceAccount = Account.builder()
            .accountNumber("TEST001")
            .accountHolderName("Test User 1")
            .accountHolderEmail("test1@email.com")
            .accountHolderPhone("+1234567890")
            .accountType(AccountType.CHECKING)
            .balance(new BigDecimal("1000.00"))
            .currency("USD")
            .status(AccountStatus.ACTIVE)
            .dailyLimit(new BigDecimal("5000.00"))
            .dailyTransactionLimit(10)
            .build();
            
        Account destinationAccount = Account.builder()
            .accountNumber("TEST002")
            .accountHolderName("Test User 2")
            .accountHolderEmail("test2@email.com")
            .accountHolderPhone("+1987654321")
            .accountType(AccountType.SAVINGS)
            .balance(new BigDecimal("500.00"))
            .currency("USD")
            .status(AccountStatus.ACTIVE)
            .dailyLimit(new BigDecimal("3000.00"))
            .dailyTransactionLimit(5)
            .build();
            
        accountRepository.save(sourceAccount);
        accountRepository.save(destinationAccount);
    }
    
    @Test
    void completePaymentFlow_IntegrationTest() {
        // Given
        PaymentRequest request = PaymentRequest.builder()
            .sourceAccountId("TEST001")
            .destinationAccountId("TEST002")
            .amount(new BigDecimal("100.50"))
            .currency("USD")
            .description("Integration test payment")
            .reference("INT-001")
            .build();
        
        // When - Create payment
        ResponseEntity<PaymentResponse> createResponse = restTemplate.postForEntity(
            "/api/v1/payments", request, PaymentResponse.class);
        
        // Then - Verify payment creation
        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        PaymentResponse paymentResponse = createResponse.getBody();
        assertThat(paymentResponse.getPaymentId()).isNotNull();
        assertThat(paymentResponse.getStatus()).isEqualTo("COMPLETED");
        assertThat(paymentResponse.getAmount()).isEqualTo(new BigDecimal("100.50"));
        
        // When - Get payment by ID
        ResponseEntity<PaymentResponse> getResponse = restTemplate.getForEntity(
            "/api/v1/payments/" + paymentResponse.getPaymentId(), PaymentResponse.class);
        
        // Then - Verify payment retrieval
        assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        PaymentResponse retrievedPayment = getResponse.getBody();
        assertThat(retrievedPayment.getPaymentId()).isEqualTo(paymentResponse.getPaymentId());
        assertThat(retrievedPayment.getStatus()).isEqualTo("COMPLETED");
        
        // When - Get payment statistics
        ResponseEntity<PaymentStatisticsResponse> statsResponse = restTemplate.getForEntity(
            "/api/v1/payments/account/TEST001/statistics?period=DAILY", 
            PaymentStatisticsResponse.class);
        
        // Then - Verify statistics
        assertThat(statsResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        PaymentStatisticsResponse stats = statsResponse.getBody();
        assertThat(stats.getTotalTransactions()).isEqualTo(1);
        assertThat(stats.getTotalAmount()).isEqualTo(new BigDecimal("100.50"));
        
        // When - Cancel payment
        ResponseEntity<PaymentResponse> cancelResponse = restTemplate.postForEntity(
            "/api/v1/payments/" + paymentResponse.getPaymentId() + "/cancel", 
            null, PaymentResponse.class);
        
        // Then - Verify payment cancellation
        assertThat(cancelResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        PaymentResponse cancelledPayment = cancelResponse.getBody();
        assertThat(cancelledPayment.getStatus()).isEqualTo("CANCELLED");
        
        // Verify database state
        Optional<Payment> savedPayment = paymentRepository.findById(paymentResponse.getPaymentId());
        assertThat(savedPayment).isPresent();
        assertThat(savedPayment.get().getStatus()).isEqualTo(PaymentStatus.CANCELLED);
    }
}
```

## API Testing

### Automated API Test Suite

#### PowerShell Test Suite
```powershell
# test-suite.ps1
function Test-Endpoint {
    param(
        [string]$Url,
        [string]$Method = "GET",
        [hashtable]$Body = $null,
        [string]$ExpectedStatus = "200",
        [string]$TestName
    )
    
    try {
        Write-TestLog "Testing: $TestName" $Blue
        
        if ($Body) {
            $jsonBody = $Body | ConvertTo-Json -Depth 10
            $response = Invoke-WebRequest -Uri $Url -Method $Method -Body $jsonBody -ContentType "application/json"
        } else {
            $response = Invoke-WebRequest -Uri $Url -Method $Method
        }
        
        if ($response.StatusCode -eq $ExpectedStatus) {
            Write-TestLog "✅ PASS - Status: $($response.StatusCode)" $Green
            return $true
        } else {
            Write-TestLog "❌ FAIL - Expected: $ExpectedStatus, Got: $($response.StatusCode)" $Red
            return $false
        }
    }
    catch {
        if ($_.Exception.Response.StatusCode -eq $ExpectedStatus) {
            Write-TestLog "✅ PASS - Expected Error: $($_.Exception.Response.StatusCode)" $Green
            return $true
        } else {
            Write-TestLog "❌ FAIL - Unexpected Error: $($_.Exception.Message)" $Red
            return $false
        }
    }
}

function Test-PaymentFlow {
    Write-TestLog "=== Testing Payment Flow ===" $Yellow
    
    # Create test accounts
    $account1 = @{
        accountNumber = "AUTO001"
        accountHolderName = "Auto Test User 1"
        accountHolderEmail = "auto1@test.com"
        accountHolderPhone = "+1234567890"
        accountType = "CHECKING"
        balance = 1000.00
        currency = "USD"
        status = "ACTIVE"
        dailyLimit = 5000.00
        dailyTransactionLimit = 10
    }
    
    $account2 = @{
        accountNumber = "AUTO002"
        accountHolderName = "Auto Test User 2"
        accountHolderEmail = "auto2@test.com"
        accountHolderPhone = "+1987654321"
        accountType = "SAVINGS"
        balance = 500.00
        currency = "USD"
        status = "ACTIVE"
        dailyLimit = 3000.00
        dailyTransactionLimit = 5
    }
    
    # Create accounts
    $response1 = Invoke-WebRequest -Uri "http://localhost:8080/api/v1/accounts" -Method POST -Body ($account1 | ConvertTo-Json) -ContentType "application/json"
    $acc1 = $response1.Content | ConvertFrom-Json
    
    $response2 = Invoke-WebRequest -Uri "http://localhost:8080/api/v1/accounts" -Method POST -Body ($account2 | ConvertTo-Json) -ContentType "application/json"
    $acc2 = $response2.Content | ConvertFrom-Json
    
    # Test payment
    $payment = @{
        sourceAccountId = $acc1.id
        destinationAccountId = $acc2.id
        amount = 100.50
        currency = "USD"
        description = "Automated test payment"
        reference = "AUTO-001"
    }
    
    $paymentResponse = Invoke-WebRequest -Uri "http://localhost:8080/api/v1/payments" -Method POST -Body ($payment | ConvertTo-Json) -ContentType "application/json"
    $paymentResult = $paymentResponse.Content | ConvertFrom-Json
    
    # Test get payment
    $getPaymentResponse = Invoke-WebRequest -Uri "http://localhost:8080/api/v1/payments/$($paymentResult.paymentId)" -Method GET
    
    # Test statistics
    $statsResponse = Invoke-WebRequest -Uri "http://localhost:8080/api/v1/payments/account/$($acc1.id)/statistics?period=DAILY" -Method GET
    $stats = $statsResponse.Content | ConvertFrom-Json
    
    # Test cancel payment
    $cancelResponse = Invoke-WebRequest -Uri "http://localhost:8080/api/v1/payments/$($paymentResult.paymentId)/cancel" -Method POST
    $cancelResult = $cancelResponse.Content | ConvertFrom-Json
    
    return $true
}
```

### Postman Collection Testing

#### Collection Structure
```json
{
  "info": {
    "name": "Payment Assessment - API Collection",
    "description": "Comprehensive API collection for Payment Processing System"
  },
  "item": [
    {
      "name": "Infrastructure Health",
      "item": [
        {
          "name": "Payment Service Health",
          "request": {
            "method": "GET",
            "url": "{{payment_service_url}}/actuator/health"
          }
        }
      ]
    },
    {
      "name": "Account Management",
      "item": [
        {
          "name": "Create Account - USD",
          "request": {
            "method": "POST",
            "url": "{{payment_service_url}}/accounts",
            "body": {
              "mode": "raw",
              "raw": "{\n  \"accountNumber\": \"USD123456\",\n  \"accountHolderName\": \"John Doe\",\n  \"accountHolderEmail\": \"john.doe@email.com\",\n  \"accountHolderPhone\": \"+1234567890\",\n  \"accountType\": \"CHECKING\",\n  \"balance\": 1000.00,\n  \"currency\": \"USD\",\n  \"status\": \"ACTIVE\",\n  \"dailyLimit\": 5000.00,\n  \"dailyTransactionLimit\": 10\n}"
            }
          }
        }
      ]
    }
  ]
}
```

## Performance Testing

### Load Testing with JMeter

#### JMeter Test Plan
```xml
<?xml version="1.0" encoding="UTF-8"?>
<jmeterTestPlan version="1.2">
  <hashTree>
    <TestPlan guiclass="TestPlanGui" testclass="TestPlan" testname="Payment System Load Test">
      <stringProp name="TestPlan.comments">Load test for payment processing system</stringProp>
      <boolProp name="TestPlan.functional_mode">false</boolProp>
      <boolProp name="TestPlan.serialize_threadgroups">false</boolProp>
      <elementProp name="TestPlan.arguments" elementType="Arguments" guiclass="ArgumentsPanel">
        <collectionProp name="Arguments.arguments">
          <elementProp name="baseUrl" elementType="Argument">
            <stringProp name="Argument.name">baseUrl</stringProp>
            <stringProp name="Argument.value">http://localhost:8080/api/v1</stringProp>
          </elementProp>
        </collectionProp>
      </elementProp>
    </TestPlan>
    <hashTree>
      <ThreadGroup guiclass="ThreadGroupGui" testclass="ThreadGroup" testname="Payment Load Test">
        <stringProp name="ThreadGroup.on_sample_error">continue</stringProp>
        <elementProp name="ThreadGroup.main_controller" elementType="LoopController">
          <boolProp name="LoopController.continue_forever">false</boolProp>
          <stringProp name="LoopController.loops">100</stringProp>
        </elementProp>
        <stringProp name="ThreadGroup.num_threads">10</stringProp>
        <stringProp name="ThreadGroup.ramp_time">10</stringProp>
      </ThreadGroup>
      <hashTree>
        <HTTPSamplerProxy guiclass="HttpTestSampleGui" testclass="HTTPSamplerProxy" testname="Create Payment">
          <elementProp name="HTTPsampler.Arguments" elementType="Arguments">
            <collectionProp name="Arguments.arguments">
              <elementProp name="" elementType="HTTPArgument">
                <boolProp name="HTTPArgument.always_encode">false</boolProp>
                <stringProp name="Argument.value">{"sourceAccountId":"ACC1","destinationAccountId":"ACC2","amount":100.00,"currency":"USD","description":"Load test payment"}</stringProp>
                <stringProp name="Argument.metadata">=</stringProp>
              </elementProp>
            </collectionProp>
          </elementProp>
          <stringProp name="HTTPSampler.domain">localhost</stringProp>
          <stringProp name="HTTPSampler.port">8080</stringProp>
          <stringProp name="HTTPSampler.path">/api/v1/payments</stringProp>
          <stringProp name="HTTPSampler.method">POST</stringProp>
        </HTTPSamplerProxy>
        <hashTree/>
      </hashTree>
    </hashTree>
  </hashTree>
</jmeterTestPlan>
```

### Performance Benchmarks

#### Target Performance Metrics
- **Response Time**: < 200ms (95th percentile)
- **Throughput**: > 1000 requests/second
- **Error Rate**: < 0.1%
- **Availability**: > 99.9%

#### Performance Test Scenarios
1. **Normal Load**: 100 concurrent users
2. **Peak Load**: 500 concurrent users
3. **Stress Test**: 1000 concurrent users
4. **Spike Test**: Sudden load increase
5. **Endurance Test**: Sustained load for 1 hour

## Test Automation

### CI/CD Integration

#### GitHub Actions Workflow
```yaml
name: Test Suite

on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main]

jobs:
  unit-tests:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v3
    - name: Set up JDK 21
      uses: actions/setup-java@v3
      with:
        java-version: '21'
        distribution: 'temurin'
    - name: Run unit tests
      run: |
        cd payment-service
        mvn test
        cd ../notification-service
        mvn test

  integration-tests:
    runs-on: ubuntu-latest
    services:
      mongodb:
        image: mongo:7.0
        ports:
          - 27017:27017
      redis:
        image: redis:7.2-alpine
        ports:
          - 6379:6379
    steps:
    - uses: actions/checkout@v3
    - name: Set up JDK 21
      uses: actions/setup-java@v3
      with:
        java-version: '21'
        distribution: 'temurin'
    - name: Run integration tests
      run: |
        cd payment-service
        mvn test -Dtest=*IntegrationTest
        cd ../notification-service
        mvn test -Dtest=*IntegrationTest

  api-tests:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v3
    - name: Start infrastructure
      run: docker-compose up -d
    - name: Wait for services
      run: sleep 30
    - name: Run API tests
      run: |
        chmod +x test-suite.ps1
        pwsh -File test-suite.ps1
    - name: Upload test results
      uses: actions/upload-artifact@v3
      if: always()
      with:
        name: test-results
        path: test-report.md
```

### Test Reporting

#### Test Results Format
```markdown
# Test Results Report

## Summary
- **Total Tests**: 150
- **Passed**: 145
- **Failed**: 3
- **Skipped**: 2
- **Success Rate**: 96.7%

## Test Categories
- **Unit Tests**: 100 tests (98% pass rate)
- **Integration Tests**: 30 tests (93% pass rate)
- **API Tests**: 20 tests (95% pass rate)

## Failed Tests
1. **PaymentServiceTest.createPayment_InsufficientBalance**
   - **Error**: Expected exception not thrown
   - **Fix**: Update balance validation logic

2. **PaymentIntegrationTest.completePaymentFlow**
   - **Error**: Database connection timeout
   - **Fix**: Increase connection timeout

3. **ApiTest.ValidationErrors**
   - **Error**: 500 instead of 400 for negative amount
   - **Fix**: Update validation error handling
```

## Test Data Management

### Test Data Setup

#### Database Seeding
```java
@Component
public class TestDataSeeder {
    
    @Autowired
    private AccountRepository accountRepository;
    
    @PostConstruct
    public void seedTestData() {
        if (accountRepository.count() == 0) {
            // Create test accounts
            Account account1 = Account.builder()
                .accountNumber("TEST001")
                .accountHolderName("Test User 1")
                .accountHolderEmail("test1@email.com")
                .accountHolderPhone("+1234567890")
                .accountType(AccountType.CHECKING)
                .balance(new BigDecimal("1000.00"))
                .currency("USD")
                .status(AccountStatus.ACTIVE)
                .dailyLimit(new BigDecimal("5000.00"))
                .dailyTransactionLimit(10)
                .build();
                
            Account account2 = Account.builder()
                .accountNumber("TEST002")
                .accountHolderName("Test User 2")
                .accountHolderEmail("test2@email.com")
                .accountHolderPhone("+1987654321")
                .accountType(AccountType.SAVINGS)
                .balance(new BigDecimal("500.00"))
                .currency("USD")
                .status(AccountStatus.ACTIVE)
                .dailyLimit(new BigDecimal("3000.00"))
                .dailyTransactionLimit(5)
                .build();
                
            accountRepository.save(account1);
            accountRepository.save(account2);
        }
    }
}
```

#### Test Data Cleanup
```java
@ExtendWith(MockitoExtension.class)
class BaseTest {
    
    @Autowired
    private PaymentRepository paymentRepository;
    
    @Autowired
    private AccountRepository accountRepository;
    
    @BeforeEach
    void setUp() {
        // Clean up test data
        paymentRepository.deleteAll();
        accountRepository.deleteAll();
    }
    
    @AfterEach
    void tearDown() {
        // Additional cleanup if needed
    }
}
```

## Best Practices

### Test Organization
- **Arrange-Act-Assert**: Clear test structure
- **Descriptive Names**: Test names should describe the scenario
- **Single Responsibility**: Each test should test one thing
- **Independent Tests**: Tests should not depend on each other

### Test Maintenance
- **Regular Updates**: Keep tests updated with code changes
- **Remove Obsolete Tests**: Delete tests for removed functionality
- **Refactor Tests**: Improve test readability and maintainability
- **Monitor Test Performance**: Keep test execution time reasonable

### Test Coverage
- **Line Coverage**: Aim for 80%+ line coverage
- **Branch Coverage**: Aim for 70%+ branch coverage
- **Method Coverage**: Aim for 90%+ method coverage
- **Critical Path Coverage**: Ensure all critical paths are tested

---

This testing guide provides comprehensive information about testing strategies and practices for the Payment Processing System. For additional support, refer to the troubleshooting section or contact the development team.
