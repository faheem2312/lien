package com.lien.pricing.service;

import com.lien.pricing.domain.FareRule;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class FareCalculator {

    private static final Logger log = LoggerFactory.getLogger(FareCalculator.class);
    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final double AVG_CITY_SPEED_KMH = 25.0;

    private static final Pattern DISTANCE_PATTERN = Pattern.compile("\"distance\":\\s*([0-9.]+)");
    private static final Pattern DURATION_PATTERN = Pattern.compile("\"duration\":\\s*([0-9.]+)");

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    public record Estimate(BigDecimal distanceKm, int durationMinutes, long amountMinor) {}
    private record RouteMetrics(double distanceKm, int durationMinutes) {}

    public Estimate calculate(FareRule rule, double pLat, double pLon, double dLat, double dLon) {
        RouteMetrics route = fetchOsrmRoute(pLat, pLon, dLat, dLon);
        if (route == null) {
            double km = haversineKm(pLat, pLon, dLat, dLon);
            int mins = Math.max(3, (int) Math.ceil((km / AVG_CITY_SPEED_KMH) * 60.0));
            route = new RouteMetrics(km, mins);
        }

        BigDecimal roundedKm = BigDecimal.valueOf(route.distanceKm()).setScale(2, RoundingMode.HALF_UP);
        long distanceCost = Math.round(roundedKm.doubleValue() * rule.getPerKmRateMinor());
        long timeCost = (long) route.durationMinutes() * rule.getPerMinRateMinor();
        long total = rule.getBaseFareMinor() + distanceCost + timeCost;
        long finalAmount = Math.max(rule.getMinimumFareMinor(), total);

        return new Estimate(roundedKm, route.durationMinutes(), finalAmount);
    }

    private RouteMetrics fetchOsrmRoute(double pLat, double pLon, double dLat, double dLon) {
        try {
            String url = String.format(
                    "https://router.project-osrm.org/route/v1/driving/%s,%s;%s,%s?overview=false",
                    pLon, pLat, dLon, dLat);
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(4))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200 || response.body() == null) {
                return null;
            }
            Matcher dm = DISTANCE_PATTERN.matcher(response.body());
            Matcher tm = DURATION_PATTERN.matcher(response.body());
            if (dm.find() && tm.find()) {
                double meters = Double.parseDouble(dm.group(1));
                double seconds = Double.parseDouble(tm.group(1));
                return new RouteMetrics(meters / 1000.0, Math.max(3, (int) Math.ceil(seconds / 60.0)));
            }
        } catch (Exception ex) {
            log.warn("OSRM lookup failed, falling back to Haversine: {}", ex.getMessage());
        }
        return null;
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