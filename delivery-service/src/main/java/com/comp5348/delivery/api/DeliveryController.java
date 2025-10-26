package com.comp5348.delivery.api;

import com.comp5348.delivery.model.*;
import com.comp5348.delivery.repo.InMemoryDeliveryRepository;
import jakarta.validation.Valid;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Map;
import java.util.UUID;
import java.time.Instant;

@RestController
@RequestMapping("/delivery")
public class DeliveryController {
  private static final Logger log = LoggerFactory.getLogger(DeliveryController.class);
  private final InMemoryDeliveryRepository repo = new InMemoryDeliveryRepository();

  // expose repo so simulator can use the same instance
  public InMemoryDeliveryRepository repo() { return repo; }

  @PostMapping("/requests")
  public ResponseEntity<Map<String,Object>> create(@Valid @RequestBody DeliveryRequestDto req) {
    String deliveryId = UUID.randomUUID().toString();
    Delivery d = new Delivery(deliveryId, req.orderId(), req.items(), req.customerAddress(), req.callbackUrl());
    repo.save(d);
    log.info("++ RECEIVED deliveryId={} orderId={} callback={}", deliveryId, req.orderId(), req.callbackUrl());

    Map<String,Object> body = Map.of(
      "deliveryId", deliveryId,
      "status", d.status.name(),
      "estimatedPickupTime", Instant.now().plusSeconds(5).toString()
    );
    return ResponseEntity.created(URI.create("/delivery/requests/" + deliveryId)).body(body);
  }
}
