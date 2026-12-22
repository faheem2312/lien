package com.lien.partner.repository;

import com.lien.partner.domain.Partner;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PartnerRepository extends JpaRepository<Partner, UUID> {
    Optional<Partner> findByAccountId(UUID accountId);
    boolean existsByAccountId(UUID accountId);
}