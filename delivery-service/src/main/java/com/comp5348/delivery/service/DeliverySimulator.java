package com.comp5348.delivery.service;

import com.comp5348.delivery.api.DeliveryController;
import com.comp5348.delivery.client.StoreCallbackClient;
import com.comp5348.delivery.model.Delivery;
import com.comp5348.delivery.model.DeliveryStatus;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

@Component
public class DeliverySimulator {
  private static final Logger log = LoggerFactory.getLogger(DeliverySimulator.class);
  private static final double LOSS_RATE = 0.05;
  //private static final double LOSS_RATE = 1.0;
  private final Random rnd = new Random();

  private final DeliveryController controller;
  private final StoreCallbackClient callback;

  private static final Map<DeliveryStatus, DeliveryStatus> NEXT = new EnumMap<>(DeliveryStatus.class);
  static {
    NEXT.put(DeliveryStatus.RECEIVED,  DeliveryStatus.PICKED_UP);
    NEXT.put(DeliveryStatus.PICKED_UP,  DeliveryStatus.IN_TRANSIT);
    NEXT.put(DeliveryStatus.IN_TRANSIT, DeliveryStatus.DELIVERED);
  }

  public DeliverySimulator(DeliveryController controller, StoreCallbackClient callback) {
    this.controller = controller; this.callback = callback;
  }

  @Scheduled(fixedDelayString = "${delivery.tickMillis:5000}")
  public void tick() {
    controller.repo().findAll().forEach(d -> {
      if (d.status == DeliveryStatus.DELIVERED || d.status == DeliveryStatus.LOST) return;

      DeliveryStatus next = NEXT.get(d.status);
      // 5% chance to lose at each stage
      if (rnd.nextDouble() < LOSS_RATE && next != null) {
        updateAndNotify(d, DeliveryStatus.LOST);
        return;
      }
      if (next != null) updateAndNotify(d, next);
    });
  }

  private void updateAndNotify(Delivery d, DeliveryStatus newStatus) {
    DeliveryStatus prev = d.status;
    d.status = newStatus;
    d.lastUpdated = Instant.now();
    log.info("-- {} {} -> {}", d.deliveryId, prev, newStatus);
    callback.sendStatus(d, newStatus);
  }
}
