package com.lien.grocery.repository;

import com.lien.grocery.domain.Product;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    List<Product> findByStoreIdOrderByNameAsc(UUID storeId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE Product p
           SET p.stockQty = p.stockQty - :qty, p.updatedAt = :now
         WHERE p.id = :productId
           AND p.storeId = :storeId
           AND p.stockQty >= :qty
        """)
    int reserveStock(
            @Param("storeId") UUID storeId,
            @Param("productId") UUID productId,
            @Param("qty") int qty,
            @Param("now") Instant now);
}