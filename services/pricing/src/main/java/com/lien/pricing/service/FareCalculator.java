package com.lien.pricing.service;

import com.lien.pricing.domain.FareRule;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

@Component
public class FareCalculator {

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final double AVG_CITY_SPEED_KMH = 25.0;

    public record Estimate(BigDecimal distanceKm, int durationMinutes, long amountMinor) {}

    public Estimate calculate(FareRule rule, double pLat, double pLon, double dLat, double dLon) {
        double km = haversineKm(pLat, pLon, dLat, dLon);
        BigDecimal roundedKm = BigDecimal.valueOf(km).setScale(2, RoundingMode.HALF_UP);

        int minutes = Math.max(3, (int) Math.ceil((km / AVG_CITY_SPEED_KMH) * 60.0));

        long distanceCost = Math.round(roundedKm.doubleValue() * rule.getPerKmRateMinor());
        long timeCost = (long) minutes * rule.getPerMinRateMinor();
        long total = rule.getBaseFareMinor() + distanceCost + timeCost;
        long finalAmount = Math.max(rule.getMinimumFareMinor(), total);

        return new Estimate(roundedKm, minutes, finalAmount);
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}