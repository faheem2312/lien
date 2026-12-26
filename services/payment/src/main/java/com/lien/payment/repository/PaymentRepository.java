package com.lien.payment.repository;

import com.lien.payment.domain.Payment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Optional<Payment> findByCustomerAccountIdAndIdempotencyKey(UUID customerAccountId, String idempotencyKey);
    List<Payment> findByCustomerAccountIdOrderByCreatedAtDesc(UUID customerAccountId);
}