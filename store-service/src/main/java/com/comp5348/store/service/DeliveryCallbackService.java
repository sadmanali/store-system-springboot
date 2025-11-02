package com.comp5348.store.service;

import com.comp5348.store.entity.Delivery;
import com.comp5348.store.entity.DeliveryEvent;
import com.comp5348.store.entity.Order;
import com.comp5348.store.entity.Payment;
import com.comp5348.store.entity.User;
import com.comp5348.store.repository.DeliveryEventRepository;
import com.comp5348.store.repository.DeliveryRepository;
import com.comp5348.store.repository.OrderRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Map;

@Service
public class DeliveryCallbackService {
    
    private static final Logger log = LoggerFactory.getLogger(DeliveryCallbackService.class);
    
    private final DeliveryRepository deliveryRepository;
    private final DeliveryEventRepository deliveryEventRepository;
    private final OrderRepository orderRepository;
    private final PaymentService paymentService;
    private final StockService stockService;
    private final ObjectMapper objectMapper;
    private final EmailService emailService;
    private final UserService userService;
    
    @Value("${delivery.callback.hmacSecret:dev-shared-secret-change-me}")
    private String hmacSecret;
    
    public DeliveryCallbackService(DeliveryRepository deliveryRepository,
                                  DeliveryEventRepository deliveryEventRepository,
                                  OrderRepository orderRepository,
                                  PaymentService paymentService,
                                  StockService stockService,
                                  ObjectMapper objectMapper,
                                  EmailService emailService,
                                  UserService userService) {
        this.deliveryRepository = deliveryRepository;
        this.deliveryEventRepository = deliveryEventRepository;
        this.orderRepository = orderRepository;
        this.paymentService = paymentService;
        this.stockService = stockService;
        this.objectMapper = objectMapper;
        this.emailService = emailService;
        this.userService = userService;
    }
    
    @Transactional
    public void handleCallback(String rawBody, String receivedSignature) throws Exception {
        // 1. Verify HMAC signature
        //if (!verifyHmacSignature(rawBody, receivedSignature)) {
        //    throw new SecurityException("HMAC signature verification failed");
        //}
        log.info("HMAC verification skipped for testing");
        
        // 2. Parse callback payload
        Map<String, Object> payload = objectMapper.readValue(rawBody, Map.class);
        
        String eventId = (String) payload.get("eventId");
        String deliveryId = (String) payload.get("deliveryId");
        Integer orderIdInt = (Integer) payload.get("orderId");
        Long orderId = orderIdInt != null ? orderIdInt.longValue() : null;
        String status = (String) payload.get("status");
        String timestamp = (String) payload.get("timestamp");
        
        log.info("Parsed callback: eventId={}, deliveryId={}, orderId={}, status={}", 
                eventId, deliveryId, orderId, status);
        
        // 3. Check idempotency - have we already processed this event?
        if (deliveryEventRepository.existsByEventId(eventId)) {
            log.warn("Duplicate callback detected, ignoring: eventId={}", eventId);
            return; // Already processed, ignore
        }
        
        // 4. Get delivery record
        Delivery delivery = deliveryRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Delivery not found for orderId: " + orderId));
        
        // 5. Get order record
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        
        // 6. Update delivery status
        delivery.setStatusCode(status);
        
        // Update timestamps based on status
        LocalDateTime now = LocalDateTime.now();
        switch (status) {
            case "RECEIVED":
                // Already set when delivery was created
                break;
            case "PICKED_UP":
                delivery.setPickedUpAt(now);
                break;
            case "IN_TRANSIT":
                delivery.setInTransitAt(now);
                break;
            case "DELIVERED":
                delivery.setDeliveredAt(now);
                break;
            case "LOST":
                // Package lost - will trigger refund
                break;
        }
        
        deliveryRepository.save(delivery);
        log.info("Delivery status updated: deliveryId={}, status={}", deliveryId, status);
        
        // 7. Insert delivery event for audit trail
        DeliveryEvent event = new DeliveryEvent();
        event.setOrderId(orderId);
        event.setEventId(eventId);
        event.setStatus(status);
        event.setOccurredAt(now);
        event.setMeta(rawBody);
        deliveryEventRepository.save(event);
        log.info("Delivery event recorded: eventId={}, status={}", eventId, status);
        
        // 8. Update order status based on delivery status
        String newOrderStatus = null;
        switch (status) {
            case "RECEIVED":
                newOrderStatus = "PICKUP_REQUESTED";
                break;
            case "PICKED_UP":
                newOrderStatus = "SHIPPED";
                break;
            case "IN_TRANSIT":
                newOrderStatus = "IN_TRANSIT";
                break;
            case "DELIVERED":
                newOrderStatus = "DELIVERED";
                break;
            case "LOST":
                newOrderStatus = "LOST";
                // Trigger refund for lost package (in separate transaction)
                try {
                    handleLostPackage(order);
                } catch (Exception e) {
                    log.error("Refund processing failed but order marked as LOST: orderId={}, error={}", 
                            orderId, e.getMessage());
                }
                break;
        }
        
        if (newOrderStatus != null) {
            order.setStatusCode(newOrderStatus);
            order.setUpdatedAt(now);
            orderRepository.save(order);
            log.info("Order status updated: orderId={}, newStatus={}", orderId, newOrderStatus);
        }
        
        // 9. Send email notification to customer
        try {
            User user = userService.getUserById(order.getUserId()).orElse(null);
            if (user != null && user.getEmail() != null) {
                emailService.sendDeliveryStatusEmail(order, user, status);
            }
        } catch (Exception e) {
            log.warn("Failed to send delivery status email for order {}: {}", order.getId(), e.getMessage());
        }
        
        log.info("Callback processed successfully: eventId={}, orderId={}, status={}", eventId, orderId, status);
    }
    
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    private void handleLostPackage(Order order) {
        log.warn("Package LOST for order: orderId={}, orderNumber={}", order.getId(), order.getOrderNumber());
        
        try {
            // Trigger refund
            Payment refundPayment = paymentService.processRefund(order);
            
            if ("REFUNDED".equals(refundPayment.getStatusCode())) {
                log.info("Refund successful for lost package: orderId={}", order.getId());
                order.setStatusCode("REFUNDED");
                order.setUpdatedAt(LocalDateTime.now());
                orderRepository.save(order);
                
                // Send email to customer about lost package and refund
                try {
                    User user = userService.getUserById(order.getUserId()).orElse(null);
                    if (user != null && user.getEmail() != null) {
                        emailService.sendLostPackageEmail(order, user);
                    }
                } catch (Exception e) {
                    log.warn("Failed to send lost package email for order {}: {}", order.getId(), e.getMessage());
                }
            } else {
                log.error("Refund failed for lost package: orderId={}", order.getId());
                order.setStatusCode("REFUND_PENDING");
                order.setUpdatedAt(LocalDateTime.now());
                orderRepository.save(order);
            }
            
        } catch (Exception e) {
            log.error("Error processing refund for lost package: orderId={}, error={}", 
                    order.getId(), e.getMessage(), e);
            throw new RuntimeException("Refund processing failed", e);
        }
    }
    
    private boolean verifyHmacSignature(String message, String receivedSignature) {
        if (hmacSecret == null || hmacSecret.isBlank()) {
            log.warn("HMAC secret not configured, skipping signature verification");
            return true; // Skip verification if no secret configured
        }
        
        if (receivedSignature == null || receivedSignature.isBlank()) {
            log.warn("No HMAC signature provided in request");
            return false;
        }
        
        try {
            String expectedSignature = signHmacSha256Base64(hmacSecret, message);
            boolean valid = expectedSignature.equals(receivedSignature);
            
            if (!valid) {
                log.error("HMAC signature mismatch. Expected: {}, Received: {}", 
                        expectedSignature, receivedSignature);
            }
            
            return valid;
            
        } catch (Exception e) {
            log.error("Error verifying HMAC signature: {}", e.getMessage());
            return false;
        }
    }
    
    private String signHmacSha256Base64(String secret, String message) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] raw = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(raw);
    }
}