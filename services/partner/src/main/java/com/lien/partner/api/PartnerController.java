package com.lien.partner.api;

import com.lien.partner.api.PartnerDtos.*;
import com.lien.partner.service.PartnerService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/partners")
public class PartnerController {

    private final PartnerService partnerService;

    public PartnerController(PartnerService partnerService) {
        this.partnerService = partnerService;
    }

    @PostMapping("/me")
    public ResponseEntity<PartnerResponse> onboard(
            Authentication auth, @Valid @RequestBody OnboardPartnerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(partnerService.onboard(UUID.fromString(auth.getName()), request));
    }

    @GetMapping("/me")
    public ResponseEntity<PartnerResponse> getMine(Authentication auth) {
        return ResponseEntity.ok(partnerService.getMine(UUID.fromString(auth.getName())));
    }

    @PutMapping("/me/availability")
    public ResponseEntity<PartnerResponse> setAvailability(
            Authentication auth, @Valid @RequestBody AvailabilityRequest request) {
        return ResponseEntity.ok(partnerService.setAvailability(UUID.fromString(auth.getName()), request.online()));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<PartnerResponse> approve(@PathVariable UUID id) {
        return ResponseEntity.ok(partnerService.approve(id));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<PartnerResponse> reject(
            @PathVariable UUID id, @Valid @RequestBody RejectRequest request) {
        return ResponseEntity.ok(partnerService.reject(id, request.reason()));
    }
}