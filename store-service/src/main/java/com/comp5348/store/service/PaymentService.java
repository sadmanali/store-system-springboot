package com.comp5348.store.service;

import com.comp5348.store.entity.Order;
import com.comp5348.store.entity.Payment;
import com.comp5348.store.repository.PaymentRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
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
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final RestTemplate restTemplate;
    private final PaymentRepository paymentRepository;
    private final TransactionLogger transactionLogger;

    @Value("${bank.service.url}")
    private String bankServiceUrl;

    // Simulation knobs
    @Value("${bank.sim.fail-rate:0.0}")
    private double simFailRate;

    @Value("${bank.sim.timeout-ms:0}")
    private long simTimeoutMs;

    // Fixed accounts
    private static final String CUSTOMER_ACCOUNT = "CUST-12345";
    private static final String STORE_ACCOUNT = "STORE-99999";

    public PaymentService(RestTemplate restTemplate,
                          PaymentRepository paymentRepository,
                          TransactionLogger transactionLogger) {
        this.restTemplate = restTemplate;
        this.paymentRepository = paymentRepository;
        this.transactionLogger = transactionLogger;
    }


    @CircuitBreaker(name = "bank", fallbackMethod = "handleBankFailurePayment")
    @Retry(name = "bank")
    @Transactional
    public Payment processPayment(Order order) {
        log.info("Processing payment for order: {}", order.getOrderNumber());
        String idempotencyKey = "P-" + order.getId();

        Map<String, Object> bankRequest = new HashMap<>();
        bankRequest.put("orderId", order.getId());
        bankRequest.put("customerAccount", CUSTOMER_ACCOUNT);
        bankRequest.put("storeAccount", STORE_ACCOUNT);
        bankRequest.put("amount", order.getTotalAmount());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Idempotency-Key", idempotencyKey);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(bankRequest, headers);
        String bankUrl = UriComponentsBuilder.fromHttpUrl(bankServiceUrl)
                .path("/bank/payments")
                .queryParam("failRate", simFailRate)
                .queryParam("timeoutMs", simTimeoutMs)
                .build().toUriString();

        log.info("Calling Bank API: {}", bankUrl);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(bankUrl, HttpMethod.POST, request, Map.class);
            Map<String, Object> body = response.getBody();

            String status = body != null ? (String) body.get("status") : "FAILED";
            String transactionId = body != null ? (String) body.get("transactionId") : "unknown";

            Payment payment = new Payment();
            payment.setOrderId(order.getId());
            payment.setPaymentId("PAY-" + UUID.randomUUID());
            payment.setIdempotencyKey(idempotencyKey);
            payment.setAmount(order.getTotalAmount());
            payment.setPaymentDate(LocalDateTime.now());
            payment.setTransactionReference(transactionId);
            payment.setStatusCode(status.equalsIgnoreCase("SUCCESS") ? "SUCCESS" : "FAILED");

            transactionLogger.log("store-service", "PAYMENT", order.getOrderNumber(), status,
                    "Payment processed at " + LocalDateTime.now());

            return paymentRepository.save(payment);

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("Bank service error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            transactionLogger.log("store-service", "PAYMENT", order.getOrderNumber(),
                    "FAILED", "Bank service error: " + e.getMessage());
            return createFailedPayment(order, idempotencyKey, "Bank service error: " + e.getMessage());
        } catch (ResourceAccessException e) {
            log.error("Bank timeout: {}", e.getMessage());
            transactionLogger.log("store-service", "PAYMENT", order.getOrderNumber(),
                    "FAILED", "Bank timeout: " + e.getMessage());
            return createFailedPayment(order, idempotencyKey, "Bank timeout");
        } catch (Exception e) {
            log.error("Unexpected error: {}", e.getMessage());
            transactionLogger.log("store-service", "PAYMENT", order.getOrderNumber(),
                    "FAILED", "Unexpected error: " + e.getMessage());
            return createFailedPayment(order, idempotencyKey, "Unexpected error: " + e.getMessage());
        }
    }


    @CircuitBreaker(name = "bank", fallbackMethod = "handleBankFailureRefund")
    @Retry(name = "bank")
    @Transactional
    public Payment processRefund(Order order) {
        log.info("Processing refund for order: {}", order.getOrderNumber());
        String idempotencyKey = "R-" + order.getId();

        Map<String, Object> bankRequest = new HashMap<>();
        bankRequest.put("orderId", order.getId());
        bankRequest.put("customerAccount", CUSTOMER_ACCOUNT);
        bankRequest.put("storeAccount", STORE_ACCOUNT);
        bankRequest.put("amount", order.getTotalAmount());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Idempotency-Key", idempotencyKey);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(bankRequest, headers);
        String bankUrl = UriComponentsBuilder.fromHttpUrl(bankServiceUrl)
                .path("/bank/refund")
                .queryParam("failRate", simFailRate)
                .queryParam("timeoutMs", simTimeoutMs)
                .build().toUriString();

        try {
            ResponseEntity<Map> response = restTemplate.exchange(bankUrl, HttpMethod.POST, request, Map.class);
            Map<String, Object> body = response.getBody();

            String status = body != null ? (String) body.get("status") : "FAILED";
            String refundId = body != null ? (String) body.get("refundId") : "unknown";

            Payment payment = new Payment();
            payment.setOrderId(order.getId());
            payment.setPaymentId("REFUND-" + UUID.randomUUID());
            payment.setIdempotencyKey(idempotencyKey);
            payment.setAmount(order.getTotalAmount());
            payment.setPaymentDate(LocalDateTime.now());
            payment.setTransactionReference(refundId);
            payment.setStatusCode(status.equalsIgnoreCase("REFUNDED") ? "REFUNDED" : "FAILED");

            transactionLogger.log("store-service", "REFUND", order.getOrderNumber(), status,
                    "Refund processed at " + LocalDateTime.now());

            return paymentRepository.save(payment);

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            transactionLogger.log("store-service", "REFUND", order.getOrderNumber(),
                    "FAILED", "Bank refund error: " + e.getMessage());
            return createFailedRefund(order, idempotencyKey, "Bank refund error: " + e.getMessage());
        } catch (ResourceAccessException e) {
            transactionLogger.log("store-service", "REFUND", order.getOrderNumber(),
                    "FAILED", "Bank timeout: " + e.getMessage());
            return createFailedRefund(order, idempotencyKey, "Bank timeout");
        } catch (Exception e) {
            transactionLogger.log("store-service", "REFUND", order.getOrderNumber(),
                    "FAILED", "Unexpected refund error: " + e.getMessage());
            return createFailedRefund(order, idempotencyKey, "Unexpected refund error: " + e.getMessage());
        }
    }


    private Payment handleBankFailurePayment(Order order, Throwable ex) {
        transactionLogger.log("store-service", "PAYMENT", order.getOrderNumber(),
                "FAILED", "Fallback triggered: " + ex.getMessage());
        return createFailedPayment(order, "P-" + order.getId(),
                "Resilience4j fallback: " + ex.getMessage());
    }

    private Payment handleBankFailureRefund(Order order, Throwable ex) {
        transactionLogger.log("store-service", "REFUND", order.getOrderNumber(),
                "FAILED", "Fallback triggered: " + ex.getMessage());
        return createFailedRefund(order, "R-" + order.getId(),
                "Resilience4j fallback: " + ex.getMessage());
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
}