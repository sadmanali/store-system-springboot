package com.example.frontend.service;

import com.example.frontend.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class StoreApiService {
    
    private static final Logger logger = LoggerFactory.getLogger(StoreApiService.class);
    
    @Autowired
    private RestTemplate restTemplate;
    
    @Value("${store.service.url}")
    private String storeServiceUrl;
    
    @Value("${email.service.url}")
    private String emailServiceUrl;
    
    // ==================== AUTHENTICATION ====================
    
    public LoginResponse login(String username, String password) {
        // MOCK MODE: Using mock data for Week 1 development
        logger.info("Using MOCK login for user: {}", username);
        
        // Check hardcoded credentials
        if ("customer".equals(username) && "COMP5348".equals(password)) {
            LoginResponse response = new LoginResponse();
            response.setUserId(1);
            response.setUsername("customer");
            response.setToken("mock-jwt-token-" + System.currentTimeMillis());
            logger.info("Mock login successful for user: {}", username);
            return response;
        } else {
            logger.warn("Mock login failed - invalid credentials");
            return null;
        }
        
        /* TODO: Week 2 - Replace with real API call
        try {
            String url = storeServiceUrl + "/auth/login";
            LoginRequest request = new LoginRequest(username, password);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<LoginRequest> entity = new HttpEntity<>(request, headers);
            ResponseEntity<LoginResponse> response = restTemplate.postForEntity(url, entity, LoginResponse.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                return response.getBody();
            }
        } catch (Exception e) {
            logger.error("Error calling Store Service login API: {}", e.getMessage());
        }
        return null;
        */
    }
    
    // ==================== PRODUCTS ====================
    
    public List<ProductResponse> getProducts() {
        // MOCK MODE: Using mock data for Week 1 development
        logger.info("Using MOCK products data");
        return getMockProducts();
        
        /* TODO: Week 2 - Replace with real API call
        try {
            String url = storeServiceUrl + "/products";
            ResponseEntity<ProductResponse[]> response = restTemplate.getForEntity(url, ProductResponse[].class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return Arrays.asList(response.getBody());
            }
        } catch (Exception e) {
            logger.error("Error calling Store Service products API: {}", e.getMessage());
        }
        return getMockProducts();
        */
    }
    
    public AvailabilityResponse checkAvailability(Integer productId, Integer quantity) {
        // MOCK MODE: Always return available for Week 1 development
        logger.info("Using MOCK availability check - product {} quantity {} (always available)", productId, quantity);
        return new AvailabilityResponse(true, Arrays.asList());
        
        /* TODO: Week 2 - Replace with real API call
        try {
            String url = storeServiceUrl + "/products/" + productId + "/availability?quantity=" + quantity;
            ResponseEntity<AvailabilityResponse> response = restTemplate.getForEntity(url, AvailabilityResponse.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                return response.getBody();
            }
        } catch (Exception e) {
            logger.error("Error calling Store Service availability API: {}", e.getMessage());
        }
        return new AvailabilityResponse(true, Arrays.asList());
        */
    }
    
    // ==================== ORDERS ====================
    
    public OrderResponse createOrder(Integer userId, Integer productId, Integer quantity) {
        // MOCK MODE: Using mock data for Week 1 development
        logger.info("Using MOCK create order - user {} product {} quantity {}", userId, productId, quantity);
        return createMockOrder(userId, productId, quantity);
        
        /* TODO: Week 2 - Replace with real API call
        try {
            String url = storeServiceUrl + "/orders";
            CreateOrderRequest request = new CreateOrderRequest(userId, productId, quantity);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-Idempotency-Key", UUID.randomUUID().toString());
            HttpEntity<CreateOrderRequest> entity = new HttpEntity<>(request, headers);
            ResponseEntity<OrderResponse> response = restTemplate.postForEntity(url, entity, OrderResponse.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                return response.getBody();
            }
        } catch (Exception e) {
            logger.error("Error calling Store Service create order API: {}", e.getMessage());
        }
        return createMockOrder(userId, productId, quantity);
        */
    }
    
    public OrderResponse getOrder(Integer orderId) {
        // MOCK MODE: Using mock data for Week 1 development
        logger.info("Using MOCK get order - orderId {}", orderId);
        return createMockOrder(1, 1, 1);
        
        /* TODO: Week 2 - Replace with real API call
        try {
            String url = storeServiceUrl + "/orders/" + orderId;
            ResponseEntity<OrderResponse> response = restTemplate.getForEntity(url, OrderResponse.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                return response.getBody();
            }
        } catch (Exception e) {
            logger.error("Error calling Store Service get order API: {}", e.getMessage());
        }
        return createMockOrder(1, 1, 1);
        */
    }
    
    public boolean cancelOrder(Integer orderId) {
        // MOCK MODE: Always return success for Week 1 development
        logger.info("Using MOCK cancel order - orderId {} (always success)", orderId);
        return true;
        
        /* TODO: Week 2 - Replace with real API call
        try {
            String url = storeServiceUrl + "/orders/" + orderId + "/cancel";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> entity = new HttpEntity<>("", headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                return true;
            }
        } catch (Exception e) {
            logger.error("Error calling Store Service cancel order API: {}", e.getMessage());
        }
        return false;
        */
    }
    
    // ==================== EMAIL SERVICE ====================
    
    public boolean sendEmail(String to, String subject, String type, Integer orderId) {
        // MOCK MODE: Always return success for Week 1 development
        logger.info("Using MOCK send email - to: {} type: {} orderId: {} (always success)", to, type, orderId);
        return true;
        
        /* TODO: Week 2 - You can enable this to test with your real Email Service
        try {
            String url = emailServiceUrl + "/email/send";
            EmailRequest request = new EmailRequest();
            request.setTo(to);
            request.setSubject(subject);
            request.setType(type);
            request.setOrderId(orderId);
            request.setBody("");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<EmailRequest> entity = new HttpEntity<>(request, headers);
            ResponseEntity<EmailResponse> response = restTemplate.postForEntity(url, entity, EmailResponse.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                return true;
            }
        } catch (Exception e) {
            logger.error("Error calling Email Service send email API: {}", e.getMessage());
        }
        return false;
        */
    }
    
    // ==================== MOCK DATA FALLBACKS ====================
    
    private List<ProductResponse> getMockProducts() {
        return Arrays.asList(
            new ProductResponse(1, "MacBook Pro 16\"", "Apple MacBook Pro with M3 chip", 3499.00, "Electronics"),
            new ProductResponse(2, "iPhone 15 Pro", "Latest iPhone with A17 Pro chip", 1499.00, "Electronics"),
            new ProductResponse(3, "iPad Air", "iPad Air with M2 chip", 799.00, "Electronics"),
            new ProductResponse(4, "Apple Watch Series 9", "Smartwatch with health tracking", 599.00, "Electronics"),
            new ProductResponse(5, "AirPods Pro", "Noise cancelling earbuds", 349.00, "Audio")
        );
    }
    
    private OrderResponse createMockOrder(Integer userId, Integer productId, Integer quantity) {
        OrderResponse order = new OrderResponse();
        order.setOrderId((int) System.currentTimeMillis());
        order.setOrderNumber("ORD-" + System.currentTimeMillis());
        order.setUserId(userId);
        order.setStatus("PENDING");
        order.setTotalAmount(3499.00 * quantity);
        order.setOrderDate(LocalDateTime.now());
        return order;
    }
}
