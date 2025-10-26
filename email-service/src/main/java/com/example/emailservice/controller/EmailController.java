package com.example.emailservice.controller;

import com.example.emailservice.dto.EmailRequest;
import com.example.emailservice.dto.EmailResponse;
import com.example.emailservice.service.EmailService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/email")
@CrossOrigin(origins = "*")
public class EmailController {
    
    @Autowired
    private EmailService emailService;

    @PostMapping("/send")
    public ResponseEntity<EmailResponse> sendEmail(@Valid @RequestBody EmailRequest emailRequest) {
        try {
            EmailResponse response = emailService.sendEmail(emailRequest);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            EmailResponse errorResponse = new EmailResponse();
            errorResponse.setMessageId("ERROR-" + System.currentTimeMillis());
            errorResponse.setStatus("FAILED");
            errorResponse.setTimestamp(java.time.LocalDateTime.now());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("EmailService is running with RabbitMQ");
    }
}
