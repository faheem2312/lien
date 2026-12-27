package com.lien.payment.api;

import com.lien.payment.api.PaymentDtos.*;
import com.lien.payment.service.PaymentService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/charges")
    public ResponseEntity<PaymentResponse> charge(
            Authentication auth,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody ChargeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.charge(UUID.fromString(auth.getName()), idempotencyKey, request));
    }

    @PostMapping("/{id}/refund")
    public ResponseEntity<PaymentResponse> refund(
            @PathVariable UUID id, @Valid @RequestBody RefundRequest request) {
        return ResponseEntity.ok(paymentService.refund(id, request));
    }

    @GetMapping("/earnings/me")
    public ResponseEntity<EarningsResponse> earnings(Authentication auth) {
        return ResponseEntity.ok(paymentService.getPartnerEarnings(UUID.fromString(auth.getName())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPayment(Authentication auth, @PathVariable UUID id) {
        return ResponseEntity.ok(paymentService.getPayment(id, UUID.fromString(auth.getName()), roleOf(auth)));
    }

    private String roleOf(Authentication auth) {
        return auth.getAuthorities().stream()
                .findFirst()
                .map(a -> a.getAuthority().replaceFirst("^ROLE_", ""))
                .orElse("");
    }
}