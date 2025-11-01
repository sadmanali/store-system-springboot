package com.comp5348.delivery.model;

import java.time.Instant;
import java.util.List;

public class Delivery {
  public final String deliveryId;
  public final Long orderId;
  public final List<ItemDto> items;
  public final String customerAddress;
  public final String callbackUrl;

  public volatile DeliveryStatus status;
  public volatile Instant lastUpdated;

  public Delivery(String deliveryId, Long orderId, List<ItemDto> items, String customerAddress, String callbackUrl) {
    this.deliveryId = deliveryId;
    this.orderId = orderId;
    this.items = items;
    this.customerAddress = customerAddress;
    this.callbackUrl = callbackUrl;
    this.status = DeliveryStatus.RECEIVED;
    this.lastUpdated = Instant.now();
  }
}
