package com.lien.dispatch.api;

import com.lien.dispatch.domain.DispatchOffer;
import com.lien.dispatch.domain.OfferStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class DispatchDtos {

    private DispatchDtos() {}

    public record CreateOffersRequest(
            @NotNull UUID bookingId,
            @NotBlank @Pattern(regexp = "RIDE|PARCEL|GROCERY") String serviceType,
            @NotBlank @Pattern(regexp = "BIKE|AUTO|SEDAN|SUV") String vehicleType,
            @DecimalMin("-90.0") @DecimalMax("90.0") double pickupLat,
            @DecimalMin("-180.0") @DecimalMax("180.0") double pickupLon
    ) {}

    public record NearbyPartnerDto(
            UUID partnerAccountId,
            String vehicleType,
            double lat,
            double lon,
            double distanceKm
    ) {}

    public record OfferResponse(
            UUID offerId,
            UUID bookingId,
            String serviceType,
            String vehicleType,
            UUID partnerAccountId,
            BigDecimal distanceKm,
            OfferStatus status,
            Instant expiresAt,
            Instant createdAt
    ) {
        public static OfferResponse from(DispatchOffer o) {
            return new OfferResponse(
                    o.getId(), o.getBookingId(), o.getServiceType(), o.getVehicleType(),
                    o.getPartnerAccountId(), o.getDistanceKm(), o.getStatus(),
                    o.getExpiresAt(), o.getCreatedAt()
            );
        }
    }

    public record BookingRequestedEvent(
            UUID eventId,
            UUID bookingId,
            String serviceType,
            String vehicleType,
            double pickupLat,
            double pickupLon,
            String bearerToken
    ) {}

    public record ApiError(String code, String message, String requestId) {}
}