package com.lien.location.api;

import com.lien.location.api.LocationDtos.*;
import com.lien.location.service.LocationService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/locations")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @PostMapping("/me")
    public ResponseEntity<LocationSnapshotResponse> updateMine(
            Authentication auth, @Valid @RequestBody UpdateLocationRequest request) {
        return ResponseEntity.ok(locationService.updateLocation(UUID.fromString(auth.getName()), request));
    }

    @GetMapping("/nearby")
    public ResponseEntity<List<NearbyPartnerResponse>> nearby(
            @RequestParam String vehicleType,
            @RequestParam double lat,
            @RequestParam double lon,
            @RequestParam(defaultValue = "5.0") double radiusKm,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(locationService.findNearby(vehicleType, lat, lon, radiusKm, limit));
    }
}