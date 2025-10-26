package com.comp5348.bank.repository;

import com.comp5348.bank.entity.BankTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, Long> {
  Optional<BankTransaction> findByIdempotencyKey(String key);
}
