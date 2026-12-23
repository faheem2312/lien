package com.lien.ride.repository;

import com.lien.ride.domain.RideStatusHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RideStatusHistoryRepository extends JpaRepository<RideStatusHistory, UUID> {
    List<RideStatusHistory> findByRideIdOrderByOccurredAtAsc(UUID rideId);
}