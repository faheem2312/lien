package com.lien.delivery.repository;

import com.lien.delivery.domain.Parcel;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParcelRepository extends JpaRepository<Parcel, UUID> {
    Optional<Parcel> findByCustomerAccountIdAndIdempotencyKey(UUID customerAccountId, String idempotencyKey);
    List<Parcel> findByCustomerAccountIdOrderByCreatedAtDesc(UUID customerAccountId);
}