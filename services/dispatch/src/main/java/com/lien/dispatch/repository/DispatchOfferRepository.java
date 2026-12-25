package com.lien.dispatch.repository;

import com.lien.dispatch.domain.DispatchOffer;
import com.lien.dispatch.domain.OfferStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DispatchOfferRepository extends JpaRepository<DispatchOffer, UUID> {

    List<DispatchOffer> findByPartnerAccountIdAndStatusOrderByCreatedAtDesc(
            UUID partnerAccountId, OfferStatus status);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE DispatchOffer o
           SET o.status = 'ACCEPTED', o.updatedAt = :now
         WHERE o.id = :offerId
           AND o.partnerAccountId = :partnerAccountId
           AND o.status = 'PENDING'
           AND o.expiresAt > :now
        """)
    int claimOfferAtomically(
            @Param("offerId") UUID offerId,
            @Param("partnerAccountId") UUID partnerAccountId,
            @Param("now") Instant now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE DispatchOffer o
           SET o.status = 'SUPERSEDED', o.updatedAt = :now
         WHERE o.bookingId = :bookingId
           AND o.id <> :acceptedOfferId
           AND o.status = 'PENDING'
        """)
    int supersedeOtherPendingOffers(
            @Param("bookingId") UUID bookingId,
            @Param("acceptedOfferId") UUID acceptedOfferId,
            @Param("now") Instant now);
}