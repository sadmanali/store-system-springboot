package com.example.frontend.service;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.example.frontend.dto.AvailabilityResponse;
import com.example.frontend.dto.CreateOrderRequest;
import com.example.frontend.dto.LoginRequest;
import com.example.frontend.dto.LoginResponse;
import com.example.frontend.dto.OrderResponse;
import com.example.frontend.model.Product;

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
        try {
            String url = storeServiceUrl + "/auth/login";
            LoginRequest request = new LoginRequest(username, password);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<LoginRequest> entity = new HttpEntity<>(request, headers);
            logger.info("Calling store service login API: {}", url);
            logger.info("Request payload: username={}, password={}", username, password);
            
            ResponseEntity<LoginResponse> response = restTemplate.postForEntity(url, entity, LoginResponse.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                logger.info("Login successful for user: {}", username);
                return response.getBody();
            } else {
                logger.warn("Login failed with status: {}", response.getStatusCode());
                return response.getBody(); // Return body even for 401 as it may contain error info
            }
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            logger.error("HTTP error calling Store Service login API: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            // Try to parse 401 response body
            if (e.getStatusCode().value() == 401) {
                try {
                    com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                    return mapper.readValue(e.getResponseBodyAsString(), LoginResponse.class);
                } catch (Exception parseException) {
                    logger.error("Failed to parse error response: {}", parseException.getMessage());
                    LoginResponse errorResponse = new LoginResponse();
                    errorResponse.setSuccess(false);
                    errorResponse.setMessage("Authentication failed");
                    return errorResponse;
                }
            }
        } catch (Exception e) {
            logger.error("Error calling Store Service login API: {}", e.getMessage());
        }
        return null;
    }
    
    // ==================== PRODUCTS ====================
    
    public List<Product> getProducts() {
        try {
            String url = storeServiceUrl + "/products";
            logger.info("Calling store service products API: {}", url);
            ResponseEntity<Product[]> response = restTemplate.getForEntity(url, Product[].class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                logger.info("Retrieved {} products from store service", response.getBody().length);
                return Arrays.asList(response.getBody());
            }
        } catch (Exception e) {
            logger.error("Error calling Store Service products API: {}", e.getMessage());
        }
        return Arrays.asList(); // Return empty list if API call fails
    }
    
    public AvailabilityResponse checkAvailability(Integer productId, Integer quantity) {
        try {
            String url = storeServiceUrl + "/products/" + productId + "/availability?quantity=" + quantity;
            logger.info("Calling store service availability API: {}", url);
            ResponseEntity<AvailabilityResponse> response = restTemplate.getForEntity(url, AvailabilityResponse.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                return response.getBody();
            }
        } catch (Exception e) {
            logger.error("Error calling Store Service availability API: {}", e.getMessage());
        }
        return new AvailabilityResponse(false, Arrays.asList());
    }
    
    // ==================== ORDERS ====================
    
    public OrderResponse createOrder(Integer userId, Integer productId, Integer quantity) {
        try {
            String url = storeServiceUrl + "/orders";
            CreateOrderRequest request = new CreateOrderRequest(userId.longValue(), productId.longValue(), quantity);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-Idempotency-Key", UUID.randomUUID().toString());
            HttpEntity<CreateOrderRequest> entity = new HttpEntity<>(request, headers);
            logger.info("Calling store service create order API: {}", url);
            ResponseEntity<OrderResponse> response = restTemplate.postForEntity(url, entity, OrderResponse.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                logger.info("Order created successfully");
                return response.getBody();
            }
        } catch (Exception e) {
            logger.error("Error calling Store Service create order API: {}", e.getMessage());
        }
        return null;
    }
    
    public OrderResponse getOrder(Integer orderId) {
        try {
            String url = storeServiceUrl + "/orders/" + orderId;
            logger.info("Calling store service get order API: {}", url);
            ResponseEntity<OrderResponse> response = restTemplate.getForEntity(url, OrderResponse.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                return response.getBody();
            }
        } catch (Exception e) {
            logger.error("Error calling Store Service get order API: {}", e.getMessage());
        }
        return null;
    }
    
    public boolean cancelOrder(Integer orderId) {
        try {
            String url = storeServiceUrl + "/orders/" + orderId + "/cancel";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> entity = new HttpEntity<>("", headers);
            logger.info("Calling store service cancel order API: {}", url);
            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                logger.info("Order cancelled successfully");
                return true;
            }
        } catch (Exception e) {
            logger.error("Error calling Store Service cancel order API: {}", e.getMessage());
        }
        return false;
    }

    // ==================== EMAIL LOGS ====================

    public String getEmailLogs() {
        try {
            String url = storeServiceUrl + "/email-logs";
            logger.info("Calling store service email logs API: {}", url);
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                logger.info("Email logs retrieved successfully");
                return response.getBody();
            }
        } catch (Exception e) {
            logger.error("Error calling Store Service email logs API: {}", e.getMessage());
        }
        return "[]";
    }
    
}