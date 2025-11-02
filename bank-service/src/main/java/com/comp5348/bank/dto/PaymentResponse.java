package com.comp5348.bank.dto;

public record PaymentResponse(
    String status,
    String transactionId
) {}
