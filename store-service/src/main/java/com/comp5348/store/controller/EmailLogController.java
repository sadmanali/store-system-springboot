package com.comp5348.store.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

@RestController
@CrossOrigin(origins = "*")
public class EmailLogController {
    
    private final RestTemplate restTemplate;
    private final String emailServiceUrl;
    
    public EmailLogController(RestTemplate restTemplate, 
                             @Value("${email.service.url}") String emailServiceUrl) {
        this.restTemplate = restTemplate;
        this.emailServiceUrl = emailServiceUrl;
    }
    
    @GetMapping("/email-logs")
    public ResponseEntity<String> getEmailLogs() {
        try {
            String url = emailServiceUrl + "/email/logs";
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            return ResponseEntity.ok(response.getBody());
        } catch (Exception e) {
            return ResponseEntity.ok("[]");
        }
    }
}