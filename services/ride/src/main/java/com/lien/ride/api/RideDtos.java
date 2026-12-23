    package com.lien.ride.api;

import com.lien.ride.domain.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class RideDtos {

    private RideDtos() {}

    public record GeoPoint(
            @DecimalMin("-90.0") @DecimalMax("90.0") double lat,
            @DecimalMin("-180.0") @DecimalMax("180.0") double lon
    ) {}

    public record Money(long amountMinor, String currency) {}

    public record CreateRideRequest(
            @NotNull UUID quoteId,
            @NotNull VehicleType vehicleType,
            @NotNull @Valid GeoPoint pickup,
            @NotNull @Valid GeoPoint destination
    ) {}

    public record TransitionRequest(
            @NotNull RideAction action,
            @Size(max = 255) String reason
    ) {}

    public record HistoryItem(
            RideStatus fromStatus,
            RideStatus toStatus,
            UUID actorAccountId,
            String actorRole,
            String reason,
            Instant occurredAt
    ) {
        public static HistoryItem from(RideStatusHistory h) {
            return new HistoryItem(
                    h.getFromStatus(), h.getToStatus(), h.getActorAccountId(),
                    h.getActorRole(), h.getReason(), h.getOccurredAt()
            );
        }
    }

    public record RideResponse(
            UUID rideId,
            UUID customerAccountId,
            UUID assignedPartnerAccountId,
            UUID quoteId,
            VehicleType vehicleType,
            GeoPoint pickup,
            GeoPoint destination,
            Money estimatedFare,
            RideStatus status,
            String cancelReason,
            Instant createdAt,
            Instant updatedAt,
            List<HistoryItem> history
    ) {
        public static RideResponse from(Ride r, List<RideStatusHistory> history) {
            return new RideResponse(
                    r.getId(), r.getCustomerAccountId(), r.getAssignedPartnerAccountId(), r.getQuoteId(),
                    r.getVehicleType(),
                    new GeoPoint(r.getPickupLat(), r.getPickupLon()),
                    new GeoPoint(r.getDestinationLat(), r.getDestinationLon()),
                    new Money(r.getEstimatedFareMinor(), r.getCurrency()),
                    r.getStatus(), r.getCancelReason(), r.getCreatedAt(), r.getUpdatedAt(),
                    history.stream().map(HistoryItem::from).toList()
            );
        }
    }

    public record ApiError(String code, String message, String requestId) {}
}