package com.lien.delivery.api;

import com.lien.delivery.api.ParcelDtos.*;
import com.lien.delivery.service.ParcelService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/parcels")
public class ParcelController {

    private final ParcelService parcelService;

    public ParcelController(ParcelService parcelService) {
        this.parcelService = parcelService;
    }

    @PostMapping
    public ResponseEntity<ParcelCreatedResponse> create(
            Authentication auth,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateParcelRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(parcelService.createParcel(UUID.fromString(auth.getName()), authorization, idempotencyKey, request));
    }

    @GetMapping("/me")
    public ResponseEntity<List<ParcelResponse>> listMine(Authentication auth) {
        return ResponseEntity.ok(parcelService.listMine(UUID.fromString(auth.getName())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ParcelResponse> getParcel(Authentication auth, @PathVariable UUID id) {
        return ResponseEntity.ok(parcelService.getParcel(id, UUID.fromString(auth.getName()), roleOf(auth)));
    }

    @PostMapping("/{id}/transitions")
    public ResponseEntity<ParcelResponse> transition(
            Authentication auth, @PathVariable UUID id, @Valid @RequestBody ParcelTransitionRequest request) {
        return ResponseEntity.ok(parcelService.transition(id, UUID.fromString(auth.getName()), roleOf(auth), request));
    }

    private String roleOf(Authentication auth) {
        return auth.getAuthorities().stream()
                .findFirst()
                .map(a -> a.getAuthority().replaceFirst("^ROLE_", ""))
                .orElse("");
    }
}