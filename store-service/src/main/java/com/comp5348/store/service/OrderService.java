package com.comp5348.store.service;

import com.comp5348.store.dto.CreateOrderRequest;
import com.comp5348.store.dto.OrderResponse;
import com.comp5348.store.entity.Order;
import com.comp5348.store.entity.OrderItem;
import com.comp5348.store.entity.Payment;
import com.comp5348.store.entity.Product;
import com.comp5348.store.repository.OrderItemRepository;
import com.comp5348.store.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductService productService;
    private final StockService stockService;
    private final PaymentService paymentService;

    public OrderService(OrderRepository orderRepository,
                        OrderItemRepository orderItemRepository,
                        ProductService productService,
                        StockService stockService,
                        PaymentService paymentService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productService = productService;
        this.stockService = stockService;
        this.paymentService = paymentService;
    }


    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request, String idempotencyKey) {
        log.info("Creating order: userId={}, productId={}, quantity={}, idempotencyKey={}",
                request.getUserId(), request.getProductId(), request.getQuantity(), idempotencyKey);

        // Prevent duplicate orders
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

        // Validate product
        Product product = productService.getProductById(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found"));

        BigDecimal totalAmount = product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity()));

        // Allocate stock
        Map<Long, Integer> stockAllocation = stockService.allocateStock(request.getProductId(), request.getQuantity());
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
        }

        // Reserve stock
        stockService.reserveStock(stockAllocation);

        // Process payment
        Payment payment = paymentService.processPayment(order);

        if ("SUCCESS".equals(payment.getStatusCode())) {
            stockService.finalizeStock(request.getProductId(), stockAllocation);
            order.setStatusCode("PAID");
            order.setUpdatedAt(LocalDateTime.now());
            orderRepository.save(order);

            log.info("Order paid successfully: orderId={}, paymentId={}", order.getId(), payment.getPaymentId());
            return new OrderResponse(order.getId(), order.getOrderNumber(), order.getUserId(),
                    order.getStatusCode(), order.getTotalAmount(), order.getOrderDate(),
                    "Order created and payment successful");

        } else {
            stockService.releaseStock(request.getProductId(), stockAllocation);
            order.setStatusCode("CANCELLED");
            order.setUpdatedAt(LocalDateTime.now());
            orderRepository.save(order);

            log.error("Payment failed for order: orderId={}, reason={}", order.getId(), payment.getTransactionReference());
            throw new RuntimeException("Payment failed: " + payment.getTransactionReference());
        }
    }

    @Transactional
    public void cancelOrder(Long orderId) {
        log.info("Cancelling order: orderId={}", orderId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if ("CANCELLED".equals(order.getStatusCode()) || "REFUNDED".equals(order.getStatusCode())) {
            throw new RuntimeException("Order already cancelled or refunded");
        }

        if ("DELIVERED".equals(order.getStatusCode())) {
            throw new RuntimeException("Cannot cancel delivered order");
        }

        List<OrderItem> orderItems = orderItemRepository.findByOrderId(orderId);
        Map<Long, Integer> stockAllocation = new HashMap<>();
        Long productId = null;

        for (OrderItem item : orderItems) {
            stockAllocation.put(item.getWarehouseId(), item.getQuantity());
            productId = item.getProductId();
        }

        if ("PAID".equals(order.getStatusCode()) || "SHIPPED".equals(order.getStatusCode())) {
            Payment refund = paymentService.processRefund(order);

            if ("REFUNDED".equals(refund.getStatusCode())) {
                stockService.restoreStock(productId, stockAllocation);
                order.setStatusCode("REFUNDED");
                log.info("Refund successful for order {}, stock restored", orderId);
            } else {
                log.error("Refund failed for order {}: {}", orderId, refund.getTransactionReference());
                throw new RuntimeException("Refund failed: " + refund.getTransactionReference());
            }
        } else {
            order.setStatusCode("CANCELLED");
            log.info("Order cancelled (no payment to refund): orderId={}", orderId);
        }

        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);
    }

    @Transactional
    public void handleDeliveryUpdate(Long orderId, String deliveryStatus) {
        log.info("Delivery update received: orderId={}, status={}", orderId, deliveryStatus);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if ("LOST".equalsIgnoreCase(deliveryStatus)) {
            order.setStatusCode("REFUND_PENDING");
            order.setUpdatedAt(LocalDateTime.now());
            orderRepository.save(order);

            log.warn("Package LOST for order {}, triggering refund...", orderId);

            Payment refund = paymentService.processRefund(order);
            if ("REFUNDED".equals(refund.getStatusCode())) {
                order.setStatusCode("REFUNDED");
                log.info("Refund completed for lost package order {}", orderId);
            } else {
                order.setStatusCode("REFUND_FAILED");
                log.error("Refund failed for lost package order {}: {}", orderId, refund.getTransactionReference());
            }

            order.setUpdatedAt(LocalDateTime.now());
            orderRepository.save(order);
        } else if ("DELIVERED".equalsIgnoreCase(deliveryStatus)) {
            order.setStatusCode("DELIVERED");
            order.setUpdatedAt(LocalDateTime.now());
            orderRepository.save(order);
            log.info("📦 Order {} marked as DELIVERED", orderId);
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
        order.setStatusCode(newStatus);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);
        log.info("Order status updated: orderId={}, newStatus={}", orderId, newStatus);
    }

    private String generateOrderNumber() {
        return "ORD-" + System.currentTimeMillis();
    }
}