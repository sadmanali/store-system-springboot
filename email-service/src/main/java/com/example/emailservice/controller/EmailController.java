package com.example.emailservice.controller;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.emailservice.dto.EmailRequest;
import com.example.emailservice.dto.EmailResponse;
import com.example.emailservice.model.EmailLog;
import com.example.emailservice.service.EmailService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/email")
@CrossOrigin(origins = "*")
public class EmailController {
    
    @Autowired
    private EmailService emailService;

    // Store detailed email history in memory
    private static final List<EmailLog> emailHistory = Collections.synchronizedList(new ArrayList<>());
    private static final int MAX_HISTORY_SIZE = 100;

    @PostMapping("/send")
    public ResponseEntity<EmailResponse> sendEmail(@Valid @RequestBody EmailRequest emailRequest) {
        try {
            EmailResponse response = emailService.sendEmail(emailRequest);
            
            // Store detailed log in history
            synchronized (emailHistory) {
                EmailLog log = new EmailLog(
                    response.getMessageId(),
                    emailRequest.getTo(),
                    emailRequest.getSubject(),
                    emailRequest.getBody(),
                    emailRequest.getType() != null ? emailRequest.getType().getDisplayName() : "Unknown",
                    emailRequest.getOrderId(),
                    response.getStatus(),
                    response.getTimestamp()
                );
                
                emailHistory.add(0, log);  // Add to front (newest first)
                if (emailHistory.size() > MAX_HISTORY_SIZE) {
                    emailHistory.remove(emailHistory.size() - 1);  // Remove oldest
                }
            }
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            EmailResponse errorResponse = new EmailResponse();
            errorResponse.setMessageId("ERROR-" + System.currentTimeMillis());
            errorResponse.setStatus("FAILED");
            errorResponse.setTimestamp(java.time.LocalDateTime.now());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/logs")
    public ResponseEntity<List<EmailLog>> getEmailLogs() {
        synchronized (emailHistory) {
            return ResponseEntity.ok(new ArrayList<>(emailHistory));
        }
    }
}