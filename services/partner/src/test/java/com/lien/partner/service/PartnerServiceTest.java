package com.lien.partner.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.lien.partner.api.PartnerDtos.OnboardPartnerRequest;
import com.lien.partner.domain.ApprovalStatus;
import com.lien.partner.domain.Partner;
import com.lien.partner.domain.VehicleType;
import com.lien.partner.repository.PartnerRepository;
import com.lien.partner.repository.VehicleRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PartnerServiceTest {

    @Mock private PartnerRepository partnerRepository;
    @Mock private VehicleRepository vehicleRepository;
    private PartnerService partnerService;

    @BeforeEach
    void setUp() {
        partnerService = new PartnerService(partnerRepository, vehicleRepository);
    }

    @Test
    void onboardRejectsDuplicateAccount() {
        UUID accountId = UUID.randomUUID();
        when(partnerRepository.existsByAccountId(accountId)).thenReturn(true);
        var req = new OnboardPartnerRequest("Bob", "9876543210", VehicleType.BIKE, "MH01AB1234", "Honda Activa", new BigDecimal("15"));

        var ex = assertThrows(ResponseStatusException.class, () -> partnerService.onboard(accountId, req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void pendingPartnerCannotGoOnline() {
        UUID accountId = UUID.randomUUID();
        Partner partner = new Partner(UUID.randomUUID(), accountId, "Bob", "9876543210");
        when(partnerRepository.findByAccountId(accountId)).thenReturn(Optional.of(partner));

        var ex = assertThrows(ResponseStatusException.class, () -> partnerService.setAvailability(accountId, true));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void approvedPartnerCanGoOnlineAndRejectionTurnsOffline() {
        UUID accountId = UUID.randomUUID();
        Partner partner = new Partner(UUID.randomUUID(), accountId, "Bob", "9876543210");
        when(partnerRepository.findById(partner.getId())).thenReturn(Optional.of(partner));
        when(partnerRepository.findByAccountId(accountId)).thenReturn(Optional.of(partner));
        when(vehicleRepository.findByPartnerId(partner.getId())).thenReturn(List.of());

        var approved = partnerService.approve(partner.getId());
        assertEquals(ApprovalStatus.APPROVED, approved.approvalStatus());

        var online = partnerService.setAvailability(accountId, true);
        assertTrue(online.online());

        var rejected = partnerService.reject(partner.getId(), "Documents expired");
        assertEquals(ApprovalStatus.REJECTED, rejected.approvalStatus());
        assertFalse(rejected.online());
    }
}