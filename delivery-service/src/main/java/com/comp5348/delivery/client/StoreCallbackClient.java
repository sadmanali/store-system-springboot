package com.comp5348.delivery.client;

import com.comp5348.delivery.model.Delivery;
import com.comp5348.delivery.model.DeliveryStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

@Component
public class StoreCallbackClient {
  private static final Logger log = LoggerFactory.getLogger(StoreCallbackClient.class);

  private final RestTemplate rt;
  private final ObjectMapper om = new ObjectMapper();

  private final int maxAttempts;
  private final long backoffMs;
  private final String hmacSecret; // <- field (not inside ctor)

  public StoreCallbackClient(
      @Value("${delivery.callback.maxAttempts:3}") int maxAttempts,
      @Value("${delivery.callback.backoffMs:500}") long backoffMs,
      @Value("${delivery.callback.connectTimeoutMs:2000}") int connectTimeoutMs,
      @Value("${delivery.callback.readTimeoutMs:3000}") int readTimeoutMs,
      @Value("${delivery.callback.hmacSecret:}") String hmacSecret
  ) {
    this.maxAttempts = maxAttempts;
    this.backoffMs = backoffMs;
    this.hmacSecret = hmacSecret;

    var f = new SimpleClientHttpRequestFactory();
    f.setConnectTimeout(connectTimeoutMs);
    f.setReadTimeout(readTimeoutMs);
    this.rt = new RestTemplate(f);
  }

  /** Sends a status event with retry; returns the (stable) eventId used. */
  public String sendStatus(Delivery d, DeliveryStatus status) {
    String eventId = UUID.randomUUID().toString();  // reuse across retries

    Map<String, Object> body = Map.of(
        "eventId", eventId,
        "deliveryId", d.deliveryId,
        "orderId", d.orderId,
        "status", status.name(),
        "timestamp", Instant.now().toString()
    );

    String json;
    try {
      json = om.writeValueAsString(body); // serialize ONCE so signature matches
    } catch (Exception e) {
      log.error(">> Callback serialization error [{}]: {}", d.deliveryId, e.toString());
      return eventId; // give up: cannot serialize
    }

    String signature = "";
    try {
      signature = signHmacSha256Base64(hmacSecret, json);
    } catch (Exception e) {
      log.error(">> HMAC error [{}]: {}", d.deliveryId, e.toString());
      // leave signature empty; Store will likely 401 and we won't retry 4xx
    }

    // REQUIRED headers
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set("X-Correlation-Id", d.deliveryId);
    headers.set("X-HMAC-Signature", signature);

    ResponseEntity<String> resp;

    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
      try {
        resp = rt.exchange(
            d.callbackUrl,
            HttpMethod.POST,
            new HttpEntity<>(json, headers), // send the SAME json you signed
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
          break; // don't retry 4xx (e.g., 401 bad HMAC)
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

  private static String signHmacSha256Base64(String secret, String message) throws Exception {
    if (secret == null || secret.isBlank()) return "";
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
    byte[] raw = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
    return Base64.getEncoder().encodeToString(raw);
  }
}
