package com.example.emailservice.integration;

import com.example.emailservice.dto.EmailRequest;
import com.example.emailservice.producer.EmailMessageProducer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Store Service集成示例
 * 这个类展示了Store Service如何通过RabbitMQ发送邮件消息
 */
@Component
public class StoreServiceIntegration {
    
    @Autowired
    private EmailMessageProducer emailMessageProducer;
    
    /**
     * 1. 订单确认邮件
     */
    public void sendOrderConfirmationEmail(Long orderId, String customerEmail, String customerName) {
        EmailRequest emailRequest = new EmailRequest(
            customerEmail,
            "Order Confirmation - Order #" + orderId,
            "Dear " + customerName + ",\n\n" +
            "Thank you for your order! Your order #" + orderId + " has been confirmed.\n\n" +
            "We will send you another email when your order ships.\n\n" +
            "Best regards,\nStore Team",
            "ORDER_CONFIRMED",
            orderId
        );
        
        // 发送到RabbitMQ队列（异步）
        emailMessageProducer.sendEmailMessage(emailRequest);
    }
    
    /**
     * 2. 支付失败通知
     */
    public void sendPaymentFailedEmail(Long orderId, String customerEmail, String customerName) {
        EmailRequest emailRequest = new EmailRequest(
            customerEmail,
            "Payment Failed - Order #" + orderId,
            "Dear " + customerName + ",\n\n" +
            "Unfortunately, we were unable to process your payment for order #" + orderId + ".\n\n" +
            "Please check your payment details and try again, or contact your bank.\n\n" +
            "Best regards,\nStore Team",
            "PAYMENT_FAILED",
            orderId
        );
        
        emailMessageProducer.sendEmailMessage(emailRequest);
    }
    
    /**
     * 3. 仓库取货通知
     */
    public void sendPickedUpEmail(Long orderId, String customerEmail, String customerName) {
        EmailRequest emailRequest = new EmailRequest(
            customerEmail,
            "Package Picked Up - Order #" + orderId,
            "Dear " + customerName + ",\n\n" +
            "Great news! Your order #" + orderId + " has been picked up from our warehouse.\n\n" +
            "Your package is now on its way to you!\n\n" +
            "Best regards,\nStore Team",
            "PICKED_UP",
            orderId
        );
        
        emailMessageProducer.sendEmailMessage(emailRequest);
    }
    
    /**
     * 4. 运输中通知
     */
    public void sendInTransitEmail(Long orderId, String customerEmail, String customerName) {
        EmailRequest emailRequest = new EmailRequest(
            customerEmail,
            "Package In Transit - Order #" + orderId,
            "Dear " + customerName + ",\n\n" +
            "Your order #" + orderId + " is now in transit and on its way to you!\n\n" +
            "You can track your package using the tracking number provided.\n\n" +
            "Best regards,\nStore Team",
            "IN_TRANSIT",
            orderId
        );
        
        emailMessageProducer.sendEmailMessage(emailRequest);
    }
    
    /**
     * 5. 配送完成通知
     */
    public void sendDeliveredEmail(Long orderId, String customerEmail, String customerName) {
        EmailRequest emailRequest = new EmailRequest(
            customerEmail,
            "Package Delivered - Order #" + orderId,
            "Dear " + customerName + ",\n\n" +
            "Great news! Your order #" + orderId + " has been successfully delivered.\n\n" +
            "Thank you for shopping with us!\n\n" +
            "Best regards,\nStore Team",
            "DELIVERED",
            orderId
        );
        
        emailMessageProducer.sendEmailMessage(emailRequest);
    }
    
    /**
     * 6. 订单取消确认
     */
    public void sendOrderCancelledEmail(Long orderId, String customerEmail, String customerName) {
        EmailRequest emailRequest = new EmailRequest(
            customerEmail,
            "Order Cancelled - Order #" + orderId,
            "Dear " + customerName + ",\n\n" +
            "Your order #" + orderId + " has been successfully cancelled.\n\n" +
            "A refund will be processed within 2-3 business days.\n\n" +
            "Best regards,\nStore Team",
            "ORDER_CANCELLED",
            orderId
        );
        
        emailMessageProducer.sendEmailMessage(emailRequest);
    }
    
    /**
     * 7. 退款处理通知
     */
    public void sendRefundProcessedEmail(Long orderId, String customerEmail, String customerName, Double refundAmount) {
        EmailRequest emailRequest = new EmailRequest(
            customerEmail,
            "Refund Processed - Order #" + orderId,
            "Dear " + customerName + ",\n\n" +
            "Your refund of $" + refundAmount + " for order #" + orderId + " has been processed.\n\n" +
            "The refund will appear in your account within 2-3 business days.\n\n" +
            "Best regards,\nStore Team",
            "REFUND_ISSUED",
            orderId
        );
        
        emailMessageProducer.sendEmailMessage(emailRequest);
    }
}
