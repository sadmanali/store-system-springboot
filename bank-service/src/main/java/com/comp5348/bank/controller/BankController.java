package com.comp5348.bank.controller;

import com.comp5348.bank.dto.*;
import com.comp5348.bank.service.BankService;
import jakarta.validation.Valid;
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
    public String hello() {
        return "bank-service is alive";
    }

    @PostMapping("/transfer")
    public ResponseEntity<TransferResponse> transfer(
            @RequestHeader(value = IDEM, required = false) String idemKey,
            @RequestParam(name = "failRate", required = false, defaultValue = "0") double failRate,
            @Valid @RequestBody TransferRequest request) {

        return ResponseEntity.ok(
                bankService.transfer(request, safeIdem(idemKey), clampRate(failRate))
        );
    }

    @PostMapping("/refund")
    public ResponseEntity<RefundResponse> refund(
            @RequestHeader(value = IDEM, required = false) String idemKey,
            @RequestParam(name = "failRate", required = false, defaultValue = "0") double failRate,
            @Valid @RequestBody RefundRequest request) {

        return ResponseEntity.ok(
                bankService.refund(request, safeIdem(idemKey), clampRate(failRate))
        );
    }

    private String safeIdem(String k) {
        return (k == null || k.isBlank()) ? "auto-" + System.nanoTime() : k;
    }

    private double clampRate(double r) {
        if (r < 0) return 0;
        if (r > 1) return 1;
        return r;
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> onError(Exception ex) {
        return ResponseEntity.badRequest().body(ErrorResponse.of("BAD_REQUEST", ex.getMessage()));
    }
}