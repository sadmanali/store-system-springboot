package com.comp5348.store.service;

import com.comp5348.store.entity.TransactionLog;
import com.comp5348.store.repository.TransactionLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TransactionLogger {

    private static final Logger log = LoggerFactory.getLogger(TransactionLogger.class);
    private final TransactionLogRepository repository;

    public TransactionLogger(TransactionLogRepository repository) {
        this.repository = repository;
    }

    public void log(String serviceName, String type, String orderNumber, String status, String message) {
        repository.save(new TransactionLog(serviceName, type, orderNumber, status, message));
        log.info("[{}] {} for order {} → {} ({})", serviceName, type, orderNumber, status, message);
    }
}