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

    // 保留REST API作为备用或测试用途
    @PostMapping("/send")
    public ResponseEntity<EmailResponse> sendEmail(@Valid @RequestBody EmailRequest emailRequest) {
        try {
            EmailResponse response = emailService.sendEmail(emailRequest);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            // Return error response
            EmailResponse errorResponse = new EmailResponse();
            errorResponse.setMessageId("ERROR-" + System.currentTimeMillis());
            errorResponse.setStatus("FAILED");
            errorResponse.setTimestamp(java.time.LocalDateTime.now());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    // 健康检查端点
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("EmailService is running with RabbitMQ");
    }
}
