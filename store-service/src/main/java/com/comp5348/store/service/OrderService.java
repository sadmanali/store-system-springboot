package com.comp5348.store.service;

import com.comp5348.store.dto.CreateOrderRequest;
import com.comp5348.store.dto.OrderResponse;
import com.comp5348.store.entity.Order;
import com.comp5348.store.entity.OrderItem;
import com.comp5348.store.entity.Product;
import com.comp5348.store.repository.OrderItemRepository;
import com.comp5348.store.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@Service
public class OrderService {
    
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductService productService;
    private final StockService stockService;
    
    public OrderService(OrderRepository orderRepository, OrderItemRepository orderItemRepository, 
                       ProductService productService, StockService stockService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productService = productService;
        this.stockService = stockService;
    }
    
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request, String idempotencyKey) {
        log.info("Creating order: userId={}, productId={}, quantity={}, idempotencyKey={}", 
                request.getUserId(), request.getProductId(), request.getQuantity(), idempotencyKey);
        
        // Check idempotency
        Optional<Order> existingOrder = orderRepository.findByIdempotencyKey(idempotencyKey);
        if (existingOrder.isPresent()) {
            log.warn("Duplicate order attempt detected: idempotencyKey={}", idempotencyKey);
            Order order = existingOrder.get();
            return new OrderResponse(
                    order.getId(),
                    order.getOrderNumber(),
                    order.getUserId(),
                    order.getStatusCode(),
                    order.getTotalAmount(),
                    order.getOrderDate(),
                    "Order already exists (duplicate request)"
            );
        }
        
        // Get product
        Product product = productService.getProductById(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found"));
        
        // Calculate total
        BigDecimal totalAmount = product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity()));
        
        // Allocate stock
        Map<Long, Integer> stockAllocation = stockService.allocateStock(
                request.getProductId(), 
                request.getQuantity()
        );
        
        if (stockAllocation.isEmpty()) {
            log.error("Insufficient stock for product: {}", request.getProductId());
            throw new RuntimeException("Insufficient stock available");
        }
        
        // Create order
        Order order = new Order();
        order.setUserId(request.getUserId());
        order.setStatusCode("PENDING");
        order.setOrderNumber(generateOrderNumber());
        order.setIdempotencyKey(idempotencyKey);
        order.setTotalAmount(totalAmount);
        order.setOrderDate(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        
        order = orderRepository.save(order);
        log.info("Order created: orderId={}, orderNumber={}", order.getId(), order.getOrderNumber());
        
        // Create order items
        for (Map.Entry<Long, Integer> entry : stockAllocation.entrySet()) {
            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setProductId(product.getId());
            item.setWarehouseId(entry.getKey());
            item.setQuantity(entry.getValue());
            item.setUnitPrice(product.getPrice());
            item.setSubtotal(product.getPrice().multiply(BigDecimal.valueOf(entry.getValue())));
            item.setFinalized(false);
            
            orderItemRepository.save(item);
            log.info("Order item created: orderId={}, warehouseId={}, quantity={}", 
                    order.getId(), entry.getKey(), entry.getValue());
        }
        
        stockService.reserveStock(stockAllocation);
        
        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getUserId(),
                order.getStatusCode(),
                order.getTotalAmount(),
                order.getOrderDate(),
                "Order created successfully"
        );
    }
    
    public Optional<Order> getOrderById(Long orderId) {
        return orderRepository.findById(orderId);
    }
    
    public Optional<Order> getOrderByOrderNumber(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber);
    }
    
    @Transactional
    public void updateOrderStatus(Long orderId, String newStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        
        order.setStatusCode(newStatus);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);
        
        log.info("Order status updated: orderId={}, newStatus={}", orderId, newStatus);
    }
    
    private String generateOrderNumber() {
        return "ORD-" + System.currentTimeMillis();
    }
}