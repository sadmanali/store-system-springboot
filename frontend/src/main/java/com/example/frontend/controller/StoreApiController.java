package com.example.frontend.controller;

import com.example.frontend.dto.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * 前端模拟Store API控制器
 * 注意：这只是前端演示用的模拟实现
 * 实际的Store Service逻辑由队友负责
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class StoreApiController {

    // Mock data
    private final List<ProductResponse> products = Arrays.asList(
        new ProductResponse(1, "MacBook Pro 16\"", "Apple MacBook Pro with M3 chip", 3499.00, "Electronics"),
        new ProductResponse(2, "iPhone 15 Pro", "Latest iPhone with A17 Pro chip", 1499.00, "Electronics"),
        new ProductResponse(3, "iPad Air", "iPad Air with M2 chip", 799.00, "Electronics"),
        new ProductResponse(4, "Apple Watch Series 9", "Smartwatch with health tracking", 599.00, "Electronics"),
        new ProductResponse(5, "AirPods Pro", "Noise cancelling earbuds", 349.00, "Audio")
    );

    @PostMapping("/auth/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        // 简单认证逻辑
        if ("customer".equals(request.getUsername()) && "COMP5348".equals(request.getPassword())) {
            LoginResponse response = new LoginResponse(
                UUID.randomUUID().toString(),
                1,
                "customer"
            );
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body("Invalid credentials");
        }
    }

    @PostMapping("/orders")
    public ResponseEntity<?> createOrder(
            @RequestHeader("X-Idempotency-Key") String idempotencyKey,
            @RequestBody OrderRequest request) {
        
        // 简单模拟 - 实际逻辑由Store Service处理
        OrderResponse response = new OrderResponse();
        response.setOrderId(123);
        response.setOrderNumber("ORD-" + System.currentTimeMillis());
        response.setUserId(request.getUserId());
        response.setStatus("PENDING");
        response.setTotalAmount(calculateTotal(request.getProductId(), request.getQuantity()));
        response.setOrderDate(LocalDateTime.now());
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<?> getOrder(@PathVariable Integer orderId) {
        // 简单模拟 - 实际数据由Store Service提供
        OrderResponse response = new OrderResponse();
        response.setOrderId(orderId);
        response.setOrderNumber("ORD-" + orderId);
        response.setUserId(1);
        response.setStatus("IN_TRANSIT");
        response.setTotalAmount(3499.00);
        response.setOrderDate(LocalDateTime.now().minusHours(2));
        
        return ResponseEntity.ok(response);
    }

    @PostMapping("/orders/{orderId}/cancel")
    public ResponseEntity<?> cancelOrder(@PathVariable Integer orderId) {
        // 简单模拟 - 实际逻辑由Store Service处理
        return ResponseEntity.ok("Order cancelled and refund initiated");
    }

    @GetMapping("/products")
    public ResponseEntity<List<ProductResponse>> getProducts() {
        return ResponseEntity.ok(products);
    }

    @GetMapping("/products/{productId}/availability")
    public ResponseEntity<AvailabilityResponse> checkAvailability(
            @PathVariable Integer productId,
            @RequestParam Integer quantity) {
        
        // 简单模拟 - 实际库存检查由Store Service处理
        AvailabilityResponse response = new AvailabilityResponse(true, Arrays.asList());
        return ResponseEntity.ok(response);
    }

    private Double calculateTotal(Integer productId, Integer quantity) {
        ProductResponse product = products.stream()
            .filter(p -> p.getProductId().equals(productId))
            .findFirst()
            .orElse(null);
        
        if (product != null) {
            return product.getPrice() * quantity;
        }
        return 0.0;
    }

    private OrderResponse.TimelineEvent createTimelineEvent(String status, LocalDateTime timestamp) {
        OrderResponse.TimelineEvent event = new OrderResponse.TimelineEvent();
        event.setStatus(status);
        event.setTimestamp(timestamp);
        return event;
    }
}
