package com.lien.dispatch.api;

import com.lien.dispatch.api.DispatchDtos.*;
import com.lien.dispatch.service.DispatchService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dispatch")
public class DispatchController {

    private final DispatchService dispatchService;

    public DispatchController(DispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @PostMapping("/offers")
    public ResponseEntity<List<OfferResponse>> createOffers(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody CreateOffersRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(dispatchService.createOffers(request, authorization));
    }

    @GetMapping("/offers/me")
    public ResponseEntity<List<OfferResponse>> myOffers(Authentication auth) {
        return ResponseEntity.ok(dispatchService.listMyPendingOffers(UUID.fromString(auth.getName())));
    }

    @PostMapping("/offers/{id}/accept")
    public ResponseEntity<OfferResponse> accept(Authentication auth, @PathVariable UUID id) {
        return ResponseEntity.ok(dispatchService.acceptOffer(id, UUID.fromString(auth.getName())));
    }
}