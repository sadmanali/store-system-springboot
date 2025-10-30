package com.example.emailservice;

import com.example.emailservice.dto.EmailRequest;
import com.example.emailservice.dto.EmailResponse;
import com.example.emailservice.model.EmailType;
import com.example.emailservice.service.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class EmailServiceTest {

    private final EmailService emailService = new EmailService();

    @Test
    public void testOrderConfirmedEmail() {
        EmailRequest request = new EmailRequest(
            "customer@example.com",
            "Order Confirmed",
            "Test body",
            EmailType.ORDER_CONFIRMED,
            12345L
        );

        EmailResponse response = emailService.sendEmail(request);
        
        assertNotNull(response);
        assertEquals("SENT", response.getStatus());
        assertNotNull(response.getMessageId());
    }

    @Test
    public void testPaymentFailedEmail() {
        EmailRequest request = new EmailRequest(
            "customer@example.com",
            "Payment Failed",
            "Test body",
            EmailType.PAYMENT_FAILED,
            12345L
        );

        EmailResponse response = emailService.sendEmail(request);
        
        assertNotNull(response);
        assertEquals("SENT", response.getStatus());
        assertNotNull(response.getMessageId());
    }

    @Test
    public void testPackageLostEmail() {
        EmailRequest request = new EmailRequest(
            "customer@example.com",
            "Package Lost Notification",
            "Test body",
            EmailType.PACKAGE_LOST,
            12345L
        );

        EmailResponse response = emailService.sendEmail(request);
        
        assertNotNull(response);
        assertEquals("SENT", response.getStatus());
        assertNotNull(response.getMessageId());
    }

    @Test
    public void testRefundIssuedEmail() {
        EmailRequest request = new EmailRequest(
            "customer@example.com",
            "Refund Issued Notification",
            "Test body",
            EmailType.REFUND_ISSUED,
            12345L
        );

        EmailResponse response = emailService.sendEmail(request);
        
        assertNotNull(response);
        assertEquals("SENT", response.getStatus());
        assertNotNull(response.getMessageId());
    }
}
