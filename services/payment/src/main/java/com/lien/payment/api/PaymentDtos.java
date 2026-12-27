package com.lien.payment.api;

import com.lien.payment.domain.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PaymentDtos {

    private PaymentDtos() {}

    public record ChargeRequest(
            @NotNull UUID bookingId,
            @NotBlank @Pattern(regexp = "RIDE|PARCEL|GROCERY") String serviceType,
            UUID partnerAccountId,
            @Min(1) long amountMinor,
            @Pattern(regexp = "^[A-Z]{3}$") String currency
    ) {}

    public record RefundRequest(
            @Min(1) long amountMinor,
            @Size(max = 255) String reason
    ) {}

    public record LedgerItemResponse(
            UUID id, LedgerEntryType entryType, UUID accountId, long amountMinor, String currency, String note, Instant createdAt
    ) {
        public static LedgerItemResponse from(LedgerEntry e) {
            return new LedgerItemResponse(e.getId(), e.getEntryType(), e.getAccountId(), e.getAmountMinor(), e.getCurrency(), e.getNote(), e.getCreatedAt());
        }
    }

    public record PaymentResponse(
            UUID paymentId,
            UUID bookingId,
            String serviceType,
            UUID customerAccountId,
            UUID partnerAccountId,
            long amountMinor,
            long refundedMinor,
            String currency,
            PaymentStatus status,
            List<LedgerItemResponse> ledger,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static PaymentResponse from(Payment p, List<LedgerEntry> entries) {
            return new PaymentResponse(
                    p.getId(), p.getBookingId(), p.getServiceType(), p.getCustomerAccountId(),
                    p.getPartnerAccountId(), p.getAmountMinor(), p.getRefundedMinor(), p.getCurrency(),
                    p.getStatus(), entries.stream().map(LedgerItemResponse::from).toList(),
                    p.getCreatedAt(), p.getUpdatedAt()
            );
        }
    }

    public record EarningsResponse(UUID partnerAccountId, long totalEarnedMinor, String currency) {}

    public record ApiError(String code, String message, String requestId) {}
}