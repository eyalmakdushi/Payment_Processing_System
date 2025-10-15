# 📚 API Documentation

## Overview

This document provides comprehensive API documentation for the Payment Processing System, including all endpoints, request/response formats, error codes, and usage examples.

## Base URLs

- **Payment Service**: `http://localhost:8080/api/v1`
- **Notification Service**: `http://localhost:8081/api/v1`

## Authentication

Currently, the system uses API key authentication for service-to-service communication. Include the API key in the request headers:

```http
X-API-Key: your-api-key-here
```

## Common Response Formats

### Success Response
```json
{
  "status": "success",
  "data": { ... },
  "timestamp": "2025-10-12T15:30:00Z"
}
```

### Error Response
```json
{
  "status": "error",
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Invalid request parameters",
    "details": { ... }
  },
  "timestamp": "2025-10-12T15:30:00Z"
}
```

## Payment Service APIs

### Account Management

#### Create Account
Creates a new account in the system.

**Endpoint**: `POST /accounts`

**Request Body**:
```json
{
  "accountNumber": "1234567890",
  "accountHolderName": "John Doe",
  "accountHolderEmail": "john.doe@email.com",
  "accountHolderPhone": "+1234567890",
  "accountType": "CHECKING",
  "balance": 1000.00,
  "currency": "USD",
  "status": "ACTIVE",
  "dailyLimit": 5000.00,
  "dailyTransactionLimit": 10
}
```

**Response** (201 Created):
```json
{
  "id": "68eb8ea01a7ecd70a556e24a",
  "accountNumber": "1234567890",
  "accountHolderName": "John Doe",
  "accountHolderEmail": "john.doe@email.com",
  "accountHolderPhone": "+1234567890",
  "accountType": "CHECKING",
  "balance": 1000.00,
  "currency": "USD",
  "status": "ACTIVE",
  "dailyLimit": 5000.00,
  "dailyTransactionLimit": 10,
  "createdAt": "2025-10-12T15:30:00Z"
}
```

**Validation Rules**:
- `accountNumber`: Required, unique, 10 digits
- `accountHolderName`: Required, 2-100 characters
- `accountHolderEmail`: Required, valid email format
- `accountHolderPhone`: Required, valid phone format
- `accountType`: Required, one of: CHECKING, SAVINGS, BUSINESS
- `balance`: Required, non-negative decimal
- `currency`: Required, one of: USD, EUR, ILS, GBP
- `status`: Required, one of: ACTIVE, INACTIVE, FROZEN, CLOSED
- `dailyLimit`: Required, positive decimal
- `dailyTransactionLimit`: Required, positive integer

#### Get Account by ID
Retrieves account details by account ID.

**Endpoint**: `GET /accounts/{accountId}`

**Path Parameters**:
- `accountId` (string): Account ID

**Response** (200 OK):
```json
{
  "id": "68eb8ea01a7ecd70a556e24a",
  "accountNumber": "1234567890",
  "accountHolderName": "John Doe",
  "accountHolderEmail": "john.doe@email.com",
  "accountHolderPhone": "+1234567890",
  "accountType": "CHECKING",
  "balance": 849.25,
  "currency": "USD",
  "status": "ACTIVE",
  "dailyLimit": 5000.00,
  "dailyTransactionLimit": 10,
  "createdAt": "2025-10-12T15:30:00Z"
}
```

**Error Responses**:
- `404 Not Found`: Account not found
- `400 Bad Request`: Invalid account ID format

#### List All Accounts
Retrieves all accounts in the system.

**Endpoint**: `GET /accounts`

**Query Parameters**:
- `page` (optional): Page number (default: 0)
- `size` (optional): Page size (default: 20)
- `status` (optional): Filter by status
- `currency` (optional): Filter by currency

**Response** (200 OK):
```json
[
  {
    "id": "68eb8ea01a7ecd70a556e24a",
    "accountNumber": "1234567890",
    "accountHolderName": "John Doe",
    "balance": 849.25,
    "currency": "USD",
    "status": "ACTIVE"
  }
]
```

### Payment Operations

#### Create Payment
Creates a new payment between accounts.

**Endpoint**: `POST /payments`

**Request Body**:
```json
{
  "sourceAccountId": "68eb8ea01a7ecd70a556e24a",
  "destinationAccountId": "68eb8eaf1a7ecd70a556e24b",
  "amount": 100.50,
  "currency": "USD",
  "description": "Payment for invoice #12345",
  "reference": "INV-12345"
}
```

**Response** (201 Created):
```json
{
  "paymentId": "68eb8ed11a7ecd70a556e24c",
  "status": "COMPLETED",
  "sourceAccountId": "68eb8ea01a7ecd70a556e24a",
  "destinationAccountId": "68eb8eaf1a7ecd70a556e24b",
  "amount": 100.50,
  "currency": "USD",
  "description": "Payment for invoice #12345",
  "sourceBalanceAfter": 899.50,
  "destinationBalanceAfter": 600.50,
  "createdAt": "2025-10-12T15:30:00Z",
  "completedAt": "2025-10-12T15:30:00Z",
  "reference": "INV-12345"
}
```

**Validation Rules**:
- `sourceAccountId`: Required, valid account ID
- `destinationAccountId`: Required, valid account ID, different from source
- `amount`: Required, positive decimal, minimum 0.01
- `currency`: Required, one of: USD, EUR, ILS, GBP
- `description`: Optional, max 500 characters
- `reference`: Optional, max 100 characters

**Business Rules**:
- Source and destination accounts must exist and be ACTIVE
- Source account must have sufficient balance
- Both accounts must have the same currency
- Daily transaction limits must not be exceeded
- Source and destination accounts must be different

**Error Responses**:
- `400 Bad Request`: Validation errors
  - `INSUFFICIENT_BALANCE`: Source account has insufficient funds
  - `DAILY_LIMIT_EXCEEDED`: Daily transaction limit exceeded
  - `SAME_ACCOUNT`: Source and destination accounts are the same
  - `CURRENCY_MISMATCH`: Account currencies don't match
- `404 Not Found`: Account not found
- `422 Unprocessable Entity`: Account inactive or frozen

#### Get Payment by ID
Retrieves payment details by payment ID.

**Endpoint**: `GET /payments/{paymentId}`

**Path Parameters**:
- `paymentId` (string): Payment ID

**Response** (200 OK):
```json
{
  "paymentId": "68eb8ed11a7ecd70a556e24c",
  "status": "COMPLETED",
  "sourceAccountId": "68eb8ea01a7ecd70a556e24a",
  "destinationAccountId": "68eb8eaf1a7ecd70a556e24b",
  "amount": 100.50,
  "currency": "USD",
  "description": "Payment for invoice #12345",
  "sourceBalanceAfter": 899.50,
  "destinationBalanceAfter": 600.50,
  "createdAt": "2025-10-12T15:30:00Z",
  "completedAt": "2025-10-12T15:30:00Z",
  "reference": "INV-12345"
}
```

**Error Responses**:
- `404 Not Found`: Payment not found
- `400 Bad Request`: Invalid payment ID format

#### Get Payments by Account
Retrieves all payments for a specific account.

**Endpoint**: `GET /payments/account/{accountId}`

**Path Parameters**:
- `accountId` (string): Account ID

**Query Parameters**:
- `page` (optional): Page number (default: 0)
- `size` (optional): Page size (default: 20)
- `status` (optional): Filter by status (PENDING, COMPLETED, FAILED, CANCELLED)
- `startDate` (optional): Start date filter (ISO 8601)
- `endDate` (optional): End date filter (ISO 8601)

**Response** (200 OK):
```json
{
  "content": [
    {
      "paymentId": "68eb8ed11a7ecd70a556e24c",
      "status": "COMPLETED",
      "amount": 100.50,
      "currency": "USD",
      "createdAt": "2025-10-12T15:30:00Z"
    }
  ],
  "pageable": {
    "sort": {
      "sorted": true,
      "unsorted": false
    },
    "pageNumber": 0,
    "pageSize": 20
  },
  "totalElements": 1,
  "totalPages": 1,
  "last": true,
  "first": true,
  "numberOfElements": 1
}
```

#### Get Payment Statistics
Retrieves payment statistics for an account.

**Endpoint**: `GET /payments/account/{accountId}/statistics`

**Path Parameters**:
- `accountId` (string): Account ID

**Query Parameters**:
- `period` (required): Statistics period (DAILY, WEEKLY, MONTHLY)
- `date` (optional): Specific date (defaults to today, ISO 8601)

**Response** (200 OK):
```json
{
  "accountId": "68eb8ea01a7ecd70a556e24a",
  "period": "DAILY",
  "periodStart": "2025-10-12T00:00:00Z",
  "periodEnd": "2025-10-12T23:59:59Z",
  "totalTransactions": 5,
  "totalAmount": 500.75,
  "averageAmount": 100.15
}
```

#### Cancel Payment
Cancels a completed payment (reverses the transaction).

**Endpoint**: `POST /payments/{paymentId}/cancel`

**Path Parameters**:
- `paymentId` (string): Payment ID

**Response** (200 OK):
```json
{
  "paymentId": "68eb8ed11a7ecd70a556e24c",
  "status": "CANCELLED",
  "sourceAccountId": "68eb8ea01a7ecd70a556e24a",
  "destinationAccountId": "68eb8eaf1a7ecd70a556e24b",
  "amount": 100.50,
  "currency": "USD",
  "description": "Payment for invoice #12345",
  "sourceBalanceAfter": 1000.00,
  "destinationBalanceAfter": 500.00,
  "createdAt": "2025-10-12T15:30:00Z",
  "completedAt": "2025-10-12T15:30:00Z",
  "cancelledAt": "2025-10-12T15:35:00Z",
  "reference": "INV-12345"
}
```

**Business Rules**:
- Only COMPLETED payments can be cancelled
- Cancellation reverses the transaction (refunds both accounts)
- Cancelled payments cannot be cancelled again

**Error Responses**:
- `400 Bad Request`: Payment cannot be cancelled
- `404 Not Found`: Payment not found

## Notification Service APIs

### Health Check

#### Service Health
Checks the health status of the notification service.

**Endpoint**: `GET /health`

**Response** (200 OK):
```json
{
  "service": "notification-service",
  "status": "UP",
  "timestamp": "2025-10-12T15:30:00Z"
}
```

### Notification Management

#### Get Notification by ID
Retrieves notification details by notification ID.

**Endpoint**: `GET /notifications/{notificationId}`

**Path Parameters**:
- `notificationId` (string): Notification ID

**Response** (200 OK):
```json
{
  "id": "NOT-770e8400-e29b-41d4-a716-446655440000",
  "paymentId": "PAY-550e8400-e29b-41d4-a716-446655440000",
  "accountId": "ACC123456",
  "recipientEmail": "john.doe@email.com",
  "recipientPhone": "+1234567890",
  "type": "PAYMENT_COMPLETED",
  "channel": "EMAIL",
  "subject": "Payment Completed Successfully",
  "content": "Dear John Doe, Your payment of $100.50 has been completed...",
  "status": "SENT",
  "sentAt": "2025-10-12T15:30:05Z",
  "createdAt": "2025-10-12T15:30:01Z"
}
```

#### Get Notifications by Payment
Retrieves all notifications for a specific payment.

**Endpoint**: `GET /notifications/payment/{paymentId}`

**Path Parameters**:
- `paymentId` (string): Payment ID

**Response** (200 OK):
```json
[
  {
    "id": "NOT-770e8400-e29b-41d4-a716-446655440000",
    "type": "PAYMENT_COMPLETED",
    "channel": "EMAIL",
    "status": "SENT",
    "createdAt": "2025-10-12T15:30:01Z"
  },
  {
    "id": "NOT-770e8400-e29b-41d4-a716-446655440001",
    "type": "PAYMENT_RECEIVED",
    "channel": "SMS",
    "status": "SENT",
    "createdAt": "2025-10-12T15:30:02Z"
  }
]
```

#### Get Notifications by Account
Retrieves notification history for an account.

**Endpoint**: `GET /notifications/account/{accountId}`

**Path Parameters**:
- `accountId` (string): Account ID

**Query Parameters**:
- `page` (optional): Page number (default: 0)
- `size` (optional): Page size (default: 20)
- `status` (optional): Filter by status (PENDING, SENT, FAILED)
- `channel` (optional): Filter by channel (EMAIL, SMS)
- `startDate` (optional): Start date filter (ISO 8601)
- `endDate` (optional): End date filter (ISO 8601)

**Response** (200 OK):
```json
{
  "content": [
    {
      "id": "NOT-770e8400-e29b-41d4-a716-446655440000",
      "type": "PAYMENT_COMPLETED",
      "channel": "EMAIL",
      "status": "SENT",
      "createdAt": "2025-10-12T15:30:01Z"
    }
  ],
  "pageable": {
    "sort": {
      "sorted": true,
      "unsorted": false
    },
    "pageNumber": 0,
    "pageSize": 20
  },
  "totalElements": 1,
  "totalPages": 1,
  "last": true,
  "first": true,
  "numberOfElements": 1
}
```

#### Get Notification Statistics
Retrieves notification statistics.

**Endpoint**: `GET /notifications/statistics`

**Query Parameters**:
- `period` (optional): Statistics period (DAILY, WEEKLY, MONTHLY)
- `date` (optional): Specific date (defaults to today, ISO 8601)

**Response** (200 OK):
```json
{
  "period": "DAILY",
  "periodStart": "2025-10-12T00:00:00Z",
  "periodEnd": "2025-10-12T23:59:59Z",
  "totalNotifications": 150,
  "sentNotifications": 145,
  "failedNotifications": 5,
  "emailNotifications": 100,
  "smsNotifications": 50,
  "successRate": 96.67
}
```

#### Resend Notification
Resends a failed notification.

**Endpoint**: `POST /notifications/{notificationId}/resend`

**Path Parameters**:
- `notificationId` (string): Notification ID

**Response** (200 OK):
```json
{
  "id": "NOT-770e8400-e29b-41d4-a716-446655440000",
  "status": "SENT",
  "sentAt": "2025-10-12T15:35:00Z",
  "resendCount": 1
}
```

## Error Codes

### HTTP Status Codes

| Code | Description |
|------|-------------|
| 200 | OK - Request successful |
| 201 | Created - Resource created successfully |
| 400 | Bad Request - Invalid request parameters |
| 401 | Unauthorized - Authentication required |
| 403 | Forbidden - Insufficient permissions |
| 404 | Not Found - Resource not found |
| 409 | Conflict - Resource already exists |
| 422 | Unprocessable Entity - Business rule violation |
| 500 | Internal Server Error - Server error |

### Business Error Codes

| Code | Description |
|------|-------------|
| `ACCOUNT_NOT_FOUND` | Account does not exist |
| `ACCOUNT_INACTIVE` | Account is not active |
| `INSUFFICIENT_BALANCE` | Insufficient account balance |
| `DAILY_LIMIT_EXCEEDED` | Daily transaction limit exceeded |
| `SAME_ACCOUNT` | Source and destination accounts are the same |
| `CURRENCY_MISMATCH` | Account currencies don't match |
| `UNSUPPORTED_CURRENCY` | Currency not supported |
| `PAYMENT_NOT_FOUND` | Payment does not exist |
| `PAYMENT_CANNOT_BE_CANCELLED` | Payment cannot be cancelled |
| `VALIDATION_ERROR` | Request validation failed |

## Rate Limiting

The API implements rate limiting to prevent abuse:

- **Per Account**: 100 requests per minute
- **Per IP**: 1000 requests per minute
- **Global**: 10000 requests per minute

Rate limit headers are included in responses:
```http
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 95
X-RateLimit-Reset: 1634567890
```

## SDKs and Client Libraries

### Java Client
```java
// Maven dependency
<dependency>
    <groupId>com.example</groupId>
    <artifactId>payment-client</artifactId>
    <version>1.0.0</version>
</dependency>

// Usage
PaymentClient client = PaymentClient.builder()
    .baseUrl("http://localhost:8080/api/v1")
    .apiKey("your-api-key")
    .build();

PaymentResponse payment = client.createPayment(paymentRequest);
```

### JavaScript Client
```javascript
// NPM package
npm install @example/payment-client

// Usage
import { PaymentClient } from '@example/payment-client';

const client = new PaymentClient({
  baseUrl: 'http://localhost:8080/api/v1',
  apiKey: 'your-api-key'
});

const payment = await client.createPayment(paymentRequest);
```

## Testing

### Postman Collection
Import the provided Postman collection for easy API testing:
- File: `Payment-Assessment.postman_collection.json`
- Environment variables pre-configured
- All endpoints with example requests

### cURL Examples

#### Create Account
```bash
curl -X POST http://localhost:8080/api/v1/accounts \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "1234567890",
    "accountHolderName": "John Doe",
    "accountHolderEmail": "john.doe@email.com",
    "accountHolderPhone": "+1234567890",
    "accountType": "CHECKING",
    "balance": 1000.00,
    "currency": "USD",
    "status": "ACTIVE",
    "dailyLimit": 5000.00,
    "dailyTransactionLimit": 10
  }'
```

#### Create Payment
```bash
curl -X POST http://localhost:8080/api/v1/payments \
  -H "Content-Type: application/json" \
  -d '{
    "sourceAccountId": "68eb8ea01a7ecd70a556e24a",
    "destinationAccountId": "68eb8eaf1a7ecd70a556e24b",
    "amount": 100.50,
    "currency": "USD",
    "description": "Payment for invoice #12345",
    "reference": "INV-12345"
  }'
```

## Changelog

### Version 1.0.0 (2025-10-12)
- Initial API release
- Payment processing functionality
- Account management
- Notification system
- Multi-currency support
- Comprehensive validation
- Error handling
- Rate limiting
- API documentation

---

For more information, visit the [Swagger UI](http://localhost:8080/api/v1/swagger-ui.html) or contact the development team.
