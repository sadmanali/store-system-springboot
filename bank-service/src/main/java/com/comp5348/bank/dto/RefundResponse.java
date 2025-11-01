package com.comp5348.bank.dto;

public record RefundResponse(
    String status,        // REFUNDED or FAILED
    String refundId
) {}
