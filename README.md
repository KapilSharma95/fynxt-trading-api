# FYNXT Order Booking & Portfolio API

Spring Boot 3.5 · Java 21 · MySQL 8.0 · phpMyAdmin

---

## Overview

FYNXT Order Booking & Portfolio API is a Spring Boot REST application that allows traders to:

* Place BUY and SELL orders
* Fill or cancel orders
* Maintain trader portfolios
* Analyze portfolio sector overlap
* Handle concurrent requests safely using database locking

The application uses Spring Boot, Spring Data JPA, MySQL and follows a layered architecture.

---

## Technology Stack

* Java 21
* Spring Boot 3.5
* Spring Data JPA
* MySQL 8.0
* Maven
* Lombok
* JUnit 5
* Mockito

---

## Prerequisites

Before running the project, install:

* Java 21
* Maven 3.9+
* MySQL 8.0
* phpMyAdmin

---

## Database Setup

Create database in MySQL:

```sql
CREATE DATABASE tradingdb;
```

Verify database:

```sql
SHOW DATABASES;
```

---

## MySQL Configuration

Update `application.properties`:

```properties
spring.application.name=trading-api

spring.datasource.url=jdbc:mysql://localhost:3306/tradingdb?useSSL=false&serverTimezone=Asia/Kolkata
spring.datasource.username=root
spring.datasource.password=
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect

spring.jpa.open-in-view=false

server.port=8080
```

---

## MySQL Dependency

Ensure the following dependency exists in `pom.xml`:

```xml
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
</dependency>
```

---

## Build & Run

Clean and build:

```bash
mvn clean install
```

Run application:

```bash
mvn spring-boot:run
```

Application URL:

```text
http://localhost:8080
```

---

## Run Tests

```bash
mvn test
```

---

## API Reference

### Place Order

```http
POST /api/orders
```

Request:

```json
{
  "traderId": "T001",
  "stock": "AAPL",
  "sector": "TECH",
  "quantity": 50,
  "side": "BUY"
}
```

---

### Fill Order

```http
PUT /api/orders/{id}/fill
```

---

### Cancel Order

```http
PUT /api/orders/{id}/cancel
```

---

### Get Portfolio

```http
GET /api/portfolio/{traderId}
```

---

### Sector Overlap Analysis

```http
GET /api/portfolio/{traderId}/sector-overlap
```

---

### Add Position

```http
POST /api/portfolio/{traderId}/positions
```

---

## Architecture

```text
controller
│
├── OrderController
└── PortfolioController

service
│
├── OrderService
└── PortfolioService

repository
│
├── OrderRepository
└── PositionRepository

domain
│
├── Order
├── Position
└── Enums

analysis
│
└── SectorOverlapAnalyzer

exception
│
└── GlobalExceptionHandler
```

---

## Concurrency Handling

### Pending Order Limit

Uses:

```java
@Lock(PESSIMISTIC_WRITE)
```

Prevents more than 3 pending orders per trader.

### Fill / Cancel Race Condition

Uses:

```java
@Version
```

Optimistic locking prevents duplicate updates.

### Portfolio Update Race

Uses:

```java
@Lock(PESSIMISTIC_WRITE)
```

Ensures quantity updates remain consistent.

---

## Tables Created Automatically

When application starts, Hibernate creates:

* orders
* positions

Verify using phpMyAdmin.

---

## Future Improvements

* Swagger/OpenAPI
* JWT Authentication
* Redis Cache
* Flyway Migration
* Audit Logging
* Docker Support
* Pagination & Sorting

---

## Author

Kapil Sharma
Java Backend Developer
