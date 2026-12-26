package com.lien.payment.repository;

import com.lien.payment.domain.LedgerEntry;
import com.lien.payment.domain.LedgerEntryType;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, UUID> {
    List<LedgerEntry> findByPaymentIdOrderByCreatedAtAsc(UUID paymentId);

    @Query("SELECT COALESCE(SUM(e.amountMinor), 0) FROM LedgerEntry e WHERE e.accountId = :accountId AND e.entryType = :type")
    long sumByAccountAndType(@Param("accountId") UUID accountId, @Param("type") LedgerEntryType type);
}