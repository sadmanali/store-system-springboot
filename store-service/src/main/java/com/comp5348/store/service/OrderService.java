package com.comp5348.store.service;

import com.comp5348.store.dto.CreateOrderRequest;
import com.comp5348.store.dto.OrderResponse;
import com.comp5348.store.entity.Delivery;
import com.comp5348.store.entity.Order;
import com.comp5348.store.entity.OrderItem;
import com.comp5348.store.entity.Payment;
import com.comp5348.store.entity.Product;
import com.comp5348.store.entity.User;
import com.comp5348.store.repository.OrderItemRepository;
import com.comp5348.store.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class OrderService {
    
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductService productService;
    private final StockService stockService;
    private final PaymentService paymentService;
    private final DeliveryService deliveryService;
    private final EmailService emailService;
    private final UserService userService;
    
    public OrderService(OrderRepository orderRepository, OrderItemRepository orderItemRepository, 
                       ProductService productService, StockService stockService,
                       PaymentService paymentService, DeliveryService deliveryService,
                       EmailService emailService, UserService userService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productService = productService;
        this.stockService = stockService;
        this.paymentService = paymentService;
        this.deliveryService = deliveryService;
        this.emailService = emailService;
        this.userService = userService;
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
        
        // Reserve stock (but don't finalize yet - wait for payment AND delivery request)
        stockService.reserveStock(stockAllocation);
        
        // Process payment with Bank service
        Payment payment = paymentService.processPayment(order);
        
        if ("SUCCESS".equals(payment.getStatusCode())) {
            // Payment succeeded - update order status to PAID
            order.setStatusCode("PAID");
            order.setUpdatedAt(LocalDateTime.now());
            orderRepository.save(order);
            
            log.info("Order paid successfully: orderId={}, paymentId={}", 
                    order.getId(), payment.getPaymentId());
            
            // Request delivery from DeliveryCo
            try {
                Delivery delivery = deliveryService.requestDelivery(order);
                log.info("Delivery requested successfully: orderId={}, deliveryId={}", 
                        order.getId(), delivery.getDeliveryId());
                
                // NOW finalize stock (after payment + delivery request both succeed)
                stockService.finalizeStock(request.getProductId(), stockAllocation);
                
                // Update order status to PICKUP_REQUESTED
                order.setStatusCode("PICKUP_REQUESTED");
                order.setUpdatedAt(LocalDateTime.now());
                orderRepository.save(order);
                
                // Send order confirmation email
                try {
                    User user = userService.getUserById(order.getUserId()).orElse(null);
                    if (user != null && user.getEmail() != null) {
                        emailService.sendOrderConfirmationEmail(order, user);
                    }
                } catch (Exception e) {
                    log.warn("Failed to send order confirmation email for order {}: {}", order.getId(), e.getMessage());
                }
                
                return new OrderResponse(
                        order.getId(),
                        order.getOrderNumber(),
                        order.getUserId(),
                        order.getStatusCode(),
                        order.getTotalAmount(),
                        order.getOrderDate(),
                        "Order created, payment successful, delivery requested"
                );
                
            } catch (RuntimeException e) {
                // Delivery request failed - refund payment and cancel order
                log.error("Delivery request failed for order: orderId={}, error={}", order.getId(), e.getMessage());
                
                // Trigger refund
                Payment refundPayment = paymentService.processRefund(order);
                
                if ("REFUNDED".equals(refundPayment.getStatusCode())) {
                    // Refund succeeded - release stock and cancel order
                    stockService.releaseStock(request.getProductId(), stockAllocation);
                    order.setStatusCode("CANCELLED");
                    order.setUpdatedAt(LocalDateTime.now());
                    orderRepository.save(order);
                    
                    log.info("Order cancelled after delivery failure, payment refunded: orderId={}", order.getId());
                } else {
                    // Refund failed - manual intervention needed
                    order.setStatusCode("REFUND_PENDING");
                    order.setUpdatedAt(LocalDateTime.now());
                    orderRepository.save(order);
                    
                    log.error("Refund failed after delivery failure: orderId={}", order.getId());
                }
                
                throw new RuntimeException("Delivery request failed: " + e.getMessage());
            }
            
        } else {
            // Payment failed - release stock and cancel order
            stockService.releaseStock(request.getProductId(), stockAllocation);
            order.setStatusCode("CANCELLED");
            order.setUpdatedAt(LocalDateTime.now());
            orderRepository.save(order);
            
            log.error("Payment failed for order: orderId={}", order.getId());
            
            throw new RuntimeException("Payment failed: " + payment.getTransactionReference());
        }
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
        
        String oldStatus = order.getStatusCode();
        order.setStatusCode(newStatus);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);
        
        log.info("Order status updated: orderId={}, oldStatus={}, newStatus={}", orderId, oldStatus, newStatus);
        
        // Send order status update email
        try {
            User user = userService.getUserById(order.getUserId()).orElse(null);
            if (user != null && user.getEmail() != null) {
                emailService.sendOrderStatusUpdateEmail(order, user, newStatus);
            }
        } catch (Exception e) {
            log.warn("Failed to send order status update email for order {}: {}", orderId, e.getMessage());
        }
    }

    @Transactional
    public void cancelOrder(Long orderId) {
        log.info("Cancelling order: orderId={}", orderId);
        
        // Get order
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        
        // Check if order can be cancelled
        if ("CANCELLED".equals(order.getStatusCode()) || "REFUNDED".equals(order.getStatusCode())) {
            throw new RuntimeException("Order already cancelled or refunded");
        }
        
        if ("DELIVERED".equals(order.getStatusCode())) {
            throw new RuntimeException("Cannot cancel delivered order");
        }
        
        // Get order items to restore stock
        List<OrderItem> orderItems = orderItemRepository.findByOrderId(orderId);
        
        // Build stock allocation map for restoration
        Map<Long, Integer> stockAllocation = new HashMap<>();
        Long productId = null;
        
        for (OrderItem item : orderItems) {
            stockAllocation.put(item.getWarehouseId(), item.getQuantity());
            productId = item.getProductId(); // All items should be same product in current design
        }
        
        // Only restore stock if it was finalized (payment succeeded)
        if ("PAID".equals(order.getStatusCode()) || "PICKUP_REQUESTED".equals(order.getStatusCode()) 
                || "SHIPPED".equals(order.getStatusCode())) {
            // Process refund with Bank service
            Payment refundPayment = paymentService.processRefund(order);
            
            if ("REFUNDED".equals(refundPayment.getStatusCode())) {
                // Refund succeeded - restore stock
                stockService.restoreStock(productId, stockAllocation);
                order.setStatusCode("REFUNDED");
                log.info("Order refunded and stock restored: orderId={}", orderId);
            } else {
                // Refund failed
                throw new RuntimeException("Refund failed: " + refundPayment.getTransactionReference());
            }
        } else {
            // Order was never paid (still PENDING) - just cancel
            order.setStatusCode("CANCELLED");
            log.info("Order cancelled (no payment to refund): orderId={}", orderId);
        }
        
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);
    }
    
    private String generateOrderNumber() {
        return "ORD-" + System.currentTimeMillis();
    }
}