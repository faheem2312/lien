package com.lien.pricing.api;

import com.lien.pricing.domain.FareRule;
import com.lien.pricing.domain.Quote;
import com.lien.pricing.domain.ServiceType;
import com.lien.pricing.domain.VehicleType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class PricingDtos {

    private PricingDtos() {}

    public record GeoPoint(
            @DecimalMin("-90.0") @DecimalMax("90.0") double lat,
            @DecimalMin("-180.0") @DecimalMax("180.0") double lon
    ) {}

    public record Money(long amountMinor, String currency) {}

    public record QuoteRequest(
            ServiceType serviceType,
            @NotNull VehicleType vehicleType,
            @NotNull @Valid GeoPoint pickup,
            @NotNull @Valid GeoPoint destination
    ) {}

    public record UpdateRuleRequest(
            @Min(0) long baseFareMinor,
            @Min(0) long perKmRateMinor,
            @Min(0) long perMinRateMinor,
            @Min(0) long minimumFareMinor
    ) {}

    public record QuoteResponse(
            UUID quoteId,
            UUID customerAccountId,
            ServiceType serviceType,
            VehicleType vehicleType,
            GeoPoint pickup,
            GeoPoint destination,
            BigDecimal distanceKm,
            int durationMinutes,
            Money estimatedFare,
            Instant expiresAt,
            Instant createdAt
    ) {
        public static QuoteResponse from(Quote q) {
            return new QuoteResponse(
                    q.getId(), q.getCustomerAccountId(), q.getServiceType(), q.getVehicleType(),
                    new GeoPoint(q.getPickupLat(), q.getPickupLon()),
                    new GeoPoint(q.getDestinationLat(), q.getDestinationLon()),
                    q.getDistanceKm(), q.getDurationMinutes(),
                    new Money(q.getAmountMinor(), q.getCurrency()),
                    q.getExpiresAt(), q.getCreatedAt()
            );
        }
    }

    public record FareRuleResponse(
            VehicleType vehicleType,
            long baseFareMinor,
            long perKmRateMinor,
            long perMinRateMinor,
            long minimumFareMinor,
            String currency,
            Instant updatedAt
    ) {
        public static FareRuleResponse from(FareRule r) {
            return new FareRuleResponse(
                    r.getVehicleType(), r.getBaseFareMinor(), r.getPerKmRateMinor(),
                    r.getPerMinRateMinor(), r.getMinimumFareMinor(), r.getCurrency(), r.getUpdatedAt()
            );
        }
    }

    public record ApiError(String code, String message, String requestId) {}
}