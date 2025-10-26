package com.comp5348.bank.service.impl;

import com.comp5348.bank.dto.*;
import com.comp5348.bank.entity.BankTransaction;
import com.comp5348.bank.model.TransactionStatus;
import com.comp5348.bank.model.TransactionType;
import com.comp5348.bank.repository.BankTransactionRepository;
import com.comp5348.bank.service.BankService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class BankServiceImpl implements BankService {

  private final BankTransactionRepository repo;

  public BankServiceImpl(BankTransactionRepository repo) {
    this.repo = repo;
  }

  @Override
  @Transactional
  public TransferResponse transfer(TransferRequest request, String idemKey) {
    // Step 2 will implement real logic + failure simulation.
    BankTransaction txn = new BankTransaction();
    txn.setOrderId(request.orderId());
    txn.setCustomerAccount(request.customerAccount());
    txn.setStoreAccount(request.storeAccount());
    txn.setAmount(request.amount());
    txn.setType(TransactionType.TRANSFER);
    txn.setStatus(TransactionStatus.SUCCESS);
    txn.setIdempotencyKey(idemKey);
    txn.setExternalRef("TXN-" + UUID.randomUUID());
    repo.save(txn);

    return new TransferResponse("SUCCESS", txn.getExternalRef());
  }

  @Override
  @Transactional
  public RefundResponse refund(RefundRequest request, String idemKey) {
    BankTransaction txn = new BankTransaction();
    txn.setOrderId(request.orderId());
    txn.setCustomerAccount(request.customerAccount());
    txn.setStoreAccount(request.storeAccount());
    txn.setAmount(request.amount());
    txn.setType(TransactionType.REFUND);
    txn.setStatus(TransactionStatus.REFUNDED);
    txn.setIdempotencyKey(idemKey);
    txn.setExternalRef("RF-" + UUID.randomUUID());
    repo.save(txn);

    return new RefundResponse("REFUNDED", txn.getExternalRef());
  }
}
