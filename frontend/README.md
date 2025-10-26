# Frontend - Store System

## 概述

Frontend是Store System的前端界面，使用Thymeleaf模板引擎构建用户界面。

**⚠️ 重要说明：**
- 这是**前端演示项目**，包含模拟的API端点
- 实际的Store Service逻辑由队友负责
- 合并时请替换模拟API为真实的Store Service调用

## 功能特性

- ✅ **用户登录** - 用户名：customer，密码：COMP5348
- ✅ **订单表单** - 产品选择和数量输入
- ✅ **订单确认** - 显示订单详情和总价
- ✅ **订单状态** - 配送进度时间线
- ✅ **取消订单** - 取消未发货订单
- ✅ **响应式设计** - Bootstrap 5界面
- ✅ **Spring Boot集成** - Thymeleaf模板引擎

## 页面功能

### 1. 登录页面 (`/login`)
- 用户认证
- 错误提示
- 演示凭据显示

### 2. 订单表单 (`/order-form`)
- 产品下拉选择
- 数量输入
- 产品信息展示

### 3. 订单确认 (`/order-form` POST)
- 订单详情显示
- 总价计算
- 下一步指引

### 4. 订单状态 (`/order-status`)
- 订单信息
- 配送时间线
- 取消订单按钮

### 5. 订单取消 (`/cancel-order`)
- 取消确认
- 退款信息
- 后续步骤

## 运行方式

### 1. 本地运行

```bash
cd frontend
mvn spring-boot:run
```

访问：`http://localhost:8080`

### 2. Docker运行

```bash
# 构建镜像
docker build -t frontend .

# 运行容器
docker run -p 8080:8080 frontend
```

### 3. 使用Docker Compose

```bash
# 在项目根目录
docker-compose up -d frontend
```

## 测试流程

1. **访问首页**：`http://localhost:8080`
2. **登录**：
   - 用户名：`customer`
   - 密码：`COMP5348`
3. **测试订单流程**：
   - 选择产品
   - 输入数量
   - 提交订单
   - 查看确认页面
4. **测试订单状态**：
   - 查看配送时间线
   - 测试取消功能

## 技术栈

- Spring Boot 3.2.0
- Thymeleaf
- Bootstrap 5
- Font Awesome
- Java 17
- Maven

## 合并注意事项

### 与Store Service集成

当前前端包含模拟的API端点（`/api/*`），合并时需要：

1. **移除模拟API** - 删除`StoreApiController.java`
2. **调用真实API** - 修改`WebController.java`调用队友的Store Service
3. **更新配置** - 修改API调用地址为真实的Store Service地址

### 示例集成代码

```java
// 在WebController中调用真实的Store Service
@Autowired
private RestTemplate restTemplate;

private String storeServiceUrl = "http://store:8080"; // 队友的Store Service地址

public List<ProductResponse> getProducts() {
    return restTemplate.getForObject(storeServiceUrl + "/api/products", List.class);
}
```

## 配置

- **端口**: 8080
- **模板缓存**: 禁用（开发模式）
- **编码**: UTF-8
