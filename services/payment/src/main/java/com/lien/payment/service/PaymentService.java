package com.lien.payment.service;

import com.lien.payment.api.PaymentDtos.*;
import com.lien.payment.domain.*;
import com.lien.payment.repository.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final LedgerEntryRepository ledgerRepository;
    private final long platformFeePercent;

    public PaymentService(
            PaymentRepository paymentRepository,
            LedgerEntryRepository ledgerRepository,
            @Value("${lien.payment.platform-fee-percent:15}") long platformFeePercent) {
        this.paymentRepository = paymentRepository;
        this.ledgerRepository = ledgerRepository;
        this.platformFeePercent = platformFeePercent;
    }

    @Transactional
    public PaymentResponse charge(UUID customerAccountId, String idempotencyKey, ChargeRequest req) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key header is required");
        }

        var existing = paymentRepository.findByCustomerAccountIdAndIdempotencyKey(customerAccountId, idempotencyKey.trim());
        if (existing.isPresent()) {
            Payment p = existing.get();
            return PaymentResponse.from(p, ledgerRepository.findByPaymentIdOrderByCreatedAtAsc(p.getId()));
        }

        String currency = req.currency() != null ? req.currency() : "INR";
        Payment payment = new Payment(
                UUID.randomUUID(), req.bookingId(), req.serviceType(),
                customerAccountId, req.partnerAccountId(), idempotencyKey.trim(),
                req.amountMinor(), currency
        );
        paymentRepository.save(payment);

        List<LedgerEntry> entries = new ArrayList<>();
        entries.add(new LedgerEntry(
                UUID.randomUUID(), payment.getId(), LedgerEntryType.CHARGE,
                customerAccountId, req.amountMinor(), currency, "Simulated charge for " + req.serviceType()
        ));

        long platformFee = (req.amountMinor() * platformFeePercent) / 100;
        long partnerEarning = req.amountMinor() - platformFee;

        entries.add(new LedgerEntry(
                UUID.randomUUID(), payment.getId(), LedgerEntryType.PLATFORM_FEE,
                null, platformFee, currency, platformFeePercent + "% platform fee"
        ));
        if (req.partnerAccountId() != null) {
            entries.add(new LedgerEntry(
                    UUID.randomUUID(), payment.getId(), LedgerEntryType.PARTNER_EARNING,
                    req.partnerAccountId(), partnerEarning, currency, "Partner payout share"
            ));
        }

        ledgerRepository.saveAll(entries);
        return PaymentResponse.from(payment, entries);
    }

    @Transactional
    public PaymentResponse refund(UUID paymentId, RefundRequest req) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        try {
            payment.applyRefund(req.amountMinor());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage());
        }

        LedgerEntry refundEntry = new LedgerEntry(
                UUID.randomUUID(), payment.getId(), LedgerEntryType.REFUND,
                payment.getCustomerAccountId(), req.amountMinor(), payment.getCurrency(),
                req.reason() != null ? req.reason() : "Simulated refund"
        );
        ledgerRepository.save(refundEntry);

        return PaymentResponse.from(payment, ledgerRepository.findByPaymentIdOrderByCreatedAtAsc(payment.getId()));
    }

    @Transactional(readOnly = true)
    public EarningsResponse getPartnerEarnings(UUID partnerAccountId) {
        long earned = ledgerRepository.sumByAccountAndType(partnerAccountId, LedgerEntryType.PARTNER_EARNING);
        return new EarningsResponse(partnerAccountId, earned, "INR");
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(UUID paymentId, UUID actorId, String actorRole) {
        Payment p = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        boolean isOwner = p.getCustomerAccountId().equals(actorId);
        boolean isPartner = actorId.equals(p.getPartnerAccountId());
        boolean isAdmin = "ADMIN".equals(actorRole);
        if (!isOwner && !isPartner && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized to view this payment");
        }
        return PaymentResponse.from(p, ledgerRepository.findByPaymentIdOrderByCreatedAtAsc(p.getId()));
    }
}