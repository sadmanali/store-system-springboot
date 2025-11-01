package com.comp5348.bank.dto;

public record TransferResponse(
    String status,          // SUCCESS or FAILED
    String transactionId
) {}
