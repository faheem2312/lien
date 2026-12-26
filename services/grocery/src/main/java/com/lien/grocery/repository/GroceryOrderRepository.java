package com.lien.grocery.repository;

import com.lien.grocery.domain.GroceryOrder;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroceryOrderRepository extends JpaRepository<GroceryOrder, UUID> {
    Optional<GroceryOrder> findByCustomerAccountIdAndIdempotencyKey(UUID customerAccountId, String idempotencyKey);
    List<GroceryOrder> findByCustomerAccountIdOrderByCreatedAtDesc(UUID customerAccountId);
}