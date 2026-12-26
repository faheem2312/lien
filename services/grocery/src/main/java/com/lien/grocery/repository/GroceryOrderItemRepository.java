package com.lien.grocery.repository;

import com.lien.grocery.domain.GroceryOrderItem;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroceryOrderItemRepository extends JpaRepository<GroceryOrderItem, UUID> {
    List<GroceryOrderItem> findByOrderId(UUID orderId);
}