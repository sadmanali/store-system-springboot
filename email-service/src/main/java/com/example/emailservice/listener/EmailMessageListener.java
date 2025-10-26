package com.example.emailservice.listener;

import com.example.emailservice.dto.EmailRequest;
import com.example.emailservice.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class EmailMessageListener {
    
    private static final Logger logger = LoggerFactory.getLogger(EmailMessageListener.class);
    
    @Autowired
    private EmailService emailService;

    @RabbitListener(queues = "email.queue")
    public void handleEmailMessage(EmailRequest emailRequest) {
        try {
            logger.info("Received email message from queue: {}", emailRequest);
            
            // 调用你的核心邮件服务逻辑（完全不变！）
            emailService.sendEmail(emailRequest);
            
            logger.info("Email message processed successfully for order: {}", emailRequest.getOrderId());
            
        } catch (Exception e) {
            logger.error("Failed to process email message: {}", e.getMessage(), e);
            // 消息会自动重试（配置了3次重试）
            throw e; // 重新抛出异常，触发重试机制
        }
    }

    // 死信队列处理器
    @RabbitListener(queues = "email.dlq")
    public void handleDeadLetterMessage(EmailRequest emailRequest) {
        logger.error("Email message failed after all retries. Moving to dead letter queue. Order: {}", 
                    emailRequest.getOrderId());
        
        // 这里可以记录到数据库或发送告警
        // 在实际项目中，你可能需要通知管理员或记录到错误日志系统
    }
}
