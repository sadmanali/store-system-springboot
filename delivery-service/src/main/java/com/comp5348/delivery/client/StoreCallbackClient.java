package com.comp5348.delivery.client;

import com.comp5348.delivery.model.Delivery;
import com.comp5348.delivery.model.DeliveryStatus;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
public class StoreCallbackClient {
  private static final Logger log = LoggerFactory.getLogger(StoreCallbackClient.class);

  private final RestTemplate rt;          // construct in the ctor (no field initializer)
  private final int maxAttempts;          // retry attempts (e.g., 3)
  private final long backoffMs;           // base backoff ms (e.g., 500)

  public StoreCallbackClient(
      @Value("${delivery.callback.maxAttempts:3}") int maxAttempts,
      @Value("${delivery.callback.backoffMs:500}") long backoffMs,
      @Value("${delivery.callback.connectTimeoutMs:2000}") int connectTimeoutMs,
      @Value("${delivery.callback.readTimeoutMs:3000}") int readTimeoutMs
  ) {
    this.maxAttempts = maxAttempts;
    this.backoffMs = backoffMs;

    var f = new SimpleClientHttpRequestFactory();
    f.setConnectTimeout(connectTimeoutMs);
    f.setReadTimeout(readTimeoutMs);
    this.rt = new RestTemplate(f);
  }

  /** Sends a status event with retry; returns the (stable) eventId used. */
  public String sendStatus(Delivery d, DeliveryStatus status) {
    String eventId = UUID.randomUUID().toString();  // reuse on retries

    Map<String, Object> body = Map.of(
        "eventId", eventId,
        "deliveryId", d.deliveryId,
        "orderId", d.orderId,
        "status", status.name(),
        "timestamp", Instant.now().toString()
    );

    // REQUIRED headers (at minimum)
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set("X-Correlation-Id", d.deliveryId);
    // TODO (later): headers.set("X-HMAC-Signature", sign(jsonBody));

    ResponseEntity<String> resp;

    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
      try {
        resp = rt.exchange(
            d.callbackUrl,
            HttpMethod.POST,
            new HttpEntity<>(body, headers),
            String.class
        );

        if (resp.getStatusCode().is2xxSuccessful()) {
          log.info(">> Callback OK [{}] -> {} http={} attempt={} body={}",
              d.deliveryId, d.callbackUrl, resp.getStatusCode(), attempt, body);
          break; // success
        }

        if (isRetryable(resp.getStatusCode())) {
          log.warn(">> Callback RETRY [{}] http={} attempt={}/{}",
              d.deliveryId, resp.getStatusCode(), attempt, maxAttempts);
          sleep(backoffMs << (attempt - 1)); // 0.5s, 1s, 2s...
        } else {
          log.error(">> Callback FAILED (non-retryable) [{}] http={} body={}",
              d.deliveryId, resp.getStatusCode(), body);
          break; // do not retry 4xx
        }

      } catch (RestClientException ex) {
        if (attempt < maxAttempts) {
          log.warn(">> Callback EXCEPTION (will retry) [{}] attempt={}/{} cause={}",
              d.deliveryId, attempt, maxAttempts, ex.getClass().getSimpleName());
          sleep(backoffMs << (attempt - 1));
        } else {
          log.error(">> Callback EXCEPTION (giving up) [{}] attempts={} error={}",
              d.deliveryId, maxAttempts, ex.toString());
        }
      }
    }

    return eventId;
  }

  private static boolean isRetryable(HttpStatusCode code) {
    int v = code.value();
    return v >= 500 && v < 600; // retry only on 5xx
  }

  private static void sleep(long ms) {
    try { Thread.sleep(ms); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
  }
}
