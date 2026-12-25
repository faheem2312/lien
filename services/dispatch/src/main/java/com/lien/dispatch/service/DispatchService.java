package com.lien.dispatch.service;

import com.lien.dispatch.api.DispatchDtos.*;
import com.lien.dispatch.domain.DispatchOffer;
import com.lien.dispatch.domain.OfferStatus;
import com.lien.dispatch.messaging.RabbitMqConfig;
import com.lien.dispatch.repository.DispatchOfferRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DispatchService {

    private static final Logger log = LoggerFactory.getLogger(DispatchService.class);

    private final DispatchOfferRepository offerRepository;
    private final RestClient locationClient;
    private final RabbitTemplate rabbitTemplate;
    private final long offerTtlSeconds;
    private final double searchRadiusKm;

    public DispatchService(
            DispatchOfferRepository offerRepository,
            RabbitTemplate rabbitTemplate,
            @Value("${lien.location.base-url}") String locationBaseUrl,
            @Value("${lien.dispatch.offer-ttl-seconds:60}") long offerTtlSeconds,
            @Value("${lien.dispatch.search-radius-km:5.0}") double searchRadiusKm) {
        this.offerRepository = offerRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.locationClient = RestClient.create(locationBaseUrl);
        this.offerTtlSeconds = offerTtlSeconds;
        this.searchRadiusKm = searchRadiusKm;
    }

    @Transactional
    public List<OfferResponse> createOffers(CreateOffersRequest req, String bearerToken) {
        List<NearbyPartnerDto> nearby;
        try {
            nearby = locationClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v1/locations/nearby")
                            .queryParam("vehicleType", req.vehicleType())
                            .queryParam("lat", req.pickupLat())
                            .queryParam("lon", req.pickupLon())
                            .queryParam("radiusKm", searchRadiusKm)
                            .queryParam("limit", 10)
                            .build())
                    .header("Authorization", bearerToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to query location service");
        }

        if (nearby == null || nearby.isEmpty()) {
            return List.of();
        }

        Instant expiresAt = Instant.now().plusSeconds(offerTtlSeconds);
        List<OfferResponse> created = new ArrayList<>();
        for (NearbyPartnerDto p : nearby) {
            DispatchOffer offer = new DispatchOffer(
                    UUID.randomUUID(), req.bookingId(), req.serviceType(), req.vehicleType(),
                    p.partnerAccountId(), BigDecimal.valueOf(p.distanceKm()), expiresAt
            );
            offerRepository.save(offer);
            created.add(OfferResponse.from(offer));
        }
        return created;
    }

    @Transactional(readOnly = true)
    public List<OfferResponse> listMyPendingOffers(UUID partnerAccountId) {
        return offerRepository.findByPartnerAccountIdAndStatusOrderByCreatedAtDesc(partnerAccountId, OfferStatus.PENDING)
                .stream().map(OfferResponse::from).toList();
    }

    @Transactional
    public OfferResponse acceptOffer(UUID offerId, UUID partnerAccountId) {
        Instant now = Instant.now();
        int updated = offerRepository.claimOfferAtomically(offerId, partnerAccountId, now);
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Offer is no longer available or expired");
        }

        DispatchOffer accepted = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offer not found"));

        offerRepository.supersedeOtherPendingOffers(accepted.getBookingId(), accepted.getId(), now);

        // Publish async domain event to RabbitMQ 4
        String payload = String.format(
                "{\"eventType\":\"dispatch.assigned\",\"bookingId\":\"%s\",\"offerId\":\"%s\",\"partnerAccountId\":\"%s\"}",
                accepted.getBookingId(), accepted.getId(), accepted.getPartnerAccountId()
        );
        try {
            rabbitTemplate.convertAndSend(RabbitMqConfig.EVENTS_EXCHANGE, RabbitMqConfig.DISPATCH_ASSIGNED_KEY, payload);
        } catch (Exception ex) {
            log.warn("Failed to publish dispatch.assigned for booking {}: {}", accepted.getBookingId(), ex.getMessage());
        }

        return OfferResponse.from(accepted);
    }
}