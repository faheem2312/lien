package com.lien.delivery.api;

import com.lien.delivery.domain.Parcel;
import com.lien.delivery.domain.ParcelAction;
import com.lien.delivery.domain.ParcelStatus;
import com.lien.delivery.domain.VehicleType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class ParcelDtos {

    private ParcelDtos() {}

    public record GeoPoint(
            @DecimalMin("-90.0") @DecimalMax("90.0") double lat,
            @DecimalMin("-180.0") @DecimalMax("180.0") double lon
    ) {}

    public record Money(long amountMinor, String currency) {}

    public record CreateParcelRequest(
            @NotNull UUID quoteId,
            @NotNull VehicleType vehicleType,
            @NotBlank @Size(min = 2, max = 150) String recipientName,
            @NotBlank @Size(min = 7, max = 30) String recipientPhone,
            @NotNull @DecimalMin("0.1") @DecimalMax("300.0") BigDecimal weightKg,
            @NotBlank @Size(min = 2, max = 255) String description,
            @NotNull @Valid GeoPoint pickup,
            @NotNull @Valid GeoPoint destination
    ) {}

    public record ParcelTransitionRequest(
            @NotNull ParcelAction action,
            @Size(max = 10) String deliveryOtp,
            @Size(max = 255) String proofNote
    ) {}

    public record ParcelResponse(
            UUID parcelId,
            UUID customerAccountId,
            UUID assignedPartnerAccountId,
            UUID quoteId,
            VehicleType vehicleType,
            String recipientName,
            String recipientPhone,
            BigDecimal weightKg,
            String description,
            GeoPoint pickup,
            GeoPoint destination,
            Money estimatedFare,
            ParcelStatus status,
            String proofNote,
            Instant deliveredAt,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static ParcelResponse from(Parcel p) {
            return new ParcelResponse(
                    p.getId(), p.getCustomerAccountId(), p.getAssignedPartnerAccountId(), p.getQuoteId(),
                    p.getVehicleType(), p.getRecipientName(), p.getRecipientPhone(),
                    p.getWeightKg(), p.getDescription(),
                    new GeoPoint(p.getPickupLat(), p.getPickupLon()),
                    new GeoPoint(p.getDestinationLat(), p.getDestinationLon()),
                    new Money(p.getEstimatedFareMinor(), p.getCurrency()),
                    p.getStatus(), p.getProofNote(), p.getDeliveredAt(),
                    p.getCreatedAt(), p.getUpdatedAt()
            );
        }
    }

    public record ParcelCreatedResponse(
            ParcelResponse parcel,
            String deliveryOtpForDemo
    ) {}

    public record ApiError(String code, String message, String requestId) {}
}