package com.lien.pricing.api;

import com.lien.pricing.api.PricingDtos.*;
import com.lien.pricing.domain.VehicleType;
import com.lien.pricing.service.PricingService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/pricing")
public class PricingController {

    private final PricingService pricingService;

    public PricingController(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    @PostMapping("/quotes")
    public ResponseEntity<QuoteResponse> createQuote(
            Authentication auth, @Valid @RequestBody QuoteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pricingService.createQuote(UUID.fromString(auth.getName()), request));
    }

    @GetMapping("/quotes/{id}")
    public ResponseEntity<QuoteResponse> getQuote(@PathVariable UUID id) {
        return ResponseEntity.ok(pricingService.getQuote(id));
    }

    @GetMapping("/rules")
    public ResponseEntity<List<FareRuleResponse>> listRules() {
        return ResponseEntity.ok(pricingService.listRules());
    }

    @PutMapping("/rules/{vehicleType}")
    public ResponseEntity<FareRuleResponse> updateRule(
            @PathVariable VehicleType vehicleType, @Valid @RequestBody UpdateRuleRequest request) {
        return ResponseEntity.ok(pricingService.updateRule(vehicleType, request));
    }
}