package com.comp5348.bank.repository;

import com.comp5348.bank.entity.BankTransaction;
import com.comp5348.bank.model.TransactionStatus;
import com.comp5348.bank.model.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, Long> {
  Optional<BankTransaction> findByIdempotencyKey(String key);

  Optional<BankTransaction> findTopByOrderIdAndTypeAndStatusOrderByIdDesc(
      Long orderId, TransactionType type, TransactionStatus status);
}