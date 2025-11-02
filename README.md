# Store System - COMP5348 Group Project

**Group:** Tutorial-10-Group-02  
**Members:** Sadman, Tahan, Haruki, Jeffrey  
**Semester:** 2, 2025

## Project Overview

An enterprise-scale online store system with distributed services handling orders, payments, delivery, and notifications. Built with Spring Boot, PostgreSQL, and REST APIs.

## Architecture

- **Store Service** (Port 8090) - Main application handling orders and stock
- **Bank Service** (Port 8081) - Payment processing and refunds
- **DeliveryCo Service** (Port 8082) - Delivery tracking with callbacks
- **Email Service** (Port 8083) - Customer notifications
- **PostgreSQL** (Port 5439) - Relational database

## Project Structure

```
store-system/
├── store-service/          # Main Store application (Sadman + Tahan)
├── bank-service/           # Bank payment service (Tahan)
├── delivery-service/       # DeliveryCo service (Haruki)
├── email-service/          # Email notification service (Jeffrey)
├── docker-compose.yml      # All services orchestration
├── init-db.sql            # Database schema and sample data
└── README.md              # This file
```

## Prerequisites

- **Java 17** or higher
- **Maven 3.8+**
- **Docker Desktop** (for PostgreSQL and service orchestration)
- **Git**
- **IDE:** IntelliJ IDEA or VS Code with Spring Boot extensions

## Quick Start

### 1. Clone the Repository

```bash
git clone https://github.sydney.edu.au/COMP4348-5348-2025/Tutorial-10-Group-02-Project.git
cd Tutorial-10-Group-02-Project
```

### 2. Start All Services with Docker Compose

```bash
docker-compose up -d
```

This will start:
- PostgreSQL database (with schema and sample data)
- Store service on http://localhost:8080
- Bank service on http://localhost:8081
- DeliveryCo service on http://localhost:8082
- Email service on http://localhost:8083

### 3. Verify Services Are Running

```bash
# Check all containers
docker-compose ps

# Check Store health
curl http://localhost:8080/actuator/health

# Check Bank health
curl http://localhost:8081/actuator/health
```

### 4. Access the Application

- **Frontend:** http://localhost:8080
  
- **Store API Docs:** http://localhost:8080/swagger-ui.html
- **Database:** 
  - Host: localhost:5432
  - Database: storedb
  - Username: storeuser
  - Password: storepass

## Project Structure
```
store-system/
├── store-service/          # Main orchestrator
├── bank-service/           # Payment service
├── delivery-service/       # Shipping service
├── email-service/          # Notification service
├── frontend/               # Web UI
├── docker-compose.yml      # Service orchestration
├── init.sql               # Database schema
├── README.md              # This file
└── TESTING.md             # Test scenarios
```

## Key Features

- ✅ Saga orchestration pattern
- ✅ Compensation logic (refunds)
- ✅ Idempotency handling
- ✅ Circuit breaker pattern
- ✅ Retry mechanism
- ✅ Email notifications
- ✅ Transaction logging

### 5. Test Login

**Credentials:**
- Username: `customer`
- Password: `COMP5348`


## Development Workflow



### Running Individual Services Locally

If you want to run services outside Docker:

```bash
# Terminal 1: Start PostgreSQL only
docker-compose up -d postgres

# Terminal 2: Run Store service
cd store-service
mvn spring-boot:run

# Terminal 3: Run Bank service
cd bank-service
mvn spring-boot:run

# Terminal 4: Run DeliveryCo service
cd delivery-service
mvn spring-boot:run

# Terminal 5: Run Email service
cd email-service
mvn spring-boot:run
```

### Database Access

```bash
# Connect to PostgreSQL
docker exec -it store_postgres psql -U storeuser -d storedb

# Common queries
SELECT * FROM users;
SELECT * FROM product;
SELECT * FROM stock;
SELECT * FROM orders;
```

### Rebuild Services

```bash
# Rebuild all services
docker-compose build

# Rebuild specific service
docker-compose build store

# Restart services
docker-compose restart
```

### View Logs

```bash
# All services
docker-compose logs -f

# Specific service
docker-compose logs -f store
docker-compose logs -f bank
```

## API Endpoints

### Store Service (Port 8080)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/auth/login` | User login |
| POST | `/orders` | Create new order |
| GET | `/orders/{id}` | Get order details |
| POST | `/orders/{id}/cancel` | Cancel order |
| POST | `/delivery/status-callback` | Delivery status callback (internal) |
| GET | `/products` | List all products |
| GET | `/products/{id}/availability` | Check product availability |

### Bank Service (Port 8081)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/bank/transfer` | Process payment |
| POST | `/bank/refund` | Process refund |

### DeliveryCo Service (Port 8082)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/delivery/requests` | Request delivery pickup |

### Email Service (Port 8083)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/email/send` | Send email notification |

## Testing

### Happy Path Flow

1. Login as customer
2. Place an order for a product
3. Payment processed successfully
4. Delivery request created
5. Delivery status updates every ~5 seconds
6. Email notifications at each stage

### Failure Scenarios

**Scenario 1: Payment Failure**
- Order placed
- Payment declined by bank
- Order cancelled
- Stock reservation released
- Failure email sent

**Scenario 2: Package Lost**
- Order placed and paid
- Delivery in progress
- Package lost (5% chance)
- Automatic refund issued
- Loss notification email sent

### Simulating Failures

```bash
# Bank service accepts failure rate parameter
curl -X POST http://localhost:8081/bank/transfer?failRate=0.5 \
  -H "Content-Type: application/json" \
  -d '{"orderId": 1, "amount": 100.00, "customerAccount": "ACC001", "storeAccount": "STORE"}'
```

## Key Design Features

 **Idempotency:** Prevents duplicate orders and payments using idempotency keys  
 **Optimistic Locking:** Stock table uses version column to prevent race conditions  
 **Event Sourcing:** Delivery events stored in append-only log  
 **Stock Reservation:** Two-phase commit (reserve → finalize)  
 **Resilience Patterns:** Timeouts, retries, exponential backoff  
 **Multi-Warehouse:** Orders fulfilled from single or multiple warehouses  
 **Callback Security:** HMAC signature verification on delivery callbacks  

## Troubleshooting

### Port Already in Use

```bash
# Find process using port 8090
lsof -i :8090

# Kill the process
kill -9 <PID>
```

### Database Connection Issues

```bash
# Restart PostgreSQL
docker-compose restart postgres

# Check PostgreSQL logs
docker-compose logs postgres
```

### Service Not Starting

```bash
# Check service logs
docker-compose logs <service-name>

# Rebuild and restart
docker-compose down
docker-compose up --build
```

## Team Responsibilities

- **Sadman:** Store service core (orders, stock, database)
- **Tahan:** Bank service, payment integration, Resilience4j
- **Haruki:** DeliveryCo service, delivery simulator, callbacks
- **Jeffrey:** Email service, frontend, order cancellation

## Documentation

- Architecture diagram: See `/docs/architecture.md`
- ERD diagram: See `/docs/erd.md`
- Sequence diagrams: See `/docs/sequences.md`
- API contracts: See `/docs/api-contracts.yaml`

## Git Workflow

```bash
# Create feature branch
git checkout -b feature/your-feature-name

# Commit changes
git add .
git commit -m "feat: description of changes"

# Push to remote
git push origin feature/your-feature-name

# Create Pull Request on GitHub
```

## License

University of Sydney - Academic Project

## Contact

For questions, contact the team via Canvas or Ed Discussion.