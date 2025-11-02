package com.comp5348.bank.service.impl;

import com.comp5348.bank.dto.*;
import com.comp5348.bank.entity.BankTransaction;
import com.comp5348.bank.model.TransactionStatus;
import com.comp5348.bank.model.TransactionType;
import com.comp5348.bank.repository.BankTransactionRepository;
import com.comp5348.bank.service.BankService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class BankServiceImpl implements BankService {

    private final BankTransactionRepository repo;

    public BankServiceImpl(BankTransactionRepository repo) {
        this.repo = repo;
    }


    @Override
    @Transactional
    public PaymentResponse transfer(PaymentRequest request, String idemKey, double failRate, long timeoutMs) {
        
        Optional<BankTransaction> prior = repo.findByIdempotencyKey(idemKey);
        if (prior.isPresent()) {
            BankTransaction p = prior.get();
            String status = p.getStatus() == TransactionStatus.SUCCESS ? "SUCCESS" : "FAILED";
            return new PaymentResponse(status, p.getExternalRef());
        }

        
        sleepQuietly(timeoutMs);

        
        boolean fail = failRate > 0 && Math.random() < failRate;

        
        BankTransaction txn = new BankTransaction();
        txn.setOrderId(request.orderId());
        txn.setCustomerAccount(request.customerAccount());
        txn.setStoreAccount(request.storeAccount());
        txn.setAmount(request.amount());
        txn.setType(TransactionType.TRANSFER);
        txn.setStatus(fail ? TransactionStatus.FAILED : TransactionStatus.SUCCESS);
        txn.setIdempotencyKey(idemKey);
        txn.setExternalRef("TXN-" + UUID.randomUUID());

        repo.save(txn);

        return new PaymentResponse(fail ? "FAILED" : "SUCCESS", txn.getExternalRef());
    }

    @Override
    @Transactional
    public RefundResponse refund(RefundRequest request, String idemKey, double failRate, long timeoutMs) {
        
        Optional<BankTransaction> prior = repo.findByIdempotencyKey(idemKey);
        if (prior.isPresent()) {
            BankTransaction p = prior.get();
            String status = p.getStatus() == TransactionStatus.REFUNDED ? "REFUNDED" : "FAILED";
            return new RefundResponse(status, p.getExternalRef());
        }

        Optional<BankTransaction> paid = repo.findTopByOrderIdAndTypeAndStatusOrderByIdDesc(
                request.orderId(), TransactionType.TRANSFER, TransactionStatus.SUCCESS);

        if (paid.isEmpty()) {
            
            BankTransaction failTxn = new BankTransaction();
            failTxn.setOrderId(request.orderId());
            failTxn.setCustomerAccount(request.customerAccount());
            failTxn.setStoreAccount(request.storeAccount());
            failTxn.setAmount(request.amount());
            failTxn.setType(TransactionType.REFUND);
            failTxn.setStatus(TransactionStatus.FAILED);
            failTxn.setIdempotencyKey(idemKey);
            failTxn.setExternalRef("RF-" + UUID.randomUUID());
            repo.save(failTxn);
            return new RefundResponse("FAILED", failTxn.getExternalRef());
        }

       
        sleepQuietly(timeoutMs);

        
        boolean fail = failRate > 0 && Math.random() < failRate;

        
        BankTransaction txn = new BankTransaction();
        txn.setOrderId(request.orderId());
        txn.setCustomerAccount(request.customerAccount());
        txn.setStoreAccount(request.storeAccount());
        txn.setAmount(request.amount());
        txn.setType(TransactionType.REFUND);
        txn.setStatus(fail ? TransactionStatus.FAILED : TransactionStatus.REFUNDED);
        txn.setIdempotencyKey(idemKey);
        txn.setExternalRef("RF-" + UUID.randomUUID());

        repo.save(txn);

        return new RefundResponse(fail ? "FAILED" : "REFUNDED", txn.getExternalRef());
    }

    private void sleepQuietly(long ms) {
        if (ms <= 0) return;
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
