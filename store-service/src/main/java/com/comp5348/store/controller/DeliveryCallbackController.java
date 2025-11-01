package com.comp5348.store.controller;

import com.comp5348.store.service.DeliveryCallbackService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/delivery")
@CrossOrigin(origins = "*")
public class DeliveryCallbackController {
    
    private static final Logger log = LoggerFactory.getLogger(DeliveryCallbackController.class);
    
    private final DeliveryCallbackService deliveryCallbackService;
    
    public DeliveryCallbackController(DeliveryCallbackService deliveryCallbackService) {
        this.deliveryCallbackService = deliveryCallbackService;
    }
    
    @PostMapping("/status-callback")
    public ResponseEntity<Map<String, Object>> handleDeliveryStatusCallback(
            @RequestHeader(value = "X-HMAC-Signature", required = false) String hmacSignature,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId,
            @RequestBody String rawBody) {
        
        log.info("POST /delivery/status-callback - Received delivery status update");
        log.info("X-Correlation-Id: {}", correlationId);
        log.info("X-HMAC-Signature: {}", hmacSignature);
        log.info("Raw body: {}", rawBody);
        
        try {
            deliveryCallbackService.handleCallback(rawBody, hmacSignature);
            return ResponseEntity.ok(Map.of("ack", true, "message", "Callback processed successfully"));
            
        } catch (SecurityException e) {
            log.error("HMAC validation failed: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("ack", false, "error", "Invalid signature"));
            
        } catch (IllegalArgumentException e) {
            log.error("Invalid callback payload: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("ack", false, "error", e.getMessage()));
            
        } catch (Exception e) {
            log.error("Error processing callback: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("ack", false, "error", "Internal server error"));
        }
    }
}