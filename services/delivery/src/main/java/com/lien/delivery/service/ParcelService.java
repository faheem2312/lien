package com.lien.delivery.service;

import com.lien.delivery.api.ParcelDtos.*;
import com.lien.delivery.domain.Parcel;
import com.lien.delivery.domain.VehicleType;
import com.lien.delivery.repository.ParcelRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ParcelService {

    private record PricingQuoteDto(
            UUID quoteId,
            UUID customerAccountId,
            VehicleType vehicleType,
            Money estimatedFare,
            Instant expiresAt
    ) {}

    private static final SecureRandom RANDOM = new SecureRandom();

    private final ParcelRepository parcelRepository;
    private final PasswordEncoder passwordEncoder;
    private final RestClient pricingClient;
    private final long otpTtlSeconds;
    private final int maxOtpAttempts;

    public ParcelService(
            ParcelRepository parcelRepository,
            PasswordEncoder passwordEncoder,
            @Value("${lien.pricing.base-url}") String pricingBaseUrl,
            @Value("${lien.delivery.otp-ttl-seconds:3600}") long otpTtlSeconds,
            @Value("${lien.delivery.max-otp-attempts:5}") int maxOtpAttempts) {
        this.parcelRepository = parcelRepository;
        this.passwordEncoder = passwordEncoder;
        this.pricingClient = RestClient.create(pricingBaseUrl);
        this.otpTtlSeconds = otpTtlSeconds;
        this.maxOtpAttempts = maxOtpAttempts;
    }

    @Transactional
    public ParcelCreatedResponse createParcel(
            UUID customerAccountId, String bearerToken, String idempotencyKey, CreateParcelRequest req) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key header is required");
        }
        if (!req.vehicleType().canCarry(req.weightKg())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    req.vehicleType() + " supports max " + req.vehicleType().getMaxWeightKg() + " kg");
        }

        var existing = parcelRepository.findByCustomerAccountIdAndIdempotencyKey(customerAccountId, idempotencyKey.trim());
        if (existing.isPresent()) {
            return new ParcelCreatedResponse(ParcelResponse.from(existing.get()), null);
        }

        PricingQuoteDto quote = fetchAndValidateQuote(customerAccountId, bearerToken, req);
        String rawOtp = String.format("%06d", RANDOM.nextInt(1_000_000));
        String otpHash = passwordEncoder.encode(rawOtp);

        Parcel parcel = new Parcel(
                UUID.randomUUID(), customerAccountId, quote.quoteId(), idempotencyKey.trim(),
                req.vehicleType(), req.recipientName(), req.recipientPhone(),
                req.weightKg(), req.description(),
                req.pickup().lat(), req.pickup().lon(),
                req.destination().lat(), req.destination().lon(),
                quote.estimatedFare().amountMinor(), quote.estimatedFare().currency(),
                otpHash, Instant.now().plusSeconds(otpTtlSeconds)
        );
        parcelRepository.save(parcel);
        return new ParcelCreatedResponse(ParcelResponse.from(parcel), rawOtp);
    }

    @Transactional(readOnly = true)
    public ParcelResponse getParcel(UUID parcelId, UUID actorAccountId, String actorRole) {
        Parcel p = parcelRepository.findById(parcelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Parcel not found"));
        boolean isOwner = p.getCustomerAccountId().equals(actorAccountId);
        boolean isPartner = actorAccountId.equals(p.getAssignedPartnerAccountId());
        boolean isAdmin = "ADMIN".equals(actorRole);
        if (!isOwner && !isPartner && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized to view this parcel");
        }
        return ParcelResponse.from(p);
    }

    @Transactional(readOnly = true)
    public List<ParcelResponse> listMine(UUID customerAccountId) {
        return parcelRepository.findByCustomerAccountIdOrderByCreatedAtDesc(customerAccountId)
                .stream().map(ParcelResponse::from).toList();
    }

    // Important: do NOT roll back failed OTP attempt counter when throwing 400/403/409!
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public ParcelResponse transition(UUID parcelId, UUID actorAccountId, String actorRole, ParcelTransitionRequest req) {
        Parcel p = parcelRepository.findById(parcelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Parcel not found"));
        try {
            switch (req.action()) {
                case ASSIGN -> p.assign(actorAccountId, actorRole);
                case PICKUP -> p.markPickedUp(actorAccountId, actorRole);
                case IN_TRANSIT -> p.markInTransit(actorAccountId, actorRole);
                case CANCEL -> p.cancel(actorAccountId, actorRole);
                case DELIVER -> {
                    if (p.getOtpAttempts() >= maxOtpAttempts) {
                        throw new ResponseStatusException(HttpStatus.LOCKED, "Max OTP attempts exceeded");
                    }
                    if (Instant.now().isAfter(p.getOtpExpiresAt())) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "Delivery OTP has expired");
                    }
                    if (req.deliveryOtp() == null || !passwordEncoder.matches(req.deliveryOtp(), p.getDeliveryOtpHash())) {
                        p.recordFailedOtpAttempt();
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid delivery OTP");
                    }
                    p.markDelivered(actorAccountId, actorRole, req.proofNote());
                }
            }
        } catch (SecurityException ex) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage());
        }
        return ParcelResponse.from(p);
    }

    private PricingQuoteDto fetchAndValidateQuote(UUID customerAccountId, String bearerToken, CreateParcelRequest req) {
        PricingQuoteDto quote;
        try {
            quote = pricingClient.get()
                    .uri("/api/v1/pricing/quotes/{id}", req.quoteId())
                    .header("Authorization", bearerToken)
                    .retrieve()
                    .body(PricingQuoteDto.class);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Quote not found");
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to verify quote with pricing service");
        }

        if (quote == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Empty response from pricing service");
        }
        if (!quote.customerAccountId().equals(customerAccountId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Quote does not belong to this customer");
        }
        if (quote.expiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Quote has expired");
        }
        if (quote.vehicleType() != req.vehicleType()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "vehicleType does not match quote");
        }
        return quote;
    }
}