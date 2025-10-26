# Frontend 合并指南

## 🎯 合并目标

将前端项目与队友的Store Service集成，移除模拟API，使用真实的Store Service。

## 📋 合并步骤

### 1. 移除模拟API
```bash
# 删除模拟的Store API控制器
rm src/main/java/com/example/frontend/controller/StoreApiController.java
```

### 2. 更新WebController
修改`WebController.java`，将模拟数据替换为真实的API调用：

```java
@Controller
@SessionAttributes("user")
public class WebController {
    
    @Autowired
    private RestTemplate restTemplate;
    
    private final String STORE_SERVICE_URL = "http://store:8080"; // 队友的Store Service地址
    
    @GetMapping("/order-form")
    public String orderForm(Model model) {
        // 调用真实的Store Service获取产品
        List<ProductResponse> products = restTemplate.getForObject(
            STORE_SERVICE_URL + "/api/products", 
            List.class
        );
        
        model.addAttribute("orderForm", new OrderForm());
        model.addAttribute("products", products);
        return "order-form";
    }
    
    @PostMapping("/order-form")
    public String processOrder(@ModelAttribute OrderForm orderForm, Model model) {
        // 调用真实的Store Service创建订单
        OrderRequest request = new OrderRequest(1, orderForm.getProductId(), orderForm.getQuantity());
        
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Idempotency-Key", UUID.randomUUID().toString());
        
        HttpEntity<OrderRequest> entity = new HttpEntity<>(request, headers);
        
        OrderResponse response = restTemplate.postForObject(
            STORE_SERVICE_URL + "/api/orders",
            entity,
            OrderResponse.class
        );
        
        // 处理响应...
        return "order-confirmation";
    }
}
```

### 3. 更新配置
在`application.yml`中添加Store Service配置：

```yaml
store:
  service:
    url: http://store:8080
    timeout: 5000
```

### 4. 测试集成
```bash
# 启动所有服务
docker-compose up -d

# 测试前端
curl http://localhost:8080

# 测试API调用
curl http://localhost:8080/api/products
```

## ⚠️ 注意事项

1. **端口冲突** - 确保前端和Store Service使用不同端口
2. **API兼容性** - 确保API端点路径和数据结构匹配
3. **错误处理** - 添加适当的错误处理和重试机制
4. **安全性** - 确保API调用包含必要的认证头

## 🔧 故障排除

### 常见问题

1. **连接超时**
   - 检查Store Service是否启动
   - 验证网络连接
   - 检查防火墙设置

2. **API不匹配**
   - 对比API契约
   - 检查数据模型
   - 验证端点路径

3. **CORS错误**
   - 添加CORS配置
   - 检查跨域设置

## 📞 联系信息

如有问题，请联系：
- 前端开发：Jeffrey
- Store Service：队友姓名
