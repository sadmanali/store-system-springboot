package com.comp5348.delivery.model;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ItemDto(
  @NotNull Long warehouseId,
  @NotNull String warehouseName,
  @NotNull String warehouseAddress,
  @NotNull Long productId,
  @Min(1) int quantity
) {}
