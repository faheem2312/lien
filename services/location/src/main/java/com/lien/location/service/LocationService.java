package com.lien.location.service;

import com.lien.location.api.LocationDtos.*;
import com.lien.location.domain.PartnerLocation;
import com.lien.location.repository.PartnerLocationRepository;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.geo.*;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LocationService {

    private static final String GEO_PREFIX = "lien:partners:geo:";
    private static final String FRESH_PREFIX = "lien:partners:fresh:";

    private final StringRedisTemplate redisTemplate;
    private final PartnerLocationRepository locationRepository;
    private final Duration freshnessTtl;

    public LocationService(
            StringRedisTemplate redisTemplate,
            PartnerLocationRepository locationRepository,
            @Value("${lien.location.freshness-ttl-seconds:60}") long ttlSeconds) {
        this.redisTemplate = redisTemplate;
        this.locationRepository = locationRepository;
        this.freshnessTtl = Duration.ofSeconds(ttlSeconds);
    }

    @Transactional
    public LocationSnapshotResponse updateLocation(UUID partnerAccountId, UpdateLocationRequest req) {
        String geoKey = GEO_PREFIX + req.vehicleType();
        String member = partnerAccountId.toString();

        // Redis Point takes (longitude, latitude) -- x=lon, y=lat!
        redisTemplate.opsForGeo().add(geoKey, new Point(req.lon(), req.lat()), member);
        redisTemplate.opsForValue().set(FRESH_PREFIX + member, req.vehicleType(), freshnessTtl);

        PartnerLocation snapshot = locationRepository.findById(partnerAccountId)
                .map(existing -> {
                    existing.update(req.vehicleType(), req.lat(), req.lon());
                    return existing;
                })
                .orElseGet(() -> new PartnerLocation(partnerAccountId, req.vehicleType(), req.lat(), req.lon()));
        locationRepository.save(snapshot);

        return new LocationSnapshotResponse(
                snapshot.getPartnerAccountId(), snapshot.getVehicleType(),
                snapshot.getLat(), snapshot.getLon(), snapshot.getRecordedAt()
        );
    }

    public List<NearbyPartnerResponse> findNearby(String vehicleType, double lat, double lon, double radiusKm, int limit) {
        String geoKey = GEO_PREFIX + vehicleType.toUpperCase();
        var args = RedisGeoCommands.GeoRadiusCommandArgs.newGeoRadiusArgs()
                .includeDistance()
                .includeCoordinates()
                .sortAscending()
                .limit(Math.min(limit, 50));

        GeoResults<RedisGeoCommands.GeoLocation<String>> results = redisTemplate.opsForGeo()
                .radius(geoKey, new Circle(new Point(lon, lat), new Distance(radiusKm, Metrics.KILOMETERS)), args);

        if (results == null) {
            return List.of();
        }

        List<NearbyPartnerResponse> fresh = new ArrayList<>();
        for (GeoResult<RedisGeoCommands.GeoLocation<String>> r : results) {
            String member = r.getContent().getName();
            Boolean isFresh = redisTemplate.hasKey(FRESH_PREFIX + member);
            if (Boolean.TRUE.equals(isFresh)) {
                Point p = r.getContent().getPoint();
                double dist = Math.round(r.getDistance().getValue() * 100.0) / 100.0;
                fresh.add(new NearbyPartnerResponse(UUID.fromString(member), vehicleType.toUpperCase(), p.getY(), p.getX(), dist));
            } else {
                // Lazy cleanup of stale partner coordinates
                redisTemplate.opsForGeo().remove(geoKey, member);
            }
        }
        return fresh;
    }
}