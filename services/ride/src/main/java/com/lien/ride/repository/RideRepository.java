package com.lien.ride.repository;

import com.lien.ride.domain.Ride;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RideRepository extends JpaRepository<Ride, UUID> {
    Optional<Ride> findByCustomerAccountIdAndIdempotencyKey(UUID customerAccountId, String idempotencyKey);
    List<Ride> findByCustomerAccountIdOrderByCreatedAtDesc(UUID customerAccountId);
}