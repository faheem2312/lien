package com.lien.partner.api;

import com.lien.partner.domain.ApprovalStatus;
import com.lien.partner.domain.Partner;
import com.lien.partner.domain.Vehicle;
import com.lien.partner.domain.VehicleType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PartnerDtos {

    private PartnerDtos() {}

    public record OnboardPartnerRequest(
            @NotBlank @Size(min = 2, max = 150) String displayName,
            @NotBlank @Size(min = 7, max = 30) String phone,
            @NotNull VehicleType vehicleType,
            @NotBlank @Size(min = 4, max = 30) String plateNumber,
            @NotBlank @Size(min = 2, max = 100) String modelName,
            @NotNull @DecimalMin("1.0") @DecimalMax("2000.0") BigDecimal maxWeightKg
    ) {}

    public record AvailabilityRequest(@NotNull Boolean online) {}

    public record RejectRequest(@NotBlank @Size(max = 255) String reason) {}

    public record VehicleResponse(
            UUID id,
            VehicleType vehicleType,
            String plateNumber,
            String modelName,
            BigDecimal maxWeightKg
    ) {
        public static VehicleResponse from(Vehicle v) {
            return new VehicleResponse(v.getId(), v.getVehicleType(), v.getPlateNumber(), v.getModelName(), v.getMaxWeightKg());
        }
    }

    public record PartnerResponse(
            UUID id,
            UUID accountId,
            String displayName,
            String phone,
            ApprovalStatus approvalStatus,
            boolean online,
            String rejectionReason,
            List<VehicleResponse> vehicles,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static PartnerResponse from(Partner p, List<Vehicle> vehicles) {
            return new PartnerResponse(
                    p.getId(), p.getAccountId(), p.getDisplayName(), p.getPhone(),
                    p.getApprovalStatus(), p.isOnline(), p.getRejectionReason(),
                    vehicles.stream().map(VehicleResponse::from).toList(),
                    p.getCreatedAt(), p.getUpdatedAt()
            );
        }
    }

    public record ApiError(String code, String message, String requestId) {}
}