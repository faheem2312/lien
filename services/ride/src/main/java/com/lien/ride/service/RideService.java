package com.lien.ride.service;

import com.lien.ride.api.RideDtos.*;
import com.lien.ride.domain.*;
import com.lien.ride.repository.RideRepository;
import com.lien.ride.repository.RideStatusHistoryRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RideService {

    private record PricingQuoteDto(
            UUID quoteId,
            UUID customerAccountId,
            VehicleType vehicleType,
            Money estimatedFare,
            Instant expiresAt
    ) {}

    private final RideRepository rideRepository;
    private final RideStatusHistoryRepository historyRepository;
    private final RestClient pricingClient;

    public RideService(
            RideRepository rideRepository,
            RideStatusHistoryRepository historyRepository,
            @Value("${lien.pricing.base-url}") String pricingBaseUrl) {
        this.rideRepository = rideRepository;
        this.historyRepository = historyRepository;
        this.pricingClient = RestClient.create(pricingBaseUrl);
    }

    @Transactional
    public RideResponse createRide(
            UUID customerAccountId, String bearerToken, String idempotencyKey, CreateRideRequest req) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key header is required");
        }

        // Return existing ride on retry (idempotent booking)
        var existing = rideRepository.findByCustomerAccountIdAndIdempotencyKey(customerAccountId, idempotencyKey.trim());
        if (existing.isPresent()) {
            Ride r = existing.get();
            return RideResponse.from(r, historyRepository.findByRideIdOrderByOccurredAtAsc(r.getId()));
        }

        PricingQuoteDto quote = fetchAndValidateQuote(customerAccountId, bearerToken, req);

        Ride ride = new Ride(
                UUID.randomUUID(), customerAccountId, quote.quoteId(), idempotencyKey.trim(),
                req.vehicleType(),
                req.pickup().lat(), req.pickup().lon(),
                req.destination().lat(), req.destination().lon(),
                quote.estimatedFare().amountMinor(), quote.estimatedFare().currency()
        );
        rideRepository.save(ride);

        RideStatusHistory created = new RideStatusHistory(
                UUID.randomUUID(), ride.getId(), null, RideStatus.REQUESTED,
                customerAccountId, "CUSTOMER", "Ride requested"
        );
        historyRepository.save(created);

        return RideResponse.from(ride, List.of(created));
    }

    @Transactional(readOnly = true)
    public RideResponse getRide(UUID rideId, UUID actorAccountId, String actorRole) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found"));

        boolean isCustomerOwner = ride.getCustomerAccountId().equals(actorAccountId);
        boolean isAssignedPartner = actorAccountId.equals(ride.getAssignedPartnerAccountId());
        boolean isAdmin = "ADMIN".equals(actorRole);

        if (!isCustomerOwner && !isAssignedPartner && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized to view this ride");
        }
        return RideResponse.from(ride, historyRepository.findByRideIdOrderByOccurredAtAsc(ride.getId()));
    }

    @Transactional(readOnly = true)
    public List<RideResponse> listMine(UUID customerAccountId) {
        return rideRepository.findByCustomerAccountIdOrderByCreatedAtDesc(customerAccountId).stream()
                .map(r -> RideResponse.from(r, historyRepository.findByRideIdOrderByOccurredAtAsc(r.getId())))
                .toList();
    }

    @Transactional
    public RideResponse transition(UUID rideId, UUID actorAccountId, String actorRole, TransitionRequest req) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found"));

        RideStatus from = ride.getStatus();
        RideStatus to;
        try {
            to = ride.apply(req.action(), actorAccountId, actorRole, req.reason());
        } catch (SecurityException ex) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage());
        }

        RideStatusHistory entry = new RideStatusHistory(
                UUID.randomUUID(), ride.getId(), from, to, actorAccountId, actorRole, req.reason()
        );
        historyRepository.save(entry);

        return RideResponse.from(ride, historyRepository.findByRideIdOrderByOccurredAtAsc(ride.getId()));
    }

    private PricingQuoteDto fetchAndValidateQuote(UUID customerAccountId, String bearerToken, CreateRideRequest req) {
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
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Quote has expired; request a new quote");
        }
        if (quote.vehicleType() != req.vehicleType()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "vehicleType does not match quote");
        }
        return quote;
    }
}