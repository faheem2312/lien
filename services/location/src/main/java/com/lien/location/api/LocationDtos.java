package com.lien.location.api;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;

public final class LocationDtos {

    private LocationDtos() {}

    public record UpdateLocationRequest(
            @NotBlank @Pattern(regexp = "BIKE|AUTO|SEDAN|SUV") String vehicleType,
            @DecimalMin("-90.0") @DecimalMax("90.0") double lat,
            @DecimalMin("-180.0") @DecimalMax("180.0") double lon
    ) {}

    public record LocationSnapshotResponse(
            UUID partnerAccountId,
            String vehicleType,
            double lat,
            double lon,
            Instant recordedAt
    ) {}

    public record NearbyPartnerResponse(
            UUID partnerAccountId,
            String vehicleType,
            double lat,
            double lon,
            double distanceKm
    ) {}

    public record ApiError(String code, String message, String requestId) {}
}