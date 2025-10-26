package com.comp5348.bank.dto;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record TransferRequest(
    @NotNull Long orderId,
    @NotBlank String customerAccount,
    @NotBlank String storeAccount,
    @NotNull @DecimalMin("0.01") BigDecimal amount
) {}
