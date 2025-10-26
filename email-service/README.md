# Email Service - Store System

## 概述

EmailService是Store System的邮件通知服务，负责处理所有客户邮件通知。

## 功能特性

- ✅ **RabbitMQ消息队列** - 异步消息处理
- ✅ **REST API端点**：`POST /email/send`（备用）
- ✅ **支持7种邮件类型**
- ✅ **控制台日志输出**（不发送真实邮件）
- ✅ **消息重试机制**（3次重试）
- ✅ **死信队列处理**（失败消息处理）
- ✅ **Spring Boot健康检查**
- ✅ **Docker容器化支持**

## 邮件类型

1. **ORDER_CONFIRMED** - 订单确认
2. **PAYMENT_FAILED** - 支付失败
3. **PICKED_UP** - 仓库取货
4. **IN_TRANSIT** - 运输中
5. **DELIVERED** - 配送完成
6. **ORDER_CANCELLED** - 订单取消
7. **REFUND_ISSUED** - 退款处理

## API 端点

### POST /email/send

发送邮件通知

**请求体：**
```json
{
  "to": "customer@example.com",
  "subject": "Order Confirmation",
  "body": "Your order has been confirmed",
  "type": "ORDER_CONFIRMED",
  "orderId": 123
}
```

**响应：**
```json
{
  "messageId": "uuid-string",
  "status": "SENT",
  "timestamp": "2024-01-15T10:30:00"
}
```

## 服务说明

EmailService是一个**纯后端服务**，不提供前端界面：

- **只提供REST API** - 供其他服务调用
- **不处理用户界面** - 前端属于Store Service
- **专注邮件功能** - 接收邮件请求并记录日志

## 运行方式

### 1. 使用Docker Compose（推荐）

```bash
# 启动所有服务（包括RabbitMQ）
docker-compose up -d

# 或者只启动EmailService和RabbitMQ
docker-compose up -d rabbitmq email
```

### 2. 本地运行

```bash
cd email-service
mvn spring-boot:run
```

### 3. 构建Docker镜像

```bash
cd email-service
docker build -t email-service .
```

## 测试

### 健康检查
```bash
curl http://localhost:8083/actuator/health
```

### 发送测试邮件
```bash
curl -X POST http://localhost:8083/email/send \
  -H "Content-Type: application/json" \
  -d '{
    "to": "test@example.com",
    "subject": "Test Email",
    "body": "This is a test email",
    "type": "ORDER_CONFIRMED",
    "orderId": 123
  }'
```

**注意**：EmailService不提供前端界面，只提供REST API供其他服务调用。

## Store服务集成

### RabbitMQ方式（推荐）

Store服务通过RabbitMQ发送邮件消息：

```java
@Autowired
private EmailMessageProducer emailMessageProducer;

private void sendEmailNotification(Long orderId, String customerEmail, String type) {
    EmailRequest request = new EmailRequest(
        customerEmail,
        "Order Update",
        "Your order status has been updated",
        type,
        orderId
    );
    
    // 异步发送到RabbitMQ队列
    emailMessageProducer.sendEmailMessage(request);
}
```

### REST API方式（备用）

```java
@Autowired
private RestTemplate restTemplate;

private void sendEmailNotification(Long orderId, String customerEmail, String type) {
    EmailRequest request = new EmailRequest(
        customerEmail,
        "Order Update",
        "Your order status has been updated",
        type,
        orderId
    );
    
    restTemplate.postForEntity(
        "http://email:8083/email/send",
        request,
        EmailResponse.class
    );
}
```

## 配置

- **端口**: 8083
- **健康检查**: `/actuator/health`
- **日志级别**: INFO
- **模板缓存**: 禁用（开发模式）

## 技术栈

- Spring Boot 3.2.0
- Java 17
- Thymeleaf
- Bootstrap 5
- Docker
- Maven
