package com.comp5348.bank.controller;

import com.comp5348.bank.dto.*;
import com.comp5348.bank.service.BankService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/bank")
public class BankController {

  private static final String IDEM = "X-Idempotency-Key";
  private final BankService bankService;

  public BankController(BankService bankService) {
    this.bankService = bankService;
  }

  @GetMapping("/hello")
  public String hello() { return "bank-service is alive"; }

  @PostMapping("/transfer")
  public ResponseEntity<TransferResponse> transfer(
      @RequestHeader(value = IDEM, required = false) String idemKey,
      @Valid @RequestBody TransferRequest request) {
    return ResponseEntity.ok(bankService.transfer(request, safeIdem(idemKey)));
  }

  @PostMapping("/refund")
  public ResponseEntity<RefundResponse> refund(
      @RequestHeader(value = IDEM, required = false) String idemKey,
      @Valid @RequestBody RefundRequest request) {
    return ResponseEntity.ok(bankService.refund(request, safeIdem(idemKey)));
  }

  private String safeIdem(String k) { return (k == null || k.isBlank()) ? "auto-" + System.nanoTime() : k; }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> onError(Exception ex) {
    return ResponseEntity.badRequest().body(ErrorResponse.of("BAD_REQUEST", ex.getMessage()));
  }
}
