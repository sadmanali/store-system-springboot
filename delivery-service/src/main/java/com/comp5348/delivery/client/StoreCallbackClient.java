// tiny HTTP client your DeliveryCo service uses to send status callbacks to the Store’s /delivery/status-callback endpoint whenever a delivery advances (RECEIVED→…→DELIVERED/LOST).
package com.comp5348.delivery.client;

import com.comp5348.delivery.model.Delivery;
import com.comp5348.delivery.model.DeliveryStatus;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
public class StoreCallbackClient {
  private static final Logger log = LoggerFactory.getLogger(StoreCallbackClient.class);
  private final RestTemplate rt = new RestTemplate();

  /** Sends a status event; returns the eventId used (for idempotency). */
  public String sendStatus(Delivery d, DeliveryStatus status) {
    String eventId = UUID.randomUUID().toString();
    Map<String, Object> body = Map.of(
      "eventId", eventId,
      "deliveryId", d.deliveryId,
      "orderId", d.orderId,
      "status", status.name(),
      "timestamp", Instant.now().toString()
    );

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set("X-Correlation-Id", d.deliveryId); // idempotency/correlation


    try {
      ResponseEntity<String> resp = rt.exchange(d.callbackUrl, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
      log.info(">> Callback {} -> {} status={} body={}", d.deliveryId, d.callbackUrl, resp.getStatusCode(), body);
    } catch (Exception ex) {
      log.warn("!! Callback failed for {} to {} : {}", d.deliveryId, d.callbackUrl, ex.toString());
    }
    return eventId;
  }
}
