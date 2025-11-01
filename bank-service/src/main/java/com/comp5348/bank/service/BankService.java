package com.comp5348.bank.service;

import com.comp5348.bank.dto.*;

public interface BankService {
  PaymentResponse transfer(PaymentRequest request, String idempotencyKey, double failRate, long timeoutMs);
  RefundResponse refund(RefundRequest request, String idempotencyKey, double failRate, long timeoutMs);
}
