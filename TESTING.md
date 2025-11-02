# Store System - Testing Guide

This document contains all test scenarios for the distributed store system.

## Prerequisites

1. Start all services:
```bash
docker-compose up -d
```

2. Verify all services are running:
```bash
docker-compose ps
```

Expected output:
- store_service (port 8090)
- bank_service (port 8081)
- delivery_service (port 8082)
- email_service (port 8083)
- frontend (port 8080)
- store_postgres (port 5439)

---

## Test Scenario 1: Happy Path (Normal Order Flow)

**Objective:** Verify complete order lifecycle from creation to delivery.

### Steps:

1. **Login to Frontend**
   - URL: http://localhost:8080/login
   - Username: `customer`
   - Password: `COMP5348`

2. **Create Order**
   - Select product: iPhone 15 Pro
   - Quantity: 1
   - Click "Place Order"
   - Note the Order ID (e.g., 50)

3. **Wait 15 seconds** for delivery simulation

4. **Check Order Status**
   - URL: http://localhost:8090/orders/50
   - Expected final status: `DELIVERED`

### Expected Results:

**Database Verification:**
```sql
-- Order should be DELIVERED
SELECT id, status_code, order_number, total_amount 
FROM orders WHERE id = 50;

-- Payment should be SUCCESS
SELECT order_id, status_code, amount 
FROM payment WHERE order_id = 50;

-- Bank transaction should show TRANSFER SUCCESS
SELECT order_id, type, status, amount 
FROM bank_transactions WHERE order_id = 50;

-- Delivery should be DELIVERED
SELECT order_id, status_code, delivered_at 
FROM delivery WHERE order_id = 50;

-- Stock should be reduced
SELECT product_id, quantity, reserved_quantity 
FROM stock WHERE product_id = 1;
```

**Email Logs:**
```bash
docker-compose logs email --tail=20
```
Expected emails:
1. Order Confirmation
2. Package Picked Up
3. In Transit
4. Delivered

---

## Test Scenario 2: Payment Failure

**Objective:** Verify system handles payment failures gracefully.

### Steps:

1. **Configure Bank to Fail**
   - Edit `docker-compose.yml`
   - Set: `BANK_SIM_FAIL_RATE=1.0` (100% failure)
   - Restart: `docker-compose restart bank`

2. **Create Order**
   - Login and place order
   - Note Order ID (e.g., 51)

3. **Check Order Status Immediately**
   - URL: http://localhost:8090/orders/51
   - Expected status: `PAYMENT_FAILED`

### Expected Results:
```sql
-- Order should be PAYMENT_FAILED
SELECT id, status_code FROM orders WHERE id = 51;

-- Payment should be FAILED
SELECT order_id, status_code FROM payment WHERE order_id = 51;

-- No delivery record should exist
SELECT COUNT(*) FROM delivery WHERE order_id = 51;  -- Should be 0

-- Stock should NOT be reduced
SELECT product_id, quantity FROM stock WHERE product_id = 1;
```

**Cleanup:**
```bash
# Reset bank service
docker-compose stop bank
# Edit docker-compose.yml: BANK_SIM_FAIL_RATE=0.0
docker-compose start bank
```

---

## Test Scenario 3: Delivery Service Failure

**Objective:** Verify compensation when delivery service is unavailable.

### Steps:

1. **Stop Delivery Service**
```bash
   docker-compose stop delivery
```

2. **Create Order**
   - Place order via frontend
   - Note Order ID (e.g., 52)

3. **Check Order Status**
   - Order should fail and compensate

### Expected Results:
```sql
-- Order should be CANCELLED or REFUNDED
SELECT id, status_code FROM orders WHERE id = 52;

-- Payment should be REFUNDED
SELECT order_id, status_code FROM payment WHERE order_id = 52;

-- Bank should have TRANSFER + REFUND
SELECT order_id, type, status 
FROM bank_transactions WHERE order_id = 52 
ORDER BY id;
```

**Cleanup:**
```bash
docker-compose start delivery
```

---

## Test Scenario 4: Stock Shortage

**Objective:** Verify system rejects orders when stock is insufficient.

### Steps:

1. **Reduce Stock in Database**
```sql
   UPDATE stock SET quantity = 0 WHERE product_id = 1;
```

2. **Try to Create Order**
   - Select iPhone 15 Pro
   - Quantity: 1
   - Click "Place Order"

3. **Expected Result**
   - Order should fail with stock shortage error
   - No order created
   - No payment processed

**Cleanup:**
```sql
UPDATE stock SET quantity = 100 WHERE product_id = 1;
```

---

## Test Scenario 5: Lost Package with Automatic Refund

**Objective:** Verify automatic refund when package is lost.

### Steps:

1. **Create Order**
   - Login and place order
   - Note Order ID immediately (e.g., 53)

2. **Manually Trigger Lost Package**
```bash
   curl -X POST "http://localhost:8082/delivery/simulate-lost?orderId=53"
```

3. **Wait 3 seconds and check status**
   - URL: http://localhost:8090/orders/53
   - Expected status: `REFUNDED`

### Expected Results:
```sql
-- Order should be REFUNDED
SELECT id, status_code FROM orders WHERE id = 53;

-- Payment should be REFUNDED
SELECT order_id, status_code FROM payment WHERE order_id = 53;

-- Bank should have TRANSFER + REFUND
SELECT order_id, type, status, amount 
FROM bank_transactions WHERE order_id = 53 
ORDER BY id;
-- Should show:
-- 1. TRANSFER, SUCCESS
-- 2. REFUND, REFUNDED

-- Delivery should be LOST
SELECT order_id, status_code FROM delivery WHERE order_id = 53;
```

**Email Logs:**
```bash
docker-compose logs email --tail=10
```
Expected emails:
1. Package Lost notification
2. Refund Issued notification

---

## Test Scenario 6: Idempotency

**Objective:** Verify duplicate requests don't create duplicate orders.

### Steps:

1. **Create Order with Idempotency Key**
```bash
   curl -X POST http://localhost:8090/orders \
     -H "Content-Type: application/json" \
     -H "X-Idempotency-Key: test-duplicate-123" \
     -d '{
       "userId": 1,
       "items": [{"productId": 1, "quantity": 2}]
     }'
```
   Note the order ID from response

2. **Repeat Same Request**
```bash
   curl -X POST http://localhost:8090/orders \
     -H "Content-Type: application/json" \
     -H "X-Idempotency-Key: test-duplicate-123" \
     -d '{
       "userId": 1,
       "items": [{"productId": 1, "quantity": 2}]
     }'
```

3. **Verify**
   - Should return same order ID
   - No duplicate order created

---

## Email Service Testing

### View Email Logs

**Frontend:**
- URL: http://localhost:8080/email-logs

**API:**
```bash
curl http://localhost:8083/email/logs
```

**Console Logs:**
```bash
docker-compose logs email --tail=50 --follow
```

---

## Useful Commands

### View All Service Logs
```bash
docker-compose logs --tail=100 --follow
```

### View Specific Service
```bash
docker-compose logs store --tail=50 --follow
docker-compose logs bank --tail=50
docker-compose logs delivery --tail=50
docker-compose logs email --tail=50
```

### Restart All Services
```bash
docker-compose down
docker-compose up -d
```

### Check Database
```bash
# Connect to PostgreSQL
psql -h localhost -p 5439 -U storeuser -d storedb

# Password: storepass
```

### Reset Database
```bash
docker-compose down -v
docker-compose up -d
```

---

## Test Checklist

Before demo, verify:
- [ ] All 5 services running
- [ ] Database initialized
- [ ] Frontend accessible (port 8080)
- [ ] Can login with customer/COMP5348
- [ ] Happy path works (Test 1)
- [ ] Lost package refund works (Test 5)
- [ ] Email logs showing
- [ ] Set loss_rate=0.0 for demo

---

## Troubleshooting

### Service Won't Start
```bash
docker-compose logs <service-name>
docker-compose restart <service-name>
```

### Database Connection Error
```bash
docker-compose restart postgres
# Wait 10 seconds
docker-compose restart store
```

### Port Already in Use
```bash
# Check what's using the port
netstat -ano | findstr :8090

# Stop the process or change port in docker-compose.yml
```

---

## Demo Script

**5-Minute Demo Flow:**

1. **Show Architecture** (30 seconds)
   - Explain microservices: Store, Bank, Delivery, Email
   - Show docker-compose.yml

2. **Happy Path** (2 minutes)
   - Login to frontend
   - Create order
   - Show order progressing through states
   - Show DELIVERED status

3. **Lost Package Scenario** (2 minutes)
   - Create new order
   - Manually trigger lost package
   - Show automatic refund
   - Check database for refund records

4. **Email Integration** (30 seconds)
   - Click "Email Logs"
   - Show all sent emails

5. **Q&A** (remaining time)

