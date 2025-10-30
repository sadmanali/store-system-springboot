package com.example.emailservice.service;

import com.example.emailservice.dto.EmailRequest;
import com.example.emailservice.dto.EmailResponse;
import com.example.emailservice.model.EmailType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
public class EmailService {
    
    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    public EmailResponse sendEmail(EmailRequest emailRequest) {
        String messageId = UUID.randomUUID().toString();
        String emailContent = generateEmailContent(emailRequest);
        
        logger.info("=== EMAIL NOTIFICATION ===");
        logger.info("Message ID: {}", messageId);
        logger.info("To: {}", emailRequest.getTo());
        logger.info("Subject: {}", emailRequest.getSubject());
        logger.info("Type: {}", emailRequest.getType().getDisplayName());
        logger.info("Order ID: {}", emailRequest.getOrderId());
        logger.info("Content: {}", emailContent);
        logger.info("Timestamp: {}", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        logger.info("==========================");
        
        return new EmailResponse(
            messageId,
            "SENT",
            LocalDateTime.now()
        );
    }
    
    private String generateEmailContent(EmailRequest request) {
        EmailType type = request.getType();
        Long orderId = request.getOrderId();
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        
        switch (type) {
            case ORDER_CONFIRMED:
                return String.format(
                    "🎉 Order Confirmation Notification\n\n" +
                    "Order Number: #%d\n" +
                    "Status: Order Confirmed\n" +
                    "Time: %s\n\n" +
                    "Your order has been successfully created and confirmed. We are preparing your items.\n\n" +
                    "Thank you for your purchase!",
                    orderId, timestamp
                );
                
            case PICKED_UP:
                return String.format(
                    "📦 Package Pickup Notification\n\n" +
                    "Order Number: #%d\n" +
                    "Status: Package Picked Up from Warehouse\n" +
                    "Time: %s\n\n" +
                    "Your package has been picked up from the warehouse and is being prepared for shipping.\n\n" +
                    "Estimated delivery: 3-5 business days.",
                    orderId, timestamp
                );
                
            case IN_TRANSIT:
                return String.format(
                    "🚚 In Transit Notification\n\n" +
                    "Order Number: #%d\n" +
                    "Status: Package In Transit\n" +
                    "Time: %s\n\n" +
                    "Your package is currently in transit. Please keep your phone available for delivery contact.\n\n" +
                    "You can track real-time logistics information using your order number.",
                    orderId, timestamp
                );
                
            case DELIVERED:
                return String.format(
                    "✅ Delivery Completed Notification\n\n" +
                    "Order Number: #%d\n" +
                    "Status: Package Delivered\n" +
                    "Time: %s\n\n" +
                    "Your package has been successfully delivered. Please check if the items are in good condition.\n\n" +
                    "If you have any issues, please contact customer service immediately. Thank you for your purchase!",
                    orderId, timestamp
                );
                
            case PAYMENT_FAILED:
                return String.format(
                    "❌ Payment Failed Notification\n\n" +
                    "Order Number: #%d\n" +
                    "Status: Payment Failed\n" +
                    "Time: %s\n\n" +
                    "We're sorry, your payment could not be processed successfully.\n\n" +
                    "Possible reasons:\n" +
                    "• Insufficient card balance\n" +
                    "• Incorrect card information\n" +
                    "• Bank system busy\n\n" +
                    "Please check your payment information and try again, or contact customer service for assistance.",
                    orderId, timestamp
                );
                
            case PACKAGE_LOST:
                return String.format(
                    "💔 Package Lost Notification\n\n" +
                    "Order Number: #%d\n" +
                    "Status: Package Lost\n" +
                    "Time: %s\n\n" +
                    "We're sorry, your package was lost during shipping.\n\n" +
                    "We sincerely apologize for any inconvenience caused. We are investigating the issue and will process a refund.\n\n" +
                    "If you have any questions, please contact customer service.",
                    orderId, timestamp
                );
                
            case REFUND_ISSUED:
                return String.format(
                    "💰 Refund Issued Notification\n\n" +
                    "Order Number: #%d\n" +
                    "Status: Refund Processed\n" +
                    "Time: %s\n\n" +
                    "Your refund has been successfully processed.\n\n" +
                    "The refund amount will be credited to your account within 2-3 business days.\n\n" +
                    "Thank you for your patience and understanding.",
                    orderId, timestamp
                );
                
            case ORDER_CANCELLED:
                return String.format(
                    "🚫 Order Cancellation Notification\n\n" +
                    "Order Number: #%d\n" +
                    "Status: Order Cancelled\n" +
                    "Time: %s\n\n" +
                    "Your order has been successfully cancelled.\n\n" +
                    "If payment was made, refund will be processed within 2-3 business days.\n\n" +
                    "Thank you for your understanding. We look forward to serving you next time.",
                    orderId, timestamp
                );
                
            default:
                return request.getBody();
        }
    }
}
