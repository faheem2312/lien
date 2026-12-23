package com.lien.pricing.service;

import com.lien.pricing.api.PricingDtos.*;
import com.lien.pricing.domain.FareRule;
import com.lien.pricing.domain.Quote;
import com.lien.pricing.domain.ServiceType;
import com.lien.pricing.domain.VehicleType;
import com.lien.pricing.repository.FareRuleRepository;
import com.lien.pricing.repository.QuoteRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PricingService {

    private final FareRuleRepository fareRuleRepository;
    private final QuoteRepository quoteRepository;
    private final FareCalculator fareCalculator;
    private final long quoteTtlSeconds;

    public PricingService(
            FareRuleRepository fareRuleRepository,
            QuoteRepository quoteRepository,
            FareCalculator fareCalculator,
            @Value("${lien.pricing.quote-ttl-seconds:600}") long quoteTtlSeconds) {
        this.fareRuleRepository = fareRuleRepository;
        this.quoteRepository = quoteRepository;
        this.fareCalculator = fareCalculator;
        this.quoteTtlSeconds = quoteTtlSeconds;
    }

    @Transactional
    public QuoteResponse createQuote(UUID customerAccountId, QuoteRequest req) {
        FareRule rule = fareRuleRepository.findById(req.vehicleType())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fare rule not found"));

        var estimate = fareCalculator.calculate(
                rule, req.pickup().lat(), req.pickup().lon(), req.destination().lat(), req.destination().lon()
        );
        ServiceType type = req.serviceType() != null ? req.serviceType() : ServiceType.RIDE;
        Instant expiresAt = Instant.now().plusSeconds(quoteTtlSeconds);

        Quote quote = new Quote(
                UUID.randomUUID(), customerAccountId, type, req.vehicleType(),
                req.pickup().lat(), req.pickup().lon(),
                req.destination().lat(), req.destination().lon(),
                estimate.distanceKm(), estimate.durationMinutes(),
                estimate.amountMinor(), rule.getCurrency(), expiresAt
        );
        quoteRepository.save(quote);
        return QuoteResponse.from(quote);
    }

    @Transactional(readOnly = true)
    public QuoteResponse getQuote(UUID quoteId) {
        Quote quote = quoteRepository.findById(quoteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quote not found"));
        return QuoteResponse.from(quote);
    }

    @Transactional(readOnly = true)
    public List<FareRuleResponse> listRules() {
        return fareRuleRepository.findAll().stream().map(FareRuleResponse::from).toList();
    }

    @Transactional
    public FareRuleResponse updateRule(VehicleType vehicleType, UpdateRuleRequest req) {
        FareRule rule = fareRuleRepository.findById(vehicleType)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fare rule not found"));
        rule.updateRates(req.baseFareMinor(), req.perKmRateMinor(), req.perMinRateMinor(), req.minimumFareMinor());
        return FareRuleResponse.from(rule);
    }
}