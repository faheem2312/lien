package com.lien.grocery.api;

import com.lien.grocery.api.GroceryDtos.*;
import com.lien.grocery.service.GroceryService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class GroceryController {

    private final GroceryService groceryService;

    public GroceryController(GroceryService groceryService) {
        this.groceryService = groceryService;
    }

    @GetMapping("/stores")
    public ResponseEntity<List<StoreResponse>> listStores() {
        return ResponseEntity.ok(groceryService.listStores());
    }

    @GetMapping("/stores/{id}/products")
    public ResponseEntity<List<ProductResponse>> listProducts(@PathVariable UUID id) {
        return ResponseEntity.ok(groceryService.listProducts(id));
    }

    @PostMapping("/grocery/orders")
    public ResponseEntity<GroceryOrderResponse> placeOrder(
            Authentication auth,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody PlaceOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(groceryService.placeOrder(UUID.fromString(auth.getName()), idempotencyKey, request));
    }

    @GetMapping("/grocery/orders/{id}")
    public ResponseEntity<GroceryOrderResponse> getOrder(Authentication auth, @PathVariable UUID id) {
        return ResponseEntity.ok(groceryService.getOrder(id, UUID.fromString(auth.getName()), roleOf(auth)));
    }

    @PostMapping("/grocery/orders/{id}/transitions")
    public ResponseEntity<GroceryOrderResponse> transition(
            Authentication auth, @PathVariable UUID id, @Valid @RequestBody OrderTransitionRequest request) {
        return ResponseEntity.ok(groceryService.transition(id, UUID.fromString(auth.getName()), roleOf(auth), request.action()));
    }

    private String roleOf(Authentication auth) {
        return auth.getAuthorities().stream()
                .findFirst()
                .map(a -> a.getAuthority().replaceFirst("^ROLE_", ""))
                .orElse("");
    }
}