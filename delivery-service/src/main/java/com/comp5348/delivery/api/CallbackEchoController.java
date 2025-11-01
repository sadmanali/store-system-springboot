// mock to test call back
package com.comp5348.delivery.api;

import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController @RequestMapping("/delivery")
public class CallbackEchoController {
  private static final Logger log = LoggerFactory.getLogger(CallbackEchoController.class);

  // Pretend to be the Store's /delivery/status-callback
  @PostMapping("/status-callback")
  public ResponseEntity<Map<String,Object>> statusCallback(
      @RequestBody Map<String,Object> body,
      @RequestHeader(value="X-Correlation-Id", required=false) String corrId,
      @RequestHeader(value="X-HMAC-Signature", required=false) String sig) {
    log.info("<< MOCK STORE received corrId={} sig={} body={}", corrId, sig, body);
    return ResponseEntity.ok(Map.of("ack", true));
  }
}
