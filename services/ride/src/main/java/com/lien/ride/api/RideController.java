package com.lien.ride.api;

import com.lien.ride.api.RideDtos.*;
import com.lien.ride.service.RideService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/rides")
public class RideController {

    private final RideService rideService;

    public RideController(RideService rideService) {
        this.rideService = rideService;
    }

    @PostMapping
    public ResponseEntity<RideResponse> create(
            Authentication auth,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateRideRequest request) {
        UUID accountId = UUID.fromString(auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(rideService.createRide(accountId, authorization, idempotencyKey, request));
    }

    @GetMapping("/me")
    public ResponseEntity<List<RideResponse>> listMine(Authentication auth) {
        return ResponseEntity.ok(rideService.listMine(UUID.fromString(auth.getName())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RideResponse> getRide(Authentication auth, @PathVariable UUID id) {
        return ResponseEntity.ok(rideService.getRide(id, UUID.fromString(auth.getName()), roleOf(auth)));
    }

    @PostMapping("/{id}/transitions")
    public ResponseEntity<RideResponse> transition(
            Authentication auth, @PathVariable UUID id, @Valid @RequestBody TransitionRequest request) {
        return ResponseEntity.ok(
                rideService.transition(id, UUID.fromString(auth.getName()), roleOf(auth), request));
    }

    private String roleOf(Authentication auth) {
        return auth.getAuthorities().stream()
                .findFirst()
                .map(a -> a.getAuthority().replaceFirst("^ROLE_", ""))
                .orElse("");
    }
}