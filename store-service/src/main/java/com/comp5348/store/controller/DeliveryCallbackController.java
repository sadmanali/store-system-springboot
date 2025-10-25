package com.comp5348.store.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/delivery")
@CrossOrigin(origins = "*")
public class DeliveryCallbackController {
    
    private static final Logger log = LoggerFactory.getLogger(DeliveryCallbackController.class);
    
    @PostMapping("/status-callback")
    public ResponseEntity<String> handleDeliveryStatusCallback(
            @RequestHeader(value = "X-HMAC-Signature", required = false) String hmacSignature,
            @RequestBody Map<String, Object> payload) {
        
        log.info("POST /delivery/status-callback - Received delivery status update");
        log.info("Payload: {}", payload);
        log.info("HMAC Signature: {}", hmacSignature);
        
        // TODO: Implement actual callback handling (Day 5 task)
        // - Verify HMAC signature
        // - Check idempotency (event_id)
        // - Update delivery status in database
        // - Insert delivery event
        // - Send email notification
        
        return ResponseEntity.ok("Callback received (not yet implemented)");
    }
}