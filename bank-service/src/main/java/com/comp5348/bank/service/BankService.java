package com.comp5348.bank.service;

import com.comp5348.bank.dto.*;

public interface BankService {
  TransferResponse transfer(TransferRequest request, String idempotencyKey, double failRate);
  RefundResponse refund(RefundRequest request, String idempotencyKey, double failRate);
}
