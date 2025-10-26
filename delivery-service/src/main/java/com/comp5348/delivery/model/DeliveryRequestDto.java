package com.comp5348.delivery.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import jakarta.validation.Valid;

public record DeliveryRequestDto(
  @NotNull Long orderId,
  @NotNull @Valid List<ItemDto> items,
  @NotBlank String customerAddress,
  @NotBlank String callbackUrl
) {}
