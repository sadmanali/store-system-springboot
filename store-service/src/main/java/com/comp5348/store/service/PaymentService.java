package com.comp5348.store.service;

import com.comp5348.store.entity.Order;
import com.comp5348.store.entity.Payment;
import com.comp5348.store.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {
    
    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    
    private final RestTemplate restTemplate;
    private final PaymentRepository paymentRepository;
    
    @Value("${bank.service.url}")
    private String bankServiceUrl;
    
    // Fixed accounts for demo
    private static final String CUSTOMER_ACCOUNT = "CUST-12345";
    private static final String STORE_ACCOUNT = "STORE-99999";
    
    public PaymentService(RestTemplate restTemplate, PaymentRepository paymentRepository) {
        this.restTemplate = restTemplate;
        this.paymentRepository = paymentRepository;
    }
    
    @Transactional
    public Payment processPayment(Order order) {
        log.info("Processing payment for order: {}", order.getOrderNumber());
        
        // Generate idempotency key
        String idempotencyKey = "PAY-" + order.getOrderNumber();
        
        // Prepare request body for Bank API
        Map<String, Object> bankRequest = new HashMap<>();
        bankRequest.put("orderId", order.getId());
        bankRequest.put("customerAccount", CUSTOMER_ACCOUNT);
        bankRequest.put("storeAccount", STORE_ACCOUNT);
        bankRequest.put("amount", order.getTotalAmount());
        
        // Prepare headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Idempotency-Key", idempotencyKey);
        
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(bankRequest, headers);
        
        String bankUrl = bankServiceUrl + "/bank/transfer";
        log.info("Calling Bank API: {}", bankUrl);
        
        try {
            // Call Bank service
            ResponseEntity<Map> response = restTemplate.exchange(
                    bankUrl,
                    HttpMethod.POST,
                    request,
                    Map.class
            );
            
            Map<String, Object> responseBody = response.getBody();
            String status = (String) responseBody.get("status");
            String transactionId = (String) responseBody.get("transactionId");
            
            log.info("Bank response: status={}, transactionId={}", status, transactionId);
            
            // Create Payment record
            Payment payment = new Payment();
            payment.setOrderId(order.getId());
            payment.setPaymentId("PAY-" + UUID.randomUUID());
            payment.setIdempotencyKey(idempotencyKey);
            payment.setAmount(order.getTotalAmount());
            payment.setPaymentDate(LocalDateTime.now());
            payment.setTransactionReference(transactionId);
            
            if ("SUCCESS".equals(status)) {
                payment.setStatusCode("SUCCESS");
                log.info("Payment successful for order: {}", order.getOrderNumber());
            } else {
                payment.setStatusCode("FAILED");
                log.warn("Payment failed for order: {}", order.getOrderNumber());
            }
            
            return paymentRepository.save(payment);
            
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("Bank service error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            return createFailedPayment(order, idempotencyKey, "Bank service error: " + e.getMessage());
            
        } catch (ResourceAccessException e) {
            log.error("Bank service timeout or unreachable: {}", e.getMessage());
            return createFailedPayment(order, idempotencyKey, "Bank service timeout");
            
        } catch (Exception e) {
            log.error("Unexpected error calling Bank service: {}", e.getMessage());
            return createFailedPayment(order, idempotencyKey, "Unexpected error: " + e.getMessage());
        }
    }

    @Transactional
    public Payment processRefund(Order order) {
        log.info("Processing refund for order: {}", order.getOrderNumber());
        
        // Generate idempotency key
        String idempotencyKey = "REFUND-" + order.getOrderNumber();
        
        // Prepare request body for Bank API
        Map<String, Object> bankRequest = new HashMap<>();
        bankRequest.put("orderId", order.getId());
        bankRequest.put("customerAccount", CUSTOMER_ACCOUNT);
        bankRequest.put("storeAccount", STORE_ACCOUNT);
        bankRequest.put("amount", order.getTotalAmount());
        
        // Prepare headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Idempotency-Key", idempotencyKey);
        
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(bankRequest, headers);
        
        String bankUrl = bankServiceUrl + "/bank/refund";
        log.info("Calling Bank Refund API: {}", bankUrl);
        
        try {
            // Call Bank service
            ResponseEntity<Map> response = restTemplate.exchange(
                    bankUrl,
                    HttpMethod.POST,
                    request,
                    Map.class
            );
            
            Map<String, Object> responseBody = response.getBody();
            String status = (String) responseBody.get("status");
            String refundId = (String) responseBody.get("refundId");
            
            log.info("Bank refund response: status={}, refundId={}", status, refundId);
            
            // Create Payment record for refund
            Payment payment = new Payment();
            payment.setOrderId(order.getId());
            payment.setPaymentId("REFUND-" + UUID.randomUUID());
            payment.setIdempotencyKey(idempotencyKey);
            payment.setAmount(order.getTotalAmount());
            payment.setPaymentDate(LocalDateTime.now());
            payment.setTransactionReference(refundId);
            
            if ("REFUNDED".equals(status)) {
                payment.setStatusCode("REFUNDED");
                log.info("Refund successful for order: {}", order.getOrderNumber());
            } else {
                payment.setStatusCode("FAILED");
                log.warn("Refund failed for order: {}", order.getOrderNumber());
            }
            
            return paymentRepository.save(payment);
            
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("Bank refund service error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            return createFailedRefund(order, idempotencyKey, "Bank service error: " + e.getMessage());
            
        } catch (ResourceAccessException e) {
            log.error("Bank refund service timeout or unreachable: {}", e.getMessage());
            return createFailedRefund(order, idempotencyKey, "Bank service timeout");
            
        } catch (Exception e) {
            log.error("Unexpected error calling Bank refund service: {}", e.getMessage());
            return createFailedRefund(order, idempotencyKey, "Unexpected error: " + e.getMessage());
        }
    }

private Payment createFailedRefund(Order order, String idempotencyKey, String errorMessage) {
    Payment payment = new Payment();
    payment.setOrderId(order.getId());
    payment.setPaymentId("REFUND-" + UUID.randomUUID());
    payment.setIdempotencyKey(idempotencyKey);
    payment.setAmount(order.getTotalAmount());
    payment.setPaymentDate(LocalDateTime.now());
    payment.setStatusCode("FAILED");
    payment.setTransactionReference(errorMessage);
    return paymentRepository.save(payment);
}
    
    private Payment createFailedPayment(Order order, String idempotencyKey, String errorMessage) {
        Payment payment = new Payment();
        payment.setOrderId(order.getId());
        payment.setPaymentId("PAY-" + UUID.randomUUID());
        payment.setIdempotencyKey(idempotencyKey);
        payment.setAmount(order.getTotalAmount());
        payment.setPaymentDate(LocalDateTime.now());
        payment.setStatusCode("FAILED");
        payment.setTransactionReference(errorMessage);
        return paymentRepository.save(payment);
    }
}